package com.carlese.simplelist.app.data.calendar

import com.carlese.simplelist.app.data.model.TodoTask
import org.json.JSONObject
import java.security.MessageDigest
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** Maps a Simple List task to a Google Calendar primary-calendar event. */
object CalendarEventMapper {

    /** Returns null when the task should not appear in the calendar. */
    fun buildEvent(task: TodoTask, zone: ZoneId = ZoneId.systemDefault()): JSONObject? {
        val due = task.dueAtMillis ?: return null
        if (task.completed || task.title.isBlank()) return null
        val dueZoned = Instant.ofEpochMilli(due).atZone(zone)
        val hasExplicitTime = dueZoned.hour != 0 || dueZoned.minute != 0

        val event = JSONObject()
        event.put("summary", task.title.trim().take(200))
        buildDescription(task).takeIf { it.isNotBlank() }?.let { event.put("description", it) }

        val start = JSONObject()
        val end = JSONObject()
        if (hasExplicitTime) {
            val startTime = dueZoned.toOffsetDateTime()
            start.put("dateTime", startTime.format(DateTimeFormatter.ISO_OFFSET_DATE_TIME))
            start.put("timeZone", zone.id)
            // Tasks are reminders, so a compact 30-minute block is enough.
            end.put(
                "dateTime",
                startTime.plusMinutes(30).format(DateTimeFormatter.ISO_OFFSET_DATE_TIME)
            )
            end.put("timeZone", zone.id)
        } else {
            // Date-only tasks become all-day events (end date is exclusive in Calendar API).
            val day = dueZoned.toLocalDate()
            start.put("date", day.format(DateTimeFormatter.ISO_LOCAL_DATE))
            end.put("date", day.plusDays(1).format(DateTimeFormatter.ISO_LOCAL_DATE))
        }
        event.put("start", start)
        event.put("end", end)
        event.put("reminders", JSONObject().put("useDefault", true))
        event.put(
            "extendedProperties",
            JSONObject().put("private", JSONObject().put("simpleListTaskId", task.id))
        )
        return event
    }

    private fun buildDescription(task: TodoTask): String = buildString {
        val notes = task.notes.trim()
        if (notes.isNotEmpty()) append(notes)
        if (task.steps.isNotEmpty()) {
            if (isNotEmpty()) append("\n\n")
            task.steps.forEach { step ->
                append(if (step.done) "✓ " else "○ ").append(step.text).append('\n')
            }
        }
    }.trim()

    /** Stable hash used to skip unchanged events. */
    fun signature(task: TodoTask, zone: ZoneId = ZoneId.systemDefault()): String {
        val json = buildEvent(task, zone)?.toString() ?: return ""
        return MessageDigest.getInstance("SHA-256")
            .digest(json.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
    }
}
