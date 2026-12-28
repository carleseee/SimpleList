package com.carlese.simplelist.app.data.calendar
import androidx.core.content.edit

import android.content.Context
import org.json.JSONObject

data class CalendarEventLink(
    val eventId: String,
    val signature: String
)

/** Per-account local persistence for the Calendar sync toggle and task -> event links. */
class CalendarSyncStore(context: Context, userId: String) {
    private val prefs = context.applicationContext.getSharedPreferences(
        "simplelist_calendar_${userId.take(64)}",
        Context.MODE_PRIVATE
    )

    fun isEnabled(): Boolean = prefs.getBoolean(KEY_ENABLED, false)

    fun setEnabled(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_ENABLED, enabled) }
    }

    fun loadLinks(): MutableMap<String, CalendarEventLink> {
        val result = mutableMapOf<String, CalendarEventLink>()
        val raw = prefs.getString(KEY_LINKS, null) ?: return result
        runCatching {
            val root = JSONObject(raw)
            val keys = root.keys()
            while (keys.hasNext()) {
                val taskId = keys.next()
                val item = root.optJSONObject(taskId) ?: continue
                val eventId = item.optString("eventId")
                val signature = item.optString("signature")
                if (taskId.isNotBlank() && eventId.isNotBlank()) {
                    result[taskId] = CalendarEventLink(eventId, signature)
                }
            }
        }
        return result
    }

    fun saveLinks(links: Map<String, CalendarEventLink>) {
        val root = JSONObject()
        links.forEach { (taskId, link) ->
            root.put(
                taskId,
                JSONObject().apply {
                    put("eventId", link.eventId)
                    put("signature", link.signature)
                }
            )
        }
        prefs.edit { putString(KEY_LINKS, root.toString()) }
    }

    private companion object {
        const val KEY_ENABLED = "enabled"
        const val KEY_LINKS = "links"
    }
}
