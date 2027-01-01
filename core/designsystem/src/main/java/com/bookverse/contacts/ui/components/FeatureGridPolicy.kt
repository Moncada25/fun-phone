package com.bookverse.contacts.ui.components

object FeatureGridPolicy {
    const val SPACING_DP = 4f
    private const val MIN_TILE_WIDTH_DP = 70f
    const val MAX_COLUMNS = 6

    fun columns(availableWidthDp: Float, fontScale: Float, itemCount: Int): Int {
        val tileWidth = MIN_TILE_WIDTH_DP * fontScale.coerceAtLeast(1f)
        val fitting = ((availableWidthDp + SPACING_DP) / (tileWidth + SPACING_DP)).toInt().coerceIn(1, MAX_COLUMNS)
        return (fitting downTo 2).firstOrNull { itemCount % it == 0 } ?: fitting
    }
}
