package com.carlese.simplelist.app.data.calendar

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.google.android.gms.auth.GoogleAuthUtil
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URI
import java.net.URLEncoder

sealed interface CalendarAuthOutcome {
    data class Authorized(val accessToken: String) : CalendarAuthOutcome
    data class NeedsConsent(val pendingIntent: PendingIntent) : CalendarAuthOutcome
    data class Error(val message: String) : CalendarAuthOutcome
}

class CalendarUnauthorizedException(message: String) : IOException(message)
class CalendarNotFoundException(message: String) : IOException(message)

/** Minimal Google Calendar events client for the user's primary calendar. */
object GoogleCalendarClient {
    const val CALENDAR_EVENTS_SCOPE = "https://www.googleapis.com/auth/calendar.events"
    private const val BASE = "https://www.googleapis.com/calendar/v3/calendars/primary/events"
    private const val TIMEOUT_MS = 15_000

    suspend fun authorizeSilently(context: Context): CalendarAuthOutcome = try {
        val request = AuthorizationRequest.builder()
            .setRequestedScopes(listOf(Scope(CALENDAR_EVENTS_SCOPE)))
            .build()
        val result = Identity.getAuthorizationClient(context).authorize(request).await()
        val token = result.accessToken
        val pending = result.pendingIntent
        when {
            !result.hasResolution() && !token.isNullOrBlank() ->
                CalendarAuthOutcome.Authorized(token)
            pending != null -> CalendarAuthOutcome.NeedsConsent(pending)
            else -> CalendarAuthOutcome.Error("Google Calendar authorization unavailable")
        }
    } catch (t: Throwable) {
        CalendarAuthOutcome.Error(t.localizedMessage ?: "Google Calendar authorization error")
    }

    fun extractTokenFromIntent(context: Context, data: Intent?): Result<String> = runCatching {
        val authResult = Identity.getAuthorizationClient(context)
            .getAuthorizationResultFromIntent(data)
        authResult.accessToken?.takeIf { it.isNotBlank() }
            ?: error("Google Calendar access token missing")
    }

    @Suppress("DEPRECATION")
    suspend fun clearCachedToken(context: Context, accessToken: String) {
        if (accessToken.isBlank()) return
        withContext(Dispatchers.IO) {
            runCatching { GoogleAuthUtil.clearToken(context.applicationContext, accessToken) }
        }
    }

    /** Creates a new event when [eventId] is null, otherwise updates it (recreating if deleted). */
    suspend fun upsertEvent(
        accessToken: String,
        eventId: String?,
        eventJson: String
    ): String = withContext(Dispatchers.IO) {
        if (eventId.isNullOrBlank()) {
            createEvent(accessToken, eventJson)
        } else {
            try {
                updateEvent(accessToken, eventId, eventJson)
                eventId
            } catch (_: CalendarNotFoundException) {
                createEvent(accessToken, eventJson)
            }
        }
    }

    private fun createEvent(accessToken: String, eventJson: String): String {
        val response = request(accessToken, "POST", BASE, eventJson)
        return JSONObjectParser.optString(response, "id").takeIf { it.isNotBlank() }
            ?: error("Google Calendar returned no event id")
    }

    private fun updateEvent(accessToken: String, eventId: String, eventJson: String) {
        request(accessToken, "PUT", "$BASE/${encodePath(eventId)}", eventJson)
    }

    /** Deletes an event; a missing event is treated as already removed. */
    suspend fun deleteEvent(accessToken: String, eventId: String) {
        withContext(Dispatchers.IO) {
            try {
                request(accessToken, "DELETE", "$BASE/${encodePath(eventId)}", null)
            } catch (_: CalendarNotFoundException) {
                // Already deleted from Google Calendar.
            }
        }
    }

    private fun request(accessToken: String, method: String, url: String, body: String?): String {
        val conn = (URI.create(url).toURL().openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = TIMEOUT_MS
            readTimeout = TIMEOUT_MS
            setRequestProperty("Authorization", "Bearer $accessToken")
            if (body != null) {
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                val bytes = body.toByteArray(Charsets.UTF_8)
                setFixedLengthStreamingMode(bytes.size)
            }
        }
        return try {
            if (body != null) conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            val code = conn.responseCode
            val stream = if (code in 200..299) {
                runCatching { conn.inputStream }.getOrNull()
            } else {
                conn.errorStream
            }
            val response = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            when {
                code == HttpURLConnection.HTTP_UNAUTHORIZED ->
                    throw CalendarUnauthorizedException("Calendar unauthorized (401): $response")
                code == HttpURLConnection.HTTP_NOT_FOUND || code == HttpURLConnection.HTTP_GONE ->
                    throw CalendarNotFoundException("Calendar event not found ($code)")
                code !in 200..299 ->
                    throw IOException("Google Calendar error ($code): $response")
                else -> response
            }
        } finally {
            conn.disconnect()
        }
    }

    private fun encodePath(value: String): String =
        URLEncoder.encode(value, "UTF-8").replace("+", "%20")
}

private object JSONObjectParser {
    fun optString(json: String, key: String): String =
        runCatching { org.json.JSONObject(json).optString(key) }.getOrDefault("")
}
