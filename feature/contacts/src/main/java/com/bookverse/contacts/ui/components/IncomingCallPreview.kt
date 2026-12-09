package com.bookverse.contacts.ui.components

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
import com.bookverse.contacts.ui.screens.calls.IncomingCallLayout

@Composable
internal fun IncomingCallPreviewDialog(
    displayName: String,
    phoneLabel: String?,
    photoUri: Uri?,
    backgroundUri: Uri?,
    callAnswerStyle: String,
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
            IncomingCallPreview(
                displayName = displayName,
                phoneLabel = phoneLabel,
                photoUri = photoUri,
                backgroundUri = backgroundUri,
                callAnswerStyle = callAnswerStyle,
                onDismiss = onDismiss,
            )
        }
    }
}

@Composable
internal fun IncomingCallPreview(
    displayName: String,
    phoneLabel: String?,
    photoUri: Uri?,
    backgroundUri: Uri?,
    callAnswerStyle: String,
    modifier: Modifier = Modifier,
    onDismiss: () -> Unit = {},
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
        callAnswerStyle = callAnswerStyle,
        canReplyWithMessage = false,
        onReplyWithMessage = {},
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
    )
}
