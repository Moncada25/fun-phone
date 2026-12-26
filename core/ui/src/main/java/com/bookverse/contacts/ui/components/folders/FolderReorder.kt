package com.bookverse.contacts.ui.components.folders

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import com.bookverse.contacts.ui.components.ReorderState
import com.bookverse.contacts.ui.components.moveItem
import com.bookverse.contacts.ui.components.rememberReorderState

const val FOLDER_LIFT_SCALE_DELTA = 0.03f

@Stable
class FolderReorder<T> internal constructor(
    val items: List<T>,
    val state: ReorderState,
)

fun <T> List<T>.inSavedOrder(savedOrder: List<Long>, id: (T) -> Long): List<T> {
    val position = savedOrder.withIndex().associate { (index, folderId) -> folderId to index }
    return sortedBy { position[id(it)] ?: Int.MAX_VALUE }
}

@Composable
fun <T> rememberFolderReorder(
    folders: List<T>,
    savedOrder: List<Long>,
    listState: LazyListState,
    id: (T) -> Long,
    onOrderChanged: (List<Long>) -> Unit,
): FolderReorder<T> {
    val haptics = LocalHapticFeedback.current
    val ordered = remember(folders, savedOrder) { folders.inSavedOrder(savedOrder, id) }
    val items = remember { mutableStateListOf<T>().apply { addAll(ordered) } }

    LaunchedEffect(ordered) {
        if (items.toList() != ordered) {
            items.clear()
            items.addAll(ordered)
        }
    }

    val state = rememberReorderState(
        listState = listState,
        leadingItems = 0,
        indexOf = { key -> items.indexOfFirst { id(it).toString() == key } },
        onLift = { haptics.performHapticFeedback(HapticFeedbackType.LongPress) },
        onMove = { from, to ->
            items.moveItem(from, to)
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        },
        onDrop = {
            val newOrder = items.map(id)
            if (newOrder != ordered.map(id)) onOrderChanged(newOrder)
        },
    )
    return remember(items, state) { FolderReorder(items, state) }
}
