package com.bookverse.contacts.ui.screens.settings

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.updateTransition
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.bookverse.contacts.feature.settings.R
import com.bookverse.contacts.settings.AnimationSpeed
import com.bookverse.contacts.settings.TransitionType
import com.bookverse.contacts.ui.components.AppActionRow
import com.bookverse.contacts.ui.components.AppButton
import com.bookverse.contacts.ui.components.AppButtonVariant
import com.bookverse.contacts.ui.navigation.ScreenTransitionLayer
import com.bookverse.contacts.ui.navigation.screenContentTransform
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import com.bookverse.contacts.core.ui.R as CoreUiR

@Composable
internal fun AnimationPreviewDialog(
    speed: AnimationSpeed,
    transition: TransitionType,
    onDismiss: () -> Unit,
) {
    var playback by remember { mutableIntStateOf(0) }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier.fillMaxSize().testTag(ANIMATION_PREVIEW_TAG),
            color = MaterialTheme.colorScheme.background,
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                AnimationPreviewStage(
                    speed = speed,
                    transition = transition,
                    playback = playback,
                    modifier = Modifier.fillMaxSize(),
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = stringResource(transitionTypeLabelRes(transition)),
                            style = MaterialTheme.typography.titleMedium,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            text = animationSpeedLabel(speed),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                    AppActionRow {
                        AppButton(
                            text = stringResource(CoreUiR.string.close),
                            onClick = onDismiss,
                            variant = AppButtonVariant.Secondary,
                            modifier = Modifier.weight(1f).testTag(ANIMATION_PREVIEW_CLOSE_TAG),
                        )
                        AppButton(
                            text = stringResource(R.string.animation_preview_replay),
                            onClick = { playback++ },
                            icon = Icons.Default.Replay,
                            modifier = Modifier.weight(1f).testTag(ANIMATION_PREVIEW_REPLAY_TAG),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AnimationPreviewStage(
    speed: AnimationSpeed,
    transition: TransitionType,
    playback: Int,
    modifier: Modifier = Modifier,
) {
    var showDetail by remember { mutableStateOf(false) }
    val screens = updateTransition(targetState = showDetail, label = "animationPreview")
    suspend fun awaitSettled(detail: Boolean) {
        snapshotFlow { screens.currentState == detail && !screens.isRunning }.first { it }
    }
    LaunchedEffect(playback, speed, transition) {
        showDetail = false
        awaitSettled(detail = false)
        delay(PREVIEW_HOLD_MILLIS)
        showDetail = true
        awaitSettled(detail = true)
        delay(PREVIEW_HOLD_MILLIS)
        showDetail = false
    }
    val direction = if (showDetail) 1 else -1
    screens.AnimatedContent(
        transitionSpec = { screenContentTransform(transition, speed.durationMs, direction) },
        modifier = modifier.clearAndSetSemantics {},
    ) { detail ->
        ScreenTransitionLayer(this, transition, speed.durationMs, direction) {
            if (detail) PreviewDetailScreen() else PreviewListScreen()
        }
    }
}

@Composable
private fun PreviewListScreen() {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = Modifier.fillMaxSize().background(colors.background).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        PreviewTitle(stringResource(CoreUiR.string.tab_contacts))
        repeat(PREVIEW_ROWS) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(colors.surfaceContainerHigh)
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(40.dp).clip(CircleShape).background(colors.primaryContainer))
                PreviewLines()
            }
        }
    }
}

@Composable
private fun PreviewDetailScreen() {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = Modifier.fillMaxSize().background(colors.background).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        PreviewTitle(stringResource(R.string.animation_preview_detail_screen))
        Box(Modifier.size(112.dp).clip(CircleShape).background(colors.primaryContainer))
        repeat(PREVIEW_CARDS) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(colors.surfaceContainerHigh)
                    .padding(20.dp),
            ) {
                PreviewLines()
            }
        }
    }
}

@Composable
private fun PreviewTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
    )
}

@Composable
private fun PreviewLines() {
    val color: Color = MaterialTheme.colorScheme.outlineVariant
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(0.6f, 0.4f).forEach { width ->
            Box(Modifier.fillMaxWidth(width).height(10.dp).clip(CircleShape).background(color))
        }
    }
}

private const val PREVIEW_HOLD_MILLIS = 600L
private const val PREVIEW_ROWS = 5
private const val PREVIEW_CARDS = 2
internal const val ANIMATION_PREVIEW_TAG = "animation_preview"
internal const val ANIMATION_PREVIEW_ACTION_TAG = "animation_preview_action"
internal const val ANIMATION_PREVIEW_CLOSE_TAG = "animation_preview_close"
internal const val ANIMATION_PREVIEW_REPLAY_TAG = "animation_preview_replay"
