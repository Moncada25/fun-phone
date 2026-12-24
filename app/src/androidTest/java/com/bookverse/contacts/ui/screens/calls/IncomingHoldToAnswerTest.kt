package com.bookverse.contacts.ui.screens.calls

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import com.bookverse.contacts.domain.call.HoldToConfirmPolicy
import com.bookverse.contacts.testing.ComposeTestContent
import com.bookverse.contacts.testing.ComposeTestHostActivity
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class IncomingHoldToAnswerTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComposeTestHostActivity>()

    private var answered = 0
    private var rejected = 0

    @Before
    fun showIncomingCall() {
        composeRule.runOnUiThread {
            ComposeTestContent.show {
                MaterialTheme {
                    IncomingCallLayout(
                        displayName = "Ada Lovelace",
                        contactName = "Ada Lovelace",
                        phoneLabel = "+1 555 0100",
                        photo = null,
                        backgroundUri = null,
                        callAnswerStyle = CALL_ANSWER_STYLE_HOLD,
                        canReplyWithMessage = false,
                        onReplyWithMessage = {},
                        onAnswer = { answered++ },
                        onReject = { rejected++ },
                        dragOffset = 0f,
                        isDragging = false,
                        onDragOffsetChange = {},
                        onDraggingChange = {},
                    )
                }
            }
        }
        composeRule.mainClock.autoAdvance = false
        composeRule.mainClock.advanceTimeBy(100L)
    }

    @Test
    fun aTapOrAShortHoldDoesNothing() {
        composeRule.onNodeWithTag(INCOMING_ANSWER_TAG).performTouchInput { click() }
        composeRule.onNodeWithTag(INCOMING_REJECT_TAG).performTouchInput { down(center) }
        composeRule.mainClock.advanceTimeBy(HoldToConfirmPolicy.HOLD_MS / 2)
        composeRule.onNodeWithTag(INCOMING_REJECT_TAG).performTouchInput { up() }
        composeRule.mainClock.advanceTimeBy(HoldToConfirmPolicy.HOLD_MS * 2)

        assertEquals(0 to 0, answered to rejected)
    }

    @Test
    fun slidingOffTheButtonCancelsTheHold() {
        composeRule.onNodeWithTag(INCOMING_ANSWER_TAG).performTouchInput {
            down(center)
            advanceEventTime(100L)
            moveTo(center.copy(y = -height.toFloat()))
        }
        composeRule.mainClock.advanceTimeBy(HoldToConfirmPolicy.HOLD_MS * 2)

        assertEquals(0 to 0, answered to rejected)
    }

    @Test
    fun aFullHoldActsOnceEvenIfTheFingerStays() {
        composeRule.onNodeWithTag(INCOMING_ANSWER_TAG).performTouchInput { down(center) }
        composeRule.mainClock.advanceTimeBy(HoldToConfirmPolicy.HOLD_MS * 4)
        composeRule.onNodeWithTag(INCOMING_ANSWER_TAG).performTouchInput { up() }
        composeRule.mainClock.advanceTimeBy(HoldToConfirmPolicy.HOLD_MS * 2)

        assertEquals(1 to 0, answered to rejected)
    }

    @Test
    fun accessibilityServicesActivateTheButtonsWithoutHolding() {
        composeRule.onNodeWithTag(INCOMING_REJECT_TAG).performSemanticsAction(SemanticsActions.OnClick)

        assertEquals(0 to 1, answered to rejected)
    }
}
