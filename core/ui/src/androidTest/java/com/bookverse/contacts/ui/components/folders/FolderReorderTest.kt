package com.bookverse.contacts.ui.components.folders

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import com.bookverse.contacts.ui.components.reorderGestures
import com.bookverse.contacts.ui.components.reorderableItem
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class FolderReorderTest {
    @get:Rule
    val rule = createComposeRule()

    private var folders by mutableStateOf(emptyList<Long>())
    private var savedOrder by mutableStateOf(listOf(3L, 1L, 2L))
    private val saves = mutableListOf<List<Long>>()
    private lateinit var reorder: FolderReorder<Long>

    @Test
    fun foldersThatLoadLateOrAreClearedDoNotReplaceTheSavedOrder() {
        showFolders()
        rule.runOnIdle { folders = listOf(1L, 2L, 3L) }
        rule.runOnIdle { assertEquals(listOf(3L, 1L, 2L), reorder.items.toList()) }
        rule.runOnIdle { folders = emptyList() }
        rule.runOnIdle { assertEquals(emptyList<List<Long>>(), saves) }
    }

    @Test
    fun theDraggedFolderFollowsTheFingerAndTheOrderIsSavedOnceOnDrop() {
        folders = listOf(1L, 2L, 3L)
        showFolders()
        val list = rule.onNodeWithTag(LIST)
        list.performTouchInput {
            down(Offset(centerX, height * 0.1f))
            advanceEventTime(LONG_PRESS_MS)
            moveBy(Offset(0f, 1f))
        }
        repeat(6) { list.performTouchInput { moveBy(Offset(0f, height * 0.1f)) } }
        rule.runOnIdle {
            assertEquals(listOf(1L, 2L, 3L), reorder.items.toList())
            assertEquals(emptyList<List<Long>>(), saves)
        }
        list.performTouchInput { up() }
        rule.runOnIdle { assertEquals(listOf(listOf(1L, 2L, 3L)), saves) }
    }

    private fun showFolders() {
        rule.setContent {
            val listState = rememberLazyListState()
            reorder = rememberFolderReorder(
                folders = folders,
                savedOrder = savedOrder,
                listState = listState,
                id = { it },
                onOrderChanged = {
                    saves += it
                    savedOrder = it
                },
            )
            LazyColumn(
                state = listState,
                modifier = Modifier.size(200.dp, 400.dp).testTag(LIST).reorderGestures(reorder.state),
            ) {
                items(reorder.items, key = { it.toString() }) { folder ->
                    Box(
                        Modifier
                            .reorderableItem(this, reorder.state, folder.toString(), RectangleShape)
                            .fillMaxWidth()
                            .height(100.dp),
                    )
                }
            }
        }
        rule.waitForIdle()
    }

    private companion object {
        const val LIST = "list"
        const val LONG_PRESS_MS = 1_000L
    }
}
