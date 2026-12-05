package com.bookverse.contacts.ui.screens.notes.workspace

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.bookverse.contacts.data.notes.WorkspaceBlockUi
import com.bookverse.contacts.feature.notes.R
import com.bookverse.contacts.settings.AnimationSpeed.Companion.LocalAnimationSpeed
import com.bookverse.contacts.ui.theme.AppChrome

@Composable
internal fun WorkspaceAudioBlock(
    block: WorkspaceBlockUi,
    loaded: Boolean,
    playing: Boolean,
    positionMs: Long,
    onTogglePlayback: () -> Unit,
    onSeek: (Long) -> Unit,
    onOptions: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val duration = block.durationMs.coerceAtLeast(1L)
    val animationMs = LocalAnimationSpeed.current.durationMs.coerceAtMost(200)
    var dragPosition by remember { mutableStateOf<Float?>(null) }
    val shownPosition = dragPosition?.toLong() ?: if (loaded) positionMs.coerceIn(0L, duration) else 0L
    val seekLabel = stringResource(R.string.workspace_audio_position)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(AppChrome.groupCorner))
            .background(scheme.surfaceContainer)
            .padding(start = 12.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FilledIconButton(
            onClick = onTogglePlayback,
            modifier = Modifier.size(AppChrome.touchTarget),
            colors = IconButtonDefaults.filledIconButtonColors(
                containerColor = scheme.primaryContainer,
                contentColor = scheme.onPrimaryContainer,
            ),
        ) {
            AnimatedContent(
                targetState = playing,
                transitionSpec = {
                    (fadeIn(tween(animationMs)) + scaleIn(tween(animationMs), initialScale = 0.7f)) togetherWith
                        (fadeOut(tween(animationMs)) + scaleOut(tween(animationMs), targetScale = 0.7f))
                },
                label = "Workspace audio play state",
            ) { isPlaying ->
                Icon(
                    imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = stringResource(
                        if (isPlaying) R.string.cd_pause_recording else R.string.cd_play_recording,
                    ),
                )
            }
        }
        Column(modifier = Modifier.weight(1f).padding(start = 12.dp)) {
            Slider(
                value = shownPosition.toFloat(),
                onValueChange = { dragPosition = it },
                onValueChangeFinished = {
                    dragPosition?.let { onSeek(it.toLong()) }
                    dragPosition = null
                },
                valueRange = 0f..duration.toFloat(),
                enabled = loaded,
                modifier = Modifier.fillMaxWidth().semantics { contentDescription = seekLabel },
            )
            Text(
                text = "${formatAudioTime(shownPosition)} / ${formatAudioTime(block.durationMs)}",
                style = MaterialTheme.typography.labelMedium,
                color = scheme.onSurfaceVariant,
            )
        }
        WorkspaceBlockOptionsButton(onClick = onOptions)
    }
}
