package com.bookverse.contacts.ui.screens.settings

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import com.bookverse.contacts.data.model.MainTabsConfig
import com.bookverse.contacts.domain.call.CallBackgroundChoice
import com.bookverse.contacts.domain.call.CallBackgroundPreset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference

class PersonalizationSheetsTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun quickRepliesAreEditedRemovedAndSavedNormalized() {
        val saved = AtomicReference<List<String>>()
        composeRule.setContent {
            MaterialTheme {
                QuickRepliesSheet(
                    replies = listOf("Busy", "Later"),
                    onSave = saved::set,
                    onReset = {},
                    onDismiss = {},
                )
            }
        }

        composeRule.onNodeWithTag(quickReplyFieldTag(0)).performTextReplacement("  On my way  ")
        composeRule.onNodeWithTag(quickReplyRemoveTag(1)).performClick()
        composeRule.onNodeWithTag(QUICK_REPLIES_ADD_TAG).performClick()
        composeRule.onNodeWithTag(quickReplyFieldTag(1)).performTextInput("Call you back")
        composeRule.onNodeWithTag(QUICK_REPLIES_ADD_TAG).performClick()
        composeRule.onNodeWithTag(QUICK_REPLIES_SAVE_TAG).performClick()

        assertEquals(listOf("On my way", "Call you back"), saved.get())
    }

    @Test
    fun quickRepliesStopAtTheLimitAndCanBeRestored() {
        val reset = AtomicBoolean(false)
        composeRule.setContent {
            MaterialTheme {
                QuickRepliesSheet(
                    replies = (1..6).map { "Reply $it" },
                    onSave = {},
                    onReset = { reset.set(true) },
                    onDismiss = {},
                )
            }
        }

        composeRule.onNodeWithTag(QUICK_REPLIES_ADD_TAG).assertIsNotEnabled()
        composeRule.onNodeWithTag(QUICK_REPLIES_RESET_TAG).performClick()

        assertTrue(reset.get())
    }

    @Test
    fun callBackgroundEmitsThePresetAndAsksForAnImage() {
        val chosen = AtomicReference<CallBackgroundChoice>()
        val pickRequested = AtomicBoolean(false)
        composeRule.setContent {
            MaterialTheme {
                CallBackgroundSheet(
                    choice = CallBackgroundChoice.None,
                    customImage = null,
                    onChoiceSelected = chosen::set,
                    onPickImage = { pickRequested.set(true) },
                    onDismiss = {},
                )
            }
        }

        composeRule.onNodeWithTag(callBackgroundOptionTag(CallBackgroundPreset.OCEAN.name)).performScrollTo().performClick()
        composeRule.onNodeWithTag(callBackgroundOptionTag("image")).performScrollTo().performClick()

        assertEquals(CallBackgroundChoice.Preset(CallBackgroundPreset.OCEAN), chosen.get())
        assertTrue(pickRequested.get())
    }

    @Test
    fun mainTabsMoveAndOnlyOptionalTabsCanBeHidden() {
        val latest = AtomicReference(MainTabsConfig())
        val extrasHidden = AtomicReference(true)
        composeRule.setContent {
            var config by remember { mutableStateOf(MainTabsConfig()) }
            MaterialTheme {
                MainTabsSheet(
                    config = config,
                    extrasHidden = true,
                    onConfigChanged = {
                        config = it
                        latest.set(it)
                    },
                    onExtrasHiddenChanged = extrasHidden::set,
                    onDismiss = {},
                )
            }
        }

        composeRule.onNodeWithTag(mainTabMoveUpTag(MainTabsConfig.FAVORITES)).assertIsNotEnabled()
        composeRule.onNodeWithTag(mainTabMoveUpTag(MainTabsConfig.RECENTS)).assertIsEnabled().performClick()
        composeRule.onNodeWithTag(mainTabSwitchTag(MainTabsConfig.FAVORITES)).performClick()
        composeRule.onNodeWithTag(mainTabSwitchTag(MainTabsConfig.EXTRAS)).performClick()
        composeRule.onNodeWithTag(mainTabRowTag(MainTabsConfig.CONTACTS)).assertIsDisplayed()
        composeRule.onNodeWithTag(mainTabSwitchTag(MainTabsConfig.CONTACTS)).assertDoesNotExist()
        composeRule.onNodeWithTag(mainTabSwitchTag(MainTabsConfig.RECENTS)).assertDoesNotExist()

        assertEquals(listOf("favorites", "history", "contacts", "extras"), latest.get().order)
        assertEquals(setOf("favorites"), latest.get().hidden)
        assertEquals(false, extrasHidden.get())
    }
}
