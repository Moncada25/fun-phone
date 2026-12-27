package com.bookverse.contacts.ui.screens.calls

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.bookverse.contacts.domain.call.CallContactLookup
import com.bookverse.contacts.domain.call.CallScreen
import com.bookverse.contacts.settings.AnimationSpeed.Companion.LocalAnimationSpeed
import com.bookverse.contacts.ui.viewmodel.AppSettingsViewModel

private const val MAX_ANSWER_FADE_MILLIS = 250

@Composable
fun CallScreenHost(
    screen: CallScreen,
    visible: Boolean,
    onBackgroundReady: () -> Unit,
    onAnswer: () -> Unit,
    onDismiss: () -> Unit,
    onAddCall: (callId: String) -> Unit,
    onLeaveCall: () -> Unit,
    callContactLookup: CallContactLookup,
    appSettingsViewModel: AppSettingsViewModel,
) {
    val fadeMillis = LocalAnimationSpeed.current.durationMs.coerceAtMost(MAX_ANSWER_FADE_MILLIS)

    BackHandler(enabled = screen is CallScreen.InCall, onBack = onLeaveCall)

    val callId = when (screen) {
        is CallScreen.Incoming -> screen.callId
        is CallScreen.InCall -> screen.callId
        is CallScreen.OpenInApp, CallScreen.Closed -> return
    }
    val caller = rememberCallScreenCaller(
        callId = callId,
        lookUp = screen is CallScreen.Incoming,
        callContactLookup = callContactLookup,
    )
    val contactBackground = if (screen is CallScreen.InCall) {
        caller.contact?.inCallBackground
    } else {
        caller.contact?.incomingCallBackground
    }

    CallBackdropHost(
        background = rememberLoadedCallBackground(contactBackground),
        callerSettled = caller.settled,
        animateChanges = visible,
        onReady = onBackgroundReady,
    ) { background ->
        AnimatedContent(
            targetState = screen,
            transitionSpec = {
                fadeIn(tween(fadeMillis)) togetherWith fadeOut(tween(fadeMillis)) using null
            },
            label = "callScreen",
            modifier = Modifier.fillMaxSize(),
        ) { shown ->
            when (shown) {
                is CallScreen.Incoming -> IncomingCallScreen(
                    callId = shown.callId,
                    onAnswer = onAnswer,
                    onDismiss = onDismiss,
                    onAutoMissed = onDismiss,
                    callContactLookup = callContactLookup,
                    appSettingsViewModel = appSettingsViewModel,
                    background = background,
                )
                is CallScreen.InCall -> InCallScreen(
                    callId = shown.callId,
                    number = null,
                    onAddCall = { onAddCall(shown.callId) },
                    onEnd = {},
                    callContactLookup = callContactLookup,
                    appSettingsViewModel = appSettingsViewModel,
                    background = background,
                )
                is CallScreen.OpenInApp, CallScreen.Closed -> Unit
            }
        }
    }
}
