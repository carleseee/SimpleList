package com.carlese.simplelist.app.ui.screens

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckBoxOutlineBlank
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.automirrored.rounded.Notes
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Snooze
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.draw.clip
import androidx.compose.ui.zIndex
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.carlese.simplelist.app.R
import com.carlese.simplelist.app.data.model.TodoList
import com.carlese.simplelist.app.data.model.SharedMember
import com.carlese.simplelist.app.data.model.TodoStep
import com.carlese.simplelist.app.data.model.TodoTask
import com.carlese.simplelist.app.ui.components.ContainerColorPicker
import com.carlese.simplelist.app.ui.components.DispensaFilterChip
import com.carlese.simplelist.app.ui.components.ErrorStateCard
import com.carlese.simplelist.app.ui.components.FormPopup
import com.carlese.simplelist.app.ui.components.ListIconPicker
import com.carlese.simplelist.app.ui.components.ListIcons
import com.carlese.simplelist.app.ui.components.SelectionBar
import com.carlese.simplelist.app.ui.components.QuickSheet
import com.carlese.simplelist.app.ui.components.SentenceCaseKeyboardOptions
import com.carlese.simplelist.app.ui.components.ShareOptionsSheet
import com.carlese.simplelist.app.ui.components.MemberAvatarStack
import com.carlese.simplelist.app.ui.components.ParticipantsSheet
import com.carlese.simplelist.app.ui.components.StateCard
import com.carlese.simplelist.app.ui.components.SwipeActionRow
import com.carlese.simplelist.app.ui.components.TabHeaderCard
import com.carlese.simplelist.app.ui.components.TabHeaderIcon
import com.carlese.simplelist.app.ui.components.detectQuickDragGesturesAfterLongPress
import com.carlese.simplelist.app.ui.theme.ContainerColors
import com.carlese.simplelist.app.ui.theme.FreshGreen
import com.carlese.simplelist.app.ui.theme.LocalDispensaAccent
import com.carlese.simplelist.app.ui.theme.LocalOnDispensaAccent
import com.carlese.simplelist.app.ui.viewmodel.TodosUiState
import com.carlese.simplelist.app.util.DateFormatting
import com.carlese.simplelist.app.util.TodoFilter
import com.carlese.simplelist.app.util.TodoLogic
import com.carlese.simplelist.app.util.todoTaskOrder
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

private enum class TodoViewMode { LIST, CALENDAR }

@Composable
fun TodosTab(
    state: TodosUiState,
    currentUserId: String,
    defaultReminderHour: Int,
    defaultReminderMinute: Int,
    onSelectList: (String) -> Unit,
    onCreateList: (String, Int, String, String) -> Unit,
    onRenameList: (TodoList, String, String, String) -> Unit,
    onReorderLists: (List<TodoList>) -> Unit,
    onDeleteList: (TodoList, TodoList?, Boolean) -> Unit,
    onLeaveList: (TodoList) -> Unit,
    onRemoveMember: (TodoList, String) -> Unit = { _, _ -> },
    onAddTask: (TodoTask) -> Unit,
    onUpdateTask: (TodoTask) -> Unit,
    onToggleTask: (TodoTask) -> Unit,
    onToggleTaskStep: (TodoTask, String) -> Unit = { _, _ -> },
    onDeleteTask: (TodoTask) -> Unit,
    onDeleteTasks: (List<TodoTask>) -> Unit,
    onMoveTasks: (List<TodoTask>, String) -> Unit,
    onReorderTasks: (List<TodoTask>) -> Unit,
    onShareExternal: (TodoList) -> Unit,
    onShareAsText: (TodoList) -> Unit,
    onShareSelected: (List<TodoList>, Boolean) -> Unit = { _, _ -> },
    onDeleteSelected: (List<TodoList>) -> Unit = {},
    sharedMembers: Map<String, List<SharedMember>> = emptyMap(),
    onMoveTaskToTomorrow: (TodoTask) -> Unit = {},
    onSnoozeTask: (TodoTask, Long) -> Unit = { _, _ -> },
    onRetry: () -> Unit,
    addRequestToken: Int = 0,
    onAddRequestConsumed: () -> Unit = {},
    listsRequestToken: Int = 0,
    onListsRequestConsumed: () -> Unit = {},
    onTitleClick: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val activeListId = state.activeTodoListId
    val activeList = state.activeTodoList
    val isLocked = activeList != null && activeList.name.isBlank()

    val nowMillis = System.currentTimeMillis()
    val todayEpochDay = TodoLogic.todayEpochDay(nowMillis)
    var filter by remember { mutableStateOf(TodoFilter.ALL) }
    var viewMode by remember { mutableStateOf(TodoViewMode.LIST) }
    var calendarMonth by remember { mutableStateOf(YearMonth.now()) }
    var selectedDay by remember { mutableLongStateOf(todayEpochDay) }
    var showTaskSheet by remember { mutableStateOf(false) }
    var editingTask by remember { mutableStateOf<TodoTask?>(null) }
    var nameSheetList by remember { mutableStateOf<TodoList?>(null) }
    var showNameSheet by remember { mutableStateOf(false) }
    var deletingList by remember { mutableStateOf<TodoList?>(null) }
    var leavingList by remember { mutableStateOf<TodoList?>(null) }
    var movingTasks by remember { mutableStateOf<List<TodoTask>?>(null) }
    var actionsTarget by remember { mutableStateOf<TodoTask?>(null) }
    var snoozeTarget by remember { mutableStateOf<TodoTask?>(null) }
    var selectionMode by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var showBulkDeleteConfirm by remember { mutableStateOf(false) }
    var expandedTaskIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    // Multi-selection of the to-do lists themselves (share/delete several lists at once).
    var listSelectionMode by remember { mutableStateOf(false) }
    var selectedListIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var showDeleteListsConfirm by remember { mutableStateOf(false) }
    var shareOptionsList by remember { mutableStateOf<TodoList?>(null) }
    var showSelectionShareOptions by remember { mutableStateOf(false) }
    var todoListActionsTarget by remember { mutableStateOf<TodoList?>(null) }
    var participantsList by remember { mutableStateOf<TodoList?>(null) }
    var showListMenu by remember { mutableStateOf(false) }

    LaunchedEffect(addRequestToken) {
        if (addRequestToken > 0) {
            if (state.activeTodoList != null) {
                showTaskSheet = true
            } else {
                nameSheetList = null
                showNameSheet = true
            }
            onAddRequestConsumed()
        }
    }
    LaunchedEffect(listsRequestToken) {
        if (listsRequestToken > 0) {
            if (state.todoLists.isNotEmpty()) {
                listSelectionMode = true
                selectedListIds = emptySet()
                selectionMode = false
                selectedIds = emptySet()
            }
            onListsRequestConsumed()
        }
    }

    // Chip reorder
    var draggingListId by remember { mutableStateOf<String?>(null) }
    var dragOffsetX by remember { mutableFloatStateOf(0f) }
    var dragPreviewOrder by remember { mutableStateOf<List<TodoList>?>(null) }
    var pendingOrderIds by remember { mutableStateOf<List<String>?>(null) }
    val chipWidths = remember { mutableStateMapOf<String, Int>() }
    val chipSpacingPx = with(LocalDensity.current) { 8.dp.toPx() }
    val chipsScroll = rememberScrollState()
    val haptics = LocalHapticFeedback.current
    val displayedLists = dragPreviewOrder ?: state.todoLists
    val latestLists by rememberUpdatedState(state.todoLists)

    LaunchedEffect(state.todoLists, pendingOrderIds) {
        val pending = pendingOrderIds ?: return@LaunchedEffect
        if (state.todoLists.map { it.id } == pending) {
            dragPreviewOrder = null
            pendingOrderIds = null
        }
    }
    LaunchedEffect(pendingOrderIds) {
        if (pendingOrderIds == null) return@LaunchedEffect
        delay(2500)
        if (pendingOrderIds != null) {
            dragPreviewOrder = null
            pendingOrderIds = null
        }
    }

    val filtered = state.tasks.filter { TodoLogic.matches(it, filter, nowMillis) }
    val activeTasks = filtered.filter { !it.completed }
    val doneTasks = if (filter == TodoFilter.ALL) filtered.filter { it.completed } else emptyList()
    val allActive = state.tasks.filter { !it.completed }
    val allDone = state.tasks.filter { it.completed }
    val tasksByDay = remember(state.tasks) {
        state.tasks.filter { it.dueAtMillis != null }.groupBy { TodoLogic.dueEpochDay(it)!! }
    }

    // Task reorder (only in full list view)
    var draggingTaskId by remember { mutableStateOf<String?>(null) }
    var taskDragOffset by remember { mutableFloatStateOf(0f) }
    var taskDragPreviewOrder by remember { mutableStateOf<List<TodoTask>?>(null) }
    var pendingTaskOrderIds by remember { mutableStateOf<List<String>?>(null) }
    val taskHeights = remember { mutableStateMapOf<String, Int>() }
    val taskSpacingPx = with(LocalDensity.current) { 10.dp.toPx() }
    val latestActiveTasks by rememberUpdatedState(allActive)
    val displayedActive = taskDragPreviewOrder ?: activeTasks
    val canReorder = viewMode == TodoViewMode.LIST && filter == TodoFilter.ALL && !selectionMode

    LaunchedEffect(viewMode) {
        if (viewMode == TodoViewMode.CALENDAR) {
            selectionMode = false
            selectedIds = emptySet()
            showBulkDeleteConfirm = false
            draggingTaskId = null
            taskDragOffset = 0f
            taskDragPreviewOrder = null
            pendingTaskOrderIds = null
        }
    }

    LaunchedEffect(activeListId) {
        selectionMode = false
        selectedIds = emptySet()
        showBulkDeleteConfirm = false
        draggingTaskId = null
        taskDragOffset = 0f
        taskDragPreviewOrder = null
        pendingTaskOrderIds = null
    }
    LaunchedEffect(state.tasks) {
        val validIds = state.tasks.map { it.id }.toSet()
        if (selectionMode) selectedIds = selectedIds.intersect(validIds)
        if (expandedTaskIds.any { it !in validIds }) expandedTaskIds = expandedTaskIds.intersect(validIds)
    }
    LaunchedEffect(state.todoLists) {
        if (listSelectionMode) {
            selectedListIds = selectedListIds.intersect(state.todoLists.map { it.id }.toSet())
            if (state.todoLists.isEmpty()) {
                listSelectionMode = false
                showDeleteListsConfirm = false
                showSelectionShareOptions = false
            }
        }
    }
    BackHandler(enabled = listSelectionMode) {
        listSelectionMode = false
        selectedListIds = emptySet()
        showSelectionShareOptions = false
    }
    LaunchedEffect(state.tasks, activeListId, pendingTaskOrderIds) {
        val pending = pendingTaskOrderIds ?: return@LaunchedEffect
        if (allActive.map { it.id } == pending) {
            taskDragPreviewOrder = null
            pendingTaskOrderIds = null
        }
    }
    LaunchedEffect(pendingTaskOrderIds) {
        if (pendingTaskOrderIds == null) return@LaunchedEffect
        delay(2500)
        if (pendingTaskOrderIds != null) {
            taskDragPreviewOrder = null
            pendingTaskOrderIds = null
        }
    }

    val total = state.tasks.size
    val completed = allDone.size
    val ratio by animateFloatAsState(
        targetValue = if (total == 0) 0f else completed.toFloat() / total,
        animationSpec = tween(280),
        label = "todo_progress"
    )
    val allComplete = total > 0 && completed == total

    val toggleTaskExpand: (TodoTask) -> Unit = { task ->
        expandedTaskIds = if (task.id in expandedTaskIds) {
            expandedTaskIds - task.id
        } else {
            expandedTaskIds + task.id
        }
    }
    val resetTaskSteps: (TodoTask) -> Unit = { task ->
        onUpdateTask(task.copy(steps = task.steps.map { it.copy(done = false) }, completed = false))
    }

    if (listSelectionMode) {
        Column(modifier = Modifier.fillMaxSize()) {
            val allSelected = state.todoLists.isNotEmpty() && state.todoLists.all { it.id in selectedListIds }
            SelectionBar(
                selectedCount = selectedListIds.size,
                selectedCountLabel = stringResource(R.string.todos_selected_count, selectedListIds.size),
                allSelected = allSelected,
                toggleSelectAllDescription = stringResource(
                    if (allSelected) R.string.lists_deselect else R.string.todos_select_all
                ),
                onClose = {
                    listSelectionMode = false
                    selectedListIds = emptySet()
                },
                onToggleSelectAll = {
                    selectedListIds = if (allSelected) emptySet() else state.todoLists.map { it.id }.toSet()
                },
                onEdit = {
                    if (selectedListIds.size == 1) {
                        state.todoLists.firstOrNull { it.id in selectedListIds }?.let { list ->
                            nameSheetList = list
                            showNameSheet = true
                        }
                    }
                },
                onShare = { if (selectedListIds.isNotEmpty()) showSelectionShareOptions = true },
                onDelete = { if (selectedListIds.isNotEmpty()) showDeleteListsConfirm = true },
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp),
                testTag = "todos_selection_bar"
            )
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 100.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(state.todoLists, key = { it.id }) { list ->
                    val selected = list.id in selectedListIds
                    val accent = LocalDispensaAccent.current
                    Surface(
                        onClick = {
                            selectedListIds = if (selected) {
                                selectedListIds - list.id
                            } else {
                                selectedListIds + list.id
                            }
                        },
                        shape = RoundedCornerShape(16.dp),
                        color = if (selected) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        },
                        border = BorderStroke(
                            1.dp,
                            if (selected) accent else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("todo_list_select_row_${list.id}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(if (selected) accent else Color.Transparent)
                                    .border(
                                        1.5.dp,
                                        if (selected) accent else MaterialTheme.colorScheme.outline,
                                        CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = LocalOnDispensaAccent.current,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Icon(
                                imageVector = ListIcons.iconFor(list.iconKey, Icons.Rounded.TaskAlt),
                                contentDescription = null,
                                tint = ContainerColors.dotColorFor(
                                    list.colorKey,
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = list.name.ifBlank { stringResource(R.string.lists_waiting_key) },
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            if (list.isShared) {
                                Icon(
                                    imageVector = Icons.Rounded.Group,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                            }
                            IconButton(
                                onClick = { todoListActionsTarget = list },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MoreVert,
                                    contentDescription = stringResource(R.string.todos_actions),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    } else {
    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 100.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                TabHeaderCard(
                    title = stringResource(R.string.nav_todos),
                    subtitle = "",
                    icon = { TabHeaderIcon(ListIcons.iconFor(activeList?.iconKey, Icons.Rounded.TaskAlt)) },
                    trailing = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { showListMenu = true },
                                modifier = Modifier.testTag("todos_edit_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = stringResource(R.string.todos_actions)
                                )
                            }
                            IconButton(
                                onClick = { if (activeList != null) shareOptionsList = activeList },
                                enabled = activeList != null,
                                modifier = Modifier.testTag("todos_share_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Share,
                                    contentDescription = stringResource(R.string.share_title)
                                )
                            }
                        }
                    },
                    onTitleClick = onTitleClick
                )
            }

            if (state.loading) {
                item {
                    Box(modifier = Modifier.fillMaxWidth().padding(top = 60.dp), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator()
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(stringResource(R.string.sync_loading), style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            } else if (state.error != null) {
                item { TodoErrorCard(message = state.error, onRetry = onRetry) }
            } else if (state.todoLists.isEmpty()) {
                item {
                    TodoEmptyCard(
                        icon = Icons.Rounded.TaskAlt,
                        title = stringResource(R.string.todos_no_lists_title),
                        hint = stringResource(R.string.todos_no_lists_hint)
                    )
                }
            } else {
                item(key = "todo_chips") {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(state = chipsScroll, enabled = draggingListId == null),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            displayedLists.forEach { list ->
                                key(list.id) {
                                    val isDragging = draggingListId == list.id
                                    // Always read the colour from the latest state so the dot never stays stale.
                                    val chipColorKey = state.todoLists.firstOrNull { it.id == list.id }?.colorKey
                                        ?: list.colorKey
                                    Box(
                                        modifier = Modifier
                                            .offset { IntOffset(if (isDragging) dragOffsetX.roundToInt() else 0, 0) }
                                            .zIndex(if (isDragging) 100f else 0f)
                                    ) {
                                        DispensaFilterChip(
                                            selected = list.id == activeListId,
                                            onClick = { onSelectList(list.id) },
                                            label = {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(10.dp)
                                                            .clip(CircleShape)
                                                            .background(
                                                                ContainerColors.dotColorFor(
                                                                    chipColorKey,
                                                                    MaterialTheme.colorScheme.outlineVariant
                                                                )
                                                            )
                                                    )
                                                    Text(list.name.ifBlank { stringResource(R.string.lists_waiting_key) })
                                                }
                                            },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = ListIcons.iconFor(
                                                        list.iconKey,
                                                        Icons.Rounded.TaskAlt
                                                    ),
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            },
                                            modifier = Modifier
                                                .onSizeChanged { chipWidths[list.id] = it.width }
                                                .pointerInput(list.id) {
                                                    detectQuickDragGesturesAfterLongPress(
                                                        onDragStart = {
                                                            draggingListId = list.id
                                                            dragOffsetX = 0f
                                                            pendingOrderIds = null
                                                            dragPreviewOrder = latestLists
                                                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                        },
                                                        onDrag = { change, dragAmount ->
                                                            change.consume()
                                                            dragOffsetX += dragAmount.x
                                                            val current = dragPreviewOrder ?: latestLists
                                                            val from = current.indexOfFirst { it.id == list.id }
                                                            if (from >= 0 && current.all { (chipWidths[it.id] ?: 0) > 0 }) {
                                                                fun widthOf(entry: TodoList): Float =
                                                                    (chipWidths[entry.id] ?: 0).toFloat()
                                                                fun leftOf(index: Int, entries: List<TodoList>): Float {
                                                                    var x = 0f
                                                                    for (i in 0 until index) x += widthOf(entries[i]) + chipSpacingPx
                                                                    return x
                                                                }
                                                                fun centerOf(index: Int, entries: List<TodoList>): Float =
                                                                    leftOf(index, entries) + widthOf(entries[index]) / 2f
                                                                val fingerX = centerOf(from, current) + dragOffsetX
                                                                var target = from
                                                                while (target < current.lastIndex && fingerX > centerOf(target + 1, current)) target++
                                                                while (target > 0 && fingerX < centerOf(target - 1, current)) target--
                                                                if (target != from) {
                                                                    val reordered = current.toMutableList().apply { add(target, removeAt(from)) }
                                                                    dragPreviewOrder = reordered
                                                                    dragOffsetX = fingerX - centerOf(target, reordered)
                                                                }
                                                            }
                                                        },
                                                        onDragEnd = {
                                                            val finalOrder = dragPreviewOrder
                                                            if (finalOrder != null && finalOrder.map { it.id } != latestLists.map { it.id }) {
                                                                pendingOrderIds = finalOrder.map { it.id }
                                                                onReorderLists(finalOrder)
                                                            } else {
                                                                dragPreviewOrder = null
                                                                pendingOrderIds = null
                                                            }
                                                            draggingListId = null
                                                            dragOffsetX = 0f
                                                        },
                                                        onDragCancel = {
                                                            draggingListId = null
                                                            dragOffsetX = 0f
                                                            dragPreviewOrder = null
                                                            pendingOrderIds = null
                                                        }
                                                    )
                                                }
                                        )
                                    }
                                }
                            }
                        }
                        activeList?.let { active ->
                            Spacer(modifier = Modifier.height(8.dp))
                            if (active.isShared) {
                                val members = sharedMembers[active.id].orEmpty()
                                if (members.isNotEmpty()) {
                                    MemberAvatarStack(
                                        members = members,
                                        avatarSize = 22.dp,
                                        modifier = Modifier
                                            .padding(start = 4.dp)
                                            .clip(RoundedCornerShape(50))
                                            .clickable { participantsList = active }
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.Group,
                                        contentDescription = stringResource(R.string.participants_manage),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier
                                            .padding(start = 4.dp)
                                            .clip(CircleShape)
                                            .clickable { participantsList = active }
                                            .padding(4.dp)
                                            .size(16.dp)
                                    )
                                }
                            } else {
                                Row(
                                    modifier = Modifier.padding(start = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Lock,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.lists_privacy_private),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                        if (state.todoLists.size > 1) {
                            Text(
                                text = stringResource(R.string.todos_reorder_hint),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(start = 4.dp, top = 6.dp)
                            )
                        }
                    }
                }

                if (isLocked) {
                    item {
                        TodoMessageCard(
                            icon = Icons.Rounded.Lock,
                            title = stringResource(R.string.lists_waiting_key),
                            hint = stringResource(R.string.lists_waiting_key_hint)
                        )
                    }
                } else if (total > 0) {
                    item {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
                                LinearProgressIndicator(
                                    progress = { ratio },
                                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(50)),
                                    color = if (allComplete) FreshGreen else MaterialTheme.colorScheme.primary,
                                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                    gapSize = 0.dp,
                                    drawStopIndicator = {}
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (allComplete) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = FreshGreen,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                    }
                                    Text(
                                        text = if (allComplete) {
                                            stringResource(R.string.todos_completed_progress, completed, total)
                                        } else {
                                            stringResource(R.string.todos_progress, completed, total)
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (allComplete) FreshGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = if (allComplete) FontWeight.SemiBold else FontWeight.Normal
                                    )
                                }
                            }
                        }
                    }
                }

                item(key = "todo_filters") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            DispensaFilterChip(
                                selected = viewMode == TodoViewMode.LIST,
                                onClick = { viewMode = TodoViewMode.LIST },
                                label = { Text(stringResource(R.string.todos_view_list)) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.TaskAlt,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            )
                            DispensaFilterChip(
                                selected = viewMode == TodoViewMode.CALENDAR,
                                onClick = { viewMode = TodoViewMode.CALENDAR },
                                label = { Text(stringResource(R.string.todos_view_calendar)) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.CalendarMonth,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            )
                        }
                        if (viewMode == TodoViewMode.LIST) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                TodoFilter.entries.forEach { f ->
                                    val label = when (f) {
                                        TodoFilter.ALL -> stringResource(R.string.todos_filter_all)
                                        TodoFilter.TODAY -> stringResource(R.string.todos_filter_today)
                                        TodoFilter.UPCOMING -> stringResource(R.string.todos_filter_upcoming)
                                        TodoFilter.OVERDUE -> stringResource(R.string.todos_filter_overdue)
                                    }
                                    DispensaFilterChip(
                                        selected = filter == f,
                                        onClick = {
                                            filter = f
                                            taskDragPreviewOrder = null
                                            pendingTaskOrderIds = null
                                        },
                                        label = { Text(label) }
                                    )
                                }
                            }
                        }
                    }
                }

                if (state.tasksLoading) {
                    item {
                        Box(modifier = Modifier.fillMaxWidth().padding(vertical = 30.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(modifier = Modifier.size(28.dp), strokeWidth = 3.dp)
                        }
                    }
                } else if (state.tasksError != null) {
                    item { TodoErrorCard(message = state.tasksError, onRetry = onRetry) }
                } else if (isLocked) {
                    // The waiting-for-key card is already shown above.
                } else if (viewMode == TodoViewMode.CALENDAR) {
                    item(key = "todo_calendar") {
                        TodoCalendarCard(
                            month = calendarMonth,
                            selectedDay = selectedDay,
                            todayEpochDay = todayEpochDay,
                            tasksByDay = tasksByDay,
                            onSelectDay = { selectedDay = it },
                            onPrevMonth = {
                                val previous = calendarMonth.minusMonths(1)
                                calendarMonth = previous
                                selectedDay = if (previous == YearMonth.now()) {
                                    todayEpochDay
                                } else {
                                    previous.atDay(1).toEpochDay()
                                }
                            },
                            onNextMonth = {
                                val next = calendarMonth.plusMonths(1)
                                calendarMonth = next
                                selectedDay = if (next == YearMonth.now()) {
                                    todayEpochDay
                                } else {
                                    next.atDay(1).toEpochDay()
                                }
                            },
                            onToday = {
                                calendarMonth = YearMonth.now()
                                selectedDay = todayEpochDay
                            }
                        )
                    }
                    item(key = "todo_calendar_day") {
                        TodoDayTasksCard(
                            selectedDay = selectedDay,
                            tasks = tasksByDay[selectedDay].orEmpty().sortedWith(todoTaskOrder),
                            nowMillis = nowMillis,
                            onToggleTask = onToggleTask,
                            onOpenActions = { actionsTarget = it },
                            expandedTaskIds = expandedTaskIds,
                            onToggleExpand = toggleTaskExpand,
                            onResetSteps = resetTaskSteps,
                            onToggleStep = onToggleTaskStep
                        )
                    }
                } else if (state.tasks.isEmpty()) {
                    item {
                        TodoMessageCard(
                            icon = Icons.Rounded.TaskAlt,
                            title = stringResource(R.string.todos_empty_title),
                            hint = stringResource(R.string.todos_empty_hint)
                        )
                    }
                } else {
                    item(key = "todo_tasks_card") {
                        Card(
                            shape = RoundedCornerShape(24.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                                if (selectionMode) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = stringResource(R.string.todos_selected_count, selectedIds.size),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            if (selectedIds.isEmpty()) {
                                                TextButton(
                                                    onClick = { selectedIds = state.tasks.map { it.id }.toSet() },
                                                    contentPadding = PaddingValues(horizontal = 6.dp),
                                                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurface)
                                                ) { Text(stringResource(R.string.todos_select_all)) }
                                            } else {
                                                TextButton(
                                                    onClick = { showBulkDeleteConfirm = true },
                                                    contentPadding = PaddingValues(horizontal = 6.dp),
                                                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                                                ) { Text(stringResource(R.string.action_delete)) }
                                            }
                                            TextButton(
                                                onClick = {
                                                    selectionMode = false
                                                    selectedIds = emptySet()
                                                },
                                                contentPadding = PaddingValues(horizontal = 6.dp),
                                                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurface)
                                            ) { Text(stringResource(R.string.action_cancel)) }
                                        }
                                    }
                                } else {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = stringResource(R.string.todos_active_section),
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        TextButton(
                                            onClick = {
                                                selectionMode = true
                                                selectedIds = emptySet()
                                            },
                                            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurface)
                                        ) { Text(stringResource(R.string.todos_select_mode)) }
                                    }
                                }
                                if (canReorder && allActive.size > 1) {
                                    Text(
                                        text = stringResource(R.string.todos_reorder_hint),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(top = 2.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))

                                if (activeTasks.isEmpty() && doneTasks.isEmpty()) {
                                    Text(
                                        text = stringResource(R.string.todos_filter_empty),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(vertical = 12.dp)
                                    )
                                }

                                if (activeTasks.isNotEmpty()) {
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        displayedActive.forEach { task ->
                                            val isDragging = draggingTaskId == task.id
                                            key(task.id) {
                                                SwipeActionRow(
                                                    onSwipeStartToEnd = { onDeleteTask(task) },
                                                    onSwipeEndToStart = { onToggleTask(task) },
                                                    startIcon = Icons.Rounded.DeleteOutline,
                                                    startLabel = stringResource(R.string.action_delete),
                                                    endIcon = Icons.Rounded.CheckCircle,
                                                    endLabel = stringResource(R.string.todos_mark_done),
                                                    enableStartToEnd = !selectionMode,
                                                    enableEndToStart = !selectionMode && task.steps.isEmpty(),
                                                    shape = RoundedCornerShape(18.dp),
                                                    modifier = Modifier.fillMaxWidth().zIndex(if (isDragging) 1f else 0f)
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .offset { IntOffset(0, if (isDragging) taskDragOffset.roundToInt() else 0) }
                                                            .onSizeChanged { taskHeights[task.id] = it.height }
                                                            .pointerInput(task.id, selectionMode, filter) {
                                                                if (canReorder) {
                                                                    detectQuickDragGesturesAfterLongPress(
                                                                        onDragStart = {
                                                                            draggingTaskId = task.id
                                                                            taskDragOffset = 0f
                                                                            pendingTaskOrderIds = null
                                                                            taskDragPreviewOrder = latestActiveTasks
                                                                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                                        },
                                                                        onDrag = { change, amount ->
                                                                            change.consume()
                                                                            taskDragOffset += amount.y
                                                                            val current = taskDragPreviewOrder ?: latestActiveTasks
                                                                            val from = current.indexOfFirst { it.id == task.id }
                                                                            if (from >= 0) {
                                                                                fun heightOf(entry: TodoTask): Float =
                                                                                    (taskHeights[entry.id] ?: 0).toFloat()
                                                                                if (current.all { heightOf(it) > 0f }) {
                                                                                    fun centerOf(index: Int, entries: List<TodoTask>): Float {
                                                                                        var y = 0f
                                                                                        for (i in 0 until index) y += heightOf(entries[i]) + taskSpacingPx
                                                                                        return y + heightOf(entries[index]) / 2f
                                                                                    }
                                                                                    val fingerCenter = centerOf(from, current) + taskDragOffset
                                                                                    var target = from
                                                                                    while (target < current.lastIndex && fingerCenter > centerOf(target + 1, current)) target++
                                                                                    while (target > 0 && fingerCenter < centerOf(target - 1, current)) target--
                                                                                    if (target != from) {
                                                                                        val reordered = current.toMutableList().apply { add(target, removeAt(from)) }
                                                                                        taskDragPreviewOrder = reordered
                                                                                        taskDragOffset = fingerCenter - centerOf(target, reordered)
                                                                                    }
                                                                                }
                                                                            }
                                                                        },
                                                                        onDragEnd = {
                                                                            val finalOrder = taskDragPreviewOrder
                                                                            if (finalOrder != null && finalOrder.map { it.id } != latestActiveTasks.map { it.id }) {
                                                                                pendingTaskOrderIds = finalOrder.map { it.id }
                                                                                onReorderTasks(finalOrder)
                                                                            } else {
                                                                                taskDragPreviewOrder = null
                                                                                pendingTaskOrderIds = null
                                                                            }
                                                                            draggingTaskId = null
                                                                            taskDragOffset = 0f
                                                                        },
                                                                        onDragCancel = {
                                                                            draggingTaskId = null
                                                                            taskDragOffset = 0f
                                                                            taskDragPreviewOrder = null
                                                                            pendingTaskOrderIds = null
                                                                        }
                                                                    )
                                                                }
                                                            }
                                                    ) {
                                                        TaskRow(
                                                            task = task,
                                                            nowMillis = nowMillis,
                                                            selectionMode = selectionMode,
                                                            selected = task.id in selectedIds,
                                                            onToggle = { onToggleTask(task) },
                                                            onSelect = {
                                                                selectedIds = if (task.id in selectedIds) selectedIds - task.id else selectedIds + task.id
                                                            },
                                                            onOpenActions = { actionsTarget = task },
                                                            dragLongPressEnabled = canReorder,
                                                            expanded = task.id in expandedTaskIds,
                                                            onToggleExpand = { toggleTaskExpand(task) },
                                                            onResetSteps = { resetTaskSteps(task) },
                                                            onToggleStep = { step -> onToggleTaskStep(task, step.id) }
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                if (doneTasks.isNotEmpty()) {
                                    if (activeTasks.isNotEmpty()) Spacer(modifier = Modifier.height(14.dp))
                                    Text(
                                        text = stringResource(R.string.todos_done_section),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (!selectionMode) {
                                        Spacer(modifier = Modifier.height(6.dp))
                                        OutlinedButton(
                                            onClick = { onDeleteTasks(doneTasks) },
                                            shape = RoundedCornerShape(14.dp),
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                            modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp)
                                        ) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(stringResource(R.string.todos_remove_completed))
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                    }
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        doneTasks.forEach { task ->
                                            key(task.id) {
                                                SwipeActionRow(
                                                    onSwipeStartToEnd = { onDeleteTask(task) },
                                                    onSwipeEndToStart = {
                                                        if (task.steps.isNotEmpty()) resetTaskSteps(task) else onToggleTask(task)
                                                    },
                                                    startIcon = Icons.Rounded.DeleteOutline,
                                                    startLabel = stringResource(R.string.action_delete),
                                                    endIcon = Icons.Rounded.RadioButtonUnchecked,
                                                    endLabel = stringResource(R.string.todos_mark_undone),
                                                    enableStartToEnd = !selectionMode,
                                                    enableEndToStart = !selectionMode,
                                                    shape = RoundedCornerShape(18.dp)
                                                ) {
                                                    TaskRow(
                                                        task = task,
                                                        nowMillis = nowMillis,
                                                        selectionMode = selectionMode,
                                                        selected = task.id in selectedIds,
                                                        onToggle = { onToggleTask(task) },
                                                        onSelect = {
                                                            selectedIds = if (task.id in selectedIds) selectedIds - task.id else selectedIds + task.id
                                                        },
                                                        onOpenActions = { actionsTarget = task },
                                                        expanded = task.id in expandedTaskIds,
                                                        onToggleExpand = { toggleTaskExpand(task) },
                                                        onResetSteps = { resetTaskSteps(task) },
                                                        onToggleStep = { step -> onToggleTaskStep(task, step.id) }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    }

    if (showTaskSheet && activeList != null) {
        TaskEditorSheet(
            initial = null,
            autoFocusTitle = true,
            defaultReminderHour = defaultReminderHour,
            defaultReminderMinute = defaultReminderMinute,
            onDismiss = { showTaskSheet = false },
            onConfirm = { draft ->
                onAddTask(draft)
                showTaskSheet = false
            }
        )
    }

    editingTask?.let { task ->
        TaskEditorSheet(
            initial = task,
            defaultReminderHour = defaultReminderHour,
            defaultReminderMinute = defaultReminderMinute,
            onDismiss = { editingTask = null },
            onConfirm = { updated ->
                onUpdateTask(updated)
                editingTask = null
            }
        )
    }

    actionsTarget?.let { task ->
        ContextActionsSheet(
            title = task.title,
            subtitle = task.dueAtMillis?.let { DateFormatting.formatDue(context, it) } ?: stringResource(R.string.todos_no_due),
            icon = Icons.Rounded.TaskAlt,
            actions = buildList {
                add(ContextAction(Icons.Rounded.Edit, stringResource(R.string.todos_edit_task)) { editingTask = task })
                add(ContextAction(Icons.Rounded.Snooze, stringResource(R.string.todos_snooze)) { snoozeTarget = task })
                add(ContextAction(Icons.Rounded.Event, stringResource(R.string.todos_move_to_tomorrow)) { onMoveTaskToTomorrow(task) })
                if (state.todoLists.size > 1) {
                    add(ContextAction(Icons.Rounded.Share, stringResource(R.string.todos_move_to)) {
                        movingTasks = listOf(task)
                    })
                }
                add(ContextAction(Icons.Rounded.DeleteOutline, stringResource(R.string.action_delete), destructive = true) {
                    onDeleteTask(task)
                })
            },
            onDismiss = { actionsTarget = null }
        )
    }

    snoozeTarget?.let { task ->
        val now = System.currentTimeMillis()
        val zone = ZoneId.systemDefault()
        val tomorrowMorning = Instant.ofEpochMilli(now).atZone(zone)
            .toLocalDate().plusDays(1)
            .atTime(9, 0)
            .atZone(zone)
            .toInstant()
            .toEpochMilli()
        val options = listOf(
            stringResource(R.string.todos_snooze_10m) to now + 10L * 60_000L,
            stringResource(R.string.todos_snooze_1h) to now + 60L * 60_000L,
            stringResource(R.string.todos_snooze_tomorrow) to tomorrowMorning
        )
        AlertDialog(
            onDismissRequest = { snoozeTarget = null },
            title = { Text(stringResource(R.string.todos_snooze)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    options.forEach { (label, until) ->
                        TextButton(
                            onClick = {
                                onSnoozeTask(task, until)
                                snoozeTarget = null
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(label)
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { snoozeTarget = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    movingTasks?.let { tasks ->
        MoveTasksSheet(
            lists = state.todoLists.filter { it.id != activeListId },
            onDismiss = { movingTasks = null },
            onSelect = { target ->
                onMoveTasks(tasks, target.id)
                movingTasks = null
            }
        )
    }

    if (showBulkDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showBulkDeleteConfirm = false },
            title = { Text(stringResource(R.string.todos_bulk_delete_title)) },
            text = { Text(stringResource(R.string.todos_bulk_delete_message, selectedIds.size)) },
            confirmButton = {
                TextButton(onClick = {
                    val tasks = state.tasks.filter { it.id in selectedIds }
                    onDeleteTasks(tasks)
                    showBulkDeleteConfirm = false
                    selectionMode = false
                    selectedIds = emptySet()
                }) { Text(stringResource(R.string.action_delete), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { showBulkDeleteConfirm = false }) { Text(stringResource(R.string.action_cancel)) }
            }
        )
    }

    shareOptionsList?.let { list ->
        ShareOptionsSheet(
            onDismiss = { shareOptionsList = null },
            onShareLink = { onShareExternal(list) },
            onShareText = { onShareAsText(list) }
        )
    }

    todoListActionsTarget?.let { list ->
        ContextActionsSheet(
            title = list.name.ifBlank { stringResource(R.string.lists_waiting_key) },
            subtitle = if (list.isShared) {
                stringResource(R.string.lists_privacy_shared, list.memberUids.size)
            } else {
                stringResource(R.string.lists_privacy_private)
            },
            icon = if (list.isShared) Icons.Rounded.Group else Icons.Rounded.TaskAlt,
            actions = buildList {
                add(ContextAction(Icons.Rounded.Share, stringResource(R.string.share_title)) {
                    shareOptionsList = list
                })
                add(ContextAction(Icons.Rounded.Edit, stringResource(R.string.action_edit)) {
                    nameSheetList = list
                    showNameSheet = true
                })
                if (list.ownerUid == currentUserId && list.isShared) {
                    add(ContextAction(Icons.Rounded.Group, stringResource(R.string.participants_manage)) {
                        participantsList = list
                    })
                }
                add(
                    ContextAction(
                        icon = Icons.Rounded.DeleteOutline,
                        label = if (list.ownerUid == currentUserId) {
                            stringResource(R.string.todos_delete)
                        } else {
                            stringResource(R.string.share_leave)
                        },
                        destructive = true
                    ) {
                        if (list.ownerUid == currentUserId) deletingList = list else leavingList = list
                    }
                )
            },
            onDismiss = { todoListActionsTarget = null }
        )
    }

    participantsList?.let { list ->
        ParticipantsSheet(
            title = list.name.ifBlank { stringResource(R.string.lists_waiting_key) },
            members = sharedMembers[list.id].orEmpty(),
            ownerUid = list.ownerUid,
            canManage = list.ownerUid == currentUserId,
            onRemove = { member ->
                onRemoveMember(list, member.uid)
                if (list.memberUids.size <= 2) participantsList = null
            },
            onDismiss = { participantsList = null },
            onLeave = if (list.ownerUid != currentUserId) {
                {
                    participantsList = null
                    leavingList = list
                }
            } else null
        )
    }

    if (showSelectionShareOptions) {
        ShareOptionsSheet(
            onDismiss = { showSelectionShareOptions = false },
            onShareLink = {
                val selected = state.todoLists.filter { it.id in selectedListIds }
                listSelectionMode = false
                selectedListIds = emptySet()
                onShareSelected(selected, true)
            },
            onShareText = {
                val selected = state.todoLists.filter { it.id in selectedListIds }
                listSelectionMode = false
                selectedListIds = emptySet()
                onShareSelected(selected, false)
            }
        )
    }

    if (showDeleteListsConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteListsConfirm = false },
            title = { Text(stringResource(R.string.todos_delete_selected_title)) },
            text = { Text(stringResource(R.string.todos_delete_selected_message)) },
            confirmButton = {
                TextButton(onClick = {
                    val selected = state.todoLists.filter { it.id in selectedListIds }
                    showDeleteListsConfirm = false
                    listSelectionMode = false
                    selectedListIds = emptySet()
                    onDeleteSelected(selected)
                }) {
                    Text(stringResource(R.string.action_delete), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteListsConfirm = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    if (showListMenu) {
        ContextActionsSheet(
            title = stringResource(R.string.nav_todos),
            subtitle = activeList?.name.orEmpty(),
            icon = Icons.Rounded.TaskAlt,
            iconBadge = false,
            actions = buildList {
                add(
                    ContextAction(Icons.Rounded.Add, stringResource(R.string.todos_new)) {
                        nameSheetList = null
                        showNameSheet = true
                    }
                )
                if (activeList != null) {
                    add(
                        ContextAction(Icons.Rounded.Edit, stringResource(R.string.todos_edit_list)) {
                            nameSheetList = activeList
                            showNameSheet = true
                        }
                    )
                }
                if (state.todoLists.isNotEmpty()) {
                    add(
                        ContextAction(Icons.Rounded.TaskAlt, stringResource(R.string.todos_manage)) {
                            listSelectionMode = true
                            selectedListIds = emptySet()
                            selectionMode = false
                            selectedIds = emptySet()
                            draggingListId = null
                            dragPreviewOrder = null
                            pendingOrderIds = null
                        }
                    )
                }
            },
            onDismiss = { showListMenu = false }
        )
    }

    if (showNameSheet) {
        TodoListNameSheet(
            title = if (nameSheetList == null) {
                stringResource(R.string.todos_new)
            } else {
                stringResource(R.string.action_edit)
            },
            initialName = nameSheetList?.name.orEmpty(),
            initialColor = nameSheetList?.colorKey.orEmpty(),
            initialIcon = nameSheetList?.iconKey.orEmpty(),
            label = stringResource(R.string.todos_name),
            autoFocus = nameSheetList == null,
            onDismiss = { showNameSheet = false },
            onDelete = if (nameSheetList != null) {
                {
                    val list = nameSheetList
                    showNameSheet = false
                    nameSheetList = null
                    if (list != null) {
                        if (list.ownerUid == currentUserId) deletingList = list else leavingList = list
                    }
                }
            } else null,
            onConfirm = { name, colorKey, iconKey ->
                if (nameSheetList == null) {
                    onCreateList(name, (state.todoLists.maxOfOrNull { it.sortOrder } ?: -1) + 1, colorKey, iconKey)
                } else {
                    onRenameList(nameSheetList!!, name, colorKey, iconKey)
                }
                showNameSheet = false
            }
        )
    }

    deletingList?.let { list ->
        TodoListDeleteDialog(
            list = list,
            otherLists = state.todoLists.filter { it.id != list.id },
            onDismiss = { deletingList = null },
            onDelete = { moveTo, deleteTasks ->
                onDeleteList(list, moveTo, deleteTasks)
                deletingList = null
            }
        )
    }

    leavingList?.let { list ->
        AlertDialog(
            onDismissRequest = { leavingList = null },
            title = { Text(stringResource(R.string.share_leave_title)) },
            text = { Text(stringResource(R.string.share_leave_message)) },
            confirmButton = {
                TextButton(onClick = {
                    onLeaveList(list)
                    leavingList = null
                }) { Text(stringResource(R.string.share_leave), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { leavingList = null }) { Text(stringResource(R.string.action_cancel)) }
            }
        )
    }
}

@Composable
private fun TodoCalendarCard(
    month: YearMonth,
    selectedDay: Long,
    todayEpochDay: Long,
    tasksByDay: Map<Long, List<TodoTask>>,
    onSelectDay: (Long) -> Unit,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onToday: () -> Unit
) {
    val locale = LocalConfiguration.current.locales[0]
    val monthTitle = remember(month, locale) {
        month.atDay(1)
            .format(DateTimeFormatter.ofPattern("LLLL yyyy", locale))
            .replaceFirstChar { if (it.isLowerCase()) it.titlecase(locale) else it.toString() }
    }
    val weekDays = remember(locale) {
        val formatter = DateTimeFormatter.ofPattern("EEE", locale)
        val monday = LocalDate.of(2024, 1, 1) // Monday
        (0..6).map { monday.plusDays(it.toLong()).format(formatter) }
    }
    val days = remember(month) {
        val first = month.atDay(1)
        val offset = first.dayOfWeek.value - 1
        val start = first.minusDays(offset.toLong())
        val count = ((offset + month.lengthOfMonth() + 6) / 7) * 7
        (0 until count).map { start.plusDays(it.toLong()) }
    }
    val isCurrentMonth = month == YearMonth.now()

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onPrevMonth, modifier = Modifier.size(40.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.ChevronLeft,
                        contentDescription = stringResource(R.string.todos_calendar_prev)
                    )
                }
                Text(
                    text = monthTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onNextMonth, modifier = Modifier.size(40.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = stringResource(R.string.todos_calendar_next)
                    )
                }
            }
            if (!isCurrentMonth || selectedDay != todayEpochDay) {
                TextButton(
                    onClick = onToday,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Text(stringResource(R.string.todos_today))
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                weekDays.forEach { day ->
                    Text(
                        text = day,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            days.chunked(7).forEach { week ->
                Row(modifier = Modifier.fillMaxWidth()) {
                    week.forEach { date ->
                        val epochDay = date.toEpochDay()
                        CalendarDayCell(
                            date = date,
                            inMonth = date.month == month.month && date.year == month.year,
                            selected = epochDay == selectedDay,
                            today = epochDay == todayEpochDay,
                            tasks = tasksByDay[epochDay].orEmpty(),
                            onClick = { onSelectDay(epochDay) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.CalendarDayCell(
    date: LocalDate,
    inMonth: Boolean,
    selected: Boolean,
    today: Boolean,
    tasks: List<TodoTask>,
    onClick: () -> Unit
) {
    val accent = LocalDispensaAccent.current
    val onAccent = LocalOnDispensaAccent.current
    Box(
        modifier = Modifier
            .weight(1f)
            .height(50.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag("todo_calendar_day_${date.toEpochDay()}"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .then(
                        when {
                            selected -> Modifier.background(accent, CircleShape)
                            today -> Modifier.border(1.dp, accent, CircleShape)
                            else -> Modifier
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = date.dayOfMonth.toString(),
                    style = MaterialTheme.typography.bodyMedium,
                    fontSize = 13.sp,
                    fontWeight = if (selected || today) FontWeight.Bold else FontWeight.Normal,
                    color = when {
                        selected -> onAccent
                        !inMonth -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                        today -> accent
                        else -> MaterialTheme.colorScheme.onSurface
                    }
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
            Row(
                modifier = Modifier.height(5.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                tasks.take(3).forEach { task ->
                    val dotColor = when {
                        task.completed -> FreshGreen
                        task.priority == "HIGH" -> MaterialTheme.colorScheme.error
                        task.priority == "MEDIUM" -> MaterialTheme.colorScheme.tertiary
                        task.priority == "LOW" -> accent
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    Box(
                        modifier = Modifier
                            .size(4.dp)
                            .background(dotColor, CircleShape)
                    )
                }
            }
        }
    }
}

@Composable
private fun TodoDayTasksCard(
    selectedDay: Long,
    tasks: List<TodoTask>,
    nowMillis: Long,
    onToggleTask: (TodoTask) -> Unit,
    onOpenActions: (TodoTask) -> Unit,
    expandedTaskIds: Set<String>,
    onToggleExpand: (TodoTask) -> Unit,
    onResetSteps: (TodoTask) -> Unit,
    onToggleStep: (TodoTask, String) -> Unit
) {
    val locale = LocalConfiguration.current.locales[0]
    val dateTitle = remember(selectedDay, locale) {
        LocalDate.ofEpochDay(selectedDay)
            .format(DateTimeFormatter.ofPattern("EEEE d MMMM", locale))
            .replaceFirstChar { if (it.isLowerCase()) it.titlecase(locale) else it.toString() }
    }
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = dateTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = pluralStringResource(R.plurals.todos_tasks_count, tasks.size, tasks.size),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            if (tasks.isEmpty()) {
                Text(
                    text = stringResource(R.string.todos_calendar_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    tasks.forEach { task ->
                        key(task.id) {
                            TaskRow(
                                task = task,
                                nowMillis = nowMillis,
                                selectionMode = false,
                                selected = false,
                                onToggle = { onToggleTask(task) },
                                onSelect = {},
                                onOpenActions = { onOpenActions(task) },
                                expanded = task.id in expandedTaskIds,
                                onToggleExpand = { onToggleExpand(task) },
                                onResetSteps = { onResetSteps(task) },
                                onToggleStep = { step -> onToggleStep(task, step.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TaskRow(
    task: TodoTask,
    nowMillis: Long,
    selectionMode: Boolean,
    selected: Boolean,
    onToggle: () -> Unit,
    onSelect: () -> Unit,
    onOpenActions: () -> Unit,
    dragLongPressEnabled: Boolean = false,
    expanded: Boolean = false,
    onToggleExpand: () -> Unit = onToggle,
    onResetSteps: () -> Unit = onToggle,
    onToggleStep: (TodoStep) -> Unit = {}
) {
    val context = LocalContext.current
    val overdue = TodoLogic.isOverdue(task, nowMillis)
    val containerColor by animateColorAsState(
        targetValue = when {
            selectionMode && selected -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                .compositeOver(MaterialTheme.colorScheme.surfaceContainerLow)
            task.completed -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                .compositeOver(MaterialTheme.colorScheme.surfaceContainerLow)
            else -> MaterialTheme.colorScheme.surface
        },
        animationSpec = tween(160),
        label = "todo_task_color"
    )
    val textColor by animateColorAsState(
        targetValue = if (task.completed) MaterialTheme.colorScheme.onSurfaceVariant
        else MaterialTheme.colorScheme.onSurface,
        animationSpec = tween(160),
        label = "todo_task_text"
    )
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = if (selectionMode) onSelect
                else if (task.steps.isNotEmpty()) onToggleExpand
                else onToggle,
                onLongClick = when {
                    selectionMode -> onSelect
                    dragLongPressEnabled -> null
                    else -> onOpenActions
                }
            )
            .testTag("todo_task_${task.id}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.Top
        ) {
            val checkState = when {
                selectionMode && selected -> 0
                selectionMode -> 1
                task.completed -> 2
                else -> 3
            }
            IconButton(
                onClick = if (selectionMode) onSelect
                else if (task.steps.isNotEmpty()) {
                    if (task.completed) onResetSteps else onToggleExpand
                } else onToggle,
                modifier = Modifier.size(48.dp)
            ) {
                Crossfade(targetState = checkState, animationSpec = tween(140), label = "todo_task_check") { state ->
                    Icon(
                        imageVector = when (state) {
                            0 -> Icons.Rounded.CheckBox
                            1 -> Icons.Rounded.CheckBoxOutlineBlank
                            2 -> Icons.Rounded.CheckCircle
                            else -> Icons.Rounded.RadioButtonUnchecked
                        },
                        contentDescription = when (state) {
                            0 -> stringResource(R.string.lists_deselect)
                            1 -> stringResource(R.string.lists_select_mode)
                            2 -> stringResource(R.string.todos_mark_undone)
                            else -> stringResource(R.string.todos_mark_done)
                        },
                        tint = if (state == 3) MaterialTheme.colorScheme.onSurfaceVariant
                        else MaterialTheme.colorScheme.primary
                    )
                }
            }
            Column(modifier = Modifier.weight(1f).padding(top = 4.dp)) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        textDecoration = if (task.completed) TextDecoration.LineThrough else TextDecoration.None
                    ),
                    color = textColor,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
                val hasMeta = task.dueAtMillis != null || task.priority != "NONE" || task.steps.isNotEmpty() ||
                    overdue || task.recurrence != "NONE" ||
                    (task.snoozedUntilMillis != null && task.snoozedUntilMillis > nowMillis)
                if (hasMeta) {
                    FlowRow(
                        modifier = Modifier.padding(top = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        task.dueAtMillis?.let { due ->
                            MetaChip(
                                icon = Icons.Rounded.Schedule,
                                text = DateFormatting.formatDue(context, due, nowMillis),
                                tint = if (overdue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (overdue) {
                            MetaChip(
                                icon = Icons.Rounded.Schedule,
                                text = stringResource(R.string.todos_overdue),
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                        if (task.recurrence != "NONE") {
                            val repeatLabel = when (task.recurrence) {
                                "DAILY" -> stringResource(R.string.todos_repeat_daily)
                                "WEEKLY" -> stringResource(R.string.todos_repeat_weekly)
                                else -> stringResource(R.string.todos_repeat_monthly)
                            }
                            MetaChip(
                                icon = Icons.Rounded.Repeat,
                                text = repeatLabel,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (task.snoozedUntilMillis != null && task.snoozedUntilMillis > nowMillis) {
                            MetaChip(
                                icon = Icons.Rounded.Snooze,
                                text = stringResource(R.string.todos_snoozed),
                                tint = LocalDispensaAccent.current
                            )
                        }
                        if (task.priority != "NONE") {
                            val priorityLabel = when (task.priority) {
                                "HIGH" -> stringResource(R.string.todos_priority_high)
                                "MEDIUM" -> stringResource(R.string.todos_priority_medium)
                                else -> stringResource(R.string.todos_priority_low)
                            }
                            MetaChip(
                                icon = Icons.Rounded.Flag,
                                text = priorityLabel,
                                tint = when (task.priority) {
                                    "HIGH" -> MaterialTheme.colorScheme.error
                                    "MEDIUM" -> MaterialTheme.colorScheme.tertiary
                                    else -> LocalDispensaAccent.current
                                }
                            )
                        }
                        if (task.steps.isNotEmpty()) {
                            MetaChip(
                                icon = Icons.Rounded.CheckBox,
                                text = "${task.steps.count { it.done }}/${task.steps.size}",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                if (task.notes.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Notes,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = task.notes.trim(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 4,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
            if (task.steps.isNotEmpty() && !selectionMode) {
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .padding(top = 12.dp)
                        .size(20.dp)
                )
            }
            if (!selectionMode) {
                IconButton(onClick = onOpenActions, modifier = Modifier.size(48.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = stringResource(R.string.todos_actions_task),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        if (expanded && task.steps.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 54.dp, end = 12.dp)
                    .padding(bottom = 10.dp)
            ) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(modifier = Modifier.height(4.dp))
                task.steps.forEach { step ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(enabled = !selectionMode) { onToggleStep(step) }
                            .padding(horizontal = 4.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (step.done) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                            contentDescription = null,
                            tint = if (step.done) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = step.text,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                textDecoration = if (step.done) TextDecoration.LineThrough else TextDecoration.None
                            ),
                            color = if (step.done) MaterialTheme.colorScheme.onSurfaceVariant
                            else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MetaChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
    tint: Color
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(14.dp))
        Spacer(modifier = Modifier.width(3.dp))
        Text(text = text, style = MaterialTheme.typography.labelSmall, color = tint, maxLines = 1)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TaskEditorSheet(
    initial: TodoTask?,
    defaultReminderHour: Int,
    defaultReminderMinute: Int,
    onDismiss: () -> Unit,
    onConfirm: (TodoTask) -> Unit,
    autoFocusTitle: Boolean = false
) {
    val context = LocalContext.current
    val titleFocusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    var title by remember(initial?.id) { mutableStateOf(initial?.title.orEmpty()) }
    var notes by remember(initial?.id) { mutableStateOf(initial?.notes.orEmpty()) }
    var selectedDay by remember(initial?.id) {
        mutableStateOf(initial?.dueAtMillis?.let { TodoLogic.dueEpochDay(TodoTask(dueAtMillis = it)) })
    }
    var selectedTime by remember(initial?.id) {
        mutableStateOf(
            initial?.dueAtMillis?.let { millis ->
                val zoned = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault())
                if (zoned.hour != 0 || zoned.minute != 0) zoned.hour to zoned.minute else null
            }
        )
    }
    var priority by remember(initial?.id) { mutableStateOf(initial?.priority ?: "NONE") }
    var recurrence by remember(initial?.id) { mutableStateOf(initial?.recurrence ?: "NONE") }
    var steps by remember(initial?.id) { mutableStateOf(initial?.steps.orEmpty()) }
    var newStepText by remember { mutableStateOf("") }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    fun dueMillis(): Long? {
        val day = selectedDay ?: return null
        val date = LocalDate.ofEpochDay(day)
        val time = selectedTime
        return if (time != null) {
            date.atTime(time.first, time.second).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        } else {
            date.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        }
    }

    fun addStep() {
        val text = newStepText.trim()
        if (text.isEmpty()) return
        steps = steps + TodoStep(id = UUID.randomUUID().toString(), text = text.take(200), done = false)
        newStepText = ""
    }

    QuickSheet(onDismissRequest = onDismiss, heightFraction = 0.92f) {
        LaunchedEffect(autoFocusTitle) {
            if (autoFocusTitle) {
                titleFocusRequester.requestFocus()
                keyboard?.show()
            }
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (initial == null) stringResource(R.string.todos_new_task) else stringResource(R.string.todos_edit_task),
                    style = MaterialTheme.typography.headlineSmall
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.action_close))
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = title,
                onValueChange = { title = it.take(120) },
                label = { Text(stringResource(R.string.todos_task_title)) },
                placeholder = { Text(stringResource(R.string.todos_example_task)) },
                singleLine = true,
                keyboardOptions = SentenceCaseKeyboardOptions,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(titleFocusRequester)
            )
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it.take(2000) },
                label = { Text(stringResource(R.string.todos_notes)) },
                minLines = 2,
                maxLines = 5,
                keyboardOptions = SentenceCaseKeyboardOptions,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = stringResource(R.string.todos_due_date),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                DispensaFilterChip(
                    selected = selectedDay != null,
                    onClick = { showDatePicker = true },
                    label = {
                        Text(
                            dueMillis()?.let { DateFormatting.formatDue(context, it) }
                                ?: stringResource(R.string.todos_pick_date)
                        )
                    },
                    leadingIcon = {
                        Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                )
                if (selectedDay != null) {
                    DispensaFilterChip(
                        selected = selectedTime != null,
                        onClick = { showTimePicker = true },
                        label = {
                            Text(
                                selectedTime?.let { DateFormatting.formatTime(it.first, it.second) }
                                    ?: stringResource(
                                        R.string.todos_time_default,
                                        DateFormatting.formatTime(defaultReminderHour, defaultReminderMinute)
                                    )
                            )
                        },
                        leadingIcon = {
                            Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                    )
                    DispensaFilterChip(
                        selected = false,
                        onClick = {
                            selectedDay = null
                            selectedTime = null
                        },
                        label = { Text(stringResource(R.string.todos_clear_date)) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = stringResource(R.string.todos_priority),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf(
                    "NONE" to R.string.todos_priority_none,
                    "LOW" to R.string.todos_priority_low,
                    "MEDIUM" to R.string.todos_priority_medium,
                    "HIGH" to R.string.todos_priority_high
                ).forEach { (key, labelRes) ->
                    DispensaFilterChip(
                        selected = priority == key,
                        onClick = { priority = key },
                        label = { Text(stringResource(labelRes)) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = stringResource(R.string.todos_repeat),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf(
                    "NONE" to R.string.todos_repeat_none,
                    "DAILY" to R.string.todos_repeat_daily,
                    "WEEKLY" to R.string.todos_repeat_weekly,
                    "MONTHLY" to R.string.todos_repeat_monthly
                ).forEach { (key, labelRes) ->
                    DispensaFilterChip(
                        selected = recurrence == key,
                        onClick = { recurrence = key },
                        label = { Text(stringResource(labelRes)) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = stringResource(R.string.todos_steps),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(6.dp))
            steps.forEach { step ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            steps = steps.map { if (it.id == step.id) it.copy(done = !it.done) else it }
                        },
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = if (step.done) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                            contentDescription = stringResource(R.string.todos_step_toggle),
                            tint = if (step.done) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = step.text,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            textDecoration = if (step.done) TextDecoration.LineThrough else TextDecoration.None
                        ),
                        color = if (step.done) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = { steps = steps.filterNot { it.id == step.id } },
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.todos_remove_step),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = newStepText,
                    onValueChange = { newStepText = it.take(200) },
                    placeholder = { Text(stringResource(R.string.todos_step_hint)) },
                    singleLine = true,
                    keyboardOptions = SentenceCaseKeyboardOptions,
                    keyboardActions = KeyboardActions(onDone = { addStep() }),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = { addStep() },
                    enabled = newStepText.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = LocalDispensaAccent.current,
                        contentColor = LocalOnDispensaAccent.current
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.height(52.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
            Button(
                onClick = {
                    val base = initial ?: TodoTask()
                    val draft = base.copy(
                        title = title.trim(),
                        notes = notes.trim(),
                        dueAtMillis = dueMillis(),
                        priority = priority,
                        recurrence = recurrence,
                        snoozedUntilMillis = null,
                        steps = steps,
                        // A task with sub-tasks is completed only when every sub-task is done.
                        completed = if (steps.isNotEmpty()) steps.all { it.done } else base.completed
                    )
                    onConfirm(draft)
                },
                enabled = title.trim().isNotEmpty(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = LocalDispensaAccent.current,
                    contentColor = LocalOnDispensaAccent.current
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Text(stringResource(R.string.action_save))
            }
        }
    }

    if (showDatePicker) {
        val initialMillis = selectedDay?.let { day ->
            LocalDate.ofEpochDay(day).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        }
        val dateState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            colors = DatePickerDefaults.colors(
                containerColor = MaterialTheme.colorScheme.surface
            ),
            confirmButton = {
                TextButton(onClick = {
                    dateState.selectedDateMillis?.let { millis ->
                        selectedDay = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate().toEpochDay()
                    }
                    showDatePicker = false
                }) { Text(stringResource(R.string.action_done)) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text(stringResource(R.string.action_cancel)) }
            }
        ) {
            DatePicker(
                state = dateState,
                colors = DatePickerDefaults.colors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    }

    if (showTimePicker) {
        val timeState = rememberTimePickerState(
            initialHour = selectedTime?.first ?: defaultReminderHour,
            initialMinute = selectedTime?.second ?: defaultReminderMinute,
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text(stringResource(R.string.todos_due_time)) },
            text = {
                TimePicker(
                    state = timeState,
                    colors = TimePickerDefaults.colors(
                        clockDialColor = MaterialTheme.colorScheme.surface,
                        timeSelectorContainerColor = MaterialTheme.colorScheme.surface
                    )
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    selectedTime = timeState.hour to timeState.minute
                    showTimePicker = false
                }) { Text(stringResource(R.string.action_done)) }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) { Text(stringResource(R.string.action_cancel)) }
            }
        )
    }
}

@Composable
private fun TodoListNameSheet(
    title: String,
    initialName: String,
    initialColor: String,
    initialIcon: String,
    label: String,
    onDismiss: () -> Unit,
    onDelete: (() -> Unit)? = null,
    onConfirm: (String, String, String) -> Unit,
    autoFocus: Boolean = false
) {
    var name by remember(initialName) { mutableStateOf(initialName) }
    var colorKey by remember(initialColor) { mutableStateOf(initialColor) }
    var iconKey by remember(initialIcon) { mutableStateOf(initialIcon) }
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    QuickSheet(onDismissRequest = onDismiss) {
        LaunchedEffect(autoFocus) {
            if (autoFocus) {
                focusRequester.requestFocus()
                keyboard?.show()
            }
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 18.dp)
        ) {
            Text(text = title, style = MaterialTheme.typography.headlineSmall)
            Spacer(modifier = Modifier.height(14.dp))
            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(40) },
                label = { Text(label) },
                singleLine = true,
                keyboardOptions = SentenceCaseKeyboardOptions,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester)
            )
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = stringResource(R.string.color_title),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(8.dp))
            ContainerColorPicker(
                selectedKey = colorKey,
                onSelect = { colorKey = it }
            )
            Spacer(modifier = Modifier.height(14.dp))
            ListIconPicker(
                selectedKey = iconKey,
                defaultIcon = Icons.Rounded.TaskAlt,
                onSelect = { iconKey = it }
            )
            Spacer(modifier = Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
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
                    onClick = { onConfirm(name.trim(), colorKey, iconKey) },
                    enabled = name.trim().isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = LocalDispensaAccent.current,
                        contentColor = LocalOnDispensaAccent.current
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).height(50.dp)
                ) { Text(stringResource(R.string.action_save)) }
            }
        }
    }
}

@Composable
private fun TodoListDeleteDialog(
    list: TodoList,
    otherLists: List<TodoList>,
    onDismiss: () -> Unit,
    onDelete: (moveTo: TodoList?, deleteTasks: Boolean) -> Unit
) {
    var moveTarget by remember(list.id) { mutableStateOf<TodoList?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.todos_delete)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(list.name, style = MaterialTheme.typography.titleSmall)
                Text(stringResource(R.string.todos_delete_message))
                if (otherLists.isNotEmpty()) {
                    Text(
                        text = stringResource(R.string.todos_move_to),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        otherLists.forEach { target ->
                            DispensaFilterChip(
                                selected = moveTarget?.id == target.id,
                                onClick = { moveTarget = target },
                                label = { Text(target.name.ifBlank { stringResource(R.string.lists_waiting_key) }) }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            when {
                moveTarget != null -> {
                    Button(
                        onClick = { onDelete(moveTarget, false) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError
                        )
                    ) { Text(stringResource(R.string.todos_move_and_delete)) }
                }
                else -> {
                    Button(
                        onClick = { onDelete(null, true) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError
                        )
                    ) { Text(stringResource(R.string.todos_delete_tasks)) }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        }
    )
}

@Composable
private fun MoveTasksSheet(
    lists: List<TodoList>,
    onDismiss: () -> Unit,
    onSelect: (TodoList) -> Unit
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
                Text(text = stringResource(R.string.todos_move_to), style = MaterialTheme.typography.headlineSmall)
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.action_close))
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            lists.forEach { list ->
                Surface(
                    onClick = { onSelect(list) },
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = ListIcons.iconFor(
                                list.iconKey,
                                if (list.isShared) Icons.Rounded.Group else Icons.Rounded.TaskAlt
                            ),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = list.name.ifBlank { stringResource(R.string.lists_waiting_key) },
                            style = MaterialTheme.typography.bodyLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TodoErrorCard(message: String, onRetry: () -> Unit) {
    ErrorStateCard(message = message, onRetry = onRetry)
}

@Composable
private fun TodoMessageCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    hint: String
) {
    StateCard(icon = icon, title = title, hint = hint)
}

@Composable
private fun TodoEmptyCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    hint: String
) {
    StateCard(icon = icon, title = title, hint = hint)
}
