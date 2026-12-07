package com.bookverse.contacts.ui.components

import androidx.activity.ComponentActivity
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class SelectionControlsTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun filterChipReportsSelectionAndToggles() {
        var selected by mutableStateOf(false)
        rule.setContent {
            MaterialTheme {
                AppFilterChip(
                    selected = selected,
                    onClick = { selected = !selected },
                    label = "Food",
                )
            }
        }

        rule.onNodeWithText("Food").assertIsNotSelected().performClick()
        rule.onNodeWithText("Food").assertIsSelected()
    }

    @Test
    fun checkboxRowTogglesFromTheWholeRow() {
        var checked by mutableStateOf(false)
        rule.setContent {
            MaterialTheme {
                CheckboxListRow(
                    title = "Work",
                    checked = checked,
                    onCheckedChange = { checked = it },
                )
            }
        }

        rule.onNodeWithText("Work")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Checkbox))
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.ToggleableState, ToggleableState.Off))
            .assertHeightIsAtLeast(ListRowDefaults.MinHeight)
            .performClick()
        rule.runOnIdle { assertEquals(true, checked) }
    }

    @Test
    fun radioRowsSelectOneOption() {
        var choice by mutableStateOf("Easy")
        rule.setContent {
            MaterialTheme {
                GroupedCard(
                    items = listOf("Easy", "Hard").map { option ->
                        {
                            RadioListRow(
                                title = option,
                                selected = choice == option,
                                onClick = { choice = option },
                            )
                        }
                    },
                )
            }
        }

        rule.onNodeWithText("Hard")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton))
            .assertIsNotSelected()
            .performClick()
        rule.onNodeWithText("Hard").assertIsSelected()
        rule.onNodeWithText("Easy").assertIsNotSelected()
    }
}
