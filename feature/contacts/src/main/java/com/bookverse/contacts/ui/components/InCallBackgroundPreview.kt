package com.bookverse.contacts.ui.components

import android.net.Uri
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.bookverse.contacts.domain.call.AudioRoute
import com.bookverse.contacts.domain.call.CallStatus
import com.bookverse.contacts.ui.screens.calls.InCallControlActions
import com.bookverse.contacts.ui.screens.calls.InCallControlState
import com.bookverse.contacts.ui.screens.calls.InCallIdentityState
import com.bookverse.contacts.ui.screens.calls.InCallLayout
import com.bookverse.contacts.ui.screens.calls.audioRouteIcon
import com.bookverse.contacts.core.ui.R as CoreUiR

@Composable
internal fun InCallBackgroundPreviewDialog(
    displayName: String,
    phoneLabel: String?,
    photoUri: Uri?,
    backgroundUri: Uri?,
    onDismiss: () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = true,
            usePlatformDefaultWidth = false,
        ),
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background,
        ) {
            InCallBackgroundPreview(
                displayName = displayName,
                phoneLabel = phoneLabel,
                photoUri = photoUri,
                backgroundUri = backgroundUri,
                onDismiss = onDismiss,
            )
        }
    }
}

@Composable
internal fun InCallBackgroundPreview(
    displayName: String,
    phoneLabel: String?,
    photoUri: Uri?,
    backgroundUri: Uri?,
    modifier: Modifier = Modifier,
    onDismiss: () -> Unit = {},
) {
    val identity = InCallIdentityState(
        displayName = displayName,
        contactName = displayName,
        photo = null,
        photoUri = photoUri,
        isConference = false,
        participantNames = emptyList(),
        numberLabel = phoneLabel,
        status = CallStatus.Elapsed(PREVIEW_ELAPSED_SECONDS),
        routeLabel = null,
        routeIcon = audioRouteIcon(AudioRoute.EARPIECE),
    )
    val controls = InCallControlState(
        muted = false,
        onHold = false,
        audioIcon = audioRouteIcon(AudioRoute.EARPIECE),
        audioLabel = stringResource(CoreUiR.string.speaker),
        audioHighlighted = false,
        audioEnabled = true,
        muteEnabled = true,
        holdEnabled = true,
        addCallEnabled = true,
        canMerge = false,
    )
    val actions = remember {
        InCallControlActions(
            onToggleMute = {},
            onAudio = {},
            onChooseAudio = {},
            onKeypad = {},
            onAddCall = {},
            onToggleHold = {},
            onMerge = {},
        )
    }

    InCallLayout(
        identity = identity,
        controls = controls,
        actions = actions,
        backgroundUri = backgroundUri,
        heldCallName = null,
        onSwap = {},
        keypadVisible = false,
        dialedDigits = "",
        onHideKeypad = {},
        onHangUp = onDismiss,
        modifier = modifier,
    )
}

private const val PREVIEW_ELAPSED_SECONDS = 83
