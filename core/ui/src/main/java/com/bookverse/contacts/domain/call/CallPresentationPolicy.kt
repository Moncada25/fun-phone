package com.bookverse.contacts.domain.call

import java.util.Locale

sealed interface CallStatus {
    data object Connecting : CallStatus
    data object Dialing : CallStatus
    data object Ringing : CallStatus
    data object OnHold : CallStatus
    data object Ended : CallStatus
    data object InCall : CallStatus
    data class Elapsed(val seconds: Int) : CallStatus
}

object CallPresentationPolicy {
    fun closesOnHangUp(active: UiCall?, calls: List<UiCall>): Boolean =
        active == null || calls.any { it.state == CallState.RINGING }

    private const val MIN_SUFFIX_DIGITS = 7

    fun status(call: UiCall?, durationSec: Int, callSeen: Boolean = false): CallStatus = when {
        call == null && callSeen -> CallStatus.Ended
        call == null -> CallStatus.Connecting
        call.isOnHold || call.state == CallState.ON_HOLD -> CallStatus.OnHold
        call.state == CallState.ACTIVE -> CallStatus.Elapsed(durationSec.coerceAtLeast(0))
        call.state == CallState.DIALING -> CallStatus.Dialing
        call.state == CallState.RINGING -> CallStatus.Ringing
        call.state == CallState.DISCONNECTED -> CallStatus.Ended
        durationSec > 0 -> CallStatus.Elapsed(durationSec)
        else -> CallStatus.InCall
    }

    fun formatDuration(seconds: Int): String {
        val total = seconds.coerceAtLeast(0)
        val hours = total / 3600
        val minutes = (total % 3600) / 60
        val secs = total % 60
        return if (hours > 0) {
            String.format(Locale.ROOT, "%d:%02d:%02d", hours, minutes, secs)
        } else {
            String.format(Locale.ROOT, "%d:%02d", minutes, secs)
        }
    }

    fun numberBelowName(displayName: String, number: String): String? {
        if (number.isBlank() || number == displayName) return null
        val digits = number.filter(Char::isDigit)
        return number.takeUnless { digits.isNotEmpty() && digits == displayName.filter(Char::isDigit) }
    }

    fun matchingPhone(phones: List<CallPhonePresentation>, number: String): CallPhonePresentation? {
        val incoming = number.filter(Char::isDigit)
        if (incoming.isEmpty()) return null
        phones.firstOrNull { it.number.filter(Char::isDigit) == incoming }?.let { return it }
        return phones.firstOrNull { phone ->
            val candidate = phone.number.filter(Char::isDigit)
            val shorter = minOf(candidate.length, incoming.length)
            shorter >= MIN_SUFFIX_DIGITS &&
                (candidate.endsWith(incoming) || incoming.endsWith(candidate))
        }
    }

    fun heldCall(calls: List<UiCall>, foreground: UiCall?): UiCall? {
        if (foreground == null) return null
        return CallConferencePolicy.topLevelCalls(calls).firstOrNull { call ->
            call.id != foreground.id && call.state == CallState.ON_HOLD
        }
    }
}
