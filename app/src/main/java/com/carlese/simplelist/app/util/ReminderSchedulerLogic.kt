package com.carlese.simplelist.app.util

import com.carlese.simplelist.app.data.model.TodoTask
import java.time.Instant
import java.time.ZoneId

/**
 * Computes the reminder trigger for a task. Tasks with an explicit time ring at that time;
 * date-only tasks ring at the user's default reminder hour on that day.
 */
object ReminderSchedulerLogic {
    fun triggerAtMillis(
        task: TodoTask,
        defaultHour: Int,
        defaultMinute: Int,
        zone: ZoneId = ZoneId.systemDefault()
    ): Long? {
        if (task.completed) return null
        val dueTrigger = task.dueAtMillis?.let { due ->
            val dueTime = Instant.ofEpochMilli(due).atZone(zone)
            val hasExplicitTime = dueTime.hour != 0 || dueTime.minute != 0
            if (hasExplicitTime) {
                due
            } else {
                dueTime.toLocalDate()
                    .atTime(defaultHour.coerceIn(0, 23), defaultMinute.coerceIn(0, 59))
                    .atZone(zone)
                    .toInstant()
                    .toEpochMilli()
            }
        }
        // A snoozed reminder overrides the due trigger when it postpones it.
        val snooze = task.snoozedUntilMillis
        return if (snooze != null && (dueTrigger == null || snooze > dueTrigger)) snooze else dueTrigger
    }

    fun upcomingTriggers(
        tasks: List<TodoTask>,
        defaultHour: Int,
        defaultMinute: Int,
        nowMillis: Long = System.currentTimeMillis(),
        zone: ZoneId = ZoneId.systemDefault()
    ): List<Pair<TodoTask, Long>> =
        tasks.mapNotNull { task ->
            triggerAtMillis(task, defaultHour, defaultMinute, zone)
                ?.takeIf { it > nowMillis }
                ?.let { task to it }
        }.sortedBy { it.second }
}
