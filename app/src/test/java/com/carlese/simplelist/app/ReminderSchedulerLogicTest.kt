package com.carlese.simplelist.app

import com.carlese.simplelist.app.data.model.TodoTask
import com.carlese.simplelist.app.util.ReminderSchedulerLogic
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReminderSchedulerLogicTest {
    private val zone: ZoneId = ZoneId.of("UTC")
    private val day = LocalDate.ofEpochDay(20_000L)

    private fun millis(hour: Int, minute: Int): Long =
        day.atTime(hour, minute).atZone(zone).toInstant().toEpochMilli()

    @Test
    fun dateOnlyTaskUsesDefaultReminderTime() {
        val task = TodoTask(id = "1", title = "Date only", dueAtMillis = millis(0, 0))
        assertEquals(millis(9, 30), ReminderSchedulerLogic.triggerAtMillis(task, 9, 30, zone))
    }

    @Test
    fun explicitTimeIsKept() {
        val task = TodoTask(id = "1", title = "Timed", dueAtMillis = millis(18, 15))
        assertEquals(millis(18, 15), ReminderSchedulerLogic.triggerAtMillis(task, 9, 30, zone))
    }

    @Test
    fun completedAndUndatedTasksHaveNoReminder() {
        assertNull(ReminderSchedulerLogic.triggerAtMillis(TodoTask(id = "1", title = "No date"), 9, 0, zone))
        assertNull(
            ReminderSchedulerLogic.triggerAtMillis(
                TodoTask(id = "2", title = "Done", dueAtMillis = millis(12, 0), completed = true),
                9, 0, zone
            )
        )
    }

    @Test
    fun upcomingTriggersAreSortedAndSkipPast() {
        val now = millis(10, 0)
        val tasks = listOf(
            TodoTask(id = "past", title = "Past", dueAtMillis = millis(8, 0)),
            TodoTask(id = "later", title = "Later", dueAtMillis = millis(18, 0)),
            TodoTask(id = "soon", title = "Soon", dueAtMillis = millis(11, 0)),
            TodoTask(id = "default", title = "Date only", dueAtMillis = millis(0, 0))
        )
        val result = ReminderSchedulerLogic.upcomingTriggers(tasks, 9, 0, now, zone)
        // Date-only task for today at 09:00 is already in the past at 10:00.
        assertEquals(listOf("soon", "later"), result.map { it.first.id })
        assertEquals(listOf(millis(11, 0), millis(18, 0)), result.map { it.second })
    }
}
