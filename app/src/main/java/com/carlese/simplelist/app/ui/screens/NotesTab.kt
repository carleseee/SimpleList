package com.carlese.simplelist.app.ui.screens

import android.graphics.Bitmap
import android.net.Uri
import android.util.Base64
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckBoxOutlineBlank
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.automirrored.rounded.StickyNote2
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.ViewConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.carlese.simplelist.app.R
import com.carlese.simplelist.app.data.model.AttachmentDraft
import com.carlese.simplelist.app.data.model.MAX_NOTE_ATTACHMENTS
import com.carlese.simplelist.app.data.model.Note
import com.carlese.simplelist.app.data.model.NoteAttachmentMeta
import com.carlese.simplelist.app.data.model.SharedMember
import com.carlese.simplelist.app.ui.components.ContainerColorPicker
import com.carlese.simplelist.app.ui.components.ContainerColorSheet
import com.carlese.simplelist.app.ui.components.DispensaFilterChip
import com.carlese.simplelist.app.ui.components.ErrorStateCard
import com.carlese.simplelist.app.ui.components.FormPopup
import com.carlese.simplelist.app.ui.components.SentenceCaseKeyboardOptions
import com.carlese.simplelist.app.ui.components.ShareOptionsSheet
import com.carlese.simplelist.app.ui.components.MemberAvatarStack
import com.carlese.simplelist.app.ui.components.ParticipantsSheet
import com.carlese.simplelist.app.ui.components.StateCard
import com.carlese.simplelist.app.ui.components.TabHeaderCard
import com.carlese.simplelist.app.ui.components.TabHeaderIcon
import com.carlese.simplelist.app.ui.theme.ContainerColors
import com.carlese.simplelist.app.ui.theme.LocalDispensaAccent
import com.carlese.simplelist.app.ui.theme.LocalOnDispensaAccent
import com.carlese.simplelist.app.ui.viewmodel.NotesUiState
import com.carlese.simplelist.app.util.DateFormatting
import com.carlese.simplelist.app.util.NoteAttachmentOpener
import com.carlese.simplelist.app.util.NoteAttachmentPicker
import com.google.firebase.Timestamp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class NoteFilter { ALL, PRIVATE, SHARED }

private class NoteDragTracker {
    var moved = false
    var dx = 0f
    var dy = 0f
    var menuShown = false
    var menuJob: Job? = null
}

/** Delay after long-press before the context menu appears when the finger stays still. */
private const val NOTE_LONG_PRESS_MENU_DELAY_MS = 150L

/** Shorter long-press timeout for note cards so the context menu and drag feel snappier. */
private const val NOTE_LONG_PRESS_TIMEOUT_MS = 280L

@Composable
fun NotesTab(
    state: NotesUiState,
    currentUserId: String = "",
    onTogglePin: (String) -> Unit,
    onShareExternal: (Note) -> Unit,
    onShareAsText: (Note) -> Unit,
    onReorderNotes: (List<Note>) -> Unit = {},
    onShareSelected: (List<Note>, Boolean) -> Unit = { _, _ -> },
    onRemoveMember: (Note, String) -> Unit = { _, _ -> },
    onLeaveNote: (Note) -> Unit = {},
    sharedMembers: Map<String, List<SharedMember>> = emptyMap(),
    loadAttachment: suspend (String, String) -> ByteArray?,
    onCreate: (String, String, String, List<AttachmentDraft>) -> Unit,
    onSaveEdit: (Note, String, String, String, List<AttachmentDraft>, Set<String>) -> Unit,
    onUpdate: (Note, String, String, String) -> Unit,
    onDelete: (Note) -> Unit,
    onRetry: () -> Unit,
    addRequestToken: Int = 0,
    onAddRequestConsumed: () -> Unit = {},
    manageRequestToken: Int = 0,
    onManageRequestConsumed: () -> Unit = {},
    onTitleClick: (() -> Unit)? = null
) {
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(NoteFilter.ALL) }
    var editingNote by remember { mutableStateOf<Note?>(null) }
    var showEditorForNew by remember { mutableStateOf(false) }
    var actionsTarget by remember { mutableStateOf<Note?>(null) }
    var participantsNote by remember { mutableStateOf<Note?>(null) }
    var leavingNote by remember { mutableStateOf<Note?>(null) }
    var deletingShared by remember { mutableStateOf<Note?>(null) }
    var showSharePicker by remember { mutableStateOf(false) }
    var shareOptionsNote by remember { mutableStateOf<Note?>(null) }
    var showSelectionShareOptions by remember { mutableStateOf(false) }
    var selectionMode by remember { mutableStateOf(false) }
    var selectedNoteIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var showMultiDeleteConfirm by remember { mutableStateOf(false) }
    var draggingNoteId by remember { mutableStateOf<String?>(null) }
    var dragOffset by remember { mutableStateOf(Offset.Zero) }
    var dragPreviewOrder by remember { mutableStateOf<List<Note>?>(null) }
    val noteBounds = remember { mutableStateMapOf<String, Rect>() }
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val dragTracker = remember { NoteDragTracker() }
    val dragMoveThresholdPx = with(LocalDensity.current) { 10.dp.toPx() }
    val systemViewConfiguration = LocalViewConfiguration.current
    val quickNoteViewConfiguration = remember(systemViewConfiguration) {
        object : ViewConfiguration by systemViewConfiguration {
            override val longPressTimeoutMillis: Long get() = NOTE_LONG_PRESS_TIMEOUT_MS
        }
    }

    LaunchedEffect(addRequestToken) {
        if (addRequestToken > 0) {
            showEditorForNew = true
            onAddRequestConsumed()
        }
    }
    LaunchedEffect(manageRequestToken) {
        if (manageRequestToken > 0) {
            query = ""
            filter = NoteFilter.ALL
            selectedNoteIds = emptySet()
            selectionMode = true
            onManageRequestConsumed()
        }
    }

    // Notes are already ordered by the ViewModel (pinned first, then manual order / recency).
    val visibleNotes = remember(state.notes, query, filter) {
        val q = query.trim()
        state.notes.filter { note ->
            val matchesQuery = q.isEmpty() ||
                note.title.contains(q, ignoreCase = true) ||
                note.body.contains(q, ignoreCase = true)
            val matchesFilter = when (filter) {
                NoteFilter.ALL -> true
                NoteFilter.PRIVATE -> !note.isShared
                NoteFilter.SHARED -> note.isShared
            }
            matchesQuery && matchesFilter
        }
    }
    val canReorder = !selectionMode && query.isBlank() && filter == NoteFilter.ALL && visibleNotes.size > 1
    val displayedNotes = if (canReorder) (dragPreviewOrder ?: visibleNotes) else visibleNotes
    val latestVisibleNotes by rememberUpdatedState(visibleNotes)
    val hasAnyNotes = state.notes.isNotEmpty()

    LaunchedEffect(canReorder) {
        if (!canReorder) {
            draggingNoteId = null
            dragOffset = Offset.Zero
            dragPreviewOrder = null
        }
    }

    LaunchedEffect(hasAnyNotes) {
        if (!hasAnyNotes && selectionMode) {
            selectionMode = false
            selectedNoteIds = emptySet()
        }
    }

    BackHandler(enabled = selectionMode) {
        selectionMode = false
        selectedNoteIds = emptySet()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            if (selectionMode) {
                val allVisibleSelected = visibleNotes.isNotEmpty() &&
                    visibleNotes.all { it.id in selectedNoteIds }
                NotesSelectionBar(
                    selectedCount = selectedNoteIds.size,
                    allVisibleSelected = allVisibleSelected,
                    onClose = {
                        selectionMode = false
                        selectedNoteIds = emptySet()
                    },
                    onToggleSelectAll = {
                        selectedNoteIds = if (allVisibleSelected) {
                            emptySet()
                        } else {
                            visibleNotes.map { it.id }.toSet()
                        }
                    },
                    onEdit = {
                        if (selectedNoteIds.size == 1) {
                            state.notes.firstOrNull { it.id in selectedNoteIds }?.let { note ->
                                editingNote = note
                            }
                        }
                    },
                    onShare = {
                        if (selectedNoteIds.isNotEmpty()) {
                            showSelectionShareOptions = true
                        }
                    },
                    onDelete = { if (selectedNoteIds.isNotEmpty()) showMultiDeleteConfirm = true },
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp)
                )
            }
            LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 160.dp),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 100.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (!selectionMode) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    TabHeaderCard(
                        title = stringResource(R.string.nav_notes),
                        subtitle = if (hasAnyNotes) {
                            val shared = state.notes.count { it.isShared }
                            if (shared > 0) {
                                stringResource(R.string.notes_subtitle_mixed, state.notes.size - shared, shared)
                            } else {
                                stringResource(R.string.notes_subtitle_private, state.notes.size)
                            }
                        } else {
                            stringResource(R.string.notes_subtitle_empty)
                        },
                        icon = { TabHeaderIcon(Icons.AutoMirrored.Rounded.StickyNote2) },
                        onTitleClick = if (!selectionMode) onTitleClick else null,
                        trailing = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (hasAnyNotes) {
                                    TextButton(
                                        onClick = {
                                            query = ""
                                            filter = NoteFilter.ALL
                                            selectedNoteIds = emptySet()
                                            selectionMode = true
                                        },
                                        modifier = Modifier.testTag("notes_select_button")
                                    ) {
                                        Text(
                                            text = stringResource(R.string.notes_select),
                                            maxLines = 1
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        if (state.notes.size == 1) {
                                            shareOptionsNote = state.notes.first()
                                        } else {
                                            showSharePicker = true
                                        }
                                    },
                                    enabled = state.notes.isNotEmpty(),
                                    modifier = Modifier.testTag("notes_share_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Share,
                                        contentDescription = stringResource(R.string.share_title)
                                    )
                                }
                            }
                        }
                    )
                }

                item(span = { GridItemSpan(maxLineSpan) }) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it.take(100) },
                        placeholder = { Text(stringResource(R.string.notes_search_hint)) },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        trailingIcon = {
                            if (query.isNotEmpty()) {
                                IconButton(onClick = { query = "" }) {
                                    Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.action_clear_text))
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                item(span = { GridItemSpan(maxLineSpan) }) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DispensaFilterChip(
                            selected = filter == NoteFilter.ALL,
                            onClick = { filter = NoteFilter.ALL },
                            label = { Text(stringResource(R.string.notes_filter_all)) }
                        )
                        DispensaFilterChip(
                            selected = filter == NoteFilter.PRIVATE,
                            onClick = { filter = NoteFilter.PRIVATE },
                            label = { Text(stringResource(R.string.notes_filter_private)) }
                        )
                        DispensaFilterChip(
                            selected = filter == NoteFilter.SHARED,
                            onClick = { filter = NoteFilter.SHARED },
                            label = { Text(stringResource(R.string.notes_filter_shared)) }
                        )
                    }
                }
            }
            if (state.loading) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Box(modifier = Modifier.fillMaxWidth().padding(top = 60.dp), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator()
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(stringResource(R.string.sync_loading), style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            } else if (state.error != null) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    NotesErrorCard(message = state.error, onRetry = onRetry)
                }
            } else if (!hasAnyNotes) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    NotesEmptyCard(
                        icon = Icons.AutoMirrored.Rounded.StickyNote2,
                        title = stringResource(R.string.notes_empty_title),
                        hint = stringResource(R.string.notes_empty_hint)
                    )
                }
            } else if (visibleNotes.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    NotesMessageCard(
                        icon = Icons.Rounded.Search,
                        title = stringResource(R.string.notes_no_results_title),
                        hint = stringResource(R.string.notes_no_results_hint)
                    )
                }
            } else {
                if (canReorder) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Text(
                            text = stringResource(R.string.notes_reorder_hint),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 4.dp)
                        )
                    }
                }
                items(displayedNotes, key = { it.id }) { note ->
                    val isDragging = draggingNoteId == note.id
                    val dragModifier = if (canReorder) {
                        Modifier.pointerInput(note.id, canReorder) {
                            detectDragGesturesAfterLongPress(
                                onDragStart = {
                                    draggingNoteId = note.id
                                    dragOffset = Offset.Zero
                                    dragPreviewOrder = latestVisibleNotes
                                    dragTracker.moved = false
                                    dragTracker.dx = 0f
                                    dragTracker.dy = 0f
                                    dragTracker.menuShown = false
                                    dragTracker.menuJob?.cancel()
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    // Keep the finger still after the long press: open the menu
                                    // immediately, without waiting for the finger to be lifted.
                                    dragTracker.menuJob = scope.launch {
                                        delay(NOTE_LONG_PRESS_MENU_DELAY_MS)
                                        if (draggingNoteId == note.id && !dragTracker.moved) {
                                            dragTracker.menuShown = true
                                            draggingNoteId = null
                                            dragOffset = Offset.Zero
                                            dragPreviewOrder = null
                                            actionsTarget = note
                                        }
                                    }
                                },
                                onDrag = { change, dragAmount ->
                                    if (dragTracker.menuShown) return@detectDragGesturesAfterLongPress
                                    dragTracker.menuJob?.cancel()
                                    change.consume()
                                    if (draggingNoteId == note.id) {
                                        dragTracker.dx += dragAmount.x
                                        dragTracker.dy += dragAmount.y
                                        if (kotlin.math.hypot(dragTracker.dx, dragTracker.dy) > dragMoveThresholdPx) {
                                            dragTracker.moved = true
                                        }
                                        dragOffset += dragAmount
                                        val current = dragPreviewOrder ?: return@detectDragGesturesAfterLongPress
                                        val bounds = noteBounds[note.id]
                                            ?: return@detectDragGesturesAfterLongPress
                                        val center = bounds.center + dragOffset
                                        val hit = current.firstOrNull { other ->
                                            other.id != note.id &&
                                                noteBounds[other.id]?.contains(center) == true
                                        }
                                        if (hit != null) {
                                            val from = current.indexOfFirst { it.id == note.id }
                                            val to = current.indexOfFirst { it.id == hit.id }
                                            if (from >= 0 && to >= 0) {
                                                dragTracker.moved = true
                                                dragPreviewOrder = current.toMutableList().apply {
                                                    add(to, removeAt(from))
                                                }
                                                dragOffset = Offset.Zero
                                            }
                                        }
                                    }
                                },
                                onDragEnd = {
                                    dragTracker.menuJob?.cancel()
                                    if (draggingNoteId == note.id) {
                                        val reordered = dragPreviewOrder
                                        val moved = dragTracker.moved
                                        draggingNoteId = null
                                        dragOffset = Offset.Zero
                                        dragPreviewOrder = null
                                        if (reordered != null &&
                                            reordered.map { it.id } != latestVisibleNotes.map { it.id }
                                        ) {
                                            onReorderNotes(reordered)
                                        } else if (!moved) {
                                            // Released before the still-finger menu timer fired.
                                            actionsTarget = note
                                        }
                                    }
                                    dragTracker.menuShown = false
                                },
                                onDragCancel = {
                                    dragTracker.menuJob?.cancel()
                                    if (draggingNoteId == note.id) {
                                        draggingNoteId = null
                                        dragOffset = Offset.Zero
                                        dragPreviewOrder = null
                                    }
                                    dragTracker.menuShown = false
                                }
                            )
                        }
                    } else Modifier
                    val cardModifier = Modifier
                        .testTag("note_card_${note.id}")
                        .onGloballyPositioned { noteBounds[note.id] = it.boundsInRoot() }
                        .zIndex(if (isDragging) 1f else 0f)
                        .graphicsLayer {
                            if (isDragging) {
                                translationX = dragOffset.x
                                translationY = dragOffset.y
                                scaleX = 1.03f
                                scaleY = 1.03f
                            }
                        }
                        .then(dragModifier)
                    CompositionLocalProvider(LocalViewConfiguration provides quickNoteViewConfiguration) {
                        NoteCard(
                            note = note,
                            pinned = note.id in state.pinnedIds,
                            members = sharedMembers[note.id].orEmpty(),
                            selectionMode = selectionMode,
                            selected = note.id in selectedNoteIds,
                            loadAttachment = loadAttachment,
                            onOpen = { editingNote = note },
                            onToggleSelect = {
                                selectedNoteIds = if (note.id in selectedNoteIds) {
                                    selectedNoteIds - note.id
                                } else {
                                    selectedNoteIds + note.id
                                }
                            },
                            onOpenActions = { actionsTarget = note },
                            onLongPress = if (!canReorder && !selectionMode) {
                                { actionsTarget = note }
                            } else {
                                null
                            },
                            onOpenParticipants = if (note.isShared) {
                                { participantsNote = note }
                            } else null,
                            modifier = cardModifier
                        )
                    }
                }
            }
        }
        }
    }

    if (showEditorForNew) {
        NoteEditorSheet(
            initial = null,
            serverNote = null,
            attachments = emptyList(),
            loadAttachment = loadAttachment,
            onDismiss = { showEditorForNew = false },
            onSave = { title, body, colorKey, drafts, _ ->
                onCreate(title, body, colorKey, drafts)
                showEditorForNew = false
            }
        )
    }

    editingNote?.let { editing ->
        val serverNote = state.notes.firstOrNull { it.id == editing.id }
        if (serverNote == null) {
            LaunchedEffect(editing.id) { editingNote = null }
        } else {
            NoteEditorSheet(
                initial = editing,
                serverNote = serverNote,
                attachments = serverNote.attachments,
                loadAttachment = loadAttachment,
                onDismiss = { editingNote = null },
                onDelete = {
                    editingNote = null
                    if (serverNote.isShared) deletingShared = serverNote else onDelete(serverNote)
                },
                onSave = { title, body, colorKey, drafts, removedIds ->
                    onSaveEdit(serverNote, title, body, colorKey, drafts, removedIds)
                    editingNote = null
                }
            )
        }
    }

    actionsTarget?.let { note ->
        val pinned = note.id in state.pinnedIds
        ContextActionsSheet(
            title = note.title.ifBlank { stringResource(R.string.notes_untitled) },
            subtitle = note.updatedAt?.toDate()?.time?.let { DateFormatting.formatDateTime(it) }.orEmpty(),
            icon = Icons.AutoMirrored.Rounded.StickyNote2,
            actions = buildList {
                add(
                    ContextAction(
                        icon = Icons.Rounded.PushPin,
                        label = stringResource(if (pinned) R.string.notes_unpin else R.string.notes_pin)
                    ) { onTogglePin(note.id) }
                )
                add(ContextAction(Icons.Rounded.Edit, stringResource(R.string.notes_edit)) { editingNote = note })
                add(ContextAction(Icons.Rounded.Share, stringResource(R.string.share_title)) { shareOptionsNote = note })
                if (note.ownerUid == currentUserId && note.isShared) {
                    add(ContextAction(Icons.Rounded.Group, stringResource(R.string.participants_manage)) {
                        participantsNote = note
                    })
                }
                add(
                    ContextAction(
                        icon = Icons.Rounded.DeleteOutline,
                        label = if (note.isShared && note.ownerUid != currentUserId) {
                            stringResource(R.string.share_leave)
                        } else {
                            stringResource(R.string.action_delete)
                        },
                        destructive = true
                    ) {
                        when {
                            note.isShared && note.ownerUid != currentUserId -> leavingNote = note
                            note.isShared -> deletingShared = note
                            else -> onDelete(note)
                        }
                    }
                )
            },
            onDismiss = { actionsTarget = null }
        )
    }

    participantsNote?.let { note ->
        ParticipantsSheet(
            title = note.title.ifBlank { stringResource(R.string.notes_untitled) },
            members = sharedMembers[note.id].orEmpty(),
            ownerUid = note.ownerUid,
            canManage = note.ownerUid == currentUserId,
            onRemove = { member ->
                onRemoveMember(note, member.uid)
                if (note.memberUids.size <= 2) participantsNote = null
            },
            onDismiss = { participantsNote = null },
            onLeave = if (note.ownerUid != currentUserId) {
                {
                    participantsNote = null
                    leavingNote = note
                }
            } else null
        )
    }

    leavingNote?.let { note ->
        AlertDialog(
            onDismissRequest = { leavingNote = null },
            title = { Text(stringResource(R.string.share_leave_title)) },
            text = { Text(stringResource(R.string.share_leave_message)) },
            confirmButton = {
                TextButton(onClick = {
                    onLeaveNote(note)
                    leavingNote = null
                }) {
                    Text(stringResource(R.string.share_leave), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { leavingNote = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    if (showSharePicker) {
        NoteSharePickerSheet(
            notes = state.notes.sortedByDescending { it.updatedAt?.seconds ?: 0L },
            onDismiss = { showSharePicker = false },
            onSelect = { note ->
                showSharePicker = false
                shareOptionsNote = note
            }
        )
    }

    shareOptionsNote?.let { note ->
        ShareOptionsSheet(
            onDismiss = { shareOptionsNote = null },
            onShareLink = { onShareExternal(note) },
            onShareText = { onShareAsText(note) }
        )
    }

    if (showSelectionShareOptions) {
        ShareOptionsSheet(
            onDismiss = { showSelectionShareOptions = false },
            onShareLink = {
                val selected = state.notes.filter { it.id in selectedNoteIds }
                selectionMode = false
                selectedNoteIds = emptySet()
                onShareSelected(selected, true)
            },
            onShareText = {
                val selected = state.notes.filter { it.id in selectedNoteIds }
                selectionMode = false
                selectedNoteIds = emptySet()
                onShareSelected(selected, false)
            }
        )
    }

    if (showMultiDeleteConfirm) {
        val count = selectedNoteIds.size
        AlertDialog(
            onDismissRequest = { showMultiDeleteConfirm = false },
            title = { Text(stringResource(R.string.notes_delete_selected_title, count)) },
            text = { Text(stringResource(R.string.notes_delete_selected_message)) },
            confirmButton = {
                TextButton(onClick = {
                    val toDelete = state.notes.filter { it.id in selectedNoteIds }
                    showMultiDeleteConfirm = false
                    selectionMode = false
                    selectedNoteIds = emptySet()
                    toDelete.forEach { onDelete(it) }
                }) {
                    Text(stringResource(R.string.action_delete), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showMultiDeleteConfirm = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    deletingShared?.let { note ->
        AlertDialog(
            onDismissRequest = { deletingShared = null },
            title = { Text(stringResource(R.string.notes_delete_shared_title)) },
            text = { Text(stringResource(R.string.notes_delete_shared_message)) },
            confirmButton = {
                TextButton(onClick = {
                    onDelete(note)
                    deletingShared = null
                }) {
                    Text(stringResource(R.string.action_delete), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingShared = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}

@Composable
private fun NoteSharePickerSheet(
    notes: List<Note>,
    onDismiss: () -> Unit,
    onSelect: (Note) -> Unit
) {
    FormPopup(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.notes_share_pick),
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.action_close))
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            notes.forEach { note ->
                Surface(
                    onClick = { onSelect(note) },
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (note.isShared) Icons.Rounded.Group else Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = note.title.ifBlank { stringResource(R.string.notes_untitled) },
                                style = MaterialTheme.typography.bodyLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = stringResource(
                                    if (note.isShared) R.string.notes_filter_shared
                                    else R.string.notes_filter_private
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NoteCard(
    note: Note,
    pinned: Boolean,
    members: List<SharedMember>,
    selectionMode: Boolean,
    selected: Boolean,
    loadAttachment: suspend (String, String) -> ByteArray?,
    onOpen: () -> Unit,
    onToggleSelect: () -> Unit,
    onOpenActions: () -> Unit,
    onLongPress: (() -> Unit)? = null,
    onOpenParticipants: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val accent = LocalDispensaAccent.current
    val baseContainer = if (pinned) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
            .compositeOver(MaterialTheme.colorScheme.surfaceContainerLow)
    } else {
        MaterialTheme.colorScheme.surfaceContainerLow
    }
    val borderColor by animateColorAsState(
        targetValue = when {
            selected -> accent
            pinned -> accent.copy(alpha = 0.35f)
            else -> MaterialTheme.colorScheme.outlineVariant
        },
        animationSpec = tween(150),
        label = "note_border"
    )
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = ContainerColors.colorFor(note.colorKey, baseContainer)
        ),
        border = BorderStroke(if (selected) 2.dp else 1.dp, borderColor),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 140.dp)
            .then(
                if (onLongPress != null) {
                    Modifier.combinedClickable(
                        onClick = { if (selectionMode) onToggleSelect() else onOpen() },
                        onLongClick = onLongPress
                    )
                } else {
                    Modifier.clickable { if (selectionMode) onToggleSelect() else onOpen() }
                }
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Row(verticalAlignment = Alignment.Top) {
                Text(
                    text = note.title.ifBlank { stringResource(R.string.notes_untitled) },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (note.title.isBlank()) MaterialTheme.colorScheme.onSurfaceVariant
                    else MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (selectionMode) {
                    val badgeFill by animateColorAsState(
                        targetValue = if (selected) accent else Color.Transparent,
                        animationSpec = tween(140),
                        label = "note_select_fill"
                    )
                    val badgeStroke by animateColorAsState(
                        targetValue = if (selected) accent else MaterialTheme.colorScheme.outline,
                        animationSpec = tween(140),
                        label = "note_select_stroke"
                    )
                    Box(
                        modifier = Modifier
                            .padding(4.dp)
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(badgeFill)
                            .border(1.5.dp, badgeStroke, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        if (selected) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = stringResource(R.string.lists_deselect),
                                tint = LocalOnDispensaAccent.current,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                } else {
                    IconButton(onClick = onOpenActions, modifier = Modifier.size(32.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = stringResource(R.string.notes_actions),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
            if (note.body.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = note.body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 5,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (note.attachments.isNotEmpty()) {
                val visibleAttachments = note.attachments.take(3)
                val hasMore = note.attachments.size > 3
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(78.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    visibleAttachments.forEachIndexed { index, meta ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(12.dp))
                        ) {
                            if (meta.isImage) {
                                NoteImagePreview(
                                    noteId = note.id,
                                    meta = meta,
                                    loadAttachment = loadAttachment,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                NoteFileTile(
                                    name = meta.name,
                                    mime = meta.mime,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            if (hasMore && index == visibleAttachments.lastIndex) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(4.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color.Black.copy(alpha = 0.6f))
                                        .padding(horizontal = 5.dp, vertical = 1.dp)
                                ) {
                                    Text(
                                        text = "…",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = note.updatedAt?.toDate()?.time?.let { DateFormatting.formatDateTime(it) }.orEmpty(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (note.attachments.isNotEmpty()) {
                    Icon(
                        imageVector = Icons.Rounded.AttachFile,
                        contentDescription = stringResource(R.string.attachment_title),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(2.dp))
                    Text(
                        text = note.attachments.size.toString(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                }
                if (pinned) {
                    Icon(
                        imageVector = Icons.Rounded.PushPin,
                        contentDescription = stringResource(R.string.notes_pin_short),
                        tint = accent,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                }
                if (note.isShared && members.isNotEmpty()) {
                    MemberAvatarStack(
                        members = members,
                        avatarSize = 20.dp,
                        modifier = if (onOpenParticipants != null && !selectionMode) {
                            Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable(onClick = onOpenParticipants)
                                .padding(2.dp)
                        } else {
                            Modifier
                        }
                    )
                } else {
                    Icon(
                        imageVector = if (note.isShared) Icons.Rounded.Group else Icons.Rounded.Lock,
                        contentDescription = if (note.isShared) {
                            stringResource(R.string.notes_filter_shared)
                        } else {
                            stringResource(R.string.notes_filter_private)
                        },
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }
    }
}

private fun sameVersion(a: Timestamp?, b: Timestamp?): Boolean =
    a?.seconds == b?.seconds && a?.nanoseconds == b?.nanoseconds

private class ImagePreviewData(val name: String, val bytes: ByteArray)

@Composable
private fun NoteFileTile(
    name: String,
    mime: String,
    modifier: Modifier = Modifier
) {
    val label = remember(name, mime) {
        val extension = name.substringAfterLast('.', "").uppercase().take(4)
        when {
            extension.isNotBlank() -> extension
            mime.startsWith("image/", ignoreCase = true) -> "IMG"
            else -> "FILE"
        }
    }
    Box(
        modifier = modifier.background(MaterialTheme.colorScheme.surfaceContainerHighest),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(2.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Description,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun NoteImagePreview(
    noteId: String,
    meta: NoteAttachmentMeta,
    loadAttachment: suspend (String, String) -> ByteArray?,
    modifier: Modifier = Modifier,
    maxDimension: Int = 512
) {
    // Prefer the thumbnail embedded in the encrypted note metadata: cards and editor
    // tiles render instantly without an extra Firestore read. Legacy notes with a tiny
    // low-resolution thumbnail (or no thumbnail) fall back to the stored full content.
    val thumbBitmap = remember(meta.id, meta.thumbBase64) {
        meta.thumbnailBytes()?.let { NoteAttachmentPicker.decodeBitmap(it, maxDimension) }
            ?.takeIf { maxOf(it.width, it.height) >= 240 }
    }
    val bitmap by produceState<Bitmap?>(initialValue = thumbBitmap, noteId, meta.id, meta.thumbBase64) {
        if (value != null) return@produceState
        value = withContext(Dispatchers.IO) {
            loadAttachment(noteId, meta.id)?.let { NoteAttachmentPicker.decodeBitmap(it, maxDimension) }
        }
    }
    Box(
        modifier = modifier.background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
        contentAlignment = Alignment.Center
    ) {
        val bmp = bitmap
        if (bmp != null) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = meta.name.ifBlank { stringResource(R.string.attachment_title) },
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.AddPhotoAlternate,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

private fun formatAttachmentSize(bytes: Long): String = when {
    bytes >= 1024L * 1024L -> String.format(java.util.Locale.US, "%.1f MB", bytes / (1024f * 1024f))
    bytes >= 1024L -> String.format(java.util.Locale.US, "%.0f KB", bytes / 1024f)
    else -> "$bytes B"
}

@Composable
private fun AttachmentRemoveBadge(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(24.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surface)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.Close,
            contentDescription = stringResource(R.string.attachment_remove),
            tint = MaterialTheme.colorScheme.error,
            modifier = Modifier.size(15.dp)
        )
    }
}

@Composable
private fun AttachmentFileChip(
    name: String,
    sizeBytes: Long,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        modifier = modifier.fillMaxSize()
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 10.dp, end = 20.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.AttachFile,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Column(modifier = Modifier.weight(1f, fill = false)) {
                Text(
                    text = name,
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = formatAttachmentSize(sizeBytes),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun NoteEditorSheet(
    initial: Note?,
    serverNote: Note?,
    attachments: List<NoteAttachmentMeta>,
    loadAttachment: suspend (String, String) -> ByteArray?,
    onDismiss: () -> Unit,
    onDelete: (() -> Unit)? = null,
    onSave: (String, String, String, List<AttachmentDraft>, Set<String>) -> Unit
) {
    var title by remember(initial?.id) { mutableStateOf(initial?.title.orEmpty()) }
    var body by remember(initial?.id) { mutableStateOf(initial?.body.orEmpty()) }
    var colorKey by remember(initial?.id) { mutableStateOf(initial?.colorKey.orEmpty()) }
    var baseVersion by remember(initial?.id) { mutableStateOf(initial?.updatedAt) }
    var pendingDrafts by remember(initial?.id) { mutableStateOf<List<AttachmentDraft>>(emptyList()) }
    var removedIds by remember(initial?.id) { mutableStateOf<Set<String>>(emptySet()) }
    var viewingImage by remember { mutableStateOf<ImagePreviewData?>(null) }
    var pickError by remember { mutableStateOf<String?>(null) }
    var readingPicked by remember { mutableStateOf(false) }
    var showDiscardConfirm by remember { mutableStateOf(false) }
    var showConflict by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val limitErrorText = stringResource(R.string.error_attachment_limit)
    val readErrorText = stringResource(R.string.error_attachment_read)

    val visibleSaved = attachments.filterNot { it.id in removedIds }
    val totalCount = visibleSaved.size + pendingDrafts.size
    val canAddMore = totalCount < MAX_NOTE_ATTACHMENTS

    fun ingest(uris: List<Uri>) {
        if (uris.isEmpty() || readingPicked) return
        val remaining = MAX_NOTE_ATTACHMENTS - (attachments.size - removedIds.size + pendingDrafts.size)
        if (remaining <= 0) {
            pickError = limitErrorText
            return
        }
        val toRead = uris.take(remaining)
        val overflow = uris.size > remaining
        pickError = null
        readingPicked = true
        scope.launch {
            val results = withContext(Dispatchers.IO) {
                toRead.map { uri -> NoteAttachmentPicker.load(context, uri) }
            }
            val loaded = results.mapNotNull { it.getOrNull() }
            val firstError = results.firstNotNullOfOrNull { it.exceptionOrNull() }
            pendingDrafts = pendingDrafts + loaded
            pickError = when {
                overflow -> limitErrorText
                firstError != null -> firstError.message ?: readErrorText
                else -> null
            }
            readingPicked = false
        }
    }

    val imagePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(MAX_NOTE_ATTACHMENTS)
    ) { uris -> ingest(uris) }
    val filePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments()
    ) { uris -> ingest(uris) }

    fun openSaved(attachment: NoteAttachmentMeta) {
        val noteId = initial?.id ?: return
        scope.launch {
            val bytes = withContext(Dispatchers.IO) { loadAttachment(noteId, attachment.id) }
            if (bytes == null) {
                pickError = readErrorText
            } else if (attachment.isImage) {
                viewingImage = ImagePreviewData(attachment.name, bytes)
            } else {
                NoteAttachmentOpener.open(context, attachment.id, attachment.name, attachment.mime, bytes)
            }
        }
    }

    val dirty = title != initial?.title.orEmpty() ||
        body != initial?.body.orEmpty() ||
        pendingDrafts.isNotEmpty() ||
        removedIds.isNotEmpty()
    val serverChanged = initial != null &&
        serverNote != null &&
        !sameVersion(baseVersion, serverNote.updatedAt) &&
        (serverNote.title != title || serverNote.body != body)

    fun requestClose() {
        if (dirty) showDiscardConfirm = true else onDismiss()
    }

    fun requestSave() {
        if (serverChanged && dirty) showConflict = true
        else onSave(title.trim(), body, colorKey, pendingDrafts, removedIds)
    }

    FormPopup(onDismissRequest = { requestClose() }, heightFraction = 0.92f) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 20.dp)
                .padding(bottom = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.StickyNote2,
                        contentDescription = null,
                        tint = LocalDispensaAccent.current,
                        modifier = Modifier.size(26.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = if (initial == null) stringResource(R.string.notes_new) else stringResource(R.string.notes_edit),
                        style = MaterialTheme.typography.headlineSmall
                    )
                }
                IconButton(onClick = { requestClose() }) {
                    Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.action_close))
                }
            }
            if (serverChanged) {
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.notes_conflict_title),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = {
                            title = serverNote.title
                            body = serverNote.body
                            baseVersion = serverNote.updatedAt
                        }) {
                            Text(stringResource(R.string.notes_conflict_reload), fontSize = 12.sp)
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = title,
                onValueChange = { title = it.take(120) },
                label = { Text(stringResource(R.string.notes_title_label)) },
                singleLine = true,
                keyboardOptions = SentenceCaseKeyboardOptions,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = body,
                onValueChange = { body = it.take(20_000) },
                label = { Text(stringResource(R.string.notes_body_label)) },
                keyboardOptions = SentenceCaseKeyboardOptions,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.attachment_title),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                if (readingPicked) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(6.dp))
                }
                OutlinedButton(
                    onClick = {
                        imagePicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    enabled = canAddMore && !readingPicked,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                    modifier = Modifier.height(34.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AddPhotoAlternate,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(R.string.attachment_add_image), fontSize = 12.sp)
                }
                Spacer(modifier = Modifier.width(6.dp))
                OutlinedButton(
                    onClick = { filePicker.launch(arrayOf("*/*")) },
                    enabled = canAddMore && !readingPicked,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                    modifier = Modifier.height(34.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AttachFile,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(R.string.attachment_add_file), fontSize = 12.sp)
                }
            }
            pickError?.let { message ->
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = message,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
            if (totalCount > 0) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    visibleSaved.forEach { attachment ->
                        val isImage = attachment.isImage
                        Box(
                            modifier = if (isImage) Modifier.size(64.dp)
                            else Modifier.width(150.dp).height(64.dp)
                        ) {
                            if (isImage) {
                                NoteImagePreview(
                                    noteId = initial?.id.orEmpty(),
                                    meta = NoteAttachmentMeta(
                                        id = attachment.id,
                                        name = attachment.name,
                                        mime = attachment.mime,
                                        sizeBytes = attachment.sizeBytes
                                    ),
                                    loadAttachment = loadAttachment,
                                    maxDimension = 256,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { openSaved(attachment) }
                                )
                            } else {
                                AttachmentFileChip(
                                    name = attachment.name,
                                    sizeBytes = attachment.sizeBytes,
                                    onClick = { openSaved(attachment) },
                                    modifier = Modifier.clip(RoundedCornerShape(12.dp))
                                )
                            }
                            AttachmentRemoveBadge(
                                onClick = { removedIds = removedIds + attachment.id },
                                modifier = Modifier.align(Alignment.TopEnd)
                            )
                        }
                    }
                    pendingDrafts.forEachIndexed { index, draft ->
                        val draftIsImage = draft.mime.startsWith("image/", ignoreCase = true)
                        Box(
                            modifier = if (draftIsImage) Modifier.size(64.dp)
                            else Modifier.width(150.dp).height(64.dp)
                        ) {
                            val draftImage = remember(draft) {
                                if (!draftIsImage) return@remember null
                                val thumb = draft.thumbnailBase64?.let { encoded ->
                                    runCatching { Base64.decode(encoded, Base64.DEFAULT) }.getOrNull()
                                }
                                NoteAttachmentPicker.decodeBitmap(thumb ?: draft.bytes, 256)
                            }
                            if (draftImage != null) {
                                Image(
                                    bitmap = draftImage.asImageBitmap(),
                                    contentDescription = draft.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            viewingImage = ImagePreviewData(draft.name, draft.bytes)
                                        }
                                )
                            } else {
                                AttachmentFileChip(
                                    name = draft.name,
                                    sizeBytes = draft.bytes.size.toLong(),
                                    onClick = {
                                        if (draftIsImage) {
                                            viewingImage = ImagePreviewData(draft.name, draft.bytes)
                                        } else {
                                            NoteAttachmentOpener.open(
                                                context,
                                                "draft_$index",
                                                draft.name,
                                                draft.mime,
                                                draft.bytes
                                            )
                                        }
                                    },
                                    modifier = Modifier.clip(RoundedCornerShape(12.dp))
                                )
                            }
                            AttachmentRemoveBadge(
                                onClick = {
                                    pendingDrafts = pendingDrafts.toMutableList().also { it.removeAt(index) }
                                },
                                modifier = Modifier.align(Alignment.TopEnd)
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            ContainerColorPicker(
                selectedKey = colorKey,
                onSelect = { colorKey = it }
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (onDelete != null) {
                    Button(
                        onClick = onDelete,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.height(50.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.action_delete))
                    }
                }
                Button(
                    onClick = { requestSave() },
                    enabled = (title.isNotBlank() || body.isNotBlank() || totalCount > 0) && dirty,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = LocalDispensaAccent.current,
                        contentColor = LocalOnDispensaAccent.current
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                ) {
                    Text(stringResource(R.string.action_save))
                }
            }
        }
    }

    viewingImage?.let { preview ->
        val bitmap = remember(preview) { NoteAttachmentPicker.decodeBitmap(preview.bytes, 2048) }
        AlertDialog(
            onDismissRequest = { viewingImage = null },
            title = {
                Text(
                    text = preview.name,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            text = {
                if (bitmap != null) {
                    Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = preview.name,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 480.dp)
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { viewingImage = null }) {
                    Text(stringResource(R.string.action_close))
                }
            }
        )
    }

    if (showDiscardConfirm) {
        AlertDialog(
            onDismissRequest = { showDiscardConfirm = false },
            title = { Text(stringResource(R.string.notes_discard_title)) },
            text = { Text(stringResource(R.string.notes_discard_message)) },
            confirmButton = {
                TextButton(onClick = {
                    showDiscardConfirm = false
                    onDismiss()
                }) {
                    Text(stringResource(R.string.notes_discard), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDiscardConfirm = false }) {
                    Text(stringResource(R.string.notes_keep_editing))
                }
            }
        )
    }

    if (showConflict) {
        AlertDialog(
            onDismissRequest = { showConflict = false },
            title = { Text(stringResource(R.string.notes_conflict_title)) },
            text = { Text(stringResource(R.string.notes_conflict_message)) },
            confirmButton = {
                TextButton(onClick = {
                    showConflict = false
                    onSave(title.trim(), body, colorKey, pendingDrafts, removedIds)
                }) {
                    Text(stringResource(R.string.notes_conflict_overwrite), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    showConflict = false
                    serverNote?.let {
                        title = it.title
                        body = it.body
                        baseVersion = it.updatedAt
                    }
                }) {
                    Text(stringResource(R.string.notes_conflict_reload))
                }
            }
        )
    }
}

@Composable
private fun NotesSelectionBar(
    selectedCount: Int,
    allVisibleSelected: Boolean,
    onClose: () -> Unit,
    onToggleSelectAll: () -> Unit,
    onEdit: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 2.dp,
        tonalElevation = 0.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("notes_selection_bar")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onClose,
                modifier = Modifier.testTag("notes_selection_close")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.action_close)
                )
            }
            Text(
                text = stringResource(R.string.notes_selected_count, selectedCount),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 4.dp)
            )
            IconButton(
                onClick = onToggleSelectAll,
                enabled = selectedCount > 0 || !allVisibleSelected,
                modifier = Modifier.testTag("notes_select_all_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.SelectAll,
                    contentDescription = stringResource(
                        if (allVisibleSelected) R.string.lists_deselect else R.string.notes_select_all
                    )
                )
            }
            IconButton(
                onClick = onEdit,
                enabled = selectedCount == 1,
                modifier = Modifier.testTag("notes_selection_edit")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = stringResource(R.string.action_edit)
                )
            }
            IconButton(
                onClick = onShare,
                enabled = selectedCount > 0,
                modifier = Modifier.testTag("notes_selection_share")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Share,
                    contentDescription = stringResource(R.string.share_title)
                )
            }
            IconButton(
                onClick = onDelete,
                enabled = selectedCount > 0,
                modifier = Modifier.testTag("notes_selection_delete")
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = stringResource(R.string.action_delete),
                    tint = if (selectedCount > 0) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }
        }
    }
}

@Composable
private fun NotesErrorCard(message: String, onRetry: () -> Unit) {
    ErrorStateCard(message = message, onRetry = onRetry)
}

@Composable
private fun NotesMessageCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    hint: String
) {
    StateCard(icon = icon, title = title, hint = hint)
}

@Composable
private fun NotesEmptyCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    hint: String
) {
    StateCard(icon = icon, title = title, hint = hint)
}
