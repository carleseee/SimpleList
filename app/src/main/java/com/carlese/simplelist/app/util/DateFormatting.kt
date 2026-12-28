package com.carlese.simplelist.app.util

import android.content.Context
import com.carlese.simplelist.app.R
import java.text.DateFormat
import java.util.Date
import java.time.Instant
import java.time.ZoneId

object DateFormatting {
    fun formatDue(context: Context, dueAtMillis: Long, nowMillis: Long = System.currentTimeMillis()): String {
        val zone = ZoneId.systemDefault()
        val due = Instant.ofEpochMilli(dueAtMillis).atZone(zone)
        val today = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate().toEpochDay()
        val dueDay = due.toLocalDate().toEpochDay()
        val datePart = when (dueDay - today) {
            0L -> context.getString(R.string.todos_today)
            1L -> context.getString(R.string.todos_tomorrow)
            -1L -> context.getString(R.string.todos_yesterday)
            else -> DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(dueAtMillis))
        }
        val hasTime = due.hour != 0 || due.minute != 0
        return if (hasTime) {
            datePart + " · " + DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(dueAtMillis))
        } else {
            datePart
        }
    }

    fun formatDateTime(millis: Long?): String {
        if (millis == null) return ""
        return DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(millis))
    }

    fun formatDate(millis: Long?): String {
        if (millis == null) return ""
        return DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(millis))
    }

    fun formatTime(hour: Int, minute: Int): String = String.format(java.util.Locale.getDefault(), "%02d:%02d", hour, minute)
}
