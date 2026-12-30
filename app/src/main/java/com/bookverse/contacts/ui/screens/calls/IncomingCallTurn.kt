package com.bookverse.contacts.ui.screens.calls

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.bookverse.contacts.domain.call.CallState
import com.bookverse.contacts.domain.call.IncomingCallDisplay
import com.bookverse.contacts.domain.call.UiCall
import com.bookverse.contacts.service.DefaultCallRepository
import com.bookverse.contacts.service.IncomingCallAlertPolicy
import com.bookverse.contacts.service.IncomingCallScreenVisibility
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

internal enum class IncomingCallTurn { NONE, CALL_SCREEN, APP }

internal object IncomingCallTurnPolicy {
    fun resolve(call: UiCall?, display: IncomingCallDisplay, missedCallId: String?): IncomingCallTurn = when {
        call?.state != CallState.RINGING || display != IncomingCallDisplay.FULL_SCREEN -> IncomingCallTurn.NONE
        call.id == missedCallId -> IncomingCallTurn.APP
        else -> IncomingCallTurn.CALL_SCREEN
    }

    suspend fun awaitMissedTurn(callScreenVisible: Flow<Boolean>, isRinging: () -> Boolean): Boolean {
        delay(IncomingCallAlertPolicy.SCREEN_DEADLINE_MILLIS)
        callScreenVisible.first { visible -> !visible }
        return isRinging()
    }
}

@Composable
internal fun rememberIncomingCallTurn(call: UiCall?, display: IncomingCallDisplay): IncomingCallTurn {
    var missedCallId by remember { mutableStateOf<String?>(null) }
    val turn = IncomingCallTurnPolicy.resolve(call, display, missedCallId)
    LaunchedEffect(call?.id, turn) {
        val callId = call?.id?.takeIf { turn == IncomingCallTurn.CALL_SCREEN } ?: return@LaunchedEffect
        val missed = IncomingCallTurnPolicy.awaitMissedTurn(IncomingCallScreenVisibility.visible) {
            DefaultCallRepository.calls.value.any { it.id == callId && it.state == CallState.RINGING }
        }
        if (missed) missedCallId = callId
    }
    return turn
}
