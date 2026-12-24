package com.bookverse.contacts.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size

internal data class ReorderSlot(val key: String, val center: Offset)

internal data class ReorderItem(val key: String, val index: Int, val topLeft: Offset, val size: Size) {
    val center: Offset
        get() = topLeft + Offset(size.width / 2f, size.height / 2f)
    val bottom: Float
        get() = topLeft.y + size.height
}

private const val SWAP_PAST_MIDPOINT_FRACTION = 0.05f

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

fun <T> List<T>.reconciledWith(latest: List<T>, key: (T) -> String): List<T> {
    val latestByKey = latest.associateBy(key)
    val currentKeys = mapTo(mutableSetOf(), key)
    return mapNotNull { latestByKey[key(it)] } + latest.filter { key(it) !in currentKeys }
}

fun <T> MutableList<T>.moveItem(from: Int, to: Int) {
    add(to, removeAt(from))
}

internal fun reorderListTargetKey(draggedKey: String, draggedTop: Float, items: List<ReorderItem>): String? {
    val own = items.firstOrNull { it.key == draggedKey } ?: return null
    val margin = own.size.height * SWAP_PAST_MIDPOINT_FRACTION
    val passedBelow = items.filter { it.index > own.index && draggedTop + own.size.height > it.center.y + margin }
    val passedAbove = items.filter { it.index < own.index && draggedTop < it.center.y - margin }
    return (passedBelow.maxByOrNull { it.index } ?: passedAbove.minByOrNull { it.index })?.key
}
