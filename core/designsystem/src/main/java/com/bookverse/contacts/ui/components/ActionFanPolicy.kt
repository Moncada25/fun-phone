package com.bookverse.contacts.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

internal data class ActionFanMetrics(
    val radius: Float,
    val buttonRadius: Float,
    val hitRadius: Float,
    val deadZone: Float,
    val margin: Float,
    val headerHeight: Float,
) {
    val clearance: Float
        get() = deadZone + hitRadius + margin
}

internal data class ActionFanPlacement(
    val origin: Offset,
    val centers: List<Offset>,
    val headerCenter: Offset,
)

private const val STEP_DEGREES = 40f
private const val UPWARD_DEGREES = -90f
private const val ROTATION_INCREMENT_DEGREES = 5
private const val ROTATION_COST_PER_DEGREE = 0.004f
private const val MISFIT_COST = 10f
private const val DOWNWARD_SINE = 0.5f

internal fun placeActionFan(finger: Offset, count: Int, bounds: Rect, metrics: ActionFanMetrics): ActionFanPlacement {
    val rotations = (0..180 step ROTATION_INCREMENT_DEGREES).flatMap { listOf(it, -it) }
    val best = rotations
        .map { rotation -> fanCandidate(finger, count, bounds, metrics, rotation.toFloat()) }
        .minBy { it.misfit * MISFIT_COST + it.cost }
    return if (best.misfit > 0f) placeActionRow(finger, count, bounds, metrics) else best.placement
}

internal fun hoveredFanAction(finger: Offset, centers: List<Offset>, hitRadius: Float): Int? {
    val nearest = centers.indices.minByOrNull { (centers[it] - finger).getDistanceSquared() } ?: return null
    return nearest.takeIf { (centers[it] - finger).getDistance() <= hitRadius }
}

private data class FanCandidate(val placement: ActionFanPlacement, val misfit: Float, val cost: Float)

private fun fanCandidate(
    finger: Offset,
    count: Int,
    bounds: Rect,
    metrics: ActionFanMetrics,
    rotation: Float,
): FanCandidate {
    val direction = UPWARD_DEGREES + rotation
    val opensDown = sin(direction.toRadians()) > DOWNWARD_SINE
    val angles = List(count) { index -> direction + (index - (count - 1) / 2f) * STEP_DEGREES }
        .let { if (opensDown) it.reversed() else it }
    val centers = angles.map { angle ->
        finger + Offset(cos(angle.toRadians()), sin(angle.toRadians())) * metrics.radius
    }
    val edge = metrics.buttonRadius + metrics.margin
    val area = Rect(
        left = centers.minOf { it.x } - edge,
        top = centers.minOf { it.y } - edge - if (opensDown) 0f else metrics.headerHeight,
        right = centers.maxOf { it.x } + edge,
        bottom = centers.maxOf { it.y } + edge + if (opensDown) metrics.headerHeight else 0f,
    )
    val shift = Offset(
        x = shiftInside(area.left, area.right, bounds.left, bounds.right),
        y = shiftInside(area.top, area.bottom, bounds.top, bounds.bottom),
    )
    val excess = (area.width - bounds.width).coerceAtLeast(0f) + (area.height - bounds.height).coerceAtLeast(0f)
    val placed = centers.map { it + shift }
    val nearest = placed.minOf { (it - finger).getDistance() }
    val crowding = (metrics.clearance - nearest).coerceAtLeast(0f)
    val headerY = if (opensDown) {
        placed.maxOf { it.y } + edge + metrics.headerHeight / 2f
    } else {
        placed.minOf { it.y } - edge - metrics.headerHeight / 2f
    }
    return FanCandidate(
        placement = ActionFanPlacement(
            origin = finger,
            centers = placed,
            headerCenter = Offset((placed.minOf { it.x } + placed.maxOf { it.x }) / 2f, headerY),
        ),
        misfit = excess + crowding,
        cost = shift.getDistance() + abs(rotation) * ROTATION_COST_PER_DEGREE * metrics.radius,
    )
}

private fun placeActionRow(finger: Offset, count: Int, bounds: Rect, metrics: ActionFanMetrics): ActionFanPlacement {
    val edge = metrics.buttonRadius + metrics.margin
    val spacing = 2 * metrics.buttonRadius + metrics.margin
    val halfWidth = (count - 1) / 2f * spacing
    val above = finger.y - bounds.top >= bounds.bottom - finger.y
    val side = if (above) -1f else 1f
    val y = finger.y + side * metrics.clearance
    val shiftX = shiftInside(finger.x - halfWidth - edge, finger.x + halfWidth + edge, bounds.left, bounds.right)
    val rowY = y + shiftInside(y - edge, y + edge, bounds.top, bounds.bottom)
    val outerHeaderY = rowY + side * (edge + metrics.headerHeight / 2f)
    val headerFits = outerHeaderY - metrics.headerHeight / 2f >= bounds.top &&
        outerHeaderY + metrics.headerHeight / 2f <= bounds.bottom
    return ActionFanPlacement(
        origin = finger,
        centers = List(count) { Offset(finger.x + shiftX - halfWidth + it * spacing, rowY) },
        headerCenter = Offset(
            x = finger.x + shiftX,
            y = if (headerFits) outerHeaderY else rowY - side * (edge + metrics.headerHeight / 2f),
        ),
    )
}

private fun shiftInside(start: Float, end: Float, min: Float, max: Float): Float = when {
    end - start > max - min -> (min + max - start - end) / 2f
    start < min -> min - start
    end > max -> max - end
    else -> 0f
}

private fun Float.toRadians(): Float = (this * PI / 180.0).toFloat()
