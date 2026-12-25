package com.bookverse.contacts.ui.screens.contacts

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Share
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.TouchInjectionScope
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import com.bookverse.contacts.ui.components.ActionFanContent
import com.bookverse.contacts.ui.components.ActionFanItem
import com.bookverse.contacts.ui.components.ActionFanOverlay
import com.bookverse.contacts.ui.components.ActionFanState
import com.bookverse.contacts.ui.components.actionFanGestures
import com.bookverse.contacts.ui.components.actionFanItem
import com.bookverse.contacts.ui.components.rememberActionFanState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class FavoritesActionFanGestureTest {
    @get:Rule
    val rule = createComposeRule()

    private val gridState = LazyGridState()
    private lateinit var state: ActionFanState
    private val chosen = mutableListOf<Pair<String, Int>>()
    private var clicks = 0

    @Test
    fun slidingOntoAnActionAndReleasingRunsIt() {
        showGrid()
        rule.onNodeWithTag(GRID).performTouchInput { longPress() }
        rule.runOnIdle { assertEquals(CARD, state.openKey) }
        rule.onNodeWithTag(GRID).performTouchInput { moveTo(firstAction()) }
        rule.runOnIdle { assertEquals(0, state.hoveredIndex) }
        rule.onNodeWithText(LABELS.first()).assertIsDisplayed()
        rule.onNodeWithTag(GRID).performTouchInput { up() }
        rule.runOnIdle {
            assertEquals(listOf(CARD to 0), chosen)
            assertNull(state.openKey)
            assertEquals(0, clicks)
        }
    }

    @Test
    fun releasingAwayFromTheActionsCancels() {
        showGrid()
        rule.onNodeWithTag(GRID).performTouchInput {
            longPress()
            moveTo(firstAction())
            moveTo(finger())
            up()
        }
        rule.runOnIdle {
            assertTrue(chosen.isEmpty())
            assertNull(state.openKey)
            assertEquals(0, clicks)
        }
    }

    @Test
    fun aCancelledTouchNeverRunsTheHoveredAction() {
        showGrid()
        rule.onNodeWithTag(GRID).performTouchInput {
            longPress()
            moveTo(firstAction())
            cancel()
        }
        rule.runOnIdle {
            assertTrue(chosen.isEmpty())
            assertNull(state.openKey)
        }
    }

    @Test
    fun releasingWithoutSlidingKeepsTheFanOpenForATap() {
        showGrid()
        rule.onNodeWithTag(GRID).performTouchInput {
            longPress()
            up()
        }
        rule.runOnIdle { assertTrue(state.pinned) }
        rule.onNodeWithContentDescription(LABELS[2]).performClick()
        rule.runOnIdle {
            assertEquals(listOf(CARD to 2), chosen)
            assertFalse(state.pinned)
        }
    }

    @Test
    fun tappingOutsideAPinnedFanClosesIt() {
        showGrid()
        rule.onNodeWithTag(GRID).performTouchInput {
            longPress()
            up()
        }
        rule.waitForIdle()
        rule.onNodeWithTag(ROOT).performTouchInput {
            down(Offset(width * 0.5f, height * 0.95f))
            up()
        }
        rule.runOnIdle {
            assertNull(state.openKey)
            assertTrue(chosen.isEmpty())
            assertEquals(0, clicks)
        }
    }

    @Test
    fun aShortTapStillOpensTheCard() {
        showGrid()
        rule.onNodeWithTag(GRID).performTouchInput {
            down(finger())
            up()
        }
        rule.runOnIdle {
            assertEquals(1, clicks)
            assertNull(state.openKey)
        }
    }

    @Test
    fun swipingScrollsWithoutOpeningTheFan() {
        showGrid()
        rule.onNodeWithTag(GRID).performTouchInput {
            down(finger())
            repeat(5) { moveBy(Offset(0f, -height * 0.08f)) }
            up()
        }
        rule.runOnIdle {
            assertNull(state.openKey)
            assertTrue(gridState.canScrollBackward)
        }
    }

    private fun TouchInjectionScope.finger() = Offset(width * 0.5f, 250.dp.toPx())

    private fun TouchInjectionScope.firstAction() = finger() + Offset(-83.dp.toPx(), -48.dp.toPx())

    private fun TouchInjectionScope.longPress() {
        down(finger())
        advanceEventTime(LONG_PRESS_MS)
        moveBy(Offset(1f, 0f))
    }

    private fun showGrid() {
        rule.setContent {
            state = rememberActionFanState(
                gridState = gridState,
                topInset = 0.dp,
                bottomInset = 0.dp,
                contentFor = { ActionFanContent("Ana", ITEMS) },
                onOpen = {},
                onHover = {},
                onAction = { key, index -> chosen += key to index },
            )
            Box(Modifier.size(300.dp, 500.dp).testTag(ROOT)) {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    state = gridState,
                    modifier = Modifier.size(300.dp, 500.dp).testTag(GRID).actionFanGestures(state),
                ) {
                    items(List(40) { it.toString() }, key = { it }) { id ->
                        Box(
                            Modifier
                                .actionFanItem(state, id)
                                .size(100.dp)
                                .clickable { clicks++ },
                        )
                    }
                }
                ActionFanOverlay(state)
            }
        }
    }

    private companion object {
        const val GRID = "grid"
        const val ROOT = "root"
        const val CARD = "7"
        const val LONG_PRESS_MS = 1_000L
        val LABELS = listOf("Call", "Message", "WhatsApp", "Remove")
        val ITEMS = listOf(
            Icons.Default.Call,
            Icons.Default.Email,
            Icons.Default.Share,
            Icons.Default.Delete,
        ).mapIndexed { index, icon -> ActionFanItem(icon, LABELS[index]) }
    }
}
