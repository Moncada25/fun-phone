package com.bookverse.contacts.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridItemScope
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.bookverse.contacts.settings.AnimationSpeed.Companion.LocalAnimationSpeed
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.android.awaitFrame
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

private const val NANOS_PER_SECOND = 1_000_000_000f
private const val MAX_FRAME_SECONDS = 0.05f
private const val MAX_FEEDBACK_DURATION_MS = 180
private const val RESTING_ITEM_ALPHA = 0.6f
private const val LIFT_SCALE_DELTA = 0.08f
private val AutoScrollEdge = 88.dp
private val AutoScrollMaxSpeed = 900.dp

@Stable
class ReorderState internal constructor(
    private val layout: ReorderLayout,
    private val scope: CoroutineScope,
    private val autoScrollEdge: Float,
    private val autoScrollMaxSpeed: Float,
    private val indexOf: (String) -> Int,
    private val canDrag: (String) -> Boolean,
    private val onBlocked: () -> Unit,
    private val onLift: () -> Unit,
    private val onMove: (from: Int, to: Int) -> Unit,
    private val onDrop: () -> Unit,
) {
    var draggingKey by mutableStateOf<String?>(null)
        private set
    var liftedKey by mutableStateOf<String?>(null)
        private set
    private var finger by mutableStateOf(Offset.Zero)
    private var grabOffset by mutableStateOf(Offset.Zero)
    private var displacement by mutableFloatStateOf(1f)
    private var hasMoved = false
    private var frameJob: Job? = null
    private var settleJob: Job? = null

    private fun item(key: String): ReorderItem? = layout.visibleItems().firstOrNull { it.key == key }

    fun translationFor(key: String): Offset {
        if (liftedKey != key) return Offset.Zero
        val item = item(key) ?: return Offset.Zero
        return (finger - grabOffset - item.topLeft) * displacement
    }

    internal fun handleLongPress(position: Offset): Boolean {
        val item = layout.visibleItems().firstOrNull { item ->
            val local = position - item.topLeft
            local.x >= 0f && local.y >= 0f && local.x < item.size.width && local.y < item.size.height
        } ?: return false
        val key = item.key
        if (!canDrag(key)) {
            onBlocked()
            return true
        }
        settleJob?.cancel()
        finger = position
        grabOffset = position - item.topLeft
        displacement = 1f
        hasMoved = false
        draggingKey = key
        liftedKey = key
        onLift()
        frameJob?.cancel()
        frameJob = scope.launch {
            var lastFrame = awaitFrame()
            while (isActive) {
                val frame = awaitFrame()
                val seconds = ((frame - lastFrame) / NANOS_PER_SECOND).coerceIn(0f, MAX_FRAME_SECONDS)
                lastFrame = frame
                if (!hasMoved) continue
                val speed = autoScrollSpeed(finger.y, layout.viewportHeight, autoScrollEdge, autoScrollMaxSpeed)
                if (speed != 0f) layout.scrollBy(speed * seconds)
                moveToNearestSlot()
            }
        }
        return true
    }

    internal fun dragTo(position: Offset) {
        if (draggingKey == null || position == finger) return
        hasMoved = true
        finger = position
        moveToNearestSlot()
    }

    internal fun endDrag() {
        if (draggingKey == null) return
        draggingKey = null
        frameJob?.cancel()
        onDrop()
        settleJob = scope.launch {
            animate(
                initialValue = 1f,
                targetValue = 0f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow,
                ),
            ) { value, _ -> displacement = value }
            liftedKey = null
        }
    }

    private fun moveToNearestSlot() {
        val key = draggingKey ?: return
        val items = layout.visibleItems()
        val item = items.firstOrNull { it.key == key } ?: return
        val from = indexOf(key)
        if (from != item.index) return
        val target = layout.targetKey(item, finger - grabOffset, items) ?: return
        val to = indexOf(target)
        if (to == -1) return
        val firstVisible = layout.firstVisibleIndex
        if (from == firstVisible || to == firstVisible) layout.holdScrollPosition()
        onMove(from, to)
    }
}

@Composable
fun rememberReorderState(
    gridState: LazyGridState,
    indexOf: (String) -> Int,
    onLift: () -> Unit,
    onMove: (from: Int, to: Int) -> Unit,
    onDrop: () -> Unit,
    leadingItems: Int = 0,
    canDrag: (String) -> Boolean = { true },
    onBlocked: () -> Unit = {},
): ReorderState = rememberReorderState(
    layout = remember(gridState, leadingItems) { GridReorderLayout(gridState, leadingItems) },
    indexOf = indexOf,
    onLift = onLift,
    onMove = onMove,
    onDrop = onDrop,
    canDrag = canDrag,
    onBlocked = onBlocked,
)

@Composable
fun rememberReorderState(
    listState: LazyListState,
    leadingItems: Int,
    indexOf: (String) -> Int,
    onLift: () -> Unit,
    onMove: (from: Int, to: Int) -> Unit,
    onDrop: () -> Unit,
    canDrag: (String) -> Boolean = { true },
    onBlocked: () -> Unit = {},
): ReorderState = rememberReorderState(
    layout = remember(listState, leadingItems) { ListReorderLayout(listState, leadingItems) },
    indexOf = indexOf,
    onLift = onLift,
    onMove = onMove,
    onDrop = onDrop,
    canDrag = canDrag,
    onBlocked = onBlocked,
)

@Composable
private fun rememberReorderState(
    layout: ReorderLayout,
    indexOf: (String) -> Int,
    onLift: () -> Unit,
    onMove: (from: Int, to: Int) -> Unit,
    onDrop: () -> Unit,
    canDrag: (String) -> Boolean = { true },
    onBlocked: () -> Unit = {},
): ReorderState {
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val currentIndexOf by rememberUpdatedState(indexOf)
    val currentCanDrag by rememberUpdatedState(canDrag)
    val currentOnBlocked by rememberUpdatedState(onBlocked)
    val currentOnLift by rememberUpdatedState(onLift)
    val currentOnMove by rememberUpdatedState(onMove)
    val currentOnDrop by rememberUpdatedState(onDrop)
    return remember(layout, density) {
        ReorderState(
            layout = layout,
            scope = scope,
            autoScrollEdge = with(density) { AutoScrollEdge.toPx() },
            autoScrollMaxSpeed = with(density) { AutoScrollMaxSpeed.toPx() },
            indexOf = { currentIndexOf(it) },
            canDrag = { currentCanDrag(it) },
            onBlocked = { currentOnBlocked() },
            onLift = { currentOnLift() },
            onMove = { from, to -> currentOnMove(from, to) },
            onDrop = { currentOnDrop() },
        )
    }
}

internal suspend fun AwaitPointerEventScope.awaitStationaryLongPress(down: PointerInputChange): Boolean {
    val slop = viewConfiguration.touchSlop
    val abandoned = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
        do {
            val change = awaitPointerEvent(PointerEventPass.Initial).changes
                .firstOrNull { it.id == down.id }
            val holding = change != null &&
                !change.changedToUpIgnoreConsumed() &&
                (change.position - down.position).getDistance() <= slop
        } while (holding)
        true
    }
    return abandoned == null
}

fun Modifier.reorderGestures(state: ReorderState): Modifier =
    pointerInput(state) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            if (!awaitStationaryLongPress(down) || !state.handleLongPress(down.position)) return@awaitEachGesture
            try {
                while (true) {
                    val change = awaitPointerEvent(PointerEventPass.Initial).changes
                        .firstOrNull { it.id == down.id } ?: break
                    val released = change.changedToUpIgnoreConsumed()
                    if (!released) state.dragTo(change.position)
                    change.consume()
                    if (released) break
                }
            } finally {
                state.endDrag()
            }
        }
    }

@Composable
fun Modifier.reorderableItem(
    itemScope: LazyGridItemScope,
    state: ReorderState,
    key: String,
    shape: Shape,
    liftScaleDelta: Float = LIFT_SCALE_DELTA,
): Modifier {
    val durationMs = reorderFeedbackDurationMs()
    val placement = if (state.liftedKey == key) {
        zIndex(1f)
    } else {
        with(itemScope) { animateItem(fadeInSpec = null, placementSpec = tween(durationMs), fadeOutSpec = null) }
    }
    return placement.reorderFeedback(state, key, shape, liftScaleDelta, durationMs)
}

@Composable
fun Modifier.reorderableItem(
    itemScope: LazyItemScope,
    state: ReorderState,
    key: String,
    shape: Shape,
    liftScaleDelta: Float = LIFT_SCALE_DELTA,
): Modifier {
    val durationMs = reorderFeedbackDurationMs()
    val placement = if (state.liftedKey == key) {
        zIndex(1f)
    } else {
        with(itemScope) { animateItem(fadeInSpec = null, placementSpec = tween(durationMs), fadeOutSpec = null) }
    }
    return placement.reorderFeedback(state, key, shape, liftScaleDelta, durationMs)
}

@Composable
private fun reorderFeedbackDurationMs(): Int =
    LocalAnimationSpeed.current.durationMs.coerceAtMost(MAX_FEEDBACK_DURATION_MS)

@Composable
private fun Modifier.reorderFeedback(
    state: ReorderState,
    key: String,
    shape: Shape,
    liftScaleDelta: Float,
    durationMs: Int,
): Modifier {
    val isDragging = state.draggingKey == key
    val isAnotherDragging = state.draggingKey != null && !isDragging
    val lift by animateFloatAsState(
        targetValue = if (isDragging) 1f else 0f,
        animationSpec = tween(durationMs),
        label = "Reorder item lift",
    )
    val itemAlpha by animateFloatAsState(
        targetValue = if (isAnotherDragging) RESTING_ITEM_ALPHA else 1f,
        animationSpec = tween(durationMs),
        label = "Reorder item alpha",
    )
    val borderColor by animateColorAsState(
        targetValue = if (isDragging) MaterialTheme.colorScheme.primary else Color.Transparent,
        animationSpec = tween(durationMs),
        label = "Reorder item border",
    )
    return this
        .graphicsLayer {
            val translation = state.translationFor(key)
            translationX = translation.x
            translationY = translation.y
            val scale = 1f + liftScaleDelta * lift
            scaleX = scale
            scaleY = scale
            alpha = itemAlpha
            shadowElevation = 16.dp.toPx() * lift
            this.shape = shape
        }
        .border(width = 3.dp, color = borderColor, shape = shape)
}
