package com.bookverse.contacts.ui.screens.notes.workspace

import org.junit.Assert.assertEquals
import org.junit.Test

class ReorderTargetTest {
    private val items = listOf(
        ItemBounds(index = 0, top = 0, bottom = 100),
        ItemBounds(index = 1, top = 100, bottom = 200),
        ItemBounds(index = 2, top = 200, bottom = 400),
    )

    @Test
    fun target_centerPastNextItem_returnsNextIndex() {
        assertEquals(1, reorderTargetIndex(draggedIndex = 0, draggedCenterY = 151, items = items))
    }

    @Test
    fun target_centerBeforeNextItemCenter_returnsSameIndex() {
        assertEquals(0, reorderTargetIndex(draggedIndex = 0, draggedCenterY = 149, items = items))
    }

    @Test
    fun target_centerWithinSelf_returnsSameIndex() {
        assertEquals(1, reorderTargetIndex(draggedIndex = 1, draggedCenterY = 150, items = items))
    }

    @Test
    fun target_centerPastPreviousItem_returnsPreviousIndex() {
        assertEquals(1, reorderTargetIndex(draggedIndex = 2, draggedCenterY = 149, items = items))
    }

    @Test
    fun target_aboveFirst_returnsZero() {
        assertEquals(0, reorderTargetIndex(draggedIndex = 2, draggedCenterY = -500, items = items))
    }

    @Test
    fun target_belowLast_returnsLastIndex() {
        assertEquals(2, reorderTargetIndex(draggedIndex = 0, draggedCenterY = 9_000, items = items))
    }

    @Test
    fun target_emptyItems_returnsDraggedIndex() {
        assertEquals(3, reorderTargetIndex(draggedIndex = 3, draggedCenterY = 10, items = emptyList()))
    }
}
