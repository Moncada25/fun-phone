package com.bookverse.contacts.ui.components

import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size

internal interface ReorderLayout {
    val viewportHeight: Float
    val firstVisibleIndex: Int

    fun visibleItems(): List<ReorderItem>

    fun targetKey(dragged: ReorderItem, draggedTopLeft: Offset, items: List<ReorderItem>): String?

    fun holdScrollPosition()

    suspend fun scrollBy(pixels: Float)
}

internal class GridReorderLayout(
    private val state: LazyGridState,
    private val leadingItems: Int = 0,
) : ReorderLayout {
    override val viewportHeight: Float
        get() = state.layoutInfo.viewportSize.height.toFloat()
    override val firstVisibleIndex: Int
        get() = state.firstVisibleItemIndex - leadingItems

    override fun visibleItems(): List<ReorderItem> {
        val info = state.layoutInfo
        return info.visibleItemsInfo.mapNotNull { item ->
            (item.key as? String)?.let { key ->
                ReorderItem(
                    key = key,
                    index = item.index - leadingItems,
                    topLeft = Offset(item.offset.x.toFloat(), (item.offset.y - info.viewportStartOffset).toFloat()),
                    size = Size(item.size.width.toFloat(), item.size.height.toFloat()),
                )
            }
        }
    }

    override fun targetKey(dragged: ReorderItem, draggedTopLeft: Offset, items: List<ReorderItem>): String? =
        reorderTargetKey(
            draggedKey = dragged.key,
            draggedCenter = dragged.copy(topLeft = draggedTopLeft).center,
            slots = items.map { ReorderSlot(it.key, it.center) },
        )

    override fun holdScrollPosition() =
        state.requestScrollToItem(state.firstVisibleItemIndex, state.firstVisibleItemScrollOffset)

    override suspend fun scrollBy(pixels: Float) {
        val firstTop = visibleItems().firstOrNull { it.index == 0 }?.topLeft?.y
        val hasHeader = leadingItems > 0 && firstTop != null
        state.scrollBy(if (hasHeader) pixels.coerceAtLeast(firstTop.coerceAtMost(0f)) else pixels)
    }
}

internal class ListReorderLayout(
    private val state: LazyListState,
    private val leadingItems: Int,
) : ReorderLayout {
    override val viewportHeight: Float
        get() = state.layoutInfo.viewportSize.height.toFloat()
    override val firstVisibleIndex: Int
        get() = state.firstVisibleItemIndex - leadingItems

    override fun visibleItems(): List<ReorderItem> {
        val info = state.layoutInfo
        return info.visibleItemsInfo.mapNotNull { item ->
            (item.key as? String)?.let { key ->
                ReorderItem(
                    key = key,
                    index = item.index - leadingItems,
                    topLeft = Offset(0f, (item.offset - info.viewportStartOffset).toFloat()),
                    size = Size(info.viewportSize.width.toFloat(), item.size.toFloat()),
                )
            }
        }
    }

    override fun targetKey(dragged: ReorderItem, draggedTopLeft: Offset, items: List<ReorderItem>): String? =
        reorderListTargetKey(dragged.key, draggedTopLeft.y, items)

    override fun holdScrollPosition() =
        state.requestScrollToItem(state.firstVisibleItemIndex, state.firstVisibleItemScrollOffset)

    override suspend fun scrollBy(pixels: Float) {
        val firstTop = visibleItems().firstOrNull { it.index == 0 }?.topLeft?.y
        state.scrollBy(if (firstTop == null) pixels else pixels.coerceAtLeast(firstTop.coerceAtMost(0f)))
    }
}
