package com.bookverse.contacts.ui.screens.calls

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PhoneInTalk
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import com.bookverse.contacts.testing.ComposeTestContent
import com.bookverse.contacts.testing.ComposeTestHostActivity
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import java.util.concurrent.atomic.AtomicInteger

class InCallControlGridTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComposeTestHostActivity>()

    private val events = mutableListOf<String>()

    @Test
    fun muteAndHoldAreSwitchesThatReportTheirState() {
        show(state(muted = true, onHold = false))

        composeRule.onNodeWithTag(IN_CALL_MUTE_TAG)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Switch))
            .assertIsOn()
        composeRule.onNodeWithTag(IN_CALL_HOLD_TAG)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Switch))
            .assertIsOff()
            .performClick()

        assertEquals(listOf("hold"), events)
    }

    @Test
    fun audioTapTogglesAndLongPressOpensTheRoutePicker() {
        show(state())

        composeRule.onNodeWithTag(IN_CALL_AUDIO_TAG).performClick()
        composeRule.onNodeWithTag(IN_CALL_AUDIO_TAG).performTouchInput { longClick() }

        assertEquals(listOf("audio", "chooseAudio"), events)
    }

    @Test
    fun mergeIsDisabledUntilTelecomAllowsIt() {
        show(state(canMerge = false))
        composeRule.onNodeWithTag(IN_CALL_MERGE_TAG).assertIsNotEnabled()
    }

    @Test
    fun mergeAndKeypadInvokeTheirActions() {
        show(state(canMerge = true))

        composeRule.onNodeWithTag(IN_CALL_MERGE_TAG).assertIsEnabled().performClick()
        composeRule.onNodeWithTag(IN_CALL_KEYPAD_TAG).performClick()

        assertEquals(listOf("merge", "keypad"), events)
    }

    @Test
    fun hangUpIsARoundButtonWithAnAccessibleLabel() {
        val clicks = AtomicInteger()
        composeRule.runOnUiThread {
            ComposeTestContent.show {
                MaterialTheme {
                    CallRoundAction(
                        icon = Icons.Default.PhoneInTalk,
                        contentDescription = "Hang up",
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                        diameter = 72.dp,
                        onClick = { clicks.incrementAndGet() },
                        modifier = Modifier.testTag("round"),
                    )
                }
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("round")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.ContentDescription, listOf("Hang up")))
            .performClick()

        assertEquals(1, clicks.get())
    }

    private fun state(
        muted: Boolean = false,
        onHold: Boolean = false,
        canMerge: Boolean = false,
    ) = InCallControlState(
        muted = muted,
        onHold = onHold,
        audioIcon = Icons.Default.PhoneInTalk,
        audioLabel = "Speaker",
        audioHighlighted = false,
        audioEnabled = true,
        muteEnabled = true,
        holdEnabled = true,
        addCallEnabled = true,
        canMerge = canMerge,
    )

    private fun show(state: InCallControlState) {
        val actions = InCallControlActions(
            onToggleMute = { events += "mute" },
            onAudio = { events += "audio" },
            onChooseAudio = { events += "chooseAudio" },
            onKeypad = { events += "keypad" },
            onAddCall = { events += "addCall" },
            onToggleHold = { events += "hold" },
            onMerge = { events += "merge" },
        )
        composeRule.runOnUiThread {
            ComposeTestContent.show {
                MaterialTheme {
                    InCallControlGrid(
                        state = state,
                        actions = actions,
                        palette = callPalette(overImage = false),
                        controlSize = 72.dp,
                    )
                }
            }
        }
        composeRule.waitForIdle()
    }
}
