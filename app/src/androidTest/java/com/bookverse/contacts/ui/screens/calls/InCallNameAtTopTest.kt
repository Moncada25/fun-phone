package com.bookverse.contacts.ui.screens.calls

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PhoneInTalk
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.Dp
import com.bookverse.contacts.domain.call.CallStatus
import com.bookverse.contacts.testing.ComposeTestContent
import com.bookverse.contacts.testing.ComposeTestHostActivity
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class InCallNameAtTopTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComposeTestHostActivity>()

    @Test
    fun nameAtTopMovesTheOutgoingCallerNameUp() {
        val centeredTop = displayNameTop(nameAtTop = false)
        val topAlignedTop = displayNameTop(nameAtTop = true)

        assertTrue("expected $topAlignedTop above $centeredTop", topAlignedTop < centeredTop)
    }

    private fun displayNameTop(nameAtTop: Boolean): Dp {
        composeRule.runOnUiThread {
            ComposeTestContent.show {
                MaterialTheme {
                    InCallLayout(
                        identity = identity,
                        controls = controls,
                        actions = actions,
                        backgroundUri = null,
                        heldCallName = null,
                        onSwap = {},
                        keypadVisible = false,
                        dialedDigits = "",
                        onHideKeypad = {},
                        onHangUp = {},
                        nameAtTop = nameAtTop,
                    )
                }
            }
        }
        composeRule.waitForIdle()
        return composeRule.onNodeWithTag(IN_CALL_DISPLAY_NAME_TAG).getBoundsInRoot().top
    }

    private val identity = InCallIdentityState(
        displayName = "Ada Lovelace",
        contactName = "Ada Lovelace",
        photo = null,
        isConference = false,
        participantNames = emptyList(),
        numberLabel = "+1 555 0100",
        status = CallStatus.Elapsed(83),
        routeLabel = null,
        routeIcon = Icons.Default.PhoneInTalk,
    )

    private val controls = InCallControlState(
        muted = false,
        onHold = false,
        audioIcon = Icons.Default.PhoneInTalk,
        audioLabel = "Speaker",
        audioHighlighted = false,
        audioEnabled = true,
        muteEnabled = true,
        holdEnabled = true,
        addCallEnabled = true,
        canMerge = false,
    )

    private val actions = InCallControlActions(
        onToggleMute = {},
        onAudio = {},
        onChooseAudio = {},
        onKeypad = {},
        onAddCall = {},
        onToggleHold = {},
        onMerge = {},
    )
}
