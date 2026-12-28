package com.carlese.simplelist.app

import com.carlese.simplelist.app.data.model.ListItem
import com.carlese.simplelist.app.data.model.TodoTask
import com.carlese.simplelist.app.util.listItemOrder
import com.carlese.simplelist.app.util.todoTaskOrder
import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Test

class OrderingTest {
    private fun ts(seconds: Long, nanos: Int = 0) = Timestamp(seconds, nanos)

    @Test
    fun listItemsGroupActiveFirstThenDragPositionThenInsertion() {
        val dragged = ListItem(id = "dragged", name = "Z", position = 0, createdAt = ts(100))
        val older = ListItem(id = "older", name = "B", createdAt = ts(10))
        val newer = ListItem(id = "newer", name = "A", createdAt = ts(20))
        val done = ListItem(id = "done", name = "A", checked = true, createdAt = ts(1))
        val sorted = listOf(done, newer, dragged, older).sortedWith(listItemOrder)
        assertEquals(listOf("dragged", "older", "newer", "done"), sorted.map { it.id })
    }

    @Test
    fun batchOrderBreaksSameTimestampTies() {
        val second = ListItem(id = "second", name = "B", createdAt = ts(10), sortIndex = 1)
        val first = ListItem(id = "first", name = "A", createdAt = ts(10), sortIndex = 0)
        val sorted = listOf(second, first).sortedWith(listItemOrder)
        assertEquals(listOf("first", "second"), sorted.map { it.id })
    }

    @Test
    fun tasksFollowSameRulesAsLists() {
        val active = TodoTask(id = "active", title = "B", createdAt = ts(10))
        val completed = TodoTask(id = "completed", title = "A", completed = true, createdAt = ts(1))
        val dragged = TodoTask(id = "dragged", title = "Z", position = 0, createdAt = ts(99))
        val sorted = listOf(completed, active, dragged).sortedWith(todoTaskOrder)
        assertEquals(listOf("dragged", "active", "completed"), sorted.map { it.id })
    }
}
