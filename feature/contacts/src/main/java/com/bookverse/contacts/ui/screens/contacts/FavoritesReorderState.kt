package com.bookverse.contacts.ui.screens.contacts

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.lazy.grid.LazyGridItemInfo
import androidx.compose.foundation.lazy.grid.LazyGridState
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
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.center
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toOffset
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.android.awaitFrame
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

internal data class ReorderSlot(val key: String, val center: Offset)

private const val SWAP_PAST_MIDPOINT_FRACTION = 0.05f
private const val NANOS_PER_SECOND = 1_000_000_000f
private const val MAX_FRAME_SECONDS = 0.05f
private val AutoScrollEdge = 88.dp
private val AutoScrollMaxSpeed = 900.dp

internal fun reorderTargetKey(draggedKey: String, draggedCenter: Offset, slots: List<ReorderSlot>): String? {
    val own = slots.firstOrNull { it.key == draggedKey } ?: return null
    val nearest = slots.minBy { (it.center - draggedCenter).getDistanceSquared() }
    if (nearest.key == draggedKey) return null
    val closerBy = (own.center - draggedCenter).getDistanceSquared() -
        (nearest.center - draggedCenter).getDistanceSquared()
    val slotDistance = (own.center - nearest.center).getDistanceSquared()
    return nearest.key.takeIf { closerBy > 2 * SWAP_PAST_MIDPOINT_FRACTION * slotDistance }
}

internal fun autoScrollSpeed(fingerY: Float, viewportHeight: Float, edge: Float, maxSpeed: Float): Float {
    val zone = edge.coerceAtMost(viewportHeight / 4f)
    if (zone <= 0f) return 0f
    return when {
        fingerY < zone -> -maxSpeed * ((zone - fingerY) / zone).coerceAtMost(1f)
        fingerY > viewportHeight - zone ->
            maxSpeed * ((fingerY - (viewportHeight - zone)) / zone).coerceAtMost(1f)
        else -> 0f
    }
}

internal fun <T> List<T>.reconciledWith(latest: List<T>, key: (T) -> String): List<T> {
    val latestByKey = latest.associateBy(key)
    val currentKeys = mapTo(mutableSetOf(), key)
    return mapNotNull { latestByKey[key(it)] } + latest.filter { key(it) !in currentKeys }
}

internal fun <T> MutableList<T>.moveItem(from: Int, to: Int) {
    add(to, removeAt(from))
}

@Stable
internal class FavoritesReorderState(
    private val gridState: LazyGridState,
    private val scope: CoroutineScope,
    private val autoScrollEdge: Float,
    private val autoScrollMaxSpeed: Float,
    private val indexOf: (String) -> Int,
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

    private fun itemInfo(key: String): LazyGridItemInfo? =
        gridState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == key }

    private fun LazyGridItemInfo.topLeftInGrid(): Offset =
        offset.toOffset() - Offset(0f, gridState.layoutInfo.viewportStartOffset.toFloat())

    private fun LazyGridItemInfo.centerInGrid(): Offset = topLeftInGrid() + size.center.toOffset()

    fun translationFor(key: String): Offset {
        if (liftedKey != key) return Offset.Zero
        val info = itemInfo(key) ?: return Offset.Zero
        return (finger - grabOffset - info.topLeftInGrid()) * displacement
    }

    fun startDrag(position: Offset): Boolean {
        val info = gridState.layoutInfo.visibleItemsInfo.firstOrNull { item ->
            val local = position - item.topLeftInGrid()
            local.x >= 0f && local.y >= 0f && local.x < item.size.width && local.y < item.size.height
        } ?: return false
        val key = info.key as? String ?: return false
        settleJob?.cancel()
        finger = position
        grabOffset = position - info.topLeftInGrid()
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
                val viewportHeight = gridState.layoutInfo.viewportSize.height.toFloat()
                val speed = autoScrollSpeed(finger.y, viewportHeight, autoScrollEdge, autoScrollMaxSpeed)
                if (speed != 0f) gridState.scrollBy(speed * seconds)
                moveToNearestSlot()
            }
        }
        return true
    }

    fun dragTo(position: Offset) {
        if (draggingKey == null || position == finger) return
        hasMoved = true
        finger = position
        moveToNearestSlot()
    }

    fun endDrag() {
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
        val info = itemInfo(key) ?: return
        val from = indexOf(key)
        if (from != info.index) return
        val slots = gridState.layoutInfo.visibleItemsInfo.mapNotNull { item ->
            (item.key as? String)?.let { ReorderSlot(it, item.centerInGrid()) }
        }
        val target = reorderTargetKey(key, finger - grabOffset + info.size.center.toOffset(), slots) ?: return
        val to = indexOf(target)
        if (to == -1) return
        val firstVisible = gridState.firstVisibleItemIndex
        if (from == firstVisible || to == firstVisible) {
            gridState.requestScrollToItem(firstVisible, gridState.firstVisibleItemScrollOffset)
        }
        onMove(from, to)
    }
}

@Composable
internal fun rememberFavoritesReorderState(
    gridState: LazyGridState,
    indexOf: (String) -> Int,
    onLift: () -> Unit,
    onMove: (from: Int, to: Int) -> Unit,
    onDrop: () -> Unit,
): FavoritesReorderState {
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val currentIndexOf by rememberUpdatedState(indexOf)
    val currentOnLift by rememberUpdatedState(onLift)
    val currentOnMove by rememberUpdatedState(onMove)
    val currentOnDrop by rememberUpdatedState(onDrop)
    return remember(gridState, density) {
        FavoritesReorderState(
            gridState = gridState,
            scope = scope,
            autoScrollEdge = with(density) { AutoScrollEdge.toPx() },
            autoScrollMaxSpeed = with(density) { AutoScrollMaxSpeed.toPx() },
            indexOf = { currentIndexOf(it) },
            onLift = { currentOnLift() },
            onMove = { from, to -> currentOnMove(from, to) },
            onDrop = { currentOnDrop() },
        )
    }
}

internal fun Modifier.favoritesReorderGestures(state: FavoritesReorderState): Modifier =
    pointerInput(state) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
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
            if (abandoned != null || !state.startDrag(down.position)) return@awaitEachGesture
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
