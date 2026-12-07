package com.bookverse.contacts.ui.components

import androidx.activity.ComponentActivity
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Inbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class StateViewsTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun emptyStateExposesTitleAsHeadingAndRunsBothActions() {
        var primary = 0
        var secondary = 0
        rule.setContent {
            MaterialTheme {
                EmptyState(
                    title = "Nothing here",
                    icon = Icons.Default.Inbox,
                    description = "Add the first item",
                    primaryAction = StateAction(label = "Add", onClick = { primary++ }),
                    secondaryAction = StateAction(label = "Show all", onClick = { secondary++ }),
                    hint = "Hint text",
                )
            }
        }

        rule.onNodeWithText("Nothing here")
            .assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
        rule.onNodeWithText("Add the first item").assertIsDisplayed()
        rule.onNodeWithText("Hint text").assertIsDisplayed()
        rule.onNodeWithText("Add").performClick()
        rule.onNodeWithText("Show all").performClick()
        rule.runOnIdle {
            assertEquals(1, primary)
            assertEquals(1, secondary)
        }
    }

    @Test
    fun disabledPrimaryActionCannotRun() {
        var primary = 0
        rule.setContent {
            MaterialTheme {
                EmptyState(
                    title = "Nothing here",
                    primaryAction = StateAction(label = "Add", onClick = { primary++ }, enabled = false),
                    size = StateViewSize.Compact,
                )
            }
        }

        rule.onNodeWithText("Add").assertIsNotEnabled().performClick()
        rule.runOnIdle { assertEquals(0, primary) }
    }

    @Test
    fun inlineErrorAnnouncesMessageAndRetries() {
        var retries = 0
        rule.setContent {
            MaterialTheme {
                ErrorState(
                    message = "Could not load",
                    retryAction = StateAction(label = "Retry", onClick = { retries++ }),
                    size = StateViewSize.Inline,
                )
            }
        }

        rule.onNodeWithText("Could not load")
            .assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.LiveRegion))
        rule.onNodeWithText("Retry").performClick()
        rule.runOnIdle { assertEquals(1, retries) }
    }

    @Test
    fun loadingStateShowsItsMessage() {
        rule.setContent {
            MaterialTheme {
                LoadingState(message = "Loading items", size = StateViewSize.Inline)
            }
        }

        rule.onNodeWithText("Loading items").assertIsDisplayed()
    }
}
