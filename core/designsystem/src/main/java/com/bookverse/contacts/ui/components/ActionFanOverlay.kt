package com.bookverse.contacts.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.round
import androidx.compose.ui.zIndex
import com.bookverse.contacts.settings.AnimationSpeed.Companion.LocalAnimationSpeed
import kotlin.math.roundToInt

private const val MAX_FAN_DURATION_MS = 220
private const val MAX_HOVER_DURATION_MS = 120
private const val ITEM_STAGGER = 0.1f
private const val HIDDEN_ITEM_SCALE = 0.4f
private const val HOVERED_ITEM_SCALE = 1.2f

@Composable
fun ActionFanOverlay(state: ActionFanState, modifier: Modifier = Modifier) {
    BackHandler(enabled = state.pinned) { state.close() }
    Box(modifier.fillMaxSize().onSizeChanged { state.close() }) {
        state.session?.let { session ->
            key(session) { ActionFan(state, session) }
        }
    }
}

@Composable
private fun ActionFan(state: ActionFanState, session: ActionFanSession) {
    val open = state.openKey != null
    val duration = LocalAnimationSpeed.current.durationMs.coerceAtMost(MAX_FAN_DURATION_MS)
    val progress = remember { Animatable(0f) }
    LaunchedEffect(open) {
        progress.animateTo(if (open) 1f else 0f, tween(duration, easing = FastOutSlowInEasing))
        if (!open) state.onClosed(session)
    }
    val items = session.content.items
    Box(
        Modifier
            .fillMaxSize()
            .semantics { if (state.pinned) paneTitle = session.content.title },
    ) {
        if (state.pinned) DismissArea(onDismiss = state::close)
        items.forEachIndexed { index, item ->
            ActionFanButton(
                item = item,
                hovered = state.hoveredIndex == index,
                enabled = state.pinned,
                onClick = { state.choose(index) },
                origin = session.placement.origin,
                center = session.placement.centers[index],
                progress = { staggeredProgress(progress.value, index, items.size) },
            )
        }
        ActionFanHeader(
            text = state.hoveredIndex?.let { items[it].label } ?: session.content.title,
            center = session.placement.headerCenter,
            progress = { progress.value },
        )
    }
}

@Composable
private fun DismissArea(onDismiss: () -> Unit) {
    Box(
        Modifier
            .fillMaxSize()
            .pointerInput(onDismiss) {
                awaitEachGesture {
                    awaitFirstDown().consume()
                    do {
                        val changes = awaitPointerEvent().changes
                        changes.forEach { it.consume() }
                    } while (changes.any { it.pressed })
                    onDismiss()
                }
            },
    )
}

@Composable
private fun ActionFanButton(
    item: ActionFanItem,
    hovered: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    origin: Offset,
    center: Offset,
    progress: () -> Float,
) {
    val colors = MaterialTheme.colorScheme
    val duration = LocalAnimationSpeed.current.durationMs.coerceAtMost(MAX_HOVER_DURATION_MS)
    val scale by animateFloatAsState(
        targetValue = if (hovered) HOVERED_ITEM_SCALE else 1f,
        animationSpec = tween(duration),
        label = "actionFanButtonScale",
    )
    val container by animateColorAsState(
        targetValue = when {
            !hovered -> colors.surfaceContainerHighest
            item.destructive -> colors.errorContainer
            else -> colors.primaryContainer
        },
        animationSpec = tween(duration),
        label = "actionFanButtonContainer",
    )
    val content by animateColorAsState(
        targetValue = when {
            hovered && item.destructive -> colors.onErrorContainer
            hovered -> colors.onPrimaryContainer
            item.destructive -> colors.error
            else -> colors.onSurface
        },
        animationSpec = tween(duration),
        label = "actionFanButtonContent",
    )
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        color = container,
        contentColor = content,
        shadowElevation = 6.dp,
        modifier = Modifier
            .zIndex(if (hovered) 1f else 0f)
            .offset {
                val radius = ActionFanButtonSize.toPx() / 2f
                (lerp(origin, center, progress()) - Offset(radius, radius)).round()
            }
            .graphicsLayer {
                val shown = progress()
                val size = (HIDDEN_ITEM_SCALE + (1f - HIDDEN_ITEM_SCALE) * shown) * scale
                alpha = shown
                scaleX = size
                scaleY = size
            }
            .size(ActionFanButtonSize)
            .semantics {
                role = Role.Button
                contentDescription = item.label
            },
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(imageVector = item.icon, contentDescription = null, modifier = Modifier.size(24.dp))
        }
    }
}

@Composable
private fun ActionFanHeader(text: String, center: Offset, progress: () -> Float) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.inverseSurface,
        contentColor = MaterialTheme.colorScheme.inverseOnSurface,
        modifier = Modifier
            .layout { measurable, constraints ->
                val margin = ActionFanMargin.roundToPx()
                val placeable = measurable.measure(
                    constraints.copy(
                        minWidth = 0,
                        minHeight = 0,
                        maxWidth = (constraints.maxWidth - 2 * margin).coerceAtLeast(0),
                    ),
                )
                layout(constraints.maxWidth, constraints.maxHeight) {
                    val maxX = (constraints.maxWidth - margin - placeable.width).coerceAtLeast(margin)
                    val maxY = (constraints.maxHeight - placeable.height).coerceAtLeast(0)
                    placeable.place(
                        x = (center.x - placeable.width / 2f).roundToInt().coerceIn(margin, maxX),
                        y = (center.y - placeable.height / 2f).roundToInt().coerceIn(0, maxY),
                    )
                }
            }
            .graphicsLayer { alpha = progress() },
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
        )
    }
}

private fun staggeredProgress(progress: Float, index: Int, count: Int): Float {
    val delay = index * ITEM_STAGGER
    val length = 1f - (count - 1) * ITEM_STAGGER
    return ((progress - delay) / length).coerceIn(0f, 1f)
}
