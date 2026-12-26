package com.bookverse.contacts.service

import com.bookverse.contacts.domain.call.CallState
import com.bookverse.contacts.domain.call.UiCall
import org.junit.Assert.assertEquals
import org.junit.Test

class OngoingCallNotificationPolicyTest {
    private fun call(
        id: String,
        state: CallState,
        parentId: String? = null,
    ) = UiCall(id = id, number = "+57$id", state = state, parentId = parentId)

    @Test
    fun shouldStop_whenTheOnlyCallEnds() {
        assertEquals(
            OngoingNotificationUpdate.Stop,
            resolveOngoingNotificationAfterCallEnded(
                endedCallId = "1",
                calls = listOf(call("1", CallState.DISCONNECTED)),
                appInForeground = false,
            ),
        )
        assertEquals(
            OngoingNotificationUpdate.Stop,
            resolveOngoingNotificationAfterCallEnded(
                endedCallId = "1",
                calls = emptyList(),
                appInForeground = false,
            ),
        )
    }

    @Test
    fun shouldKeepShowingTheRemainingCall_whenAnotherCallEnds() {
        listOf(CallState.ACTIVE, CallState.ON_HOLD, CallState.DIALING).forEach { state ->
            assertEquals(
                OngoingNotificationUpdate.Show(callId = "2", number = "+572"),
                resolveOngoingNotificationAfterCallEnded(
                    endedCallId = "1",
                    calls = listOf(call("1", CallState.DISCONNECTED), call("2", state)),
                    appInForeground = false,
                ),
            )
        }
    }

    @Test
    fun shouldIgnoreTheEndedCall_whenItsStateIsNotYetDisconnected() {
        assertEquals(
            OngoingNotificationUpdate.Show(callId = "2", number = "+572"),
            resolveOngoingNotificationAfterCallEnded(
                endedCallId = "1",
                calls = listOf(call("1", CallState.ACTIVE), call("2", CallState.ON_HOLD)),
                appInForeground = false,
            ),
        )
    }

    @Test
    fun shouldStop_whenOnlyRingingOrDisconnectedCallsRemain() {
        assertEquals(
            OngoingNotificationUpdate.Stop,
            resolveOngoingNotificationAfterCallEnded(
                endedCallId = "1",
                calls = listOf(
                    call("1", CallState.DISCONNECTED),
                    call("2", CallState.RINGING),
                    call("3", CallState.DISCONNECTED),
                ),
                appInForeground = false,
            ),
        )
    }

    @Test
    fun shouldShowTheConferenceInsteadOfItsParticipants() {
        assertEquals(
            OngoingNotificationUpdate.Show(callId = "conference", number = "+57conference"),
            resolveOngoingNotificationAfterCallEnded(
                endedCallId = "1",
                calls = listOf(
                    call("1", CallState.DISCONNECTED),
                    call("2", CallState.ACTIVE, parentId = "conference"),
                    call("conference", CallState.ACTIVE),
                ),
                appInForeground = false,
            ),
        )
    }

    @Test
    fun shouldLeaveTheRemainingCallToTheInAppScreen_whenAppIsInForeground() {
        assertEquals(
            OngoingNotificationUpdate.Stop,
            resolveOngoingNotificationAfterCallEnded(
                endedCallId = "1",
                calls = listOf(call("1", CallState.DISCONNECTED), call("2", CallState.ACTIVE)),
                appInForeground = true,
            ),
        )
    }
}
