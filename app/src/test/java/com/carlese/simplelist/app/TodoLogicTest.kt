package com.carlese.simplelist.app

import com.carlese.simplelist.app.data.model.TodoTask
import com.carlese.simplelist.app.util.TodoFilter
import com.carlese.simplelist.app.util.TodoLogic
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TodoLogicTest {
    private val zone: ZoneId = ZoneId.of("UTC")
    private fun due(epochDay: Long): Long =
        LocalDate.ofEpochDay(epochDay).atTime(10, 0).atZone(zone).toInstant().toEpochMilli()

    private val now = due(20_000L) + 3_600_000L // same day 11:00

    @Test
    fun overdueOnlyWhenDueDayIsBeforeToday() {
        val past = TodoTask(id = "past", title = "Past", dueAtMillis = due(19_999L))
        val todayEarlier = TodoTask(id = "today", title = "Today", dueAtMillis = due(20_000L))
        val donePast = past.copy(id = "done", completed = true)
        assertTrue(TodoLogic.isOverdue(past, now, zone))
        assertFalse(TodoLogic.isOverdue(todayEarlier, now, zone))
        assertFalse(TodoLogic.isOverdue(donePast, now, zone))
        assertFalse(TodoLogic.isOverdue(TodoTask(id = "none", title = "None"), now, zone))
    }

    @Test
    fun filtersMatchExpectedTasks() {
        val overdue = TodoTask(id = "overdue", title = "O", dueAtMillis = due(19_999L))
        val today = TodoTask(id = "today", title = "T", dueAtMillis = due(20_000L))
        val upcoming = TodoTask(id = "upcoming", title = "U", dueAtMillis = due(20_001L))
        val undated = TodoTask(id = "undated", title = "N")
        val completedToday = today.copy(id = "done", completed = true)
        val all = listOf(overdue, today, upcoming, undated, completedToday)

        assertEquals(listOf("overdue", "today", "upcoming", "undated", "done"), all.filter {
            TodoLogic.matches(it, TodoFilter.ALL, now, zone)
        }.map { it.id })
        assertEquals(listOf("today"), all.filter {
            TodoLogic.matches(it, TodoFilter.TODAY, now, zone)
        }.map { it.id })
        assertEquals(listOf("upcoming"), all.filter {
            TodoLogic.matches(it, TodoFilter.UPCOMING, now, zone)
        }.map { it.id })
        assertEquals(listOf("overdue"), all.filter {
            TodoLogic.matches(it, TodoFilter.OVERDUE, now, zone)
        }.map { it.id })
    }

    @Test
    fun overdueCountAndForDayWork() {
        val tasks = listOf(
            TodoTask(id = "a", title = "A", dueAtMillis = due(19_998L)),
            TodoTask(id = "b", title = "B", dueAtMillis = due(19_999L)),
            TodoTask(id = "c", title = "C", dueAtMillis = due(19_999L), completed = true),
            TodoTask(id = "d", title = "D", dueAtMillis = due(20_001L))
        )
        assertEquals(2, TodoLogic.overdueCount(tasks, now))
        assertEquals(listOf("b", "c"), TodoLogic.forDay(tasks, 19_999L, zone).map { it.id })
    }
}
