package com.carlese.simplelist.app.util

import com.carlese.simplelist.app.data.model.TodoTask
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

enum class TodoFilter { ALL, TODAY, UPCOMING, OVERDUE }

/** Day boundaries and filtering used by the to-do screen and reminders. */
object TodoLogic {
    fun startOfDayMillis(epochDay: Long, zone: ZoneId = ZoneId.systemDefault()): Long =
        LocalDate.ofEpochDay(epochDay).atStartOfDay(zone).toInstant().toEpochMilli()

    fun todayEpochDay(nowMillis: Long = System.currentTimeMillis(), zone: ZoneId = ZoneId.systemDefault()): Long =
        Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate().toEpochDay()

    fun dueEpochDay(task: TodoTask, zone: ZoneId = ZoneId.systemDefault()): Long? =
        task.dueAtMillis?.let { Instant.ofEpochMilli(it).atZone(zone).toLocalDate().toEpochDay() }

    /** A task is overdue when its due day is before today and it is still open. */
    fun isOverdue(task: TodoTask, nowMillis: Long, zone: ZoneId = ZoneId.systemDefault()): Boolean {
        if (task.completed) return false
        val dueDay = dueEpochDay(task, zone) ?: return false
        return dueDay < todayEpochDay(nowMillis, zone)
    }

    fun matches(task: TodoTask, filter: TodoFilter, nowMillis: Long, zone: ZoneId = ZoneId.systemDefault()): Boolean {
        val today = todayEpochDay(nowMillis, zone)
        val dueDay = dueEpochDay(task, zone)
        return when (filter) {
            TodoFilter.ALL -> true
            TodoFilter.TODAY -> !task.completed && dueDay == today
            TodoFilter.UPCOMING -> !task.completed && dueDay != null && dueDay > today
            TodoFilter.OVERDUE -> !task.completed && dueDay != null && dueDay < today
        }
    }

    fun overdueCount(tasks: List<TodoTask>, nowMillis: Long = System.currentTimeMillis()): Int =
        tasks.count { isOverdue(it, nowMillis) }

    fun forDay(tasks: List<TodoTask>, epochDay: Long, zone: ZoneId = ZoneId.systemDefault()): List<TodoTask> =
        tasks.filter { task ->
            dueEpochDay(task, zone) == epochDay
        }

    /** Due timestamp for "Move to tomorrow": keeps the time of day if the task had one. */
    fun tomorrowDueMillis(
        task: TodoTask,
        nowMillis: Long = System.currentTimeMillis(),
        zone: ZoneId = ZoneId.systemDefault()
    ): Long {
        val due = task.dueAtMillis?.let { Instant.ofEpochMilli(it).atZone(zone) }
        val tomorrow = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate().plusDays(1)
        return if (due != null && (due.hour != 0 || due.minute != 0)) {
            tomorrow.atTime(due.hour, due.minute).atZone(zone).toInstant().toEpochMilli()
        } else {
            tomorrow.atStartOfDay(zone).toInstant().toEpochMilli()
        }
    }

    /**
     * Next due timestamp for a recurring task after completing the current occurrence.
     * Always returns a timestamp in the future relative to [nowMillis].
     */
    fun nextRecurrenceDueMillis(
        task: TodoTask,
        nowMillis: Long = System.currentTimeMillis(),
        zone: ZoneId = ZoneId.systemDefault()
    ): Long? {
        fun advance(zdt: java.time.ZonedDateTime): java.time.ZonedDateTime = when (task.recurrence) {
            "DAILY" -> zdt.plusDays(1)
            "WEEKLY" -> zdt.plusWeeks(1)
            "MONTHLY" -> zdt.plusMonths(1)
            else -> zdt
        }
        if (task.recurrence !in setOf("DAILY", "WEEKLY", "MONTHLY")) return null
        val base = task.dueAtMillis ?: nowMillis
        val now = Instant.ofEpochMilli(nowMillis).atZone(zone)
        var candidate = advance(Instant.ofEpochMilli(base).atZone(zone))
        var guard = 0
        while (!candidate.isAfter(now) && guard < 1000) {
            candidate = advance(candidate)
            guard++
        }
        return candidate.toInstant().toEpochMilli()
    }
}
