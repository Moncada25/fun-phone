package com.bookverse.contacts.ui.screens.calls

import com.bookverse.contacts.domain.call.CallState
import com.bookverse.contacts.domain.call.IncomingCallDisplay
import com.bookverse.contacts.domain.call.UiCall
import com.bookverse.contacts.service.IncomingCallAlertPolicy
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class IncomingCallTurnPolicyTest {
    @Test
    fun aFullScreenCallLeavesTheAppScreenToTheCallScreen() {
        assertEquals(IncomingCallTurn.CALL_SCREEN, resolve())
    }

    @Test
    fun theAppShowsTheCallWhenTheCallScreenMissedItsTurn() {
        assertEquals(IncomingCallTurn.APP, resolve(missedCallId = "a"))
        assertEquals(IncomingCallTurn.CALL_SCREEN, resolve(missedCallId = "previous"))
    }

    @Test
    fun onlyARingingFullScreenCallHasATurn() {
        assertEquals(IncomingCallTurn.NONE, IncomingCallTurnPolicy.resolve(null, IncomingCallDisplay.FULL_SCREEN, null))
        assertEquals(IncomingCallTurn.NONE, resolve(display = IncomingCallDisplay.POP_UP))
        (CallState.entries - CallState.RINGING).forEach { state ->
            assertEquals(IncomingCallTurn.NONE, resolve(state = state))
        }
    }

    @Test
    fun theTurnIsMissedWhenNoCallScreenOpensInTime() = runTest {
        val missed = async { IncomingCallTurnPolicy.awaitMissedTurn(MutableStateFlow(false)) { true } }

        advanceTimeBy(IncomingCallAlertPolicy.SCREEN_DEADLINE_MILLIS)
        assertFalse(missed.isCompleted)
        runCurrent()
        assertTrue(missed.await())
    }

    @Test
    fun theAppWaitsWhileTheCallScreenIsOpen() = runTest {
        val visible = MutableStateFlow(true)
        val missed = async { IncomingCallTurnPolicy.awaitMissedTurn(visible) { true } }

        advanceTimeBy(60_000)
        assertFalse(missed.isCompleted)
        visible.value = false
        assertTrue(missed.await())
    }

    @Test
    fun aCallThatEndedOnTheCallScreenNeverReachesTheApp() = runTest {
        val visible = MutableStateFlow(true)
        val missed = async { IncomingCallTurnPolicy.awaitMissedTurn(visible) { false } }

        advanceTimeBy(5_000)
        visible.value = false
        assertFalse(missed.await())
    }

    private fun resolve(
        state: CallState = CallState.RINGING,
        display: IncomingCallDisplay = IncomingCallDisplay.FULL_SCREEN,
        missedCallId: String? = null,
    ) = IncomingCallTurnPolicy.resolve(
        call = UiCall(id = "a", number = "5550101", state = state),
        display = display,
        missedCallId = missedCallId,
    )
}
