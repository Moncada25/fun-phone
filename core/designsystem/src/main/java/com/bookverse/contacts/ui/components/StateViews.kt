package com.bookverse.contacts.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class StateViewSize {
    Full,
    Compact,
    Inline,
}

@Immutable
data class StateAction(
    val label: String,
    val onClick: () -> Unit,
    val enabled: Boolean = true,
)

object StateViewDefaults {
    val MaxContentWidth: Dp = 420.dp
    val InlineShape = RoundedCornerShape(16.dp)

    fun iconSize(size: StateViewSize): Dp = when (size) {
        StateViewSize.Full -> 72.dp
        StateViewSize.Compact -> 48.dp
        StateViewSize.Inline -> 24.dp
    }
}

@Composable
fun EmptyState(
    title: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    description: String? = null,
    primaryAction: StateAction? = null,
    secondaryAction: StateAction? = null,
    hint: String? = null,
    size: StateViewSize = StateViewSize.Full,
) {
    val colors = MaterialTheme.colorScheme
    val titleStyle = when (size) {
        StateViewSize.Full -> MaterialTheme.typography.titleLarge
        StateViewSize.Compact -> MaterialTheme.typography.titleMedium
        StateViewSize.Inline -> MaterialTheme.typography.titleSmall
    }
    StateContainer(modifier = modifier, size = size) {
        if (icon != null && size != StateViewSize.Inline) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(StateViewDefaults.iconSize(size)),
                tint = colors.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(16.dp))
        }
        Text(
            text = title,
            modifier = Modifier.semantics { heading() },
            style = titleStyle,
            fontWeight = FontWeight.SemiBold,
            color = colors.onSurface,
            textAlign = TextAlign.Center,
        )
        description?.takeIf(String::isNotBlank)?.let { text ->
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
        if (primaryAction != null) {
            Spacer(modifier = Modifier.height(if (size == StateViewSize.Inline) 12.dp else 24.dp))
            AppButton(
                text = primaryAction.label,
                onClick = primaryAction.onClick,
                enabled = primaryAction.enabled,
            )
        }
        if (secondaryAction != null) {
            Spacer(modifier = Modifier.height(8.dp))
            AppButton(
                text = secondaryAction.label,
                onClick = secondaryAction.onClick,
                enabled = secondaryAction.enabled,
                variant = AppButtonVariant.Text,
            )
        }
        hint?.takeIf(String::isNotBlank)?.let { text ->
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
fun LoadingState(
    modifier: Modifier = Modifier,
    message: String? = null,
    size: StateViewSize = StateViewSize.Full,
) {
    if (size == StateViewSize.Inline) {
        Surface(
            modifier = modifier.fillMaxWidth(),
            shape = StateViewDefaults.InlineShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ) {
            Row(
                modifier = Modifier
                    .padding(16.dp)
                    .semantics { liveRegion = LiveRegionMode.Polite },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.primary,
                )
                message?.let {
                    Text(text = it, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
        return
    }
    StateContainer(modifier = modifier, size = size) {
        CircularProgressIndicator(
            modifier = Modifier.size(if (size == StateViewSize.Full) 48.dp else 32.dp),
            color = MaterialTheme.colorScheme.primary,
        )
        message?.let {
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = it,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
fun ErrorState(
    message: String,
    modifier: Modifier = Modifier,
    title: String? = null,
    retryAction: StateAction? = null,
    size: StateViewSize = StateViewSize.Full,
) {
    val colors = MaterialTheme.colorScheme
    if (size == StateViewSize.Inline) {
        Surface(
            modifier = modifier.fillMaxWidth(),
            shape = StateViewDefaults.InlineShape,
            color = colors.errorContainer,
            contentColor = colors.onErrorContainer,
        ) {
            Row(
                modifier = Modifier.padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = message,
                    modifier = Modifier
                        .weight(1f)
                        .padding(vertical = 8.dp)
                        .semantics { liveRegion = LiveRegionMode.Polite },
                    style = MaterialTheme.typography.bodyMedium,
                )
                retryAction?.let { action ->
                    AppButton(
                        text = action.label,
                        onClick = action.onClick,
                        enabled = action.enabled,
                        variant = AppButtonVariant.Text,
                    )
                }
            }
        }
        return
    }
    StateContainer(modifier = modifier, size = size) {
        Icon(
            imageVector = Icons.Outlined.ErrorOutline,
            contentDescription = null,
            modifier = Modifier.size(StateViewDefaults.iconSize(size)),
            tint = colors.error,
        )
        Spacer(modifier = Modifier.height(16.dp))
        title?.let {
            Text(
                text = it,
                modifier = Modifier.semantics { heading() },
                style = if (size == StateViewSize.Full) {
                    MaterialTheme.typography.titleLarge
                } else {
                    MaterialTheme.typography.titleMedium
                },
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(8.dp))
        }
        Text(
            text = message,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        retryAction?.let { action ->
            Spacer(modifier = Modifier.height(24.dp))
            AppButton(
                text = action.label,
                onClick = action.onClick,
                enabled = action.enabled,
                variant = AppButtonVariant.Secondary,
            )
        }
    }
}

@Composable
private fun StateContainer(
    modifier: Modifier,
    size: StateViewSize,
    content: @Composable () -> Unit,
) {
    val inner: @Composable () -> Unit = {
        Column(
            modifier = Modifier.widthIn(max = StateViewDefaults.MaxContentWidth),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            content()
        }
    }
    when (size) {
        StateViewSize.Full -> Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 32.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                inner()
            }
        }
        StateViewSize.Compact, StateViewSize.Inline -> Column(
            modifier = modifier
                .fillMaxWidth()
                .padding(
                    horizontal = if (size == StateViewSize.Compact) 24.dp else 16.dp,
                    vertical = if (size == StateViewSize.Compact) 32.dp else 24.dp,
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            inner()
        }
    }
}
