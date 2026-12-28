package com.carlese.simplelist.app.util

import com.carlese.simplelist.app.data.model.ListItem
import com.carlese.simplelist.app.data.model.TodoTask

/**
 * List display order: active items first, then completed ones. Inside each group,
 * manually dragged items follow their position; the others keep insertion order
 * (oldest first, newest last). Items added together keep their batch order.
 */
val listItemOrder: Comparator<ListItem> =
    compareBy<ListItem> { it.checked }
        .thenBy { it.position ?: Int.MAX_VALUE }
        .thenBy { it.createdAt?.seconds ?: Long.MIN_VALUE }
        .thenBy { it.createdAt?.nanoseconds ?: Int.MIN_VALUE }
        .thenBy { it.sortIndex }
        .thenBy { it.name.lowercase() }

/** Same ordering rules for to-do tasks. */
val todoTaskOrder: Comparator<TodoTask> =
    compareBy<TodoTask> { it.completed }
        .thenBy { it.position ?: Int.MAX_VALUE }
        .thenBy { it.createdAt?.seconds ?: Long.MIN_VALUE }
        .thenBy { it.createdAt?.nanoseconds ?: Int.MIN_VALUE }
        .thenBy { it.sortIndex }
        .thenBy { it.title.lowercase() }
