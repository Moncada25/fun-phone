package com.bookverse.contacts.ui.screens.contacts

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import com.bookverse.contacts.ui.components.ReorderState
import com.bookverse.contacts.ui.components.moveItem
import com.bookverse.contacts.ui.components.rememberReorderState
import com.bookverse.contacts.ui.components.reorderGestures
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class FavoritesReorderGestureTest {
    @get:Rule
    val rule = createComposeRule()

    private val items = mutableStateListOf<String>()
    private val gridState = LazyGridState()
    private lateinit var state: ReorderState
    private var lifts = 0
    private var drops = 0

    @Test
    fun longPressLiftsAndDraggingToTheNextCardFollowsTheFinger() {
        showGrid(count = 6)
        val grid = rule.onNodeWithTag(GRID)
        grid.performTouchInput {
            down(Offset(width * 0.25f, width * 0.25f))
            advanceEventTime(LONG_PRESS_MS)
            moveBy(Offset(1f, 0f))
        }
        rule.runOnIdle {
            assertEquals("0", state.draggingKey)
            assertEquals(1, lifts)
        }
        grid.performTouchInput { moveBy(Offset(width * 0.5f, 0f)) }
        rule.runOnIdle {
            assertEquals(listOf("1", "0", "2", "3", "4", "5"), items.toList())
            val translation = state.translationFor("0")
            assertEquals(1f, translation.x, 1f)
            assertEquals(0f, translation.y, 1f)
        }
        grid.performTouchInput { up() }
        rule.runOnIdle {
            assertEquals(1, drops)
            assertNull(state.draggingKey)
            assertNull(state.liftedKey)
        }
    }

    @Test
    fun swipingWithoutLongPressScrollsInsteadOfReordering() {
        showGrid(count = 40)
        rule.onNodeWithTag(GRID).performTouchInput {
            down(Offset(width * 0.25f, height * 0.8f))
            repeat(5) { moveBy(Offset(0f, -height * 0.1f)) }
            up()
        }
        rule.runOnIdle {
            assertEquals(0, lifts)
            assertTrue(gridState.canScrollBackward)
            assertEquals(List(40) { it.toString() }, items.toList())
        }
    }

    @Test
    fun holdingAtTheBottomEdgeScrollsAndKeepsTheCard() {
        showGrid(count = 40)
        val grid = rule.onNodeWithTag(GRID)
        grid.performTouchInput {
            down(Offset(width * 0.25f, width * 0.25f))
            advanceEventTime(LONG_PRESS_MS)
            moveTo(Offset(width * 0.25f, height - 2f))
        }
        rule.waitUntil(timeoutMillis = 5_000) { items.indexOf("0") > 12 }
        rule.runOnIdle { assertEquals("0", state.draggingKey) }
        grid.performTouchInput { up() }
        rule.runOnIdle { assertEquals(1, drops) }
    }

    private fun showGrid(count: Int) {
        items.addAll(List(count) { it.toString() })
        rule.setContent {
            state = rememberReorderState(
                gridState = gridState,
                indexOf = items::indexOf,
                onLift = { lifts++ },
                onMove = { from, to -> items.moveItem(from, to) },
                onDrop = { drops++ },
            )
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                state = gridState,
                modifier = Modifier.size(200.dp, 400.dp).testTag(GRID).reorderGestures(state),
            ) {
                items(items, key = { it }) { Box(Modifier.size(100.dp)) }
            }
        }
    }

    private companion object {
        const val GRID = "grid"
        const val LONG_PRESS_MS = 1_000L
    }
}
