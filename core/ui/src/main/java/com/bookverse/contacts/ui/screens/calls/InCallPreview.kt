package com.bookverse.contacts.ui.screens.calls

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
import com.bookverse.contacts.core.ui.R
import com.bookverse.contacts.domain.call.AudioRoute
import com.bookverse.contacts.domain.call.CallBackgroundPreset
import com.bookverse.contacts.domain.call.CallStatus

@Composable
fun InCallPreviewDialog(
    displayName: String,
    phoneLabel: String?,
    photoUri: Uri?,
    backgroundUri: Uri?,
    onDismiss: () -> Unit,
    backgroundPreset: CallBackgroundPreset? = null,
    nameAtTop: Boolean = false,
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
            InCallPreview(
                displayName = displayName,
                phoneLabel = phoneLabel,
                photoUri = photoUri,
                backgroundUri = backgroundUri,
                onDismiss = onDismiss,
                backgroundPreset = backgroundPreset,
                nameAtTop = nameAtTop,
            )
        }
    }
}

@Composable
fun InCallPreview(
    displayName: String,
    phoneLabel: String?,
    photoUri: Uri?,
    backgroundUri: Uri?,
    modifier: Modifier = Modifier,
    onDismiss: () -> Unit = {},
    backgroundPreset: CallBackgroundPreset? = null,
    nameAtTop: Boolean = false,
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
        audioLabel = stringResource(R.string.speaker),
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
        backgroundPreset = backgroundPreset,
        nameAtTop = nameAtTop,
    )
}

private const val PREVIEW_ELAPSED_SECONDS = 83
