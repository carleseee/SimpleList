package com.carlese.simplelist.app

import android.content.Context
import com.carlese.simplelist.app.data.model.TodoStep
import com.carlese.simplelist.app.data.model.TodoTask
import com.carlese.simplelist.app.data.repository.GuestStore
import com.carlese.simplelist.app.data.repository.PersonalizationStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class GuestStoreFlowTest {
    private lateinit var context: Context

    @Before
    fun setUp() {
        context = RuntimeEnvironment.getApplication()
        context.getSharedPreferences("simplelist_guest_data", Context.MODE_PRIVATE).edit().clear().commit()
        val field = GuestStore::class.java.getDeclaredField("initialized")
        field.isAccessible = true
        field.setBoolean(GuestStore, false)
        GuestStore.initialize(context)
    }

    @Test
    fun guestCanManageListsTodosAndNotes() {
        val uid = GuestStore.UID
        assertEquals(1, GuestStore.lists.value.size)
        val list = GuestStore.lists.value.first()
        assertEquals(listOf(uid), list.memberUids)

        // Lists: add, edit, complete, reorder, move to a new list, delete.
        GuestStore.addListItem(list.id, "Pane", 0)
        GuestStore.addListItem(list.id, "Latte", 0)
        val items = GuestStore.listItems.value
        assertEquals(2, items.size)
        val pane = items.first { it.name == "Pane" }
        GuestStore.updateListItem(pane.copy(name = "Pane integrale"))
        assertEquals("Pane integrale", GuestStore.listItems.value.first { it.id == pane.id }.name)
        GuestStore.toggleListItem(pane.id, true)
        assertTrue(GuestStore.listItems.value.first { it.id == pane.id }.checked)

        GuestStore.createList("Canzoni", 1)
        val songs = GuestStore.lists.value.first { it.name == "Canzoni" }
        GuestStore.moveListItems(setOf(pane.id), songs.id)
        val moved = GuestStore.listItems.value.first { it.id == pane.id }
        assertEquals(songs.id, moved.listId)
        assertEquals(null, moved.position)

        GuestStore.addListItem(list.id, "Uova", 1)
        val uova = GuestStore.listItems.value.first { it.name == "Uova" }
        GuestStore.reorderListItems(listOf(uova))
        assertEquals(0, GuestStore.listItems.value.first { it.id == uova.id }.position)

        GuestStore.deleteListItems(setOf(uova.id))
        assertTrue(GuestStore.listItems.value.none { it.id == uova.id })

        // To-do: add task with steps and due date, edit, complete, move.
        val defaultTodos = GuestStore.todoLists.value.first()
        val draft = TodoTask(
            title = "Chiamare idraulico",
            notes = "Entro venerdì",
            dueAtMillis = 1_800_000_000_000L,
            priority = "HIGH",
            steps = listOf(
                TodoStep(id = "s1", text = "Cercare numero", done = true),
                TodoStep(id = "s2", text = "Telefonare", done = false)
            )
        )
        GuestStore.addTask(defaultTodos.id, draft)
        val task = GuestStore.tasks.value.first()
        assertEquals("Chiamare idraulico", task.title)
        assertEquals("HIGH", task.priority)
        assertEquals(2, task.steps.size)
        assertTrue(task.steps.first().done)
        assertNotNull(task.createdAt)

        GuestStore.updateTask(task.copy(notes = "Aggiornate"))
        assertEquals("Aggiornate", GuestStore.tasks.value.first { it.id == task.id }.notes)
        GuestStore.toggleTask(task.id, true)
        assertTrue(GuestStore.tasks.value.first { it.id == task.id }.completed)

        GuestStore.createTodoList("Lavoro", 1)
        val work = GuestStore.todoLists.value.first { it.name == "Lavoro" }
        GuestStore.moveTasks(setOf(task.id), work.id)
        assertEquals(work.id, GuestStore.tasks.value.first { it.id == task.id }.listId)

        // Notes: create, update, delete.
        GuestStore.createNote("Idee regalo", "Libro per Marco")
        val note = GuestStore.notes.value.first()
        assertEquals("Idee regalo", note.title)
        GuestStore.updateNote(note.id, "Idee regalo", "Libro e sciarpa")
        assertEquals("Libro e sciarpa", GuestStore.notes.value.first { it.id == note.id }.body)
        GuestStore.deleteNote(note.id)
        assertTrue(GuestStore.notes.value.isEmpty())

        // Delete list moving items to another list.
        GuestStore.deleteList(songs.id, list.id, deleteItems = false)
        assertEquals(list.id, GuestStore.listItems.value.first { it.id == pane.id }.listId)
        assertFalse(GuestStore.lists.value.any { it.id == songs.id })
    }

    @Test
    fun personalizationStoreAppliesPerAccountOrderAndPins() {
        val store = PersonalizationStore(context, "user_test")
        store.saveListOrder(listOf("b", "a"))
        val ordered = store.applyOrder(listOf("a", "b", "c"), store.listOrder()) { it }
        assertEquals(listOf("b", "a", "c"), ordered)
        val pins = store.togglePinnedNote("note1")
        assertEquals(setOf("note1"), pins)
        assertTrue(store.pinnedNotes().contains("note1"))
        assertEquals(emptySet<String>(), store.togglePinnedNote("note1"))
        // Another account does not inherit the order or pins.
        val other = PersonalizationStore(context, "user_other")
        assertEquals(emptyList<String>(), other.listOrder())
        assertTrue(other.pinnedNotes().isEmpty())
    }
}
