package com.bookverse.contacts.ui.screens.calls

import android.net.Uri
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.bookverse.contacts.domain.call.CallBackgroundPreset

@Composable
fun IncomingCallPreviewDialog(
    displayName: String,
    phoneLabel: String?,
    photoUri: Uri?,
    backgroundUri: Uri?,
    callAnswerStyle: String,
    onDismiss: () -> Unit,
    backgroundPreset: CallBackgroundPreset? = null,
    canReplyWithMessage: Boolean = false,
    appearance: IncomingCallAppearance = IncomingCallAppearance(),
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
            IncomingCallPreview(
                displayName = displayName,
                phoneLabel = phoneLabel,
                photoUri = photoUri,
                backgroundUri = backgroundUri,
                callAnswerStyle = callAnswerStyle,
                onDismiss = onDismiss,
                backgroundPreset = backgroundPreset,
                canReplyWithMessage = canReplyWithMessage,
                appearance = appearance,
            )
        }
    }
}

@Composable
fun IncomingCallPreview(
    displayName: String,
    phoneLabel: String?,
    photoUri: Uri?,
    backgroundUri: Uri?,
    callAnswerStyle: String,
    modifier: Modifier = Modifier,
    onDismiss: () -> Unit = {},
    backgroundPreset: CallBackgroundPreset? = null,
    canReplyWithMessage: Boolean = false,
    appearance: IncomingCallAppearance = IncomingCallAppearance(),
) {
    var dragOffset by remember { mutableFloatStateOf(0f) }
    var isDragging by remember { mutableStateOf(false) }

    IncomingCallLayout(
        displayName = displayName,
        contactName = displayName,
        phoneLabel = phoneLabel,
        photo = null,
        photoUri = photoUri,
        backgroundUri = backgroundUri,
        backgroundPreset = backgroundPreset,
        callAnswerStyle = callAnswerStyle,
        canReplyWithMessage = canReplyWithMessage,
        onReplyWithMessage = onDismiss,
        onAnswer = onDismiss,
        onReject = onDismiss,
        dragOffset = dragOffset,
        isDragging = isDragging,
        onDragOffsetChange = { dragOffset = it },
        onDraggingChange = { dragging ->
            isDragging = dragging
            if (!dragging) dragOffset = 0f
        },
        modifier = modifier,
        appearance = appearance,
    )
}
