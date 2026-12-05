package com.bookverse.contacts.ui.screens.notes.workspace

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FormatBold
import androidx.compose.material.icons.filled.FormatItalic
import androidx.compose.material.icons.filled.FormatUnderlined
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material.icons.filled.TextFormat
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.bookverse.contacts.feature.notes.R
import com.bookverse.contacts.settings.AnimationSpeed.Companion.LocalAnimationSpeed
import com.bookverse.contacts.ui.components.LiquidGlassSurface
import com.bookverse.contacts.ui.theme.AppChrome
import com.bookverse.contacts.ui.theme.LocalAppChromeStyle
import com.bookverse.contacts.ui.theme.chromePolicy

enum class WorkspaceBarMode { ACTIONS, FORMAT, RECORDING }

@Composable
internal fun WorkspaceBarSurface(
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    val row: @Composable () -> Unit = {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )
    }
    if (LocalAppChromeStyle.current.chromePolicy.floatingDock) {
        LiquidGlassSurface(modifier = modifier) { row() }
    } else {
        Surface(
            modifier = modifier,
            shape = RoundedCornerShape(AppChrome.groupCorner),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = MaterialTheme.colorScheme.onSurface,
            shadowElevation = 6.dp,
        ) { row() }
    }
}

@Composable
internal fun WorkspaceBarButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    active: Boolean = false,
) {
    val scheme = MaterialTheme.colorScheme
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.size(AppChrome.touchTarget).semantics { selected = active },
        colors = IconButtonDefaults.iconButtonColors(
            containerColor = if (active) scheme.primaryContainer else scheme.surface.copy(alpha = 0f),
            contentColor = if (active) scheme.onPrimaryContainer else scheme.onSurface,
        ),
    ) {
        Icon(icon, contentDescription = label)
    }
}

@Composable
private fun WorkspaceHeadingButton(level: Int, active: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val label = stringResource(R.string.workspace_heading_level, level)
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.size(AppChrome.touchTarget).semantics {
            contentDescription = label
            selected = active
        },
        colors = IconButtonDefaults.iconButtonColors(
            containerColor = if (active) scheme.primaryContainer else scheme.surface.copy(alpha = 0f),
            contentColor = if (active) scheme.onPrimaryContainer else scheme.onSurface,
        ),
    ) {
        Text(text = "H$level", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
    }
}

data class WorkspaceFormatState(
    val enabled: Boolean,
    val bold: Boolean,
    val italic: Boolean,
    val underline: Boolean,
    val headingLevel: Int?,
    val list: Boolean,
)

@Composable
fun WorkspaceFloatingBar(
    mode: WorkspaceBarMode,
    format: WorkspaceFormatState,
    onFormatToggle: () -> Unit,
    onBold: () -> Unit,
    onItalic: () -> Unit,
    onUnderline: () -> Unit,
    onHeading: (Int) -> Unit,
    onList: () -> Unit,
    onAddTodo: () -> Unit,
    onRecord: () -> Unit,
    onAdd: () -> Unit,
    recordingContent: @Composable RowScope.() -> Unit,
    modifier: Modifier = Modifier,
) {
    val duration = LocalAnimationSpeed.current.durationMs.coerceAtMost(260)
    Column(
        modifier = modifier.widthIn(max = AppChrome.dockMaxWidth),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        AnimatedVisibility(
            visible = mode == WorkspaceBarMode.FORMAT,
            enter = expandVertically(tween(duration), expandFrom = Alignment.Bottom) +
                fadeIn(tween(duration)) + scaleIn(tween(duration), initialScale = 0.92f),
            exit = shrinkVertically(tween(duration), shrinkTowards = Alignment.Bottom) +
                fadeOut(tween(duration)) + scaleOut(tween(duration), targetScale = 0.92f),
        ) {
            WorkspaceBarSurface {
                WorkspaceBarButton(
                    Icons.Default.FormatBold, stringResource(R.string.note_format_bold), onBold,
                    enabled = format.enabled, active = format.bold,
                )
                WorkspaceBarButton(
                    Icons.Default.FormatItalic, stringResource(R.string.note_format_italic), onItalic,
                    enabled = format.enabled, active = format.italic,
                )
                WorkspaceBarButton(
                    Icons.Default.FormatUnderlined, stringResource(R.string.note_format_underline), onUnderline,
                    enabled = format.enabled, active = format.underline,
                )
                (1..3).forEach { level ->
                    WorkspaceHeadingButton(
                        level = level,
                        active = format.headingLevel == level,
                        enabled = format.enabled,
                        onClick = { onHeading(level) },
                    )
                }
                WorkspaceBarButton(
                    Icons.AutoMirrored.Filled.FormatListBulleted,
                    stringResource(R.string.note_format_unordered_list),
                    onList,
                    enabled = format.enabled,
                    active = format.list,
                )
            }
        }
        WorkspaceBarSurface {
            AnimatedContent(
                targetState = mode == WorkspaceBarMode.RECORDING,
                transitionSpec = {
                    (fadeIn(tween(duration)) + scaleIn(tween(duration), initialScale = 0.9f)) togetherWith
                        (fadeOut(tween(duration)) + scaleOut(tween(duration), targetScale = 0.9f))
                },
                label = "Workspace bar mode",
            ) { recording ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (recording) {
                        recordingContent()
                    } else {
                        WorkspaceBarButton(
                            Icons.Default.TextFormat,
                            stringResource(R.string.workspace_format),
                            onFormatToggle,
                            active = mode == WorkspaceBarMode.FORMAT,
                        )
                        WorkspaceBarButton(
                            Icons.Default.TaskAlt, stringResource(R.string.workspace_add_todo_action), onAddTodo,
                        )
                        WorkspaceBarButton(
                            Icons.Default.Mic, stringResource(R.string.workspace_record_action), onRecord,
                        )
                        WorkspaceBarButton(
                            Icons.Default.AddCircleOutline, stringResource(R.string.workspace_add_action), onAdd,
                        )
                    }
                }
            }
        }
        Box(Modifier.size(0.dp))
    }
}

@Composable
internal fun WorkspaceRecordingControls(
    elapsedMs: Long,
    onDiscard: () -> Unit,
    onFinish: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val pulse = rememberInfiniteTransition(label = "Workspace recording pulse")
    val alpha by pulse.animateFloat(
        initialValue = 1f,
        targetValue = 0.25f,
        animationSpec = infiniteRepeatable(tween(700), RepeatMode.Reverse),
        label = "Workspace recording dot",
    )
    val recordingLabel = stringResource(R.string.recording_in_progress)
    WorkspaceBarButton(Icons.Default.Close, stringResource(R.string.workspace_recording_discard), onDiscard)
    Row(
        modifier = Modifier
            .padding(horizontal = 8.dp)
            .semantics(mergeDescendants = true) {
                contentDescription = recordingLabel
                liveRegion = LiveRegionMode.Polite
            },
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(10.dp)
                .graphicsLayer { this.alpha = alpha }
                .background(scheme.error, CircleShape),
        )
        Text(
            text = formatAudioTime(elapsedMs),
            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
        )
    }
    WorkspaceBarButton(Icons.Default.Check, stringResource(R.string.cd_stop_recording), onFinish, active = true)
}
