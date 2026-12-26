package com.bookverse.contacts.domain.call

sealed interface CallScreen {
    data class Incoming(val callId: String) : CallScreen

    data class InCall(val callId: String) : CallScreen

    data class OpenInApp(val callId: String) : CallScreen

    data object Closed : CallScreen
}

object CallScreenPolicy {
    fun resolve(
        requestedCallId: String?,
        answered: Boolean,
        hostsCall: Boolean,
        calls: List<UiCall>,
    ): CallScreen {
        val live = calls.filter { it.state != CallState.DISCONNECTED }
        val requested = live.firstOrNull { it.id == requestedCallId }
        val others = live.filter { it.id != requestedCallId && it.state != CallState.RINGING }
        return when {
            requested == null -> {
                val remaining = CallConferencePolicy.foregroundCall(others) ?: others.firstOrNull()
                if (hostsCall && remaining != null) CallScreen.InCall(remaining.id) else CallScreen.Closed
            }
            requested.state == CallState.RINGING && !answered -> CallScreen.Incoming(requested.id)
            hostsCall || others.isEmpty() -> CallScreen.InCall(requested.id)
            else -> CallScreen.OpenInApp(requested.id)
        }
    }

    fun yieldsToApp(screen: CallScreen, appInForeground: Boolean, callScreenVisible: Boolean): Boolean =
        screen is CallScreen.InCall && appInForeground && !callScreenVisible
}
