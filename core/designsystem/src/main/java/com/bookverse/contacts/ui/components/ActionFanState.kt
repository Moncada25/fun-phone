package com.bookverse.contacts.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.bookverse.contacts.settings.AnimationSpeed.Companion.LocalAnimationSpeed

private const val MAX_FEEDBACK_DURATION_MS = 180
private const val RESTING_ITEM_ALPHA = 0.4f
private const val PRESSED_ITEM_SCALE = 1.04f
internal val ActionFanButtonSize = 56.dp
internal val ActionFanMargin = 8.dp
private val FanRadius = 96.dp
private val HitRadius = 32.dp
private val DeadZone = 24.dp

@Immutable
data class ActionFanItem(
    val icon: ImageVector,
    val label: String,
    val destructive: Boolean = false,
)

@Immutable
data class ActionFanContent(
    val title: String,
    val items: List<ActionFanItem>,
)

internal class ActionFanSession(
    val key: String,
    val content: ActionFanContent,
    val placement: ActionFanPlacement,
)

@Stable
class ActionFanState internal constructor(
    private val layout: ReorderLayout,
    private val metrics: ActionFanMetrics,
    private val boundsFor: (IntSize) -> Rect,
    private val contentFor: (String) -> ActionFanContent?,
    private val onOpen: () -> Unit,
    private val onHover: () -> Unit,
    private val onAction: (key: String, index: Int) -> Unit,
) {
    internal var session by mutableStateOf<ActionFanSession?>(null)
        private set
    var openKey by mutableStateOf<String?>(null)
        private set
    var pinned by mutableStateOf(false)
        private set
    var hoveredIndex by mutableStateOf<Int?>(null)
        private set
    private var hasSlid = false

    internal fun open(position: Offset, viewport: IntSize): Boolean {
        val key = layout.visibleItems().firstOrNull { Rect(it.topLeft, it.size).contains(position) }?.key
        val content = key?.let(contentFor)?.takeIf { it.items.isNotEmpty() } ?: return false
        session = ActionFanSession(
            key = key,
            content = content,
            placement = placeActionFan(position, content.items.size, boundsFor(viewport), metrics),
        )
        openKey = key
        pinned = false
        hoveredIndex = null
        hasSlid = false
        onOpen()
        return true
    }

    internal fun slideTo(position: Offset) {
        val placement = session?.placement ?: return
        if (openKey == null) return
        hasSlid = hasSlid || (position - placement.origin).getDistance() > metrics.deadZone
        val hovered = if (hasSlid) hoveredFanAction(position, placement.centers, metrics.hitRadius) else null
        if (hovered == hoveredIndex) return
        hoveredIndex = hovered
        if (hovered != null) onHover()
    }

    internal fun release() {
        val hovered = hoveredIndex
        when {
            hovered != null -> choose(hovered)
            hasSlid -> close()
            else -> pinned = true
        }
    }

    internal fun choose(index: Int) {
        val key = openKey ?: return
        close()
        hoveredIndex = index
        onAction(key, index)
    }

    fun close() {
        openKey = null
        pinned = false
        hoveredIndex = null
    }

    internal fun onClosed(closed: ActionFanSession) {
        if (session === closed && openKey == null) session = null
    }
}

@Composable
fun rememberActionFanState(
    gridState: LazyGridState,
    topInset: Dp,
    bottomInset: Dp,
    contentFor: (String) -> ActionFanContent?,
    onOpen: () -> Unit,
    onHover: () -> Unit,
    onAction: (key: String, index: Int) -> Unit,
): ActionFanState {
    val density = LocalDensity.current
    val currentTopInset by rememberUpdatedState(topInset)
    val currentBottomInset by rememberUpdatedState(bottomInset)
    val currentContentFor by rememberUpdatedState(contentFor)
    val currentOnOpen by rememberUpdatedState(onOpen)
    val currentOnHover by rememberUpdatedState(onHover)
    val currentOnAction by rememberUpdatedState(onAction)
    return remember(gridState, density) {
        ActionFanState(
            layout = GridReorderLayout(gridState),
            metrics = actionFanMetrics(density),
            boundsFor = { viewport ->
                with(density) {
                    Rect(
                        left = 0f,
                        top = currentTopInset.toPx(),
                        right = viewport.width.toFloat(),
                        bottom = viewport.height - currentBottomInset.toPx(),
                    )
                }
            },
            contentFor = { currentContentFor(it) },
            onOpen = { currentOnOpen() },
            onHover = { currentOnHover() },
            onAction = { key, index -> currentOnAction(key, index) },
        )
    }
}

private fun actionFanMetrics(density: Density): ActionFanMetrics = with(density) {
    ActionFanMetrics(
        radius = FanRadius.toPx(),
        buttonRadius = ActionFanButtonSize.toPx() / 2f,
        hitRadius = HitRadius.toPx(),
        deadZone = DeadZone.toPx(),
        margin = ActionFanMargin.toPx(),
        headerHeight = 16.dp.toPx() + 20.sp.toPx(),
    )
}

fun Modifier.actionFanGestures(state: ActionFanState): Modifier =
    pointerInput(state) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            if (!awaitStationaryLongPress(down) || !state.open(down.position, size)) return@awaitEachGesture
            var finished = false
            try {
                while (!finished) {
                    val changes = awaitPointerEvent(PointerEventPass.Initial).changes
                    val change = changes.firstOrNull { it.id == down.id } ?: break
                    val cancelled = change.isConsumed
                    val released = change.changedToUpIgnoreConsumed()
                    changes.forEach { it.consume() }
                    if (cancelled) break
                    state.slideTo(change.position)
                    if (released) {
                        finished = true
                        state.release()
                    }
                }
            } finally {
                if (!finished) state.close()
            }
        }
    }

@Composable
fun Modifier.actionFanItem(state: ActionFanState, key: String): Modifier {
    val openKey = state.openKey
    val pressed = openKey == key
    val spec = tween<Float>(LocalAnimationSpeed.current.durationMs.coerceAtMost(MAX_FEEDBACK_DURATION_MS))
    val alpha by animateFloatAsState(
        targetValue = if (openKey == null || pressed) 1f else RESTING_ITEM_ALPHA,
        animationSpec = spec,
        label = "actionFanItemAlpha",
    )
    val scale by animateFloatAsState(
        targetValue = if (pressed) PRESSED_ITEM_SCALE else 1f,
        animationSpec = spec,
        label = "actionFanItemScale",
    )
    return zIndex(if (pressed) 1f else 0f).graphicsLayer {
        this.alpha = alpha
        scaleX = scale
        scaleY = scale
    }
}
