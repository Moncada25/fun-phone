package com.bookverse.contacts.ui.components

import androidx.activity.ComponentActivity
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.bookverse.contacts.core.ui.R
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalMaterial3Api::class)
class SelectionTopBarTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun showsCountAndRunsEveryAction() {
        var count by mutableIntStateOf(1)
        var allSelected by mutableStateOf(false)
        var cleared = 0
        var deleted = 0
        rule.setContent {
            MaterialTheme {
                SelectionTopBar(
                    selectedCount = count,
                    allSelected = allSelected,
                    onClearSelection = { cleared++ },
                    onToggleSelectAll = {
                        allSelected = !allSelected
                        count = if (allSelected) 3 else 1
                    },
                    onDelete = { deleted++ },
                )
            }
        }

        rule.onNodeWithText(plural(1)).assertIsDisplayed()
        rule.onNodeWithContentDescription(text(R.string.select_all)).performClick()
        rule.onNodeWithText(plural(3)).assertIsDisplayed()
        rule.onNodeWithContentDescription(text(R.string.deselect_all)).assertIsDisplayed()
        rule.onNodeWithContentDescription(text(R.string.delete)).performClick()
        rule.onNodeWithContentDescription(text(R.string.cancel)).performClick()
        rule.runOnIdle {
            assertEquals(1, deleted)
            assertEquals(1, cleared)
        }
    }

    private fun text(id: Int): String = rule.activity.getString(id)

    private fun plural(count: Int): String =
        rule.activity.resources.getQuantityString(R.plurals.selection_count, count, count)
}
