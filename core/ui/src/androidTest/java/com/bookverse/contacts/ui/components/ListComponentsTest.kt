package com.bookverse.contacts.ui.components

import androidx.activity.ComponentActivity
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class ListComponentsTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun sectionHeaderIsAHeading() {
        rule.setContent {
            MaterialTheme {
                SectionHeader(text = "General", description = "Basic options")
            }
        }

        rule.onNodeWithText("General")
            .assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
        rule.onNodeWithText("Basic options").assertIsDisplayed()
    }

    @Test
    fun clickableRowIsAButtonWithTheSharedMinimumHeight() {
        var clicks = 0
        rule.setContent {
            MaterialTheme {
                GroupedCard(
                    items = listOf(
                        {
                            ListRow(
                                title = "Theme",
                                supportingText = "Light",
                                leadingIcon = Icons.Default.Settings,
                                trailing = { ListRowChevron() },
                                onClick = { clicks++ },
                            )
                        },
                        { ListRow(title = "Version") },
                    ),
                )
            }
        }

        rule.onNodeWithText("Theme", useUnmergedTree = true).assertIsDisplayed()
        rule.onNodeWithText("Light")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
            .assertHeightIsAtLeast(ListRowDefaults.MinHeight)
            .performClick()
        rule.runOnIdle { assertEquals(1, clicks) }
    }

    @Test
    fun switchRowTogglesFromTheWholeRow() {
        var checked = false
        rule.setContent {
            MaterialTheme {
                AppCard {
                    SwitchListRow(
                        title = "Vibrate",
                        checked = checked,
                        onCheckedChange = { checked = it },
                    )
                    Text("Footer")
                }
            }
        }

        rule.onNodeWithText("Vibrate")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Switch))
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.ToggleableState, ToggleableState.Off))
            .performClick()
        rule.runOnIdle { assertEquals(true, checked) }
    }
}
