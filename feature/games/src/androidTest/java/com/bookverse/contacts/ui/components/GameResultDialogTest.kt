package com.bookverse.contacts.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class GameResultDialogTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun showsStatsAndNewBestAndRunsBothActions() {
        val clicks = mutableListOf<String>()
        composeRule.setContent {
            MaterialTheme {
                GameResultDialog(
                    title = "Title",
                    tone = GameResultTone.LOSS,
                    stats = listOf(GameResultStat("Score", "17"), GameResultStat("Best", "17")),
                    newBest = true,
                    primaryText = "Again",
                    onPrimaryClick = { clicks += "primary" },
                    secondaryText = "Mode",
                    onSecondaryClick = { clicks += "secondary" },
                    onDismiss = {},
                )
            }
        }

        composeRule.onNodeWithText("Title").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Score: 17").assertIsDisplayed()
        composeRule.onNodeWithTag(GAME_RESULT_NEW_BEST_TAG).assertIsDisplayed()
        composeRule.onNodeWithTag(GAME_RESULT_PRIMARY_TAG).performClick()
        composeRule.onNodeWithTag(GAME_RESULT_SECONDARY_TAG).performClick()
        assertEquals(listOf("primary", "secondary"), clicks)
    }

    @Test
    fun hidesOptionalPartsWhenTheyAreNotGiven() {
        composeRule.setContent {
            MaterialTheme {
                GameResultDialog(
                    title = "Title",
                    tone = GameResultTone.WIN,
                    message = "Message",
                    primaryText = "Again",
                    onPrimaryClick = {},
                    onDismiss = {},
                )
            }
        }

        composeRule.onNodeWithText("Message").assertIsDisplayed()
        composeRule.onNodeWithTag(GAME_RESULT_NEW_BEST_TAG).assertDoesNotExist()
        composeRule.onNodeWithTag(GAME_RESULT_SECONDARY_TAG).assertDoesNotExist()
    }
}
