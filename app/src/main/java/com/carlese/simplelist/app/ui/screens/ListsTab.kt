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
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckBoxOutlineBlank
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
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
import com.carlese.simplelist.app.R
import com.carlese.simplelist.app.data.model.ListItem
import com.carlese.simplelist.app.data.model.SimpleList
import com.carlese.simplelist.app.data.model.SharedMember
import com.carlese.simplelist.app.ui.components.ContainerColorPicker
import com.carlese.simplelist.app.ui.components.DispensaFilterChip
import com.carlese.simplelist.app.ui.components.ErrorStateCard
import com.carlese.simplelist.app.ui.components.FormPopup
import com.carlese.simplelist.app.ui.components.ListIconPicker
import com.carlese.simplelist.app.ui.components.QuickSheet
import com.carlese.simplelist.app.ui.components.ListIcons
import com.carlese.simplelist.app.ui.components.SelectionBar
import com.carlese.simplelist.app.ui.components.SentenceCaseKeyboardOptions
import com.carlese.simplelist.app.ui.components.ShareOptionsSheet
import com.carlese.simplelist.app.ui.components.MemberAvatarStack
import com.carlese.simplelist.app.ui.components.ParticipantsSheet
import com.carlese.simplelist.app.ui.components.StateCard
import com.carlese.simplelist.app.ui.components.SwipeActionRow
import com.carlese.simplelist.app.ui.components.TabHeaderCard
import com.carlese.simplelist.app.ui.components.detectQuickDragGesturesAfterLongPress
import com.carlese.simplelist.app.ui.theme.ContainerColors
import com.carlese.simplelist.app.ui.theme.FreshGreen
import com.carlese.simplelist.app.ui.theme.LocalDispensaAccent
import com.carlese.simplelist.app.ui.theme.LocalOnDispensaAccent
import com.carlese.simplelist.app.ui.viewmodel.ListsUiState
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@Composable
fun ListsTab(
    state: ListsUiState,
    currentUserId: String,
    onSelectList: (String) -> Unit,
    onCreateList: (String, Int, String, String) -> Unit,
    onRenameList: (SimpleList, String, String, String) -> Unit,
    onReorderLists: (List<SimpleList>) -> Unit,
    onDeleteList: (SimpleList, SimpleList?, Boolean) -> Unit,
    onLeaveList: (SimpleList) -> Unit,
    onRemoveMember: (SimpleList, String) -> Unit = { _, _ -> },
    onAddItem: (String) -> Unit,
    onUpdateItem: (ListItem) -> Unit,
    onToggleItem: (ListItem) -> Unit,
    onDeleteItem: (ListItem) -> Unit,
    onDeleteItems: (List<ListItem>) -> Unit,
    onMoveItems: (List<ListItem>, String) -> Unit,
    onReorderItems: (List<ListItem>) -> Unit,
    onShareExternal: (SimpleList) -> Unit,
    onShareAsText: (SimpleList) -> Unit,
    onShareSelected: (List<SimpleList>, Boolean) -> Unit = { _, _ -> },
    onDeleteSelected: (List<SimpleList>) -> Unit = {},
    sharedMembers: Map<String, List<SharedMember>> = emptyMap(),
    onRetry: () -> Unit,
    addRequestToken: Int = 0,
    onAddRequestConsumed: () -> Unit = {},
    listsRequestToken: Int = 0,
    onListsRequestConsumed: () -> Unit = {},
    onTitleClick: (() -> Unit)? = null
) {
    val activeListId = state.activeListId
    var showAddSheet by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<ListItem?>(null) }
    var nameSheetList by remember { mutableStateOf<SimpleList?>(null) }
    var showNameSheet by remember { mutableStateOf(false) }
    var deletingList by remember { mutableStateOf<SimpleList?>(null) }
    var leavingList by remember { mutableStateOf<SimpleList?>(null) }
    var movingItems by remember { mutableStateOf<List<ListItem>?>(null) }
    var actionsTarget by remember { mutableStateOf<ListItem?>(null) }
    var selectionMode by remember { mutableStateOf(false) }
    var selectedItemIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var showBulkDeleteConfirm by remember { mutableStateOf(false) }
    // Multi-selection of the lists themselves (share/delete several lists at once).
    var listSelectionMode by remember { mutableStateOf(false) }
    var selectedListIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var showDeleteListsConfirm by remember { mutableStateOf(false) }
    var shareOptionsList by remember { mutableStateOf<SimpleList?>(null) }
    var showSelectionShareOptions by remember { mutableStateOf(false) }
    var listActionsTarget by remember { mutableStateOf<SimpleList?>(null) }
    var participantsList by remember { mutableStateOf<SimpleList?>(null) }
    var showListMenu by remember { mutableStateOf(false) }

    LaunchedEffect(addRequestToken) {
        if (addRequestToken > 0) {
            if (state.activeList != null) {
                showAddSheet = true
            } else {
                nameSheetList = null
                showNameSheet = true
            }
            onAddRequestConsumed()
        }
    }
    LaunchedEffect(listsRequestToken) {
        if (listsRequestToken > 0) {
            if (state.lists.isNotEmpty()) {
                listSelectionMode = true
                selectedListIds = emptySet()
                selectionMode = false
                selectedItemIds = emptySet()
            }
            onListsRequestConsumed()
        }
    }

    // Chip reorder state
    var draggingListId by remember { mutableStateOf<String?>(null) }
    var dragOffsetX by remember { mutableFloatStateOf(0f) }
    var dragPreviewOrder by remember { mutableStateOf<List<SimpleList>?>(null) }
    var pendingOrderIds by remember { mutableStateOf<List<String>?>(null) }
    val chipWidths = remember { mutableStateMapOf<String, Int>() }
    val chipSpacingPx = with(LocalDensity.current) { 8.dp.toPx() }
    val listChipsScrollState = rememberScrollState()
    val haptics = LocalHapticFeedback.current
    val displayedLists = dragPreviewOrder ?: state.lists
    val latestLists by rememberUpdatedState(state.lists)

    LaunchedEffect(state.lists, pendingOrderIds) {
        val pending = pendingOrderIds ?: return@LaunchedEffect
        if (state.lists.map { it.id } == pending) {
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

    // Item reorder state
    var draggingItemId by remember { mutableStateOf<String?>(null) }
    var itemDragOffset by remember { mutableFloatStateOf(0f) }
    var itemDragPreviewOrder by remember { mutableStateOf<List<ListItem>?>(null) }
    var pendingItemOrderIds by remember { mutableStateOf<List<String>?>(null) }
    val itemHeights = remember { mutableStateMapOf<String, Int>() }
    val itemSpacingPx = with(LocalDensity.current) { 10.dp.toPx() }
    val latestItems by rememberUpdatedState(state.items)

    val activeItems = state.items.filter { !it.checked }
    val doneItems = state.items.filter { it.checked }
    val displayedActiveItems = itemDragPreviewOrder ?: activeItems

    LaunchedEffect(activeListId) {
        selectionMode = false
        selectedItemIds = emptySet()
        showBulkDeleteConfirm = false
        draggingItemId = null
        itemDragOffset = 0f
        itemDragPreviewOrder = null
        pendingItemOrderIds = null
    }
    LaunchedEffect(state.lists) {
        if (listSelectionMode) {
            selectedListIds = selectedListIds.intersect(state.lists.map { it.id }.toSet())
            if (state.lists.isEmpty()) {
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
    LaunchedEffect(state.items) {
        if (selectionMode) {
            selectedItemIds = selectedItemIds.intersect(state.items.map { it.id }.toSet())
        }
    }
    LaunchedEffect(state.items, activeListId, pendingItemOrderIds) {
        val pending = pendingItemOrderIds ?: return@LaunchedEffect
        val activeIds = state.items.filter { !it.checked }.map { it.id }
        if (activeIds == pending) {
            itemDragPreviewOrder = null
            pendingItemOrderIds = null
        }
    }
    LaunchedEffect(pendingItemOrderIds) {
        if (pendingItemOrderIds == null) return@LaunchedEffect
        delay(2500)
        if (pendingItemOrderIds != null) {
            itemDragPreviewOrder = null
            pendingItemOrderIds = null
        }
    }

    val totalItems = state.items.size
    val completedItems = doneItems.size
    val completionRatio by animateFloatAsState(
        targetValue = if (totalItems == 0) 0f else completedItems.toFloat() / totalItems,
        animationSpec = tween(280),
        label = "lists_progress"
    )
    val allDone = totalItems > 0 && completedItems == totalItems
    val activeList = state.activeList
    val isLocked = activeList != null && activeList.name.isBlank()

    if (listSelectionMode) {
        Column(modifier = Modifier.fillMaxSize()) {
            val allSelected = state.lists.isNotEmpty() && state.lists.all { it.id in selectedListIds }
            SelectionBar(
                selectedCount = selectedListIds.size,
                selectedCountLabel = stringResource(R.string.lists_selected_count, selectedListIds.size),
                allSelected = allSelected,
                toggleSelectAllDescription = stringResource(
                    if (allSelected) R.string.lists_deselect else R.string.lists_select_all
                ),
                onClose = {
                    listSelectionMode = false
                    selectedListIds = emptySet()
                },
                onToggleSelectAll = {
                    selectedListIds = if (allSelected) emptySet() else state.lists.map { it.id }.toSet()
                },
                onEdit = {
                    if (selectedListIds.size == 1) {
                        state.lists.firstOrNull { it.id in selectedListIds }?.let { list ->
                            nameSheetList = list
                            showNameSheet = true
                        }
                    }
                },
                onShare = { if (selectedListIds.isNotEmpty()) showSelectionShareOptions = true },
                onDelete = { if (selectedListIds.isNotEmpty()) showDeleteListsConfirm = true },
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp),
                testTag = "lists_selection_bar"
            )
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 100.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(state.lists, key = { it.id }) { list ->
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
                            .testTag("list_select_row_${list.id}")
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
                                imageVector = ListIcons.iconFor(
                                    list.iconKey,
                                    Icons.AutoMirrored.Rounded.FormatListBulleted
                                ),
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
                                onClick = { listActionsTarget = list },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MoreVert,
                                    contentDescription = stringResource(R.string.lists_actions),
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
                    title = stringResource(R.string.nav_lists),
                    subtitle = "",
                    icon = {
                        com.carlese.simplelist.app.ui.components.TabHeaderIcon(
                            ListIcons.iconFor(
                                activeList?.iconKey,
                                Icons.AutoMirrored.Rounded.FormatListBulleted
                            )
                        )
                    },
                    trailing = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { showListMenu = true },
                                modifier = Modifier.testTag("lists_edit_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = stringResource(R.string.lists_actions)
                                )
                            }
                            IconButton(
                                onClick = { if (activeList != null) shareOptionsList = activeList },
                                enabled = activeList != null,
                                modifier = Modifier.testTag("lists_share_button")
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
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 60.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator()
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(stringResource(R.string.sync_loading), style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            } else if (state.error != null) {
                item {
                    ErrorCard(message = state.error, onRetry = onRetry)
                }
            } else if (state.lists.isEmpty()) {
                item {
                    EmptyCard(
                        icon = Icons.AutoMirrored.Rounded.FormatListBulleted,
                        title = stringResource(R.string.lists_no_lists_title),
                        hint = stringResource(R.string.lists_no_lists_hint),
                        actionLabel = stringResource(R.string.lists_new),
                        onAction = {
                            nameSheetList = null
                            showNameSheet = true
                        }
                    )
                }
            } else {
                item(key = "list_chips") {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(
                                    state = listChipsScrollState,
                                    enabled = draggingListId == null
                                ),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            displayedLists.forEach { list ->
                                key(list.id) {
                                    val isDragging = draggingListId == list.id
                                    // Always read the colour from the latest state so the dot never stays stale.
                                    val chipColorKey = state.lists.firstOrNull { it.id == list.id }?.colorKey
                                        ?: list.colorKey
                                    Box(
                                        modifier = Modifier
                                            .offset {
                                                IntOffset(
                                                    if (isDragging) dragOffsetX.roundToInt() else 0,
                                                    0
                                                )
                                            }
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
                                                        Icons.AutoMirrored.Rounded.FormatListBulleted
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
                                                                fun widthOf(entry: SimpleList): Float =
                                                                    (chipWidths[entry.id] ?: 0).toFloat()
                                                                fun leftOf(index: Int, entries: List<SimpleList>): Float {
                                                                    var x = 0f
                                                                    for (i in 0 until index) x += widthOf(entries[i]) + chipSpacingPx
                                                                    return x
                                                                }
                                                                fun centerOf(index: Int, entries: List<SimpleList>): Float =
                                                                    leftOf(index, entries) + widthOf(entries[index]) / 2f
                                                                val fingerX = centerOf(from, current) + dragOffsetX
                                                                var target = from
                                                                while (target < current.lastIndex &&
                                                                    fingerX > centerOf(target + 1, current)
                                                                ) target++
                                                                while (target > 0 &&
                                                                    fingerX < centerOf(target - 1, current)
                                                                ) target--
                                                                if (target != from) {
                                                                    val reordered = current.toMutableList().apply {
                                                                        add(target, removeAt(from))
                                                                    }
                                                                    dragPreviewOrder = reordered
                                                                    dragOffsetX = fingerX - centerOf(target, reordered)
                                                                }
                                                            }
                                                        },
                                                        onDragEnd = {
                                                            val finalOrder = dragPreviewOrder
                                                            if (finalOrder != null &&
                                                                finalOrder.map { it.id } != latestLists.map { it.id }
                                                            ) {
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
                        if (state.lists.size > 1) {
                            Text(
                                text = stringResource(R.string.lists_reorder_hint),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(start = 4.dp, top = 6.dp)
                            )
                        }
                    }
                }

                if (isLocked) {
                    item {
                        MessageCard(
                            icon = Icons.Rounded.Lock,
                            title = stringResource(R.string.lists_waiting_key),
                            hint = stringResource(R.string.lists_waiting_key_hint)
                        )
                    }
                } else if (totalItems > 0) {
                    item {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp)
                            ) {
                                LinearProgressIndicator(
                                    progress = { completionRatio },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(50)),
                                    color = if (allDone) FreshGreen else MaterialTheme.colorScheme.primary,
                                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                    gapSize = 0.dp,
                                    drawStopIndicator = {}
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (allDone) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = FreshGreen,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                    }
                                    Text(
                                        text = if (allDone) {
                                            stringResource(R.string.lists_completed_progress, completedItems, totalItems)
                                        } else {
                                            stringResource(R.string.lists_progress, completedItems, totalItems)
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (allDone) FreshGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = if (allDone) FontWeight.SemiBold else FontWeight.Normal
                                    )
                                }
                            }
                        }
                    }
                }

                if (state.itemsLoading) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 30.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(28.dp), strokeWidth = 3.dp)
                        }
                    }
                } else if (state.itemsError != null) {
                    item {
                        ErrorCard(message = state.itemsError, onRetry = onRetry)
                    }
                } else if (!isLocked && state.items.isEmpty()) {
                    item {
                        MessageCard(
                            icon = Icons.AutoMirrored.Rounded.FormatListBulleted,
                            title = stringResource(R.string.lists_empty_title),
                            hint = stringResource(R.string.lists_empty_hint)
                        )
                    }
                } else if (!isLocked) {
                    item(key = "list_items_card") {
                        Card(
                            shape = RoundedCornerShape(24.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp)
                            ) {
                                if (selectionMode) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = stringResource(R.string.lists_selected_count, selectedItemIds.size),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            if (selectedItemIds.isEmpty()) {
                                                TextButton(
                                                    onClick = { selectedItemIds = state.items.map { it.id }.toSet() },
                                                    contentPadding = PaddingValues(horizontal = 6.dp),
                                                    colors = ButtonDefaults.textButtonColors(
                                                        contentColor = MaterialTheme.colorScheme.onSurface
                                                    )
                                                ) {
                                                    Text(stringResource(R.string.lists_select_all))
                                                }
                                            } else {
                                                TextButton(
                                                    onClick = { showBulkDeleteConfirm = true },
                                                    contentPadding = PaddingValues(horizontal = 6.dp),
                                                    colors = ButtonDefaults.textButtonColors(
                                                        contentColor = MaterialTheme.colorScheme.error
                                                    )
                                                ) {
                                                    Text(stringResource(R.string.action_delete))
                                                }
                                            }
                                            TextButton(
                                                onClick = {
                                                    selectionMode = false
                                                    selectedItemIds = emptySet()
                                                },
                                                contentPadding = PaddingValues(horizontal = 6.dp),
                                                colors = ButtonDefaults.textButtonColors(
                                                    contentColor = MaterialTheme.colorScheme.onSurface
                                                )
                                            ) {
                                                Text(stringResource(R.string.action_cancel))
                                            }
                                        }
                                    }
                                } else {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = stringResource(R.string.lists_items_section),
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        TextButton(
                                            onClick = {
                                                selectionMode = true
                                                selectedItemIds = emptySet()
                                            },
                                            colors = ButtonDefaults.textButtonColors(
                                                contentColor = MaterialTheme.colorScheme.onSurface
                                            )
                                        ) {
                                            Text(stringResource(R.string.lists_select_mode))
                                        }
                                    }
                                }

                                if (!selectionMode && activeItems.size > 1) {
                                    Text(
                                        text = stringResource(R.string.lists_reorder_hint),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(top = 2.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))

                                if (activeItems.isNotEmpty()) {
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        displayedActiveItems.forEach { item ->
                                            val isDragging = draggingItemId == item.id
                                            key(item.id) {
                                                SwipeActionRow(
                                                    onSwipeStartToEnd = { onDeleteItem(item) },
                                                    onSwipeEndToStart = { onToggleItem(item) },
                                                    startIcon = Icons.Rounded.DeleteOutline,
                                                    startLabel = stringResource(R.string.action_delete),
                                                    endIcon = Icons.Rounded.CheckCircle,
                                                    endLabel = stringResource(R.string.lists_mark_done),
                                                    enableStartToEnd = !selectionMode,
                                                    enableEndToStart = !selectionMode,
                                                    shape = RoundedCornerShape(18.dp),
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .zIndex(if (isDragging) 1f else 0f)
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .offset {
                                                                IntOffset(
                                                                    0,
                                                                    if (isDragging) itemDragOffset.roundToInt() else 0
                                                                )
                                                            }
                                                            .onSizeChanged { itemHeights[item.id] = it.height }
                                                            .pointerInput(item.id, selectionMode) {
                                                                if (!selectionMode) {
                                                                    detectQuickDragGesturesAfterLongPress(
                                                                        onDragStart = {
                                                                            draggingItemId = item.id
                                                                            itemDragOffset = 0f
                                                                            pendingItemOrderIds = null
                                                                            itemDragPreviewOrder = itemDragPreviewOrder ?: latestItems.filter { !it.checked }
                                                                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                                        },
                                                                        onDrag = { change, amount ->
                                                                            change.consume()
                                                                            itemDragOffset += amount.y
                                                                            val current = itemDragPreviewOrder
                                                                                ?: latestItems.filter { !it.checked }
                                                                            val from = current.indexOfFirst { it.id == item.id }
                                                                            if (from >= 0) {
                                                                                fun heightOf(entry: ListItem): Float =
                                                                                    (itemHeights[entry.id] ?: 0).toFloat()
                                                                                if (current.all { heightOf(it) > 0f }) {
                                                                                    fun centerOf(index: Int, entries: List<ListItem>): Float {
                                                                                        var y = 0f
                                                                                        for (i in 0 until index) {
                                                                                            y += heightOf(entries[i]) + itemSpacingPx
                                                                                        }
                                                                                        return y + heightOf(entries[index]) / 2f
                                                                                    }
                                                                                    val fingerCenter = centerOf(from, current) + itemDragOffset
                                                                                    var target = from
                                                                                    while (target < current.lastIndex &&
                                                                                        fingerCenter > centerOf(target + 1, current)
                                                                                    ) target++
                                                                                    while (target > 0 &&
                                                                                        fingerCenter < centerOf(target - 1, current)
                                                                                    ) target--
                                                                                    if (target != from) {
                                                                                        val reordered = current.toMutableList().apply {
                                                                                            add(target, removeAt(from))
                                                                                        }
                                                                                        itemDragPreviewOrder = reordered
                                                                                        itemDragOffset = fingerCenter - centerOf(target, reordered)
                                                                                    }
                                                                                }
                                                                            }
                                                                        },
                                                                        onDragEnd = {
                                                                            val finalOrder = itemDragPreviewOrder
                                                                            val latestActive = latestItems.filter { !it.checked }
                                                                            if (finalOrder != null &&
                                                                                finalOrder.map { it.id } != latestActive.map { it.id }
                                                                            ) {
                                                                                pendingItemOrderIds = finalOrder.map { it.id }
                                                                                onReorderItems(finalOrder)
                                                                            } else {
                                                                                itemDragPreviewOrder = null
                                                                                pendingItemOrderIds = null
                                                                            }
                                                                            draggingItemId = null
                                                                            itemDragOffset = 0f
                                                                        },
                                                                        onDragCancel = {
                                                                            draggingItemId = null
                                                                            itemDragOffset = 0f
                                                                            itemDragPreviewOrder = null
                                                                            pendingItemOrderIds = null
                                                                        }
                                                                    )
                                                                }
                                                            }
                                                    ) {
                                                        ListItemRow(
                                                            item = item,
                                                            selectionMode = selectionMode,
                                                            selected = item.id in selectedItemIds,
                                                            onToggle = { onToggleItem(item) },
                                                            onSelect = {
                                                                selectedItemIds = if (item.id in selectedItemIds) {
                                                                    selectedItemIds - item.id
                                                                } else {
                                                                    selectedItemIds + item.id
                                                                }
                                                            },
                                                            onOpenActions = { actionsTarget = item },
                                                            dragLongPressEnabled = !selectionMode
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                if (doneItems.isNotEmpty()) {
                                    if (activeItems.isNotEmpty()) Spacer(modifier = Modifier.height(14.dp))
                                    Text(
                                        text = stringResource(R.string.lists_completed),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (!selectionMode) {
                                        Spacer(modifier = Modifier.height(6.dp))
                                        OutlinedButton(
                                            onClick = { onDeleteItems(doneItems) },
                                            shape = RoundedCornerShape(14.dp),
                                            colors = ButtonDefaults.outlinedButtonColors(
                                                contentColor = MaterialTheme.colorScheme.error
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 44.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.DeleteOutline,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(stringResource(R.string.lists_remove_completed))
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                    }
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        doneItems.forEach { item ->
                                            key(item.id) {
                                                SwipeActionRow(
                                                    onSwipeStartToEnd = { onDeleteItem(item) },
                                                    onSwipeEndToStart = { onToggleItem(item) },
                                                    startIcon = Icons.Rounded.DeleteOutline,
                                                    startLabel = stringResource(R.string.action_delete),
                                                    endIcon = Icons.Rounded.RadioButtonUnchecked,
                                                    endLabel = stringResource(R.string.lists_mark_undone),
                                                    enableStartToEnd = !selectionMode,
                                                    enableEndToStart = !selectionMode,
                                                    shape = RoundedCornerShape(18.dp)
                                                ) {
                                                    ListItemRow(
                                                        item = item,
                                                        selectionMode = selectionMode,
                                                        selected = item.id in selectedItemIds,
                                                        onToggle = { onToggleItem(item) },
                                                        onSelect = {
                                                            selectedItemIds = if (item.id in selectedItemIds) {
                                                                selectedItemIds - item.id
                                                            } else {
                                                                selectedItemIds + item.id
                                                            }
                                                        },
                                                        onOpenActions = { actionsTarget = item }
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

    if (showAddSheet && activeList != null) {
        ItemNameSheet(
            title = stringResource(R.string.lists_new_item),
            initialName = "",
            label = stringResource(R.string.lists_item_name),
            placeholder = stringResource(R.string.lists_example_item),
            autoFocus = true,
            onDismiss = { showAddSheet = false },
            onConfirm = {
                onAddItem(it)
                showAddSheet = false
            }
        )
    }

    editingItem?.let { item ->
        ItemNameSheet(
            title = stringResource(R.string.lists_edit_item),
            initialName = item.name,
            label = stringResource(R.string.lists_item_name),
            placeholder = stringResource(R.string.lists_example_item),
            onDismiss = { editingItem = null },
            onConfirm = { name ->
                onUpdateItem(item.copy(name = name))
                editingItem = null
            }
        )
    }

    actionsTarget?.let { item ->
        ContextActionsSheet(
            title = item.name,
            subtitle = if (item.checked) stringResource(R.string.lists_completed) else stringResource(R.string.lists_items_section),
            icon = Icons.AutoMirrored.Rounded.FormatListBulleted,
            actions = buildList {
                add(ContextAction(Icons.Rounded.Edit, stringResource(R.string.lists_edit_item)) { editingItem = item })
                if (state.lists.size > 1) {
                    add(ContextAction(Icons.Rounded.Share, stringResource(R.string.lists_move_to)) {
                        movingItems = listOf(item)
                    })
                }
                add(ContextAction(Icons.Rounded.DeleteOutline, stringResource(R.string.action_delete), destructive = true) {
                    onDeleteItem(item)
                })
            },
            onDismiss = { actionsTarget = null }
        )
    }

    movingItems?.let { items ->
        val waitingLabel = stringResource(R.string.lists_waiting_key)
        ListPickerSheet(
            title = stringResource(R.string.lists_move_to),
            lists = state.lists.filter { it.id != activeListId },
            nameOf = { it.name.ifBlank { waitingLabel } },
            onDismiss = { movingItems = null },
            onSelect = { target ->
                onMoveItems(items, target.id)
                movingItems = null
            }
        )
    }

    if (showBulkDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showBulkDeleteConfirm = false },
            title = { Text(stringResource(R.string.lists_bulk_delete_title)) },
            text = { Text(stringResource(R.string.lists_bulk_delete_message, selectedItemIds.size)) },
            confirmButton = {
                TextButton(onClick = {
                    val items = state.items.filter { it.id in selectedItemIds }
                    onDeleteItems(items)
                    showBulkDeleteConfirm = false
                    selectionMode = false
                    selectedItemIds = emptySet()
                }) {
                    Text(stringResource(R.string.action_delete), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showBulkDeleteConfirm = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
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

    listActionsTarget?.let { list ->
        ContextActionsSheet(
            title = list.name.ifBlank { stringResource(R.string.lists_waiting_key) },
            subtitle = if (list.isShared) {
                stringResource(R.string.lists_privacy_shared, list.memberUids.size)
            } else {
                stringResource(R.string.lists_privacy_private)
            },
            icon = if (list.isShared) {
                Icons.Rounded.Group
            } else {
                Icons.AutoMirrored.Rounded.FormatListBulleted
            },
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
                            stringResource(R.string.lists_delete)
                        } else {
                            stringResource(R.string.share_leave)
                        },
                        destructive = true
                    ) {
                        if (list.ownerUid == currentUserId) deletingList = list else leavingList = list
                    }
                )
            },
            onDismiss = { listActionsTarget = null }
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
                val selected = state.lists.filter { it.id in selectedListIds }
                listSelectionMode = false
                selectedListIds = emptySet()
                onShareSelected(selected, true)
            },
            onShareText = {
                val selected = state.lists.filter { it.id in selectedListIds }
                listSelectionMode = false
                selectedListIds = emptySet()
                onShareSelected(selected, false)
            }
        )
    }

    if (showDeleteListsConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteListsConfirm = false },
            title = { Text(stringResource(R.string.lists_delete_selected_title)) },
            text = { Text(stringResource(R.string.lists_delete_selected_message)) },
            confirmButton = {
                TextButton(onClick = {
                    val selected = state.lists.filter { it.id in selectedListIds }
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
            title = stringResource(R.string.nav_lists),
            subtitle = activeList?.name.orEmpty(),
            icon = Icons.AutoMirrored.Rounded.FormatListBulleted,
            iconBadge = false,
            actions = buildList {
                add(
                    ContextAction(Icons.Rounded.Add, stringResource(R.string.lists_new)) {
                        nameSheetList = null
                        showNameSheet = true
                    }
                )
                if (activeList != null) {
                    add(
                        ContextAction(Icons.Rounded.Edit, stringResource(R.string.lists_edit_list)) {
                            nameSheetList = activeList
                            showNameSheet = true
                        }
                    )
                }
                if (state.lists.isNotEmpty()) {
                    add(
                        ContextAction(
                            Icons.AutoMirrored.Rounded.FormatListBulleted,
                            stringResource(R.string.lists_manage)
                        ) {
                            listSelectionMode = true
                            selectedListIds = emptySet()
                            selectionMode = false
                            selectedItemIds = emptySet()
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
        ListNameSheet(
            title = if (nameSheetList == null) {
                stringResource(R.string.lists_new)
            } else {
                stringResource(R.string.action_edit)
            },
            initialName = nameSheetList?.name.orEmpty(),
            initialColor = nameSheetList?.colorKey.orEmpty(),
            initialIcon = nameSheetList?.iconKey.orEmpty(),
            label = stringResource(R.string.lists_name),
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
                    onCreateList(name, (state.lists.maxOfOrNull { it.sortOrder } ?: -1) + 1, colorKey, iconKey)
                } else {
                    onRenameList(nameSheetList!!, name, colorKey, iconKey)
                }
                showNameSheet = false
            }
        )
    }

    deletingList?.let { list ->
        val listItems = if (list.id == activeListId) state.items else emptyList()
        ListDeleteDialog(
            list = list,
            otherLists = state.lists.filter { it.id != list.id },
            itemCountHint = listItems.size,
            onDismiss = { deletingList = null },
            onDelete = { moveTo, deleteItems ->
                onDeleteList(list, moveTo, deleteItems)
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
                }) {
                    Text(stringResource(R.string.share_leave), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { leavingList = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}

@Composable
private fun ListItemRow(
    item: ListItem,
    selectionMode: Boolean,
    selected: Boolean,
    onToggle: () -> Unit,
    onSelect: () -> Unit,
    onOpenActions: () -> Unit,
    dragLongPressEnabled: Boolean = false
) {
    val containerColor by animateColorAsState(
        targetValue = when {
            selectionMode && selected -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                .compositeOver(MaterialTheme.colorScheme.surfaceContainerLow)
            item.checked -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                .compositeOver(MaterialTheme.colorScheme.surfaceContainerLow)
            else -> MaterialTheme.colorScheme.surface
        },
        animationSpec = tween(160),
        label = "list_item_color"
    )
    val textColor by animateColorAsState(
        targetValue = if (item.checked) MaterialTheme.colorScheme.onSurfaceVariant
        else MaterialTheme.colorScheme.onSurface,
        animationSpec = tween(160),
        label = "list_item_text"
    )
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = if (selectionMode) onSelect else onToggle,
                onLongClick = when {
                    selectionMode -> onSelect
                    dragLongPressEnabled -> null
                    else -> onOpenActions
                }
            )
            .testTag("list_item_${item.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val checkState = when {
                selectionMode && selected -> 0
                selectionMode -> 1
                item.checked -> 2
                else -> 3
            }
            IconButton(
                onClick = if (selectionMode) onSelect else onToggle,
                modifier = Modifier.size(48.dp)
            ) {
                Crossfade(targetState = checkState, animationSpec = tween(140), label = "list_item_check") { state ->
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
                            2 -> stringResource(R.string.lists_mark_undone)
                            else -> stringResource(R.string.lists_mark_done)
                        },
                        tint = if (state == 3) MaterialTheme.colorScheme.onSurfaceVariant
                        else MaterialTheme.colorScheme.primary
                    )
                }
            }
            Text(
                text = item.name,
                style = MaterialTheme.typography.titleMedium.copy(
                    textDecoration = if (item.checked) TextDecoration.LineThrough else TextDecoration.None
                ),
                color = textColor,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (!selectionMode) {
                IconButton(
                    onClick = onOpenActions,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = stringResource(R.string.lists_item_actions),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
internal fun ItemNameSheet(
    title: String,
    initialName: String,
    label: String,
    placeholder: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
    autoFocus: Boolean = false
) {
    var name by remember(initialName) { mutableStateOf(initialName) }
    val trimmed = name.trim()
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
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 18.dp)
        ) {
            Text(text = title, style = MaterialTheme.typography.headlineSmall)
            Spacer(modifier = Modifier.height(14.dp))
            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(80) },
                label = { Text(label) },
                placeholder = { Text(placeholder) },
                singleLine = true,
                keyboardOptions = SentenceCaseKeyboardOptions,
                keyboardActions = KeyboardActions(onDone = {
                    if (trimmed.isNotEmpty()) onConfirm(trimmed)
                }),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester)
            )
            Spacer(modifier = Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.action_cancel))
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = { onConfirm(trimmed) },
                    enabled = trimmed.isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = LocalDispensaAccent.current,
                        contentColor = LocalOnDispensaAccent.current
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.height(50.dp)
                ) {
                    Text(stringResource(R.string.action_save))
                }
            }
        }
    }
}

@Composable
private fun ListNameSheet(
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
                defaultIcon = Icons.AutoMirrored.Rounded.FormatListBulleted,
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
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                ) {
                    Text(stringResource(R.string.action_save))
                }
            }
        }
    }
}

@Composable
private fun ListDeleteDialog(
    list: SimpleList,
    otherLists: List<SimpleList>,
    itemCountHint: Int,
    onDismiss: () -> Unit,
    onDelete: (moveTo: SimpleList?, deleteItems: Boolean) -> Unit
) {
    var moveTarget by remember(list.id) { mutableStateOf<SimpleList?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.lists_delete)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(list.name, style = MaterialTheme.typography.titleSmall)
                Text(stringResource(R.string.lists_delete_message))
                if (otherLists.isNotEmpty()) {
                    Text(
                        text = stringResource(R.string.lists_move_to),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    androidx.compose.foundation.layout.FlowRow(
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
                    ) {
                        Text(stringResource(R.string.lists_move_and_delete))
                    }
                }
                else -> {
                    Button(
                        onClick = { onDelete(null, true) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError
                        )
                    ) {
                        Text(stringResource(R.string.lists_delete_items))
                    }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}

@Composable
fun ListPickerSheet(
    title: String,
    lists: List<SimpleList>,
    nameOf: (SimpleList) -> String,
    onDismiss: () -> Unit,
    onSelect: (SimpleList) -> Unit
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
                Text(text = title, style = MaterialTheme.typography.headlineSmall)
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
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = ListIcons.iconFor(
                                list.iconKey,
                                if (list.isShared) Icons.Rounded.Group
                                else Icons.AutoMirrored.Rounded.FormatListBulleted
                            ),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = nameOf(list),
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
private fun ErrorCard(message: String, onRetry: () -> Unit) {
    ErrorStateCard(message = message, onRetry = onRetry)
}

@Composable
private fun MessageCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    hint: String
) {
    StateCard(icon = icon, title = title, hint = hint)
}

@Composable
private fun EmptyCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    hint: String,
    actionLabel: String,
    onAction: () -> Unit
) {
    StateCard(icon = icon, title = title, hint = hint, actionLabel = actionLabel, onAction = onAction)
}
