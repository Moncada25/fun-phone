package com.bookverse.contacts.domain.tools

object ToolsGridPolicy {
    const val SPACING_DP = 8f
    private const val MIN_TILE_WIDTH_DP = 132f
    private const val MAX_COLUMNS = 5

    fun columns(availableWidthDp: Float, fontScale: Float): Int {
        val tileWidth = MIN_TILE_WIDTH_DP * fontScale.coerceAtLeast(1f)
        return ((availableWidthDp + SPACING_DP) / (tileWidth + SPACING_DP)).toInt().coerceIn(1, MAX_COLUMNS)
    }
}
