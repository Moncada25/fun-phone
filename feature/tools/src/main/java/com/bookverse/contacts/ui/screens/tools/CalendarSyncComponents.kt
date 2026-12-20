package com.bookverse.contacts.ui.screens.tools

import android.content.Intent
import android.provider.Settings
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.bookverse.contacts.feature.tools.R
import com.bookverse.contacts.ui.components.MessageDialog
import com.bookverse.contacts.core.ui.R as CoreUiR

@Composable
internal fun CalendarSyncHintDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    MessageDialog(
        title = stringResource(R.string.holidays_sync_hint_title),
        message = stringResource(R.string.holidays_sync_hint_message),
        buttonText = stringResource(CoreUiR.string.open_settings),
        onButtonClick = {
            onDismiss()
            runCatching {
                context.startActivity(
                    Intent(Settings.ACTION_SYNC_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
            }
        },
        secondaryButtonText = stringResource(CoreUiR.string.cancel),
        onSecondaryButtonClick = onDismiss,
        onDismiss = onDismiss,
    )
}

@Composable
internal fun CalendarSyncIcon(
    syncing: Boolean,
    contentDescription: String,
) {
    val rotation: State<Float>? = if (syncing) {
        val transition = rememberInfiniteTransition(label = "calendarSync")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = -360f,
            animationSpec = infiniteRepeatable(tween(durationMillis = 1000, easing = LinearEasing)),
            label = "calendarSyncRotation",
        )
    } else {
        null
    }
    Icon(
        imageVector = Icons.Default.Sync,
        contentDescription = contentDescription,
        modifier = Modifier.graphicsLayer { rotationZ = rotation?.value ?: 0f },
    )
}
