package com.bookverse.contacts.service

import android.content.Context
import com.bookverse.contacts.diagnostics.DiagnosticEvent
import com.bookverse.contacts.diagnostics.DiagnosticLog
import com.bookverse.contacts.domain.call.CallConferencePolicy
import com.bookverse.contacts.domain.call.CallState
import com.bookverse.contacts.domain.call.UiCall
import com.bookverse.contacts.utils.AppVisibility

internal sealed interface OngoingNotificationUpdate {
    data object Stop : OngoingNotificationUpdate

    data class Show(val callId: String, val number: String) : OngoingNotificationUpdate
}

internal fun resolveOngoingNotificationAfterCallEnded(
    endedCallId: String?,
    calls: List<UiCall>,
    appInForeground: Boolean,
): OngoingNotificationUpdate {
    val remaining = calls.filter { call ->
        call.id != endedCallId &&
            call.state != CallState.DISCONNECTED &&
            call.state != CallState.RINGING
    }
    val foreground = CallConferencePolicy.foregroundCall(remaining) ?: remaining.firstOrNull()
    return if (foreground == null || appInForeground) {
        OngoingNotificationUpdate.Stop
    } else {
        OngoingNotificationUpdate.Show(foreground.id, foreground.number)
    }
}

internal fun updateOngoingNotificationAfterCallEnded(context: Context, endedCallId: String?) {
    val update = resolveOngoingNotificationAfterCallEnded(
        endedCallId = endedCallId,
        calls = DefaultCallRepository.calls.value,
        appInForeground = AppVisibility.isForeground,
    )
    when (update) {
        OngoingNotificationUpdate.Stop -> CallNotificationManager.stopOngoing(context)
        is OngoingNotificationUpdate.Show -> {
            val shown = CallNotificationManager.showOngoing(context, update.callId, update.number)
            if (!shown) {
                CallNotificationManager.stopOngoing(context)
                DiagnosticLog.warning(DiagnosticEvent.CALL_ONGOING_NOTIFICATION_UNAVAILABLE)
            }
        }
    }
}
