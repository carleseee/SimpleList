package com.carlese.simplelist.app.data.repository
import androidx.core.content.edit

import android.content.Context
import com.carlese.simplelist.app.R
import com.carlese.simplelist.app.data.model.ListItem
import com.carlese.simplelist.app.data.model.Note
import com.carlese.simplelist.app.data.model.NoteAttachment
import com.carlese.simplelist.app.data.model.NoteAttachmentMeta
import com.carlese.simplelist.app.data.model.SimpleList
import com.carlese.simplelist.app.data.model.TodoList
import com.carlese.simplelist.app.data.model.TodoStep
import com.carlese.simplelist.app.data.model.TodoTask
import com.carlese.simplelist.app.data.model.UserProfile
import com.google.firebase.Timestamp
import java.util.Date
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

/**
 * Device-only guest data, persisted as a small JSON document in SharedPreferences.
 * Nothing here is ever sent to Firebase.
 */
object GuestStore {
    const val UID = "local_guest"
    private const val PREFS = "simplelist_guest_data"
    private const val KEY_DATA = "data"
    private const val VERSION = 1

    private var initialized = false
    private var appContext: Context? = null

    private val _profile = MutableStateFlow(UserProfile())
    val profile: StateFlow<UserProfile> = _profile.asStateFlow()

    private val _lists = MutableStateFlow<List<SimpleList>>(emptyList())
    val lists: StateFlow<List<SimpleList>> = _lists.asStateFlow()

    private val _listItems = MutableStateFlow<List<ListItem>>(emptyList())
    val listItems: StateFlow<List<ListItem>> = _listItems.asStateFlow()

    private val _todoLists = MutableStateFlow<List<TodoList>>(emptyList())
    val todoLists: StateFlow<List<TodoList>> = _todoLists.asStateFlow()

    private val _tasks = MutableStateFlow<List<TodoTask>>(emptyList())
    val tasks: StateFlow<List<TodoTask>> = _tasks.asStateFlow()

    private val _notes = MutableStateFlow<List<Note>>(emptyList())
    val notes: StateFlow<List<Note>> = _notes.asStateFlow()

    private val _noteAttachments = MutableStateFlow<List<NoteAttachment>>(emptyList())
    val noteAttachments: StateFlow<List<NoteAttachment>> = _noteAttachments.asStateFlow()

    fun initialize(context: Context) {
        if (initialized) return
        appContext = context.applicationContext
        initialized = true
        val saved = prefs().getString(KEY_DATA, null)
        if (saved.isNullOrBlank() || !load(saved)) seed()
    }

    private fun prefs() = requireNotNull(appContext)
        .getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun seed() {
        val uid = UID
        val context = requireNotNull(appContext)
        val now = nowTimestamp()
        _profile.value = UserProfile(
            id = uid,
            userId = uid,
            displayName = context.getString(R.string.guest_badge)
        )
        _lists.value = listOf(
            SimpleList(
                id = "default_list",
                ownerUid = uid,
                memberUids = listOf(uid),
                name = context.getString(R.string.list_default_name),
                sortOrder = 0,
                createdAt = now,
                updatedAt = now
            )
        )
        _todoLists.value = listOf(
            TodoList(
                id = "default_todos",
                ownerUid = uid,
                memberUids = listOf(uid),
                name = context.getString(R.string.todo_default_list),
                sortOrder = 0,
                createdAt = now,
                updatedAt = now
            )
        )
        _listItems.value = emptyList()
        _tasks.value = emptyList()
        _notes.value = emptyList()
        persist()
    }

    private fun nowTimestamp(): Timestamp = Timestamp(Date())

    private fun requireContext(): Context = requireNotNull(appContext)

    // --- Lists ---

    fun createList(name: String, sortOrder: Int, colorKey: String = "", iconKey: String = "") {
        val uid = UID
        val now = nowTimestamp()
        _lists.value = _lists.value + SimpleList(
            id = UUID.randomUUID().toString(),
            ownerUid = uid,
            memberUids = listOf(uid),
            name = name,
            sortOrder = sortOrder,
            colorKey = colorKey,
            iconKey = iconKey,
            createdAt = now,
            updatedAt = now
        )
        persist()
    }

    /** Creates a list with items in one step (used by shared-link import). Returns the new list id. */
    fun importList(name: String, sortOrder: Int, colorKey: String, items: List<Pair<String, Boolean>>, iconKey: String = ""): String {
        val uid = UID
        val now = nowTimestamp()
        val listId = UUID.randomUUID().toString()
        val list = SimpleList(
            id = listId,
            ownerUid = uid,
            memberUids = listOf(uid),
            name = name,
            sortOrder = sortOrder,
            colorKey = colorKey,
            iconKey = iconKey,
            createdAt = now,
            updatedAt = now
        )
        val newItems = items.mapIndexed { index, (itemName, checked) ->
            ListItem(
                id = UUID.randomUUID().toString(),
                listId = listId,
                name = itemName,
                checked = checked,
                sortIndex = index,
                position = null,
                createdAt = now,
                updatedAt = now
            )
        }
        _lists.value = _lists.value + list
        _listItems.value = _listItems.value + newItems
        persist()
        return listId
    }

    fun renameList(listId: String, name: String, colorKey: String? = null, iconKey: String? = null) {
        _lists.value = _lists.value.map {
            if (it.id == listId) it.copy(
                name = name,
                colorKey = colorKey ?: it.colorKey,
                iconKey = iconKey ?: it.iconKey,
                updatedAt = nowTimestamp()
            ) else it
        }
        persist()
    }

    fun deleteList(listId: String, moveToId: String?, deleteItems: Boolean) {
        if (moveToId != null) {
            _listItems.value = _listItems.value.map {
                if (it.listId == listId) it.copy(listId = moveToId, position = null) else it
            }
        } else if (deleteItems) {
            _listItems.value = _listItems.value.filterNot { it.listId == listId }
        }
        _lists.value = _lists.value.filterNot { it.id == listId }
        persist()
    }

    fun addListItem(listId: String, name: String, sortIndex: Int) {
        val now = nowTimestamp()
        _listItems.value = _listItems.value + ListItem(
            id = UUID.randomUUID().toString(),
            listId = listId,
            name = name,
            checked = false,
            sortIndex = sortIndex,
            position = null,
            createdAt = now,
            updatedAt = now
        )
        persist()
    }

    fun updateListItem(item: ListItem) {
        _listItems.value = _listItems.value.map {
            if (it.id == item.id) item.copy(updatedAt = nowTimestamp()) else it
        }
        persist()
    }

    fun toggleListItem(itemId: String, checked: Boolean) {
        _listItems.value = _listItems.value.map {
            if (it.id == itemId) it.copy(checked = checked, updatedAt = nowTimestamp()) else it
        }
        persist()
    }

    fun deleteListItem(itemId: String) {
        _listItems.value = _listItems.value.filterNot { it.id == itemId }
        persist()
    }

    fun deleteListItems(itemIds: Set<String>) {
        _listItems.value = _listItems.value.filterNot { it.id in itemIds }
        persist()
    }

    fun restoreListItem(item: ListItem) {
        _listItems.value = _listItems.value.filterNot { it.id == item.id } + item
        persist()
    }

    fun moveListItems(itemIds: Set<String>, targetListId: String) {
        _listItems.value = _listItems.value.map {
            if (it.id in itemIds) it.copy(listId = targetListId, position = null) else it
        }
        persist()
    }

    fun reorderListItems(ordered: List<ListItem>) {
        val positions = ordered.mapIndexed { index, item -> item.id to index }.toMap()
        _listItems.value = _listItems.value.map { item ->
            val pos = positions[item.id] ?: return@map item
            item.copy(position = pos)
        }
        persist()
    }

    // --- To-do lists ---

    fun createTodoList(name: String, sortOrder: Int, colorKey: String = "", iconKey: String = "") {
        val uid = UID
        val now = nowTimestamp()
        _todoLists.value = _todoLists.value + TodoList(
            id = UUID.randomUUID().toString(),
            ownerUid = uid,
            memberUids = listOf(uid),
            name = name,
            sortOrder = sortOrder,
            colorKey = colorKey,
            iconKey = iconKey,
            createdAt = now,
            updatedAt = now
        )
        persist()
    }

    /** Creates a to-do list with tasks in one step (used by shared-link import). Returns the new list id. */
    fun importTodoList(name: String, sortOrder: Int, colorKey: String, tasks: List<Pair<String, Boolean>>, iconKey: String = ""): String {
        val uid = UID
        val now = nowTimestamp()
        val listId = UUID.randomUUID().toString()
        val list = TodoList(
            id = listId,
            ownerUid = uid,
            memberUids = listOf(uid),
            name = name,
            sortOrder = sortOrder,
            colorKey = colorKey,
            iconKey = iconKey,
            createdAt = now,
            updatedAt = now
        )
        val newTasks = tasks.mapIndexed { index, (taskTitle, completed) ->
            TodoTask(
                id = UUID.randomUUID().toString(),
                listId = listId,
                title = taskTitle,
                completed = completed,
                sortIndex = index,
                position = null,
                createdAt = now,
                updatedAt = now
            )
        }
        _todoLists.value = _todoLists.value + list
        _tasks.value = _tasks.value + newTasks
        persist()
        return listId
    }

    fun renameTodoList(listId: String, name: String, colorKey: String? = null, iconKey: String? = null) {
        _todoLists.value = _todoLists.value.map {
            if (it.id == listId) it.copy(
                name = name,
                colorKey = colorKey ?: it.colorKey,
                iconKey = iconKey ?: it.iconKey,
                updatedAt = nowTimestamp()
            ) else it
        }
        persist()
    }

    fun deleteTodoList(listId: String, moveToId: String?, deleteTasks: Boolean) {
        if (moveToId != null) {
            _tasks.value = _tasks.value.map {
                if (it.listId == listId) it.copy(listId = moveToId, position = null) else it
            }
        } else if (deleteTasks) {
            _tasks.value = _tasks.value.filterNot { it.listId == listId }
        }
        _todoLists.value = _todoLists.value.filterNot { it.id == listId }
        persist()
    }

    fun addTask(listId: String, draft: TodoTask) {
        val now = nowTimestamp()
        _tasks.value = _tasks.value + draft.copy(
            id = UUID.randomUUID().toString(),
            listId = listId,
            createdAt = now,
            updatedAt = now
        )
        persist()
    }

    fun updateTask(task: TodoTask) {
        _tasks.value = _tasks.value.map {
            if (it.id == task.id) task.copy(updatedAt = nowTimestamp()) else it
        }
        persist()
    }

    fun toggleTask(taskId: String, completed: Boolean) {
        _tasks.value = _tasks.value.map {
            if (it.id == taskId) it.copy(completed = completed, updatedAt = nowTimestamp()) else it
        }
        persist()
    }

    fun deleteTask(taskId: String) {
        _tasks.value = _tasks.value.filterNot { it.id == taskId }
        persist()
    }

    fun deleteTasks(taskIds: Set<String>) {
        _tasks.value = _tasks.value.filterNot { it.id in taskIds }
        persist()
    }

    fun restoreTask(task: TodoTask) {
        _tasks.value = _tasks.value.filterNot { it.id == task.id } + task
        persist()
    }

    fun moveTasks(taskIds: Set<String>, targetListId: String) {
        _tasks.value = _tasks.value.map {
            if (it.id in taskIds) it.copy(listId = targetListId, position = null) else it
        }
        persist()
    }

    fun reorderTasks(ordered: List<TodoTask>) {
        val positions = ordered.mapIndexed { index, task -> task.id to index }.toMap()
        _tasks.value = _tasks.value.map { task ->
            val pos = positions[task.id] ?: return@map task
            task.copy(position = pos)
        }
        persist()
    }

    // --- Notes ---

    /** Creates a note and returns its id (used to attach files right after creation). */
    fun createNote(title: String, body: String, colorKey: String = ""): String {
        val uid = UID
        val now = nowTimestamp()
        val id = UUID.randomUUID().toString()
        _notes.value = _notes.value + Note(
            id = id,
            ownerUid = uid,
            memberUids = listOf(uid),
            title = title,
            body = body,
            colorKey = colorKey,
            createdAt = now,
            updatedAt = now
        )
        persist()
        return id
    }

    fun updateNote(noteId: String, title: String, body: String, colorKey: String = "") {
        _notes.value = _notes.value.map {
            if (it.id == noteId) it.copy(
                title = title,
                body = body,
                colorKey = colorKey,
                updatedAt = nowTimestamp()
            ) else it
        }
        persist()
    }

    fun deleteNote(noteId: String) {
        _notes.value = _notes.value.filterNot { it.id == noteId }
        persist()
    }

    fun restoreNote(note: Note) {
        _notes.value = _notes.value.filterNot { it.id == note.id } + note
        persist()
    }

    fun addNoteAttachment(
        noteId: String,
        name: String,
        mime: String,
        dataBase64: String,
        sizeBytes: Long,
        thumbBase64: String? = null
    ): NoteAttachmentMeta {
        val meta = NoteAttachmentMeta(
            id = UUID.randomUUID().toString(),
            name = name,
            mime = mime,
            sizeBytes = sizeBytes,
            thumbBase64 = thumbBase64
        )
        val attachment = NoteAttachment(
            id = meta.id,
            noteId = noteId,
            name = name,
            mime = mime,
            sizeBytes = sizeBytes,
            dataBase64 = dataBase64
        )
        val now = nowTimestamp()
        _noteAttachments.value = _noteAttachments.value + attachment
        _notes.value = _notes.value.map {
            if (it.id == noteId) {
                it.copy(
                    attachments = it.attachments.filterNot { a -> a.id == meta.id } + meta,
                    updatedAt = now
                )
            } else it
        }
        persist()
        return meta
    }

    fun deleteNoteAttachment(attachmentId: String) {
        val attachment = _noteAttachments.value.firstOrNull { it.id == attachmentId }
        _noteAttachments.value = _noteAttachments.value.filterNot { it.id == attachmentId }
        if (attachment != null) {
            val now = nowTimestamp()
            _notes.value = _notes.value.map {
                if (it.id == attachment.noteId) {
                    it.copy(
                        attachments = it.attachments.filterNot { a -> a.id == attachmentId },
                        updatedAt = now
                    )
                } else it
            }
        }
        persist()
    }

    fun deleteNoteAttachmentsForNote(noteId: String) {
        _noteAttachments.value = _noteAttachments.value.filterNot { it.noteId == noteId }
        persist()
    }

    // --- Persistence ---

    private fun persist() {
        val ctx = appContext ?: return
        val root = JSONObject()
        root.put("version", VERSION)
        root.put("profile", profileJson(_profile.value))
        root.put("lists", JSONArray(_lists.value.map { listJson(it) }))
        root.put("listItems", JSONArray(_listItems.value.map { itemJson(it) }))
        root.put("todoLists", JSONArray(_todoLists.value.map { todoListJson(it) }))
        root.put("tasks", JSONArray(_tasks.value.map { taskJson(it) }))
        root.put("notes", JSONArray(_notes.value.map { noteJson(it) }))
        root.put("noteAttachments", JSONArray(_noteAttachments.value.map { attachmentJson(it) }))
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit { putString(KEY_DATA, root.toString()) }
    }

    private fun load(raw: String): Boolean = runCatching {
        val root = JSONObject(raw)
        _profile.value = parseProfile(root.optJSONObject("profile"))
        _lists.value = root.optJSONArray("lists").objects().map { parseList(it) }
        _listItems.value = root.optJSONArray("listItems").objects().map { parseListItem(it) }
        _todoLists.value = root.optJSONArray("todoLists").objects().map { parseTodoList(it) }
        _tasks.value = root.optJSONArray("tasks").objects().map { parseTask(it) }
        _notes.value = root.optJSONArray("notes").objects().map { parseNote(it) }
        _noteAttachments.value = root.optJSONArray("noteAttachments").objects().map { parseAttachment(it) }
        true
    }.getOrDefault(false)

    private fun JSONArray?.objects(): List<JSONObject> {
        if (this == null) return emptyList()
        return (0 until length()).mapNotNull { optJSONObject(it) }
    }

    private fun timestampJson(ts: Timestamp?): Any = ts?.let {
        JSONObject().put("seconds", it.seconds).put("nanos", it.nanoseconds)
    } ?: JSONObject.NULL

    private fun parseTimestamp(obj: JSONObject?): Timestamp? {
        if (obj == null) return null
        return Timestamp(obj.optLong("seconds"), obj.optInt("nanos"))
    }

    private fun profileJson(p: UserProfile): JSONObject = JSONObject().apply {
        put("userId", p.userId)
        put("displayName", p.displayName)
        if (p.email != null) put("email", p.email)
        if (p.photoUrl != null) put("photoUrl", p.photoUrl)
    }

    private fun parseProfile(obj: JSONObject?): UserProfile {
        if (obj == null) return UserProfile()
        return UserProfile(
            id = UID,
            userId = obj.optString("userId", UID),
            displayName = obj.optString("displayName"),
            email = obj.optString("email").takeIf { it.isNotBlank() },
            photoUrl = obj.optString("photoUrl").takeIf { it.isNotBlank() }
        )
    }

    private fun listJson(l: SimpleList): JSONObject = JSONObject().apply {
        put("id", l.id)
        put("ownerUid", l.ownerUid)
        put("memberUids", JSONArray(l.memberUids))
        put("name", l.name)
        put("sortOrder", l.sortOrder)
        put("colorKey", l.colorKey)
        put("iconKey", l.iconKey)
        put("createdAt", timestampJson(l.createdAt))
        put("updatedAt", timestampJson(l.updatedAt))
    }

    private fun parseList(o: JSONObject): SimpleList = SimpleList(
        id = o.optString("id"),
        ownerUid = o.optString("ownerUid", UID),
        memberUids = o.optJSONArray("memberUids").strings(),
        name = o.optString("name"),
        sortOrder = o.optInt("sortOrder"),
        colorKey = o.optString("colorKey"),
        iconKey = o.optString("iconKey"),
        createdAt = parseTimestamp(o.optJSONObject("createdAt")),
        updatedAt = parseTimestamp(o.optJSONObject("updatedAt"))
    )

    private fun itemJson(i: ListItem): JSONObject = JSONObject().apply {
        put("id", i.id)
        put("listId", i.listId)
        put("name", i.name)
        put("checked", i.checked)
        put("sortIndex", i.sortIndex)
        if (i.position != null) put("position", i.position) else put("position", JSONObject.NULL)
        put("createdAt", timestampJson(i.createdAt))
        put("updatedAt", timestampJson(i.updatedAt))
    }

    private fun parseListItem(o: JSONObject): ListItem = ListItem(
        id = o.optString("id"),
        listId = o.optString("listId"),
        name = o.optString("name"),
        checked = o.optBoolean("checked"),
        sortIndex = o.optInt("sortIndex"),
        position = if (o.has("position") && !o.isNull("position")) o.optInt("position") else null,
        createdAt = parseTimestamp(o.optJSONObject("createdAt")),
        updatedAt = parseTimestamp(o.optJSONObject("updatedAt"))
    )

    private fun todoListJson(l: TodoList): JSONObject = JSONObject().apply {
        put("id", l.id)
        put("ownerUid", l.ownerUid)
        put("memberUids", JSONArray(l.memberUids))
        put("name", l.name)
        put("sortOrder", l.sortOrder)
        put("colorKey", l.colorKey)
        put("iconKey", l.iconKey)
        put("createdAt", timestampJson(l.createdAt))
        put("updatedAt", timestampJson(l.updatedAt))
    }

    private fun parseTodoList(o: JSONObject): TodoList = TodoList(
        id = o.optString("id"),
        ownerUid = o.optString("ownerUid", UID),
        memberUids = o.optJSONArray("memberUids").strings(),
        name = o.optString("name"),
        sortOrder = o.optInt("sortOrder"),
        colorKey = o.optString("colorKey"),
        iconKey = o.optString("iconKey"),
        createdAt = parseTimestamp(o.optJSONObject("createdAt")),
        updatedAt = parseTimestamp(o.optJSONObject("updatedAt"))
    )

    private fun taskJson(t: TodoTask): JSONObject = JSONObject().apply {
        put("id", t.id)
        put("listId", t.listId)
        put("title", t.title)
        put("notes", t.notes)
        if (t.dueAtMillis != null) put("dueAtMillis", t.dueAtMillis) else put("dueAtMillis", JSONObject.NULL)
        put("priority", t.priority)
        put("recurrence", t.recurrence)
        if (t.snoozedUntilMillis != null) put("snoozedUntilMillis", t.snoozedUntilMillis) else put("snoozedUntilMillis", JSONObject.NULL)
        put("steps", JSONArray(t.steps.map { step ->
            JSONObject().put("id", step.id).put("text", step.text).put("done", step.done)
        }))
        put("completed", t.completed)
        put("sortIndex", t.sortIndex)
        if (t.position != null) put("position", t.position) else put("position", JSONObject.NULL)
        put("createdAt", timestampJson(t.createdAt))
        put("updatedAt", timestampJson(t.updatedAt))
    }

    private fun parseTask(o: JSONObject): TodoTask = TodoTask(
        id = o.optString("id"),
        listId = o.optString("listId"),
        title = o.optString("title"),
        notes = o.optString("notes"),
        dueAtMillis = if (o.has("dueAtMillis") && !o.isNull("dueAtMillis")) o.optLong("dueAtMillis") else null,
        priority = o.optString("priority", "NONE"),
        recurrence = o.optString("recurrence", "NONE").takeIf { it in setOf("NONE", "DAILY", "WEEKLY", "MONTHLY") } ?: "NONE",
        snoozedUntilMillis = if (o.has("snoozedUntilMillis") && !o.isNull("snoozedUntilMillis")) o.optLong("snoozedUntilMillis") else null,
        steps = o.optJSONArray("steps").objects().map { step ->
            TodoStep(
                id = step.optString("id"),
                text = step.optString("text"),
                done = step.optBoolean("done")
            )
        },
        completed = o.optBoolean("completed"),
        sortIndex = o.optInt("sortIndex"),
        position = if (o.has("position") && !o.isNull("position")) o.optInt("position") else null,
        createdAt = parseTimestamp(o.optJSONObject("createdAt")),
        updatedAt = parseTimestamp(o.optJSONObject("updatedAt"))
    )

    private fun noteJson(n: Note): JSONObject = JSONObject().apply {
        put("id", n.id)
        put("ownerUid", n.ownerUid)
        put("memberUids", JSONArray(n.memberUids))
        put("title", n.title)
        put("body", n.body)
        put("colorKey", n.colorKey)
        put("attachments", JSONArray(n.attachments.map { meta ->
            JSONObject().apply {
                put("id", meta.id)
                put("name", meta.name)
                put("mime", meta.mime)
                put("sizeBytes", meta.sizeBytes)
                meta.thumbBase64?.takeIf { it.isNotBlank() }?.let { put("thumb", it) }
            }
        }))
        put("createdAt", timestampJson(n.createdAt))
        put("updatedAt", timestampJson(n.updatedAt))
    }

    private fun parseNote(o: JSONObject): Note = Note(
        id = o.optString("id"),
        ownerUid = o.optString("ownerUid", UID),
        memberUids = o.optJSONArray("memberUids").strings(),
        title = o.optString("title"),
        body = o.optString("body"),
        colorKey = o.optString("colorKey"),
        attachments = o.optJSONArray("attachments").objects().mapNotNull { item ->
            val id = item.optString("id")
            if (id.isBlank()) null else NoteAttachmentMeta(
                id = id,
                name = item.optString("name"),
                mime = item.optString("mime"),
                sizeBytes = item.optLong("sizeBytes"),
                thumbBase64 = item.optString("thumb").takeIf { it.isNotBlank() }
            )
        },
        createdAt = parseTimestamp(o.optJSONObject("createdAt")),
        updatedAt = parseTimestamp(o.optJSONObject("updatedAt"))
    )

    private fun attachmentJson(a: NoteAttachment): JSONObject = JSONObject().apply {
        put("id", a.id)
        put("noteId", a.noteId)
        put("name", a.name)
        put("mime", a.mime)
        put("dataBase64", a.dataBase64 ?: "")
    }

    private fun parseAttachment(o: JSONObject): NoteAttachment {
        val data = o.optString("dataBase64")
        val bytes = runCatching { android.util.Base64.decode(data, android.util.Base64.DEFAULT) }.getOrNull()
        return NoteAttachment(
            id = o.optString("id"),
            noteId = o.optString("noteId"),
            name = o.optString("name"),
            mime = o.optString("mime"),
            sizeBytes = (bytes?.size ?: 0).toLong(),
            dataBase64 = data
        )
    }

    private fun JSONArray?.strings(): List<String> {
        if (this == null) return emptyList()
        return (0 until length()).mapNotNull { optString(it).takeIf { s -> s.isNotBlank() } }
    }
}
