package com.carlese.simplelist.app

import com.carlese.simplelist.app.data.calendar.CalendarEventMapper
import com.carlese.simplelist.app.data.model.TodoStep
import com.carlese.simplelist.app.data.model.TodoTask
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class CalendarEventMapperTest {
    private val zone = ZoneId.of("Europe/Rome")

    private fun millis(date: LocalDate, time: LocalTime): Long =
        date.atTime(time).atZone(zone).toInstant().toEpochMilli()

    @Test
    fun dateOnlyTaskBecomesAllDayEvent() {
        val due = millis(LocalDate.of(2026, 12, 30), LocalTime.MIDNIGHT)
        val task = TodoTask(id = "t1", title = "Pagare bolletta", dueAtMillis = due)
        val event = CalendarEventMapper.buildEvent(task, zone)
        assertNotNull(event)
        assertEquals("Pagare bolletta", event!!.getString("summary"))
        assertEquals("2026-12-30", event.getJSONObject("start").getString("date"))
        assertEquals("2026-12-31", event.getJSONObject("end").getString("date"))
        assertFalse(event.getJSONObject("start").has("dateTime"))
    }

    @Test
    fun timedTaskBecomesThirtyMinuteEventWithNotesAndSteps() {
        val due = millis(LocalDate.of(2026, 12, 30), LocalTime.of(9, 30))
        val task = TodoTask(
            id = "t2",
            title = "Riunione",
            notes = "Portare il report",
            dueAtMillis = due,
            steps = listOf(
                TodoStep(id = "s1", text = "Preparare slide", done = true),
                TodoStep(id = "s2", text = "Stampare copie", done = false)
            )
        )
        val event = CalendarEventMapper.buildEvent(task, zone)
        assertNotNull(event)
        val start = event!!.getJSONObject("start").getString("dateTime")
        val end = event.getJSONObject("end").getString("dateTime")
        assertTrue(start.contains("2026-12-30T09:30"))
        assertTrue(end.contains("2026-12-30T10:00"))
        val description = event.getString("description")
        assertTrue(description.contains("Portare il report"))
        assertTrue(description.contains("✓ Preparare slide"))
        assertTrue(description.contains("○ Stampare copie"))
    }

    @Test
    fun completedOrUndatedTasksAreSkipped() {
        val due = millis(LocalDate.of(2026, 12, 30), LocalTime.of(9, 0))
        assertNull(CalendarEventMapper.buildEvent(TodoTask(id = "a", title = "X", dueAtMillis = null), zone))
        assertNull(
            CalendarEventMapper.buildEvent(
                TodoTask(id = "b", title = "X", dueAtMillis = due, completed = true),
                zone
            )
        )
        assertNull(
            CalendarEventMapper.buildEvent(
                TodoTask(id = "c", title = "   ", dueAtMillis = due),
                zone
            )
        )
    }

    @Test
    fun signatureChangesOnlyWhenEventChanges() {
        val due = millis(LocalDate.of(2026, 12, 30), LocalTime.of(14, 0))
        val task = TodoTask(id = "t3", title = "Chiamare Marco", dueAtMillis = due)
        val same = task.copy(notes = "")
        val renamed = task.copy(title = "Chiamare Luca")
        assertEquals(CalendarEventMapper.signature(task, zone), CalendarEventMapper.signature(same, zone))
        assertNotEquals(CalendarEventMapper.signature(task, zone), CalendarEventMapper.signature(renamed, zone))
    }
}
