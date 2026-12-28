package com.carlese.simplelist.app.ui.viewmodel

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.util.Log
import android.util.LruCache
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.carlese.simplelist.app.R
import com.carlese.simplelist.app.data.backup.RecoveryBackupManager
import com.carlese.simplelist.app.data.backup.RecoverySyncOutcome
import com.carlese.simplelist.app.data.calendar.CalendarSyncManager
import com.carlese.simplelist.app.data.calendar.CalendarSyncOutcome
import com.carlese.simplelist.app.data.model.ListItem
import com.carlese.simplelist.app.data.model.AttachmentDraft
import com.carlese.simplelist.app.data.model.Note
import com.carlese.simplelist.app.data.model.SharedImport
import com.carlese.simplelist.app.data.model.SharedImportCodec
import com.carlese.simplelist.app.data.model.SharedImportItem
import com.carlese.simplelist.app.data.model.ShareTarget
import com.carlese.simplelist.app.data.model.SharedMember
import com.carlese.simplelist.app.data.model.SimpleList
import com.carlese.simplelist.app.data.model.TodoList
import com.carlese.simplelist.app.data.model.TodoTask
import com.carlese.simplelist.app.data.repository.PersonalizationStore
import com.carlese.simplelist.app.data.repository.SimpleListRepository
import com.carlese.simplelist.app.ui.components.AppSection
import com.carlese.simplelist.app.util.TodoLogic
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ListsUiState(
    val loading: Boolean = true,
    val error: String? = null,
    val lists: List<SimpleList> = emptyList(),
    val activeListId: String? = null,
    val itemsLoading: Boolean = false,
    val itemsError: String? = null,
    val items: List<ListItem> = emptyList()
) {
    val activeList: SimpleList? get() = lists.firstOrNull { it.id == activeListId }
}

data class TodosUiState(
    val loading: Boolean = true,
    val error: String? = null,
    val todoLists: List<TodoList> = emptyList(),
    val activeTodoListId: String? = null,
    val tasksLoading: Boolean = false,
    val tasksError: String? = null,
    val tasks: List<TodoTask> = emptyList()
) {
    val activeTodoList: TodoList? get() = todoLists.firstOrNull { it.id == activeTodoListId }
}

data class NotesUiState(
    val loading: Boolean = true,
    val error: String? = null,
    val notes: List<Note> = emptyList(),
    val pinnedIds: Set<String> = emptySet()
)

sealed interface PendingUndo {
    val label: String

    data class ListItemUndo(val list: SimpleList, val item: ListItem) : PendingUndo {
        override val label: String get() = item.name
    }

    data class TaskUndo(val list: TodoList, val task: TodoTask) : PendingUndo {
        override val label: String get() = task.title
    }

    data class NoteUndo(val note: Note) : PendingUndo {
        override val label: String get() = note.title.ifBlank { note.body.lineSequence().firstOrNull().orEmpty() }
    }

    data class ListUndo(
        val list: SimpleList,
        val moveTo: SimpleList?,
        val deleteItems: Boolean,
        val previousSelectedId: String?
    ) : PendingUndo {
        override val label: String get() = list.name
    }

    data class TodoListUndo(
        val list: TodoList,
        val moveTo: TodoList?,
        val deleteTasks: Boolean,
        val previousSelectedId: String?
    ) : PendingUndo {
        override val label: String get() = list.name
    }
}

data class ExternalShare(
    val title: String,
    val text: String
)

data class CalendarSyncStatus(
    val enabled: Boolean = false,
    val syncing: Boolean = false,
    val message: String? = null,
    val isError: Boolean = false
)

private data class CalendarSyncRequest(
    val promptConsent: Boolean,
    val debounce: Boolean
)

private data class CalendarAutoSyncSnapshot(
    val tasks: List<TodoTask>,
    val loaded: Boolean,
    val loading: Boolean,
    val enabled: Boolean
)

@OptIn(ExperimentalCoroutinesApi::class)
class SimpleListViewModel(
    private val repository: SimpleListRepository,
    context: Context,
    private val currentUserId: String,
    private val userDisplayName: String,
    private val userEmail: String?,
    private val userPhotoUrl: String?,
    private val isGuest: Boolean,
    private val recoveryBackup: RecoveryBackupManager? = null,
    private val calendarSync: CalendarSyncManager? = null
) : ViewModel() {
    private val appContext: Context = context.applicationContext
    private val prefs = PersonalizationStore(appContext, currentUserId)
    private val reloadTrigger = MutableStateFlow(0)

    private val _driveConsentIntent = MutableStateFlow<PendingIntent?>(null)
    val driveConsentIntent: StateFlow<PendingIntent?> = _driveConsentIntent.asStateFlow()

    private val _calendarStatus = MutableStateFlow(
        CalendarSyncStatus(enabled = !isGuest && calendarSync?.isEnabled() == true)
    )
    val calendarStatus: StateFlow<CalendarSyncStatus> = _calendarStatus.asStateFlow()

    private val _calendarConsentIntent = MutableStateFlow<PendingIntent?>(null)
    val calendarConsentIntent: StateFlow<PendingIntent?> = _calendarConsentIntent.asStateFlow()

    private val calendarSyncRequests = MutableSharedFlow<CalendarSyncRequest>(extraBufferCapacity = 8)
    private var calendarConsentPrompted = false

    private var lastBackupSignature: String? = null
    private var keyWrapsSignature: String? = null
    private var driveConsentPrompted = false
    private var driveConsentDenied = false
    private var recoveryBootstrapRunning = false

    private fun msg(id: Int, vararg args: Any): String = appContext.getString(id, *args)

    private fun localizedError(error: Throwable): String =
        error.localizedMessage?.takeIf { it.isNotBlank() } ?: msg(R.string.error_generic)

    private val _feedback = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedback.asStateFlow()

    fun showFeedback(message: String) {
        _feedback.value = message
    }

    fun clearFeedback() {
        _feedback.value = null
    }

    private val _pendingUndo = MutableStateFlow<PendingUndo?>(null)
    val pendingUndo: StateFlow<PendingUndo?> = _pendingUndo.asStateFlow()

    private val _externalShare = MutableStateFlow<ExternalShare?>(null)
    val externalShare: StateFlow<ExternalShare?> = _externalShare.asStateFlow()

    private val _sectionSwitch = MutableStateFlow<AppSection?>(null)
    val sectionSwitch: StateFlow<AppSection?> = _sectionSwitch.asStateFlow()

    private val _sharedMembers = MutableStateFlow<Map<String, List<SharedMember>>>(emptyMap())
    val sharedMembers: StateFlow<Map<String, List<SharedMember>>> = _sharedMembers.asStateFlow()
    private var sharedMembersSignature: String? = null

    fun consumeSectionSwitch() {
        _sectionSwitch.value = null
    }

    fun clearExternalShare() {
        _externalShare.value = null
    }

    // ---------- SHARE WITH OTHER APPS ----------
    /** Shares the list with an import link (for people who have Simple List). */
    fun shareListLink(list: SimpleList) = shareLists(listOf(list), withLink = true)

    /** Shares the list as plain text (for people who don't have the app). */
    fun shareListText(list: SimpleList) = shareLists(listOf(list), withLink = false)

    fun shareLists(lists: List<SimpleList>, withLink: Boolean) {
        if (lists.isEmpty()) return
        viewModelScope.launch {
            val blocks = lists.map { list ->
                val items = repository.fetchListItems(currentUserId, list.id).getOrDefault(emptyList())
                val preview = buildString {
                    append(list.name)
                    items.forEach { item ->
                        append('\n')
                        append(if (item.checked) "✓ " else "• ")
                        append(item.name)
                    }
                }
                if (withLink) {
                    val link = if (isGuest) {
                        val payload = SharedImport.ListImport(
                            name = list.name,
                            colorKey = list.colorKey,
                            items = items.map { SharedImportItem(it.name, it.checked) },
                            iconKey = list.iconKey
                        )
                        SharedImportCodec.shareUrl(payload)
                    } else {
                        val invite = repository.createInvite(ShareTarget.LIST, list.id).getOrElse { error ->
                            _feedback.value = localizedError(error)
                            return@launch
                        }
                        SharedImportCodec.shareUrl(invite)
                    }
                    preview + "\n\n" + link
                } else {
                    preview
                }
            }
            val text = blocks.joinToString("\n\n---\n\n")
            val subject = if (lists.size == 1) lists.first().name else msg(R.string.nav_lists)
            _externalShare.value = ExternalShare(title = subject, text = text)
        }
    }

    fun shareTodoListLink(list: TodoList) = shareTodoLists(listOf(list), withLink = true)

    fun shareTodoListText(list: TodoList) = shareTodoLists(listOf(list), withLink = false)

    fun shareTodoLists(lists: List<TodoList>, withLink: Boolean) {
        if (lists.isEmpty()) return
        viewModelScope.launch {
            val blocks = lists.map { list ->
                val tasks = repository.fetchTasks(currentUserId, list.id).getOrDefault(emptyList())
                val preview = buildString {
                    append(list.name)
                    tasks.forEach { task ->
                        append('\n')
                        append(if (task.completed) "✓ " else "• ")
                        append(task.title)
                    }
                }
                if (withLink) {
                    val link = if (isGuest) {
                        val payload = SharedImport.TodoImport(
                            name = list.name,
                            colorKey = list.colorKey,
                            tasks = tasks.map { SharedImportItem(it.title, it.completed) },
                            iconKey = list.iconKey
                        )
                        SharedImportCodec.shareUrl(payload)
                    } else {
                        val invite = repository.createInvite(ShareTarget.TODO, list.id).getOrElse { error ->
                            _feedback.value = localizedError(error)
                            return@launch
                        }
                        SharedImportCodec.shareUrl(invite)
                    }
                    preview + "\n\n" + link
                } else {
                    preview
                }
            }
            val text = blocks.joinToString("\n\n---\n\n")
            val subject = if (lists.size == 1) lists.first().name else msg(R.string.nav_todos)
            _externalShare.value = ExternalShare(title = subject, text = text)
        }
    }

    fun shareNoteLink(note: Note) = shareNotes(listOf(note), withLink = true)

    fun shareNoteText(note: Note) = shareNotes(listOf(note), withLink = false)

    /**
     * Shares one or several notes in a single message. With [withLink] every importable note
     * has its readable text followed by its own import link; otherwise only plain text is sent.
     */
    fun shareNotes(notes: List<Note>, withLink: Boolean) {
        if (notes.isEmpty()) return
        viewModelScope.launch {
            val blocks = notes.map { note ->
                val title = note.title.ifBlank { msg(R.string.notes_untitled) }
                val preview = buildString {
                    if (note.title.isNotBlank()) append(note.title)
                    if (note.title.isNotBlank() && note.body.isNotBlank()) append("\n\n")
                    append(note.body)
                }.ifBlank { title }
                if (withLink) {
                    val link = if (isGuest) {
                        if (note.title.isNotBlank() || note.body.isNotBlank()) {
                            val payload = SharedImport.NoteImport(
                                title = note.title,
                                colorKey = note.colorKey,
                                body = note.body
                            )
                            SharedImportCodec.shareUrl(payload)
                        } else null
                    } else {
                        val invite = repository.createInvite(ShareTarget.NOTE, note.id).getOrElse { error ->
                            _feedback.value = localizedError(error)
                            return@launch
                        }
                        SharedImportCodec.shareUrl(invite)
                    }
                    if (link != null) preview + "\n\n" + link else preview
                } else {
                    // Plain text mode: no link.
                    preview
                }
            }
            val text = blocks.joinToString("\n\n---\n\n")
            val subject = if (notes.size == 1) {
                notes.first().title.ifBlank { msg(R.string.notes_untitled) }
            } else {
                msg(R.string.nav_notes)
            }
            _externalShare.value = ExternalShare(title = subject, text = text)
        }
    }

    // ---------- IMPORT / JOIN SHARED LINK ----------
    fun importShared(shared: SharedImport) {
        if (shared is SharedImport.Invite) {
            joinShared(shared)
            return
        }
        viewModelScope.launch {
            val result: Result<Pair<String, AppSection>> = when (shared) {
                is SharedImport.ListImport -> {
                    val order = (_listsMeta.value.lists.maxOfOrNull { it.sortOrder } ?: -1) + 1
                    repository.importList(currentUserId, shared.name, order, shared.colorKey, shared.items, shared.iconKey)
                        .map { id -> id to AppSection.LISTS }
                }
                is SharedImport.TodoImport -> {
                    val order = (_todosMeta.value.todoLists.maxOfOrNull { it.sortOrder } ?: -1) + 1
                    repository.importTodoList(currentUserId, shared.name, order, shared.colorKey, shared.tasks, shared.iconKey)
                        .map { id -> id to AppSection.TODOS }
                }
                is SharedImport.NoteImport -> {
                    repository.createNote(currentUserId, shared.title, shared.body, shared.colorKey)
                        .map { "note" to AppSection.NOTES }
                }
                is SharedImport.Invite -> return@launch
            }
            result.onSuccess { (newId, section) ->
                when (section) {
                    AppSection.LISTS -> {
                        _hiddenListIds.update { it - newId }
                        _selectedListId.value = newId
                    }
                    AppSection.TODOS -> {
                        _hiddenTodoListIds.update { it - newId }
                        _selectedTodoListId.value = newId
                    }
                    AppSection.NOTES -> Unit
                }
                _sectionSwitch.value = section
                val fallback = when (section) {
                    AppSection.LISTS -> msg(R.string.list_default_name)
                    AppSection.TODOS -> msg(R.string.todo_default_list)
                    AppSection.NOTES -> msg(R.string.notes_untitled)
                }
                _feedback.value = msg(R.string.msg_imported, shared.name.ifBlank { fallback })
            }.onFailure { error ->
                _feedback.value = localizedError(error)
            }
        }
    }

    // ---------- LISTS ----------
    private data class ListsMeta(
        val loading: Boolean = true,
        val error: String? = null,
        val lists: List<SimpleList> = emptyList()
    )

    private data class ItemsState(
        val loading: Boolean = false,
        val error: String? = null,
        val items: List<ListItem> = emptyList()
    )

    private val _listsMeta = MutableStateFlow(ListsMeta())
    private val _selectedListId = MutableStateFlow<String?>(null)
    private val _itemsState = MutableStateFlow(ItemsState())
    private val _hiddenListIds = MutableStateFlow<Set<String>>(emptySet())

    val listsState: StateFlow<ListsUiState> = combine(
        _listsMeta,
        _selectedListId,
        _itemsState,
        _hiddenListIds
    ) { meta, selected, items, hidden ->
        val visible = meta.lists.filterNot { it.id in hidden }
        val active = selected?.takeIf { id -> visible.any { it.id == id } }
            ?: visible.firstOrNull()?.id
        ListsUiState(
            loading = meta.loading,
            error = meta.error,
            lists = visible,
            activeListId = active,
            itemsLoading = items.loading,
            itemsError = items.error,
            items = items.items
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ListsUiState())

    // ---------- TO-DO ----------
    private data class TodosMeta(
        val loading: Boolean = true,
        val error: String? = null,
        val todoLists: List<TodoList> = emptyList()
    )

    private data class TasksState(
        val loading: Boolean = false,
        val error: String? = null,
        val tasks: List<TodoTask> = emptyList()
    )

    private val _todosMeta = MutableStateFlow(TodosMeta())
    private val _selectedTodoListId = MutableStateFlow<String?>(null)
    private val _tasksState = MutableStateFlow(TasksState())
    private val _allTodoLists = MutableStateFlow<List<TodoList>>(emptyList())
    private val _hiddenTodoListIds = MutableStateFlow<Set<String>>(emptySet())

    val todosState: StateFlow<TodosUiState> = combine(
        _todosMeta,
        _selectedTodoListId,
        _tasksState,
        _hiddenTodoListIds
    ) { meta, selected, tasks, hidden ->
        val visible = meta.todoLists.filterNot { it.id in hidden }
        val active = selected?.takeIf { id -> visible.any { it.id == id } }
            ?: visible.firstOrNull()?.id
        TodosUiState(
            loading = meta.loading,
            error = meta.error,
            todoLists = visible,
            activeTodoListId = active,
            tasksLoading = tasks.loading,
            tasksError = tasks.error,
            tasks = tasks.tasks
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TodosUiState())

    private val _allTasksLoaded = MutableStateFlow(false)
    val allTasksLoaded: StateFlow<Boolean> = _allTasksLoaded.asStateFlow()

    /** Tasks across every to-do list, used to schedule local reminders. */
    val allTasks: StateFlow<List<TodoTask>> = _allTodoLists
        .flatMapLatest { lists ->
            val readable = lists.filter { it.name.isNotBlank() }
            val flow: Flow<List<TodoTask>> = when {
                readable.isEmpty() -> flowOf(emptyList())
                readable.size == 1 -> repository.observeTasks(currentUserId, readable.first().id)
                    .catch { emit(emptyList()) }
                else -> combine(readable.map { list ->
                    repository.observeTasks(currentUserId, list.id).catch { emit(emptyList()) }
                }) { arrays -> arrays.fold(emptyList<TodoTask>()) { acc, list -> acc + list } }
            }
            flow
        }
        .onEach { if (!_todosMeta.value.loading) _allTasksLoaded.value = true }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    // ---------- NOTES ----------
    private val _notesMeta = MutableStateFlow(NotesUiState())
    private val _pinnedNotes = MutableStateFlow(prefs.pinnedNotes())
    private val _noteOrder = MutableStateFlow(prefs.noteOrder())

    val notesState: StateFlow<NotesUiState> = combine(_notesMeta, _pinnedNotes, _noteOrder) { meta, pinned, order ->
        val orderIndex = order.withIndex().associate { it.value to it.index }
        val sorted = meta.notes.sortedWith(
            compareByDescending<Note> { it.id in pinned }
                .thenBy { orderIndex[it.id] ?: Int.MAX_VALUE }
                .thenByDescending { it.updatedAt?.seconds ?: 0L }
                .thenByDescending { it.updatedAt?.nanoseconds ?: 0 }
        )
        meta.copy(notes = sorted, pinnedIds = pinned)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), NotesUiState())

    init {
        collectLists()
        collectItems()
        collectTodoLists()
        collectTasks()
        collectNotes()
        if (!isGuest) {
            viewModelScope.launch {
                runCatching {
                    repository.ensureUserProfile(currentUserId, userDisplayName, userEmail, userPhotoUrl)
                }
            }
            // Restore the vault key from the private Google Drive backup (survives reinstalls)
            // and keep the backup updated automatically, like Dispensa/Simple Proxy.
            viewModelScope.launch { bootstrapRecovery() }
            viewModelScope.launch {
                runCatching { repository.backfillVaultWraps(currentUserId) }
                    .onFailure { Log.w(TAG, "Vault wrap backfill failed: ${it.message}") }
            }
            startCalendarSync()
            viewModelScope.launch {
                combine(_listsMeta, _todosMeta, _notesMeta) { lists, todos, notes ->
                    Triple(lists, todos, notes)
                }.collect { (lists, todos, notes) ->
                    if (lists.loading || todos.loading || notes.loading) return@collect
                    if (lists.error != null || todos.error != null || notes.error != null) return@collect
                    val hasData = lists.lists.isNotEmpty() ||
                        todos.todoLists.isNotEmpty() ||
                        notes.notes.isNotEmpty()
                    if (!hasData) return@collect
                    val signature = buildString {
                        append(lists.lists.joinToString(",") { it.id })
                        append('|')
                        append(todos.todoLists.joinToString(",") { it.id })
                        append('|')
                        append(notes.notes.joinToString(",") { it.id })
                    }
                    if (signature == lastBackupSignature) return@collect
                    lastBackupSignature = signature
                    when (val outcome = recoveryBackup?.backup()) {
                        is RecoverySyncOutcome.NeedsConsent -> {
                            lastBackupSignature = null
                            promptDriveConsent(outcome.pendingIntent)
                        }
                        is RecoverySyncOutcome.Failed -> {
                            lastBackupSignature = null
                            Log.w(TAG, "Drive backup failed: ${outcome.message}")
                        }
                        else -> Unit
                    }
                }
            }
        }
        // Heal key wraps for new devices of every member whenever any member device has the key.
        viewModelScope.launch {
            combine(_listsMeta, _todosMeta, _notesMeta) { lists, todos, notes ->
                val loading = lists.loading || todos.loading || notes.loading
                val hasError = lists.error != null || todos.error != null || notes.error != null
                val signature = buildString {
                    lists.lists.forEach { append("l:").append(it.id).append(':').append(it.memberUids.sorted().joinToString(",")).append('|') }
                    todos.todoLists.forEach { append("t:").append(it.id).append(':').append(it.memberUids.sorted().joinToString(",")).append('|') }
                    notes.notes.forEach { append("n:").append(it.id).append(':').append(it.memberUids.sorted().joinToString(",")).append('|') }
                }
                Triple(loading || hasError, signature, lists.lists.size + todos.todoLists.size + notes.notes.size)
            }.collect { (busy, signature, count) ->
                if (busy || count == 0 || signature == keyWrapsSignature) return@collect
                keyWrapsSignature = signature
                runCatching { repository.ensureMemberDeviceKeyWraps(currentUserId) }
            }
        }
        // Load member profiles (name + photo) for every shared list, to-do list or note.
        viewModelScope.launch {
            combine(_listsMeta, _todosMeta, _notesMeta) { lists, todos, notes ->
                Triple(lists, todos, notes)
            }.collect { (lists, todos, notes) ->
                val targets = buildList {
                    lists.lists.filter { it.isShared }.forEach { add(Triple(it.id, it.ownerUid, it.memberUids)) }
                    todos.todoLists.filter { it.isShared }.forEach { add(Triple(it.id, it.ownerUid, it.memberUids)) }
                    notes.notes.filter { it.isShared }.forEach { add(Triple(it.id, it.ownerUid, it.memberUids)) }
                }
                val signature = targets.joinToString("|") {
                    "${it.first}:${it.second}:${it.third.sorted().joinToString(",")}"
                }
                if (signature == sharedMembersSignature) return@collect
                sharedMembersSignature = signature
                val loaded = mutableMapOf<String, List<SharedMember>>()
                for ((id, ownerUid, memberUids) in targets) {
                    loaded[id] = repository.loadMembers(ownerUid, memberUids)
                }
                _sharedMembers.value = loaded
            }
        }
    }

    private suspend fun bootstrapRecovery() {
        val manager = recoveryBackup ?: return
        if (recoveryBootstrapRunning) return
        recoveryBootstrapRunning = true
        try {
            when (val outcome = manager.restore()) {
                is RecoverySyncOutcome.Success -> if (outcome.count > 0) {
                    lastBackupSignature = null
                    reloadData()
                }
                is RecoverySyncOutcome.NeedsConsent -> promptDriveConsent(outcome.pendingIntent)
                is RecoverySyncOutcome.Failed ->
                    Log.w(TAG, "Drive recovery failed: ${outcome.message}")
                RecoverySyncOutcome.NoData -> Unit
            }
        } finally {
            recoveryBootstrapRunning = false
        }
    }

    private fun promptDriveConsent(pendingIntent: PendingIntent) {
        if (driveConsentPrompted || driveConsentDenied) return
        driveConsentPrompted = true
        _driveConsentIntent.value = pendingIntent
    }

    fun completeDriveConsent(data: Intent?) {
        val manager = recoveryBackup ?: return
        viewModelScope.launch {
            val ok = manager.completeConsent(data)
            driveConsentPrompted = true
            if (!ok) {
                driveConsentDenied = true
                return@launch
            }
            lastBackupSignature = null
            keyWrapsSignature = null
            bootstrapRecovery()
            reloadData()
        }
    }

    fun onDriveConsentCancelled() {
        driveConsentDenied = true
        driveConsentPrompted = true
        _driveConsentIntent.value = null
    }

    fun consumeDriveConsent() {
        _driveConsentIntent.value = null
    }

    // ---------- GOOGLE CALENDAR SYNC ----------

    private fun startCalendarSync() {
        val manager = calendarSync ?: return
        if (isGuest) return
        viewModelScope.launch {
            launch {
                combine(
                    allTasks,
                    _allTasksLoaded,
                    _todosMeta,
                    _calendarStatus.map { it.enabled }.distinctUntilChanged()
                ) { tasks, loaded, meta, enabled ->
                    CalendarAutoSyncSnapshot(tasks, loaded, meta.loading, enabled)
                }
                    .distinctUntilChanged()
                    .collect { snapshot ->
                        if (snapshot.enabled && snapshot.loaded && !snapshot.loading) {
                            calendarSyncRequests.tryEmit(
                                CalendarSyncRequest(promptConsent = false, debounce = true)
                            )
                        }
                    }
            }
            launch {
                calendarSyncRequests.collect { request ->
                    if (request.debounce) delay(1500)
                    if (_calendarStatus.value.enabled && manager.isEnabled()) {
                        runCalendarSync(request.promptConsent)
                    }
                }
            }
        }
    }

    fun setCalendarSyncEnabled(enabled: Boolean) {
        val manager = calendarSync ?: return
        if (isGuest) return
        manager.setEnabled(enabled)
        if (!enabled) {
            _calendarStatus.value = CalendarSyncStatus(enabled = false)
            return
        }
        calendarConsentPrompted = false
        _calendarStatus.value = CalendarSyncStatus(
            enabled = true,
            syncing = true,
            message = msg(R.string.calendar_syncing)
        )
        calendarSyncRequests.tryEmit(CalendarSyncRequest(promptConsent = true, debounce = false))
    }

    fun syncCalendarNow() {
        val manager = calendarSync ?: return
        if (isGuest || !manager.isEnabled()) return
        calendarConsentPrompted = false
        _calendarStatus.update {
            it.copy(
                enabled = true,
                syncing = true,
                message = msg(R.string.calendar_syncing),
                isError = false
            )
        }
        calendarSyncRequests.tryEmit(CalendarSyncRequest(promptConsent = true, debounce = false))
    }

    fun completeCalendarConsent(data: Intent?) {
        val manager = calendarSync ?: return
        viewModelScope.launch {
            val ok = manager.completeConsent(data)
            if (ok) {
                calendarConsentPrompted = true
                calendarSyncRequests.tryEmit(CalendarSyncRequest(promptConsent = true, debounce = false))
            } else {
                _calendarStatus.update {
                    it.copy(syncing = false, message = msg(R.string.calendar_consent_needed), isError = true)
                }
            }
        }
    }

    fun onCalendarConsentCancelled() {
        _calendarStatus.update {
            it.copy(syncing = false, message = msg(R.string.calendar_consent_needed))
        }
    }

    fun consumeCalendarConsent() {
        _calendarConsentIntent.value = null
    }

    private suspend fun runCalendarSync(promptConsent: Boolean) {
        val manager = calendarSync ?: return
        if (isGuest || !manager.isEnabled()) return
        _calendarStatus.update {
            it.copy(enabled = true, syncing = true, message = msg(R.string.calendar_syncing), isError = false)
        }
        val outcome = runCatching { manager.sync(allTasks.value) }.getOrElse {
            CalendarSyncOutcome.Failed(it.localizedMessage ?: msg(R.string.error_generic))
        }
        if (!_calendarStatus.value.enabled) {
            _calendarStatus.value = CalendarSyncStatus(enabled = false)
            return
        }
        when (outcome) {
            is CalendarSyncOutcome.Success -> {
                calendarConsentPrompted = false
                val message = if (outcome.synced == 0 && outcome.removed == 0) {
                    msg(R.string.calendar_synced)
                } else {
                    msg(R.string.calendar_sync_success, outcome.synced, outcome.removed)
                }
                _calendarStatus.update {
                    it.copy(enabled = true, syncing = false, message = message, isError = false)
                }
            }
            is CalendarSyncOutcome.NeedsConsent -> {
                _calendarStatus.update {
                    it.copy(
                        enabled = true,
                        syncing = false,
                        message = msg(R.string.calendar_consent_needed),
                        isError = false
                    )
                }
                if (promptConsent || !calendarConsentPrompted) {
                    calendarConsentPrompted = true
                    _calendarConsentIntent.value = outcome.pendingIntent
                }
            }
            is CalendarSyncOutcome.Failed -> {
                _calendarStatus.update {
                    it.copy(
                        enabled = true,
                        syncing = false,
                        message = msg(R.string.calendar_error, outcome.message),
                        isError = true
                    )
                }
            }
            CalendarSyncOutcome.Disabled -> {
                _calendarStatus.update { it.copy(syncing = false) }
            }
        }
    }

    private fun collectLists() {
        viewModelScope.launch {
            reloadTrigger.flatMapLatest { repository.observeLists(currentUserId) }
                .catch { error ->
                    _listsMeta.value = _listsMeta.value.copy(loading = false, error = localizedError(error))
                }
                .collect { lists ->
                    val ordered = prefs.applyOrder(lists, prefs.listOrder()) { it.id }
                    _listsMeta.value = ListsMeta(loading = false, error = null, lists = ordered)
                    val current = _selectedListId.value
                    if (current == null || ordered.none { it.id == current }) {
                        _selectedListId.value = ordered.firstOrNull()?.id
                    }
                }
        }
    }

    private fun collectItems() {
        viewModelScope.launch {
            _selectedListId
                .flatMapLatest { listId ->
                    if (listId.isNullOrBlank()) {
                        flowOf(ItemsState(loading = false))
                    } else {
                        val itemsFlow: Flow<ItemsState> = reloadTrigger.flatMapLatest {
                            repository.observeListItems(currentUserId, listId)
                        }
                            .map { items -> ItemsState(loading = false, items = items) }
                            .onStart { emit(ItemsState(loading = true)) }
                            .catch { error -> emit(ItemsState(loading = false, error = localizedError(error))) }
                        itemsFlow
                    }
                }
                .collect { _itemsState.value = it }
        }
    }

    private fun collectTodoLists() {
        viewModelScope.launch {
            reloadTrigger.flatMapLatest { repository.observeTodoLists(currentUserId) }
                .catch { error ->
                    _todosMeta.value = _todosMeta.value.copy(loading = false, error = localizedError(error))
                }
                .collect { lists ->
                    val ordered = prefs.applyOrder(lists, prefs.todoListOrder()) { it.id }
                    _todosMeta.value = TodosMeta(loading = false, error = null, todoLists = ordered)
                    _allTodoLists.value = ordered
                    if (ordered.isEmpty()) _allTasksLoaded.value = true
                    val current = _selectedTodoListId.value
                    if (current == null || ordered.none { it.id == current }) {
                        _selectedTodoListId.value = ordered.firstOrNull()?.id
                    }
                }
        }
    }

    private fun collectTasks() {
        viewModelScope.launch {
            _selectedTodoListId
                .flatMapLatest { listId ->
                    if (listId.isNullOrBlank()) {
                        flowOf(TasksState(loading = false))
                    } else {
                        val tasksFlow: Flow<TasksState> = reloadTrigger.flatMapLatest {
                            repository.observeTasks(currentUserId, listId)
                        }
                            .map { tasks -> TasksState(loading = false, tasks = tasks) }
                            .onStart { emit(TasksState(loading = true)) }
                            .catch { error -> emit(TasksState(loading = false, error = localizedError(error))) }
                        tasksFlow
                    }
                }
                .collect { _tasksState.value = it }
        }
    }

    private fun collectNotes() {
        viewModelScope.launch {
            reloadTrigger.flatMapLatest { repository.observeNotes(currentUserId) }
                .catch { error ->
                    _notesMeta.value = _notesMeta.value.copy(loading = false, error = localizedError(error))
                }
                .collect { notes ->
                    _notesMeta.value = NotesUiState(loading = false, error = null, notes = notes)
                }
        }
    }

    // ---------- RELOAD / SYNC ----------
    fun reloadData() {
        if (!isGuest) {
            keyWrapsSignature = null
            _listsMeta.value = _listsMeta.value.copy(loading = true, error = null)
            _todosMeta.value = _todosMeta.value.copy(loading = true, error = null)
            _notesMeta.value = _notesMeta.value.copy(loading = true, error = null)
        }
        reloadTrigger.value += 1
    }

    fun syncNow() {
        viewModelScope.launch {
            val hasData = _listsMeta.value.lists.isNotEmpty() ||
                _todosMeta.value.todoLists.isNotEmpty() ||
                _notesMeta.value.notes.isNotEmpty()
            if (hasData) {
                when (val outcome = recoveryBackup?.backup()) {
                    is RecoverySyncOutcome.NeedsConsent -> promptDriveConsent(outcome.pendingIntent)
                    is RecoverySyncOutcome.Failed -> Log.w(TAG, "Drive sync failed: ${outcome.message}")
                    else -> Unit
                }
            }
            reloadData()
            showFeedback(msg(R.string.msg_sync_done))
        }
    }

    private companion object {
        const val TAG = "SimpleListBackup"
    }

    // ---------- LIST ACTIONS ----------
    fun selectList(id: String) {
        if (_selectedListId.value != id) _selectedListId.value = id
    }

    private fun launchAction(block: suspend () -> Result<*>) {
        viewModelScope.launch {
            block().onFailure { _feedback.value = localizedError(it) }
        }
    }

    fun createList(name: String, colorKey: String = "", iconKey: String = "") {
        val order = (_listsMeta.value.lists.maxOfOrNull { it.sortOrder } ?: -1) + 1
        launchAction { repository.createList(currentUserId, name, order, colorKey, iconKey) }
    }

    fun renameList(list: SimpleList, name: String, colorKey: String = list.colorKey, iconKey: String = list.iconKey) {
        launchAction { repository.renameList(list, name, colorKey, iconKey) }
    }

    fun deleteList(list: SimpleList, moveTo: SimpleList?, deleteItems: Boolean) {
        val previousSelected = _selectedListId.value
        val remaining = listsState.value.lists.filterNot { it.id == list.id }
        _hiddenListIds.update { it + list.id }
        if (previousSelected == list.id) {
            _selectedListId.value = remaining.firstOrNull()?.id
        }
        setPendingUndo(PendingUndo.ListUndo(
            list = list,
            moveTo = moveTo,
            deleteItems = deleteItems,
            previousSelectedId = previousSelected?.takeIf { it != list.id }
        ))
    }

    /** Permanently deletes (or leaves, for shared lists) several selected lists at once. */
    fun deleteLists(lists: List<SimpleList>) {
        if (lists.isEmpty()) return
        val ids = lists.map { it.id }.toSet()
        _hiddenListIds.update { it + ids }
        if (_selectedListId.value in ids) {
            _selectedListId.value = _listsMeta.value.lists.firstOrNull { it.id !in ids }?.id
        }
        viewModelScope.launch {
            var failure: Throwable? = null
            for (list in lists) {
                repository.deleteList(list, null, deleteItems = true).onFailure { failure = it }
            }
            _hiddenListIds.update { it - ids }
            failure?.let { _feedback.value = localizedError(it) }
        }
    }

    fun reorderLists(ordered: List<SimpleList>) {
        prefs.saveListOrder(ordered.map { it.id })
        val hidden = _hiddenListIds.value
        val hiddenLists = _listsMeta.value.lists.filter { it.id in hidden }
        _listsMeta.value = _listsMeta.value.copy(lists = ordered + hiddenLists)
    }

    fun addListItem(name: String) {
        val list = listsState.value.activeList ?: return
        launchAction { repository.addListItem(list, name, 0) }
    }

    fun updateListItem(item: ListItem) {
        val list = listsState.value.activeList ?: return
        launchAction { repository.updateListItem(list, item) }
    }

    fun toggleListItem(item: ListItem) {
        val list = listsState.value.activeList ?: return
        launchAction { repository.toggleListItem(list, item, !item.checked) }
    }

    fun deleteListItem(item: ListItem) {
        val list = listsState.value.activeList ?: return
        viewModelScope.launch {
            repository.deleteListItem(list, item)
                .onSuccess { setPendingUndo(PendingUndo.ListItemUndo(list, item)) }
                .onFailure { _feedback.value = localizedError(it) }
        }
    }

    fun deleteListItems(items: List<ListItem>) {
        val list = listsState.value.activeList ?: return
        launchAction { repository.deleteListItems(list, items) }
    }

    fun moveListItems(items: List<ListItem>, targetListId: String) {
        val list = listsState.value.activeList ?: return
        val target = _listsMeta.value.lists.firstOrNull { it.id == targetListId } ?: return
        launchAction { repository.moveListItems(list, items, target) }
    }

    fun reorderListItems(ordered: List<ListItem>) {
        val list = listsState.value.activeList ?: return
        launchAction { repository.reorderListItems(list, ordered) }
    }

    // ---------- TO-DO ACTIONS ----------
    fun selectTodoList(id: String) {
        if (_selectedTodoListId.value != id) _selectedTodoListId.value = id
    }

    fun createTodoList(name: String, colorKey: String = "", iconKey: String = "") {
        val order = (_todosMeta.value.todoLists.maxOfOrNull { it.sortOrder } ?: -1) + 1
        launchAction { repository.createTodoList(currentUserId, name, order, colorKey, iconKey) }
    }

    fun renameTodoList(list: TodoList, name: String, colorKey: String = list.colorKey, iconKey: String = list.iconKey) {
        launchAction { repository.renameTodoList(list, name, colorKey, iconKey) }
    }

    fun deleteTodoList(list: TodoList, moveTo: TodoList?, deleteTasks: Boolean) {
        val previousSelected = _selectedTodoListId.value
        val remaining = todosState.value.todoLists.filterNot { it.id == list.id }
        _hiddenTodoListIds.update { it + list.id }
        if (previousSelected == list.id) {
            _selectedTodoListId.value = remaining.firstOrNull()?.id
        }
        setPendingUndo(PendingUndo.TodoListUndo(
            list = list,
            moveTo = moveTo,
            deleteTasks = deleteTasks,
            previousSelectedId = previousSelected?.takeIf { it != list.id }
        ))
    }

    /** Permanently deletes (or leaves, for shared lists) several selected to-do lists at once. */
    fun deleteTodoLists(lists: List<TodoList>) {
        if (lists.isEmpty()) return
        val ids = lists.map { it.id }.toSet()
        _hiddenTodoListIds.update { it + ids }
        if (_selectedTodoListId.value in ids) {
            _selectedTodoListId.value = _todosMeta.value.todoLists.firstOrNull { it.id !in ids }?.id
        }
        viewModelScope.launch {
            var failure: Throwable? = null
            for (list in lists) {
                repository.deleteTodoList(list, null, deleteTasks = true).onFailure { failure = it }
            }
            _hiddenTodoListIds.update { it - ids }
            failure?.let { _feedback.value = localizedError(it) }
        }
    }

    fun reorderTodoLists(ordered: List<TodoList>) {
        prefs.saveTodoListOrder(ordered.map { it.id })
        val hidden = _hiddenTodoListIds.value
        val hiddenLists = _todosMeta.value.todoLists.filter { it.id in hidden }
        val merged = ordered + hiddenLists
        _todosMeta.value = _todosMeta.value.copy(todoLists = merged)
        _allTodoLists.value = merged
    }

    fun addTask(draft: TodoTask) {
        val list = todosState.value.activeTodoList ?: return
        launchAction { repository.addTask(list, draft) }
    }

    fun updateTask(task: TodoTask) {
        val list = todosState.value.activeTodoList ?: return
        launchAction { repository.updateTask(list, task) }
    }

    fun toggleTask(task: TodoTask) {
        val list = todosState.value.activeTodoList ?: return
        if (!task.completed && task.recurrence in setOf("DAILY", "WEEKLY", "MONTHLY")) {
            // Completing a recurring task schedules its next occurrence and keeps it active.
            val nextDue = TodoLogic.nextRecurrenceDueMillis(task)
            val updated = task.copy(
                dueAtMillis = nextDue,
                completed = false,
                steps = task.steps.map { it.copy(done = false) },
                snoozedUntilMillis = null
            )
            launchAction { repository.updateTask(list, updated) }
            return
        }
        launchAction { repository.toggleTask(list, task, !task.completed) }
    }

    /** Toggles a single sub-task; the master task is completed only when all sub-tasks are done. */
    fun toggleTaskStep(task: TodoTask, stepId: String) {
        val list = todosState.value.activeTodoList ?: return
        val updatedSteps = task.steps.map { if (it.id == stepId) it.copy(done = !it.done) else it }
        if (updatedSteps.isEmpty()) return
        val allDone = updatedSteps.all { it.done }
        if (allDone && task.recurrence in setOf("DAILY", "WEEKLY", "MONTHLY")) {
            val nextDue = TodoLogic.nextRecurrenceDueMillis(task)
            val updated = task.copy(
                dueAtMillis = nextDue,
                completed = false,
                steps = updatedSteps.map { it.copy(done = false) },
                snoozedUntilMillis = null
            )
            launchAction { repository.updateTask(list, updated) }
        } else {
            launchAction {
                repository.updateTask(list, task.copy(steps = updatedSteps, completed = allDone))
            }
        }
    }

    fun moveTaskToTomorrow(task: TodoTask) {
        val list = todosState.value.activeTodoList ?: return
        val updated = task.copy(
            dueAtMillis = TodoLogic.tomorrowDueMillis(task),
            snoozedUntilMillis = null
        )
        launchAction { repository.updateTask(list, updated) }
    }

    fun snoozeTaskReminder(task: TodoTask, untilMillis: Long) {
        val list = todosState.value.activeTodoList ?: return
        launchAction { repository.updateTask(list, task.copy(snoozedUntilMillis = untilMillis)) }
    }

    fun deleteTask(task: TodoTask) {
        val list = todosState.value.activeTodoList ?: return
        viewModelScope.launch {
            repository.deleteTask(list, task)
                .onSuccess { setPendingUndo(PendingUndo.TaskUndo(list, task)) }
                .onFailure { _feedback.value = localizedError(it) }
        }
    }

    fun deleteTasks(tasks: List<TodoTask>) {
        val list = todosState.value.activeTodoList ?: return
        launchAction { repository.deleteTasks(list, tasks) }
    }

    fun moveTasks(tasks: List<TodoTask>, targetListId: String) {
        val list = todosState.value.activeTodoList ?: return
        val target = _todosMeta.value.todoLists.firstOrNull { it.id == targetListId } ?: return
        launchAction { repository.moveTasks(list, tasks, target) }
    }

    fun reorderTasks(ordered: List<TodoTask>) {
        val list = todosState.value.activeTodoList ?: return
        launchAction { repository.reorderTasks(list, ordered) }
    }

    // ---------- NOTE ACTIONS ----------
    /** Bounded in-memory cache for decrypted attachment content (evicts least recently used). */
    private val attachmentCache = object : LruCache<String, ByteArray>(16 * 1024 * 1024) {
        override fun sizeOf(key: String, value: ByteArray): Int = value.size
    }

    fun createNote(
        title: String,
        body: String,
        colorKey: String = "",
        attachments: List<AttachmentDraft> = emptyList()
    ) {
        viewModelScope.launch {
            repository.createNote(currentUserId, title, body, colorKey, attachments.size)
                .onSuccess { noteId ->
                    if (attachments.isNotEmpty()) {
                        var current = Note(
                            id = noteId,
                            ownerUid = currentUserId,
                            memberUids = listOf(currentUserId),
                            title = title.trim().take(120),
                            body = body.take(20_000),
                            colorKey = colorKey
                        )
                        var failure: Throwable? = null
                        attachments.forEach { draft ->
                            repository.addNoteAttachment(current, draft)
                                .onSuccess { meta -> current = current.copy(attachments = current.attachments + meta) }
                                .onFailure { failure = it }
                        }
                        failure?.let { _feedback.value = localizedError(it) }
                    }
                }
                .onFailure { _feedback.value = localizedError(it) }
        }
    }

    suspend fun loadAttachmentBytes(noteId: String, attachmentId: String): ByteArray? {
        val cacheKey = "$noteId/$attachmentId"
        attachmentCache.get(cacheKey)?.let { return it }
        val bytes = withContext(Dispatchers.IO) {
            repository.loadNoteAttachment(noteId, attachmentId).getOrNull()?.decodedBytes()
        } ?: return null
        attachmentCache.put(cacheKey, bytes)
        return bytes
    }

    fun updateNote(note: Note, title: String, body: String, colorKey: String = note.colorKey) {
        launchAction { repository.updateNote(note, title, body, colorKey) }
    }

    /** Saves note text together with queued attachment additions and removals. */
    fun saveNoteEdits(
        note: Note,
        title: String,
        body: String,
        colorKey: String,
        addedDrafts: List<AttachmentDraft>,
        removedAttachmentIds: Set<String>
    ) {
        viewModelScope.launch {
            val updateResult = repository.updateNote(note, title, body, colorKey, addedDrafts.size)
            if (updateResult.isFailure) {
                _feedback.value = localizedError(updateResult.exceptionOrNull()!!)
                return@launch
            }
            var current = note.copy(
                title = title.trim().take(120),
                body = body.take(20_000),
                colorKey = colorKey
            )
            var failure: Throwable? = null
            removedAttachmentIds.forEach { attachmentId ->
                repository.deleteNoteAttachment(current, attachmentId)
                    .onSuccess {
                        current = current.copy(attachments = current.attachments.filterNot { it.id == attachmentId })
                    }
                    .onFailure { failure = it }
            }
            removedAttachmentIds.forEach { attachmentCache.remove("${note.id}/$it") }
            addedDrafts.forEach { draft ->
                repository.addNoteAttachment(current, draft)
                    .onSuccess { meta -> current = current.copy(attachments = current.attachments + meta) }
                    .onFailure { failure = it }
            }
            failure?.let { _feedback.value = localizedError(it) }
        }
    }

    fun deleteNote(
        note: Note
    ) {
        viewModelScope.launch {
            repository.deleteNote(note)
                .onSuccess {
                    prefs.removePinnedNote(note.id)
                    _pinnedNotes.value = prefs.pinnedNotes()
                    if (!note.isShared) {
                        setPendingUndo(PendingUndo.NoteUndo(note))
                    } else {
                        repository.deleteAllNoteAttachments(note)
                    }
                }
                .onFailure { _feedback.value = localizedError(it) }
        }
    }

    /** Replacing an undo entry makes the previous deletion final: release note attachments. */
    private fun setPendingUndo(undo: PendingUndo) {
        val previous = _pendingUndo.value
        if (previous is PendingUndo.NoteUndo) {
            val newNoteId = (undo as? PendingUndo.NoteUndo)?.note?.id
            if (previous.note.id != newNoteId) {
                viewModelScope.launch { repository.deleteAllNoteAttachments(previous.note) }
            }
        }
        _pendingUndo.value = undo
    }

    fun togglePinnedNote(noteId: String) {
        _pinnedNotes.value = prefs.togglePinnedNote(noteId)
    }

    fun reorderNotes(ordered: List<Note>) {
        val ids = ordered.map { it.id }
        prefs.saveNoteOrder(ids)
        _noteOrder.value = ids
    }

    // ---------- UNDO ----------
    fun undoPendingDelete(pending: PendingUndo) {
        _pendingUndo.value = null
        when (pending) {
            is PendingUndo.ListUndo -> {
                _hiddenListIds.update { it - pending.list.id }
                pending.previousSelectedId?.let { _selectedListId.value = it }
            }
            is PendingUndo.TodoListUndo -> {
                _hiddenTodoListIds.update { it - pending.list.id }
                pending.previousSelectedId?.let { _selectedTodoListId.value = it }
            }
            else -> viewModelScope.launch {
                val result = when (pending) {
                    is PendingUndo.ListItemUndo -> repository.restoreListItem(pending.list, pending.item)
                    is PendingUndo.TaskUndo -> repository.restoreTask(pending.list, pending.task)
                    is PendingUndo.NoteUndo -> repository.restoreNote(pending.note)
                }
                result.onFailure { _feedback.value = localizedError(it) }
            }
        }
    }

    fun dismissPendingUndo(pending: PendingUndo) {
        if (_pendingUndo.value == pending) _pendingUndo.value = null
        when (pending) {
            is PendingUndo.ListUndo -> viewModelScope.launch {
                repository.deleteList(pending.list, pending.moveTo, pending.deleteItems)
                    .onFailure { _feedback.value = localizedError(it) }
                _hiddenListIds.update { it - pending.list.id }
            }
            is PendingUndo.TodoListUndo -> viewModelScope.launch {
                repository.deleteTodoList(pending.list, pending.moveTo, pending.deleteTasks)
                    .onFailure { _feedback.value = localizedError(it) }
                _hiddenTodoListIds.update { it - pending.list.id }
            }
            is PendingUndo.NoteUndo -> viewModelScope.launch {
                repository.deleteAllNoteAttachments(pending.note)
            }
            else -> Unit
        }
    }

    // ---------- SHARING ----------
    fun leaveShared(target: ShareTarget, objectId: String) {
        viewModelScope.launch {
            repository.leaveShare(target, objectId)
                .onSuccess {
                    _feedback.value = msg(R.string.msg_left_shared)
                    when (target) {
                        ShareTarget.LIST -> {
                            _hiddenListIds.update { it + objectId }
                            if (_selectedListId.value == objectId) _selectedListId.value = null
                        }
                        ShareTarget.TODO -> {
                            _hiddenTodoListIds.update { it + objectId }
                            if (_selectedTodoListId.value == objectId) _selectedTodoListId.value = null
                        }
                        ShareTarget.NOTE -> Unit
                    }
                    reloadData()
                }
                .onFailure { error -> _feedback.value = localizedError(error) }
        }
    }

    fun removeParticipant(target: ShareTarget, objectId: String, memberUid: String) {
        viewModelScope.launch {
            repository.removeParticipant(target, objectId, memberUid)
                .onSuccess {
                    _feedback.value = msg(R.string.msg_participant_removed)
                    sharedMembersSignature = null
                }
                .onFailure { error -> _feedback.value = localizedError(error) }
        }
    }

    /** Joins a shared list, to-do list or note from an invite link. */
    private fun joinShared(invite: SharedImport.Invite) {
        if (isGuest) {
            _feedback.value = msg(R.string.msg_invite_sign_in_required)
            return
        }
        viewModelScope.launch {
            repository.joinShared(invite)
                .onSuccess { target ->
                    when (target) {
                        ShareTarget.LIST -> {
                            _hiddenListIds.update { it - invite.objectId }
                            _selectedListId.value = invite.objectId
                        }
                        ShareTarget.TODO -> {
                            _hiddenTodoListIds.update { it - invite.objectId }
                            _selectedTodoListId.value = invite.objectId
                        }
                        ShareTarget.NOTE -> Unit
                    }
                    sharedMembersSignature = null
                    reloadData()
                    _sectionSwitch.value = when (target) {
                        ShareTarget.LIST -> AppSection.LISTS
                        ShareTarget.TODO -> AppSection.TODOS
                        ShareTarget.NOTE -> AppSection.NOTES
                    }
                    _feedback.value = msg(R.string.msg_joined_shared)
                }
                .onFailure { error -> _feedback.value = localizedError(error) }
        }
    }

}
