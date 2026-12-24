package com.bookverse.contacts.ui.screens.contacts

import androidx.compose.ui.geometry.Offset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FavoritesReorderStateTest {
    private val slots = listOf(
        ReorderSlot("a", Offset(50f, 50f)),
        ReorderSlot("b", Offset(150f, 50f)),
        ReorderSlot("c", Offset(50f, 150f)),
        ReorderSlot("d", Offset(150f, 150f)),
    )

    @Test
    fun target_overNextCard_returnsNextCard() {
        assertEquals("b", reorderTargetKey("a", Offset(110f, 50f), slots))
    }

    @Test
    fun target_overDiagonalCard_returnsThatCard() {
        assertEquals("a", reorderTargetKey("d", Offset(60f, 60f), slots))
    }

    @Test
    fun target_justPastTheMidpoint_keepsPositionToAvoidFlicker() {
        assertNull(reorderTargetKey("a", Offset(102f, 50f), slots))
        assertNull(reorderTargetKey("b", Offset(98f, 50f), slots))
    }

    @Test
    fun target_outsideTheGrid_returnsNearestCard() {
        assertEquals("d", reorderTargetKey("a", Offset(400f, 900f), slots))
    }

    @Test
    fun target_draggedCardNotVisible_returnsNull() {
        assertNull(reorderTargetKey("z", Offset(50f, 50f), slots))
        assertNull(reorderTargetKey("a", Offset(50f, 50f), emptyList()))
    }

    @Test
    fun move_forwardAndBackward_landsOnTheTargetIndex() {
        val items = mutableListOf("a", "b", "c")
        items.moveItem(0, 1)
        assertEquals(listOf("b", "a", "c"), items)
        items.moveItem(1, 2)
        assertEquals(listOf("b", "c", "a"), items)
        items.moveItem(2, 0)
        assertEquals(listOf("a", "b", "c"), items)
    }

    @Test
    fun autoScroll_onlyRunsNearTheEdgesAndIsCapped() {
        assertEquals(0f, autoScrollSpeed(500f, 1000f, 100f, 800f), 0f)
        assertEquals(-400f, autoScrollSpeed(50f, 1000f, 100f, 800f), 0f)
        assertEquals(400f, autoScrollSpeed(950f, 1000f, 100f, 800f), 0f)
        assertEquals(-800f, autoScrollSpeed(-300f, 1000f, 100f, 800f), 0f)
        assertEquals(800f, autoScrollSpeed(1300f, 1000f, 100f, 800f), 0f)
        assertEquals(0f, autoScrollSpeed(0f, 0f, 100f, 800f), 0f)
    }

    @Test
    fun reconcile_keepsTheUserOrderAndAppliesContactChanges() {
        val current = listOf("c" to 1, "a" to 1, "b" to 1)
        val latest = listOf("a" to 2, "c" to 2, "d" to 2)
        assertEquals(listOf("c" to 2, "a" to 2, "d" to 2), current.reconciledWith(latest) { it.first })
    }
}
