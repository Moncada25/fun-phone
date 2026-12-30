package com.bookverse.contacts.ui.screens.settings

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import com.bookverse.contacts.domain.call.CallBackgroundChoice
import com.bookverse.contacts.domain.call.CallBackgroundPreset
import com.bookverse.contacts.ui.screens.calls.callBackgroundOptionTag
import com.bookverse.contacts.domain.call.IncomingCallDisplay
import com.bookverse.contacts.settings.AnimationSpeed
import com.bookverse.contacts.settings.GlassEffects
import com.bookverse.contacts.settings.NavigationLabelMode
import com.bookverse.contacts.settings.TransitionType
import com.bookverse.contacts.ui.screens.calls.IN_CALL_MUTE_TAG
import com.bookverse.contacts.ui.theme.AccentBarStyle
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
    fun callAppearanceEmitsTheAnswerStyleAndTheBackground() {
        val answerStyle = AtomicReference<String>()
        val chosen = AtomicReference<CallBackgroundChoice>()
        val pickRequested = AtomicBoolean(false)
        composeRule.setContent {
            MaterialTheme {
                CallAppearanceSheet(
                    answerStyles = CALL_ANSWER_STYLE_OPTIONS,
                    selectedAnswerStyle = "ring",
                    background = CallBackgroundChoice.None,
                    onAnswerStyleSelected = answerStyle::set,
                    onBackgroundSelected = chosen::set,
                    onPickImage = { pickRequested.set(true) },
                    onDismiss = {},
                )
            }
        }

        composeRule.onNodeWithTag(callAnswerStyleOptionTag("swipe")).performScrollTo().performClick()
        composeRule.onNodeWithTag(callBackgroundOptionTag(CallBackgroundPreset.OCEAN.name)).performScrollTo().performClick()
        composeRule.onNodeWithTag(callBackgroundOptionTag("image")).performScrollTo().performClick()

        assertEquals("swipe", answerStyle.get())
        assertEquals(CallBackgroundChoice.Preset(CallBackgroundPreset.OCEAN), chosen.get())
        assertTrue(pickRequested.get())
    }

    @Test
    fun callAppearanceOffersEveryBackgroundAndMarksTheChosenOne() {
        val chosen = AtomicReference<CallBackgroundChoice>()
        composeRule.setContent {
            MaterialTheme {
                CallAppearanceSheet(
                    answerStyles = CALL_ANSWER_STYLE_OPTIONS,
                    selectedAnswerStyle = "ring",
                    background = CallBackgroundChoice.Preset(CallBackgroundPreset.PLUM),
                    onAnswerStyleSelected = {},
                    onBackgroundSelected = chosen::set,
                    onPickImage = {},
                    onDismiss = {},
                )
            }
        }

        CallBackgroundPreset.entries.forEach { preset ->
            val tile = composeRule.onNodeWithTag(callBackgroundOptionTag(preset.name)).performScrollTo()
            if (preset == CallBackgroundPreset.PLUM) tile.assertIsSelected() else tile.assertIsNotSelected()
        }
        composeRule.onNodeWithTag(callBackgroundOptionTag(CallBackgroundPreset.PEAKS.name)).performClick()

        assertEquals(CallBackgroundChoice.Preset(CallBackgroundPreset.PEAKS), chosen.get())
    }

    @Test
    fun callAppearanceTogglesItsOptions() {
        val nameAtTop = AtomicReference<Boolean>()
        composeRule.setContent {
            MaterialTheme {
                CallAppearanceSheet(
                    answerStyles = CALL_ANSWER_STYLE_OPTIONS,
                    selectedAnswerStyle = "ring",
                    background = CallBackgroundChoice.None,
                    onAnswerStyleSelected = {},
                    onBackgroundSelected = {},
                    onPickImage = {},
                    onDismiss = {},
                    options = listOf(
                        SettingsItemModel(
                            key = "incoming_name_top",
                            icon = Icons.Default.Settings,
                            title = "Name at the top",
                            description = "Moves the name",
                            onClick = {},
                            toggle = SettingsToggleModel(false, nameAtTop::set),
                        ),
                    ),
                )
            }
        }

        composeRule.onNodeWithTag(settingsGroupItemTag("incoming_name_top")).performScrollTo().performClick()

        assertEquals(true, nameAtTop.get())
    }

    @Test
    fun callAppearancePreviewsTheIncomingAndTheOngoingCall() {
        composeRule.setContent {
            MaterialTheme {
                CallAppearanceSheet(
                    answerStyles = CALL_ANSWER_STYLE_OPTIONS,
                    selectedAnswerStyle = "ring",
                    background = CallBackgroundChoice.None,
                    onAnswerStyleSelected = {},
                    onBackgroundSelected = {},
                    onPickImage = {},
                    onDismiss = {},
                )
            }
        }

        composeRule.onNodeWithTag(CALL_PREVIEW_INCOMING_TAG).assertExists()
        composeRule.onNodeWithTag(IN_CALL_MUTE_TAG).assertDoesNotExist()
        composeRule.onNodeWithTag(CALL_PREVIEW_ONGOING_TAG).performClick()
        composeRule.onNodeWithTag(IN_CALL_MUTE_TAG).assertExists()
    }

    @Test
    fun animationsPreviewOpensReplaysAndClosesWithoutLeavingTheSheet() {
        val dismissed = AtomicBoolean(false)
        composeRule.setContent {
            MaterialTheme {
                SettingsAnimationsSheet(
                    speed = AnimationSpeed.NORMAL,
                    transition = TransitionType.CUBE,
                    transitionOptions = TransitionType.entries,
                    onSpeedSelected = {},
                    onTransitionSelected = {},
                    onDismiss = { dismissed.set(true) },
                )
            }
        }

        composeRule.onNodeWithTag(ANIMATION_PREVIEW_TAG).assertDoesNotExist()
        composeRule.onNodeWithTag(ANIMATION_PREVIEW_ACTION_TAG).performClick()
        composeRule.onNodeWithTag(ANIMATION_PREVIEW_TAG).assertExists()
        composeRule.onNodeWithTag(ANIMATION_PREVIEW_REPLAY_TAG).performClick()
        composeRule.onNodeWithTag(ANIMATION_PREVIEW_TAG).assertExists()
        composeRule.onNodeWithTag(ANIMATION_PREVIEW_CLOSE_TAG).performClick()
        composeRule.onNodeWithTag(ANIMATION_PREVIEW_TAG).assertDoesNotExist()
        composeRule.onNodeWithTag(ANIMATION_PREVIEW_ACTION_TAG).assertExists()
        assertEquals(false, dismissed.get())
    }

    @Test
    fun popUpOrFullScreenIsASingleChoiceAndADisabledSwitchDoesNothing() {
        var display by mutableStateOf(IncomingCallDisplay.POP_UP)
        val volume = AtomicReference<Boolean>()
        composeRule.setContent {
            MaterialTheme {
                SettingsGroupSheet(
                    title = "Call options",
                    subtitle = "Pop-up or full screen",
                    items = listOf(
                        SettingsItemModel(
                            key = "volume_answer",
                            icon = Icons.Default.Settings,
                            title = "Answer with volume",
                            description = "Only with full screen",
                            onClick = {},
                            toggle = SettingsToggleModel(
                                checked = false,
                                onCheckedChange = volume::set,
                                enabled = display == IncomingCallDisplay.FULL_SCREEN,
                            ),
                        ),
                    ),
                    onDismiss = {},
                    header = { IncomingCallDisplayOptions(selected = display, onSelected = { display = it }) },
                )
            }
        }

        composeRule.onNodeWithTag(settingsGroupItemTag("volume_answer")).assertIsNotEnabled()
        composeRule.onNodeWithTag(incomingCallDisplayOptionTag(IncomingCallDisplay.FULL_SCREEN)).performClick()
        composeRule.onNodeWithTag(incomingCallDisplayOptionTag(IncomingCallDisplay.FULL_SCREEN)).assertIsSelected()
        composeRule.onNodeWithTag(incomingCallDisplayOptionTag(IncomingCallDisplay.POP_UP)).assertIsNotSelected()
        composeRule.onNodeWithTag(settingsGroupItemTag("volume_answer")).performScrollTo().performClick()

        assertEquals(true, volume.get())
    }

    @Test
    fun groupSheetTogglesSwitchesAndRunsActionsAfterClosing() {
        val volumeAnswer = AtomicReference<Boolean>()
        val events = mutableListOf<String>()
        composeRule.setContent {
            MaterialTheme {
                SettingsGroupSheet(
                    title = "Group",
                    subtitle = "Grouped settings",
                    items = listOf(
                        SettingsItemModel(
                            key = "volume_answer",
                            icon = Icons.Default.Settings,
                            title = "Answer with volume",
                            description = "Volume up answers",
                            onClick = {},
                            toggle = SettingsToggleModel(false, volumeAnswer::set),
                        ),
                        SettingsItemModel(
                            key = "save_contacts",
                            icon = Icons.Default.Settings,
                            title = "Save contacts",
                            description = "Create a JSON backup",
                            onClick = { events += "save" },
                        ),
                    ),
                    onDismiss = { events += "dismiss" },
                )
            }
        }

        composeRule.onNodeWithTag(settingsGroupItemTag("volume_answer")).performClick()
        composeRule.onNodeWithTag(settingsGroupItemTag("save_contacts")).performClick()

        assertEquals(true, volumeAnswer.get())
        assertEquals(listOf("dismiss", "save"), events)
    }

    @Test
    fun themeStyleShowsModernOptionsOnlyForTheModernStyle() {
        var style by mutableStateOf(AccentBarStyle.MINIMAL)
        val glass = AtomicReference<GlassEffects>()
        val labels = AtomicReference<NavigationLabelMode>()
        composeRule.setContent {
            MaterialTheme {
                SettingsThemeStyleSheet(
                    selectedStyle = style,
                    glassEffects = GlassEffects.AUTO,
                    navigationLabelMode = NavigationLabelMode.ALWAYS,
                    onStyleSelected = { style = it },
                    onGlassEffectsSelected = glass::set,
                    onNavigationLabelModeSelected = labels::set,
                    onDismiss = {},
                )
            }
        }

        composeRule.onNodeWithTag(glassEffectsOptionTag(GlassEffects.OFF)).assertDoesNotExist()
        composeRule.onNodeWithTag(NAVIGATION_LABELS_TAG).assertDoesNotExist()

        composeRule.onNodeWithTag(themeStyleOptionTag(AccentBarStyle.MODERN)).performClick()
        composeRule.onNodeWithTag(glassEffectsOptionTag(GlassEffects.OFF)).performScrollTo().performClick()
        composeRule.onNodeWithTag(NAVIGATION_LABELS_TAG).performScrollTo().performClick()

        assertEquals(AccentBarStyle.MODERN, style)
        assertEquals(GlassEffects.OFF, glass.get())
        assertEquals(NavigationLabelMode.NEVER, labels.get())

        composeRule.onNodeWithTag(themeStyleOptionTag(AccentBarStyle.RETRO)).performScrollTo().performClick()
        composeRule.onNodeWithTag(NAVIGATION_LABELS_TAG).assertDoesNotExist()
    }

    @Test
    fun vibrationDisablesDurationWhenThePatternIsOff() {
        val duration = AtomicReference<Int>()
        composeRule.setContent {
            MaterialTheme {
                SettingsVibrationSheet(
                    duration = 50,
                    pattern = VIBRATION_PATTERN_OFF,
                    durations = listOf(30, 50, 100),
                    patterns = listOf(VIBRATION_PATTERN_OFF, "simple"),
                    onDurationSelected = duration::set,
                    onPatternSelected = {},
                    onDismiss = {},
                )
            }
        }

        composeRule.onNodeWithTag(vibrationDurationOptionTag(100)).performScrollTo().assertIsNotEnabled()
    }
}
