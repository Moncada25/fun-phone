package com.bookverse.contacts.ui.layout

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo

enum class WindowWidthClass {
    COMPACT,
    MEDIUM,
    EXPANDED,
    ;

    val usesNavigationRail: Boolean get() = this != COMPACT

    val showsTwoPanes: Boolean get() = this == EXPANDED

    companion object {
        const val MEDIUM_MIN_WIDTH_DP = 600f
        const val EXPANDED_MIN_WIDTH_DP = 840f

        fun from(widthDp: Float): WindowWidthClass = when {
            widthDp >= EXPANDED_MIN_WIDTH_DP -> EXPANDED
            widthDp >= MEDIUM_MIN_WIDTH_DP -> MEDIUM
            else -> COMPACT
        }
    }
}

@Composable
fun currentWindowWidthClass(): WindowWidthClass {
    val density = LocalDensity.current
    val widthPx = LocalWindowInfo.current.containerSize.width
    return remember(widthPx, density) {
        WindowWidthClass.from(with(density) { widthPx.toDp().value })
    }
}
