package com.bookverse.contacts.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReorderPolicyTest {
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

    @Test
    fun listTarget_changesOnlyPastTheMiddleOfTheNextRow() {
        val rows = rows("a" to 100f, "b" to 100f, "c" to 100f)
        assertNull(reorderListTargetKey("a", 0f, rows))
        assertNull(reorderListTargetKey("a", 50f, rows))
        assertEquals("b", reorderListTargetKey("a", 60f, rows))
        assertEquals("b", reorderListTargetKey("c", 140f, rows))
    }

    @Test
    fun listTarget_skipsSeveralRowsInOneFastMove() {
        val rows = rows("a" to 100f, "b" to 100f, "c" to 100f, "d" to 100f)
        assertEquals("d", reorderListTargetKey("a", 900f, rows))
        assertEquals("a", reorderListTargetKey("d", -900f, rows))
    }

    @Test
    fun listTarget_rowsOfDifferentHeightsDoNotSwapBack() {
        val dragged = "short"
        val before = rows(dragged to 100f, "tall" to 200f)
        val after = rows("tall" to 200f, dragged to 100f)
        val swapTop = (0..300).first { reorderListTargetKey(dragged, it.toFloat(), before) == "tall" }
        assertNull(reorderListTargetKey(dragged, swapTop.toFloat(), after))
        assertNull(reorderListTargetKey(dragged, swapTop - 5f, after))
    }

    @Test
    fun listTarget_draggedRowNotVisible_returnsNull() {
        assertNull(reorderListTargetKey("z", 50f, rows("a" to 100f)))
    }

    private fun rows(vararg heights: Pair<String, Float>): List<ReorderItem> {
        var top = 0f
        return heights.mapIndexed { index, (key, height) ->
            ReorderItem(key, index, Offset(0f, top), Size(100f, height)).also { top += height }
        }
    }
}
