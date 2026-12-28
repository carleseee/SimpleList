package com.carlese.simplelist.app.data.repository
import androidx.core.content.edit

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * Device-local, per-account preferences that must never affect other members:
 * list-chip order, to-do list order, pinned notes.
 */
class PersonalizationStore(context: Context, private val sessionKey: String) {
    private val prefs = context.applicationContext
        .getSharedPreferences("simplelist_personal", Context.MODE_PRIVATE)

    private fun key(name: String): String = "${sessionKey}_$name"

    fun listOrder(): List<String> = readOrder("list_order")
    fun saveListOrder(ids: List<String>) = writeOrder("list_order", ids)

    fun todoListOrder(): List<String> = readOrder("todo_list_order")
    fun saveTodoListOrder(ids: List<String>) = writeOrder("todo_list_order", ids)

    fun noteOrder(): List<String> = readOrder("note_order")
    fun saveNoteOrder(ids: List<String>) = writeOrder("note_order", ids)

    fun pinnedNotes(): Set<String> = readOrder("pinned_notes").toSet()

    fun togglePinnedNote(noteId: String): Set<String> {
        val current = pinnedNotes().toMutableSet()
        if (!current.add(noteId)) current.remove(noteId)
        writeOrder("pinned_notes", current.toList())
        return current
    }

    fun removePinnedNote(noteId: String) {
        val current = pinnedNotes() - noteId
        writeOrder("pinned_notes", current.toList())
    }

    private fun readOrder(name: String): List<String> {
        val raw = prefs.getString(key(name), null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { arr.optString(it).takeIf { id -> id.isNotBlank() } }
        }.getOrDefault(emptyList())
    }

    private fun writeOrder(name: String, ids: List<String>) {
        val arr = JSONArray()
        ids.forEach { arr.put(it) }
        prefs.edit { putString(key(name), arr.toString()) }
    }

    /** Applies a user-specific order to a server-ordered list. */
    fun <T> applyOrder(items: List<T>, order: List<String>, idOf: (T) -> String): List<T> {
        if (order.isEmpty()) return items
        val byId = items.associateBy(idOf)
        val ordered = order.mapNotNull { byId[it] }
        val known = order.toSet()
        return ordered + items.filter { idOf(it) !in known }
    }
}
