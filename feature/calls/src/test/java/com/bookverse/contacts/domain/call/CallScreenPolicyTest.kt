package com.bookverse.contacts.domain.call

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CallScreenPolicyTest {
    @Test
    fun aRingingCallShowsTheIncomingScreen() {
        assertEquals(CallScreen.Incoming("a"), resolve(call("a", CallState.RINGING)))
    }

    @Test
    fun answeringKeepsTheSameCallOnScreenBeforeTelecomConfirmsIt() {
        assertEquals(CallScreen.InCall("a"), resolve(call("a", CallState.RINGING), answered = true))
    }

    @Test
    fun aCallAnsweredOutsideTheScreenAlsoBecomesTheInCallScreen() {
        listOf(CallState.ACTIVE, CallState.DIALING, CallState.ON_HOLD).forEach { state ->
            assertEquals(CallScreen.InCall("a"), resolve(call("a", state)))
        }
    }

    @Test
    fun theScreenClosesWhenItsOnlyCallEnds() {
        assertEquals(CallScreen.Closed, resolve())
        assertEquals(CallScreen.Closed, resolve(call("a", CallState.DISCONNECTED), hostsCall = true))
    }

    @Test
    fun aSecondCallRingsOverTheHostedOneAndReturnsToItWhenRejected() {
        val hosted = call("b", CallState.ACTIVE)

        assertEquals(CallScreen.Incoming("a"), resolve(call("a", CallState.RINGING), hosted, hostsCall = true))
        assertEquals(CallScreen.InCall("b"), resolve(call("a", CallState.DISCONNECTED), hosted, hostsCall = true))
    }

    @Test
    fun aSecondCallAnsweredOverTheHostedOneStaysOnTheScreen() {
        val held = call("b", CallState.ON_HOLD)

        assertEquals(CallScreen.InCall("a"), resolve(call("a", CallState.ACTIVE), held, hostsCall = true))
    }

    @Test
    fun aCallAnsweredWhileTheAppHoldsAnotherOneOpensInTheApp() {
        val inApp = call("b", CallState.ACTIVE)

        assertEquals(CallScreen.OpenInApp("a"), resolve(call("a", CallState.RINGING), inApp, answered = true))
    }

    @Test
    fun rejectingACallLeavesTheOtherOneToTheApp() {
        assertEquals(CallScreen.Closed, resolve(call("b", CallState.ACTIVE)))
    }

    @Test
    fun anotherRingingCallDoesNotKeepTheEndedOneOpen() {
        assertEquals(CallScreen.Closed, resolve(call("b", CallState.RINGING), hostsCall = true))
    }

    @Test
    fun aConferenceIsPreferredOverItsParticipants() {
        val participant = call("b", CallState.ACTIVE).copy(parentId = "conference")

        assertEquals(
            CallScreen.InCall("conference"),
            resolve(participant, call("conference", CallState.ACTIVE), hostsCall = true),
        )
    }

    @Test
    fun onlyAHiddenInCallScreenYieldsToTheApp() {
        val inCall = CallScreen.InCall("a")

        assertTrue(CallScreenPolicy.yieldsToApp(inCall, appInForeground = true, callScreenVisible = false))
        assertFalse(CallScreenPolicy.yieldsToApp(inCall, appInForeground = true, callScreenVisible = true))
        assertFalse(CallScreenPolicy.yieldsToApp(inCall, appInForeground = false, callScreenVisible = false))
        assertFalse(
            CallScreenPolicy.yieldsToApp(
                CallScreen.Incoming("a"),
                appInForeground = true,
                callScreenVisible = false,
            ),
        )
    }

    private fun resolve(vararg calls: UiCall, answered: Boolean = false, hostsCall: Boolean = false) =
        CallScreenPolicy.resolve(
            requestedCallId = "a",
            answered = answered,
            hostsCall = hostsCall,
            calls = calls.toList(),
        )

    private fun call(id: String, state: CallState) = UiCall(id = id, number = "+57300", state = state)
}
