package com.carlese.simplelist.app.data.calendar

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.carlese.simplelist.app.data.model.TodoTask
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.ZoneId

sealed interface CalendarSyncOutcome {
    data class Success(val synced: Int, val removed: Int, val total: Int) : CalendarSyncOutcome
    data class NeedsConsent(val pendingIntent: PendingIntent) : CalendarSyncOutcome
    data class Failed(val message: String) : CalendarSyncOutcome
    data object Disabled : CalendarSyncOutcome
}

/**
 * Keeps Google Calendar events in sync with the user's tasks that have a due date.
 * Unchanged tasks are skipped using a local signature; removed/completed tasks lose their event.
 */
class CalendarSyncManager(context: Context, userId: String) {
    private val appContext = context.applicationContext
    private val store = CalendarSyncStore(appContext, userId)
    private val mutex = Mutex()
    private var accessToken: String? = null

    fun isEnabled(): Boolean = store.isEnabled()

    fun setEnabled(enabled: Boolean) {
        store.setEnabled(enabled)
    }

    suspend fun completeConsent(data: Intent?): Boolean {
        val token = GoogleCalendarClient.extractTokenFromIntent(appContext, data).getOrNull() ?: return false
        accessToken = token
        return true
    }

    suspend fun sync(tasks: List<TodoTask>): CalendarSyncOutcome = mutex.withLock {
        if (!store.isEnabled()) return@withLock CalendarSyncOutcome.Disabled
        val zone = ZoneId.systemDefault()
        val desired = tasks.filter { !it.completed && it.dueAtMillis != null && it.title.isNotBlank() }

        when (val auth = authorize()) {
            is CalendarAuthOutcome.NeedsConsent -> return@withLock CalendarSyncOutcome.NeedsConsent(auth.pendingIntent)
            is CalendarAuthOutcome.Error -> return@withLock CalendarSyncOutcome.Failed(auth.message)
            is CalendarAuthOutcome.Authorized -> {
                val first = runSync(auth.accessToken, desired, zone)
                if (first != null) return@withLock first
                // Access token expired or revoked: clear it and authorize once more.
                GoogleCalendarClient.clearCachedToken(appContext, auth.accessToken)
                accessToken = null
                when (val retry = authorize()) {
                    is CalendarAuthOutcome.NeedsConsent -> CalendarSyncOutcome.NeedsConsent(retry.pendingIntent)
                    is CalendarAuthOutcome.Error -> CalendarSyncOutcome.Failed(retry.message)
                    is CalendarAuthOutcome.Authorized ->
                        runSync(retry.accessToken, desired, zone)
                            ?: CalendarSyncOutcome.Failed("Google Calendar authorization expired")
                }
            }
        }
    }

    private suspend fun authorize(): CalendarAuthOutcome {
        accessToken?.let { return CalendarAuthOutcome.Authorized(it) }
        val outcome = GoogleCalendarClient.authorizeSilently(appContext)
        if (outcome is CalendarAuthOutcome.Authorized) accessToken = outcome.accessToken
        return outcome
    }

    /**
     * Returns null when the access token was rejected (caller should re-authorize and retry),
     * otherwise the final outcome for this attempt.
     */
    private suspend fun runSync(
        token: String,
        desired: List<TodoTask>,
        zone: ZoneId
    ): CalendarSyncOutcome? {
        val links = store.loadLinks()
        var synced = 0
        var removed = 0
        var firstFailure: String? = null
        val desiredIds = desired.map { it.id }.toSet()
        try {
            // Tasks that were completed, lost their due date or were deleted.
            val staleIds = links.keys.filter { it !in desiredIds }
            for (taskId in staleIds) {
                val link = links[taskId] ?: continue
                try {
                    GoogleCalendarClient.deleteEvent(token, link.eventId)
                    links.remove(taskId)
                    removed++
                } catch (e: CalendarUnauthorizedException) {
                    throw e
                } catch (e: Exception) {
                    // Keep the link so a later sync can retry, but report the error.
                    firstFailure = e.localizedMessage
                }
            }
            // New or changed tasks.
            for (task in desired) {
                val signature = CalendarEventMapper.signature(task, zone)
                val existing = links[task.id]
                if (existing != null && existing.signature == signature) continue
                val eventJson = CalendarEventMapper.buildEvent(task, zone)?.toString() ?: continue
                try {
                    val eventId = GoogleCalendarClient.upsertEvent(token, existing?.eventId, eventJson)
                    links[task.id] = CalendarEventLink(eventId, signature)
                    synced++
                } catch (e: CalendarUnauthorizedException) {
                    throw e
                } catch (e: Exception) {
                    firstFailure = e.localizedMessage
                }
                if (synced > 0 && synced % 5 == 0) store.saveLinks(links)
            }
            store.saveLinks(links)
            return firstFailure?.let { CalendarSyncOutcome.Failed(it) }
                ?: CalendarSyncOutcome.Success(synced, removed, desired.size)
        } catch (e: CalendarUnauthorizedException) {
            store.saveLinks(links)
            return null
        }
    }
}
