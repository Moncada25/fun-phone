package com.bookverse.contacts.ui.screens.notes.workspace

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.lazy.LazyListItemInfo
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.bookverse.contacts.settings.AnimationSpeed.Companion.LocalAnimationSpeed
import com.bookverse.contacts.ui.theme.AppChrome
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.android.awaitFrame
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs

data class ItemBounds(val index: Int, val top: Int, val bottom: Int) {
    val center: Int get() = top + (bottom - top) / 2
}

fun reorderTargetIndex(draggedIndex: Int, draggedCenterY: Int, items: List<ItemBounds>): Int {
    val below = items.filter { it.index > draggedIndex && draggedCenterY > it.center }.maxOfOrNull { it.index }
    if (below != null) return below
    return items.filter { it.index < draggedIndex && draggedCenterY < it.center }.minOfOrNull { it.index }
        ?: draggedIndex
}

private const val LIFT_SCALE = 1.03f
private const val AUTO_SCROLL_EDGE_FRACTION = 0.12f
private const val AUTO_SCROLL_MAX_STEP = 28f

@Stable
class WorkspaceReorderState internal constructor(
    private val listState: LazyListState,
    private val scope: CoroutineScope,
    private val indexOffset: Int,
    private val onLift: () -> Unit,
    private val onMove: (from: Int, to: Int) -> Unit,
) {
    var draggingKey by mutableStateOf<Long?>(null)
        private set
    var liftedKey by mutableStateOf<Long?>(null)
        private set
    private var startOffset by mutableFloatStateOf(0f)
    private var fingerDelta by mutableFloatStateOf(0f)
    private var movedOnLayout: Any? = null
    private var autoScrollJob: Job? = null
    private var settleJob: Job? = null

    private fun itemInfo(key: Long): LazyListItemInfo? =
        listState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == key }

    fun offsetYFor(key: Long): Float {
        if (liftedKey != key) return 0f
        val info = itemInfo(key) ?: return 0f
        return startOffset + fingerDelta - info.offset
    }

    fun onDragStart(key: Long) {
        val info = itemInfo(key) ?: return
        settleJob?.cancel()
        startOffset = info.offset.toFloat()
        fingerDelta = 0f
        movedOnLayout = null
        draggingKey = key
        liftedKey = key
        onLift()
        autoScrollJob?.cancel()
        autoScrollJob = scope.launch {
            while (isActive) {
                awaitFrame()
                val step = autoScrollStep(key)
                if (step != 0f && listState.scrollBy(step) != 0f) checkMove(key)
            }
        }
    }

    fun onDrag(deltaY: Float) {
        val key = draggingKey ?: return
        fingerDelta += deltaY
        checkMove(key)
    }

    fun onDragEnd() {
        val key = draggingKey ?: return
        draggingKey = null
        autoScrollJob?.cancel()
        autoScrollJob = null
        settleJob = scope.launch {
            val rest = (itemInfo(key)?.offset?.toFloat() ?: startOffset) - startOffset
            animate(
                initialValue = fingerDelta,
                targetValue = rest,
                animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow),
            ) { value, _ -> fingerDelta = value }
            if (draggingKey == null) liftedKey = null
        }
    }

    private fun autoScrollStep(key: Long): Float {
        val info = itemInfo(key) ?: return 0f
        val layout = listState.layoutInfo
        val viewport = (layout.viewportEndOffset - layout.viewportStartOffset).toFloat()
        val edge = viewport * AUTO_SCROLL_EDGE_FRACTION
        val top = startOffset + fingerDelta
        val bottom = top + info.size
        return when {
            top < layout.viewportStartOffset + edge ->
                -AUTO_SCROLL_MAX_STEP * ((layout.viewportStartOffset + edge - top) / edge).coerceIn(0f, 1f)
            bottom > layout.viewportEndOffset - edge ->
                AUTO_SCROLL_MAX_STEP * ((bottom - (layout.viewportEndOffset - edge)) / edge).coerceIn(0f, 1f)
            else -> 0f
        }
    }

    private fun checkMove(key: Long) {
        val info = itemInfo(key) ?: return
        if (listState.layoutInfo === movedOnLayout) return
        val center = (startOffset + fingerDelta + info.size / 2f).toInt()
        val bounds = listState.layoutInfo.visibleItemsInfo
            .filter { it.key is Long }
            .map { ItemBounds(it.index, it.offset, it.offset + it.size) }
        val target = reorderTargetIndex(info.index, center, bounds)
        if (target == info.index) return
        val step = if (target > info.index) info.index + 1 else info.index - 1
        if (abs(step - info.index) != 1) return
        if (info.index == listState.firstVisibleItemIndex || step == listState.firstVisibleItemIndex) {
            listState.requestScrollToItem(listState.firstVisibleItemIndex, listState.firstVisibleItemScrollOffset)
        }
        movedOnLayout = listState.layoutInfo
        onMove(info.index - indexOffset, step - indexOffset)
    }
}

@Composable
fun rememberWorkspaceReorderState(
    listState: LazyListState,
    indexOffset: Int,
    onLift: () -> Unit,
    onMove: (from: Int, to: Int) -> Unit,
): WorkspaceReorderState {
    val scope = rememberCoroutineScope()
    val currentOnLift by rememberUpdatedState(onLift)
    val currentOnMove by rememberUpdatedState(onMove)
    return remember(listState, indexOffset) {
        WorkspaceReorderState(
            listState = listState,
            scope = scope,
            indexOffset = indexOffset,
            onLift = { currentOnLift() },
            onMove = { from, to -> currentOnMove(from, to) },
        )
    }
}

fun Modifier.workspaceReorderableItem(state: WorkspaceReorderState, key: Long): Modifier = composed {
    val lifted = state.liftedKey == key
    val duration = LocalAnimationSpeed.current.durationMs.coerceAtMost(180)
    val scale by animateFloatAsState(
        targetValue = if (state.draggingKey == key) LIFT_SCALE else 1f,
        animationSpec = tween(duration),
        label = "Workspace block lift",
    )
    val elevation by animateFloatAsState(
        targetValue = if (state.draggingKey == key) 8f else 0f,
        animationSpec = tween(duration),
        label = "Workspace block elevation",
    )
    this
        .zIndex(if (lifted) 1f else 0f)
        .graphicsLayer {
            translationY = state.offsetYFor(key)
            scaleX = scale
            scaleY = scale
            shadowElevation = elevation.dp.toPx()
            shape = RoundedCornerShape(AppChrome.groupCorner)
            clip = false
        }
}

fun Modifier.workspaceDragHandle(state: WorkspaceReorderState, key: Long): Modifier =
    pointerInput(state, key) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            val slop = viewConfiguration.touchSlop
            var travelled = 0f
            val released = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    val change = event.changes.firstOrNull { it.id == down.id } ?: return@withTimeoutOrNull true
                    if (change.changedToUp()) return@withTimeoutOrNull true
                    travelled += change.positionChange().getDistance()
                    if (travelled > slop) return@withTimeoutOrNull true
                }
            }
            if (released != null) return@awaitEachGesture
            state.onDragStart(key)
            try {
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                    if (change.changedToUp()) {
                        change.consume()
                        break
                    }
                    state.onDrag(change.positionChange().y)
                    change.consume()
                }
            } finally {
                state.onDragEnd()
            }
        }
    }
