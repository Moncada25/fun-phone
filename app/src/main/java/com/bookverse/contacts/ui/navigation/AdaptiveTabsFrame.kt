package com.bookverse.contacts.ui.navigation

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.bookverse.contacts.ui.layout.WindowWidthClass

@Composable
internal fun AdaptiveTabsFrame(
    widthClass: WindowWidthClass,
    showNavigation: Boolean,
    backgroundColor: Color,
    rail: @Composable (header: @Composable () -> Unit) -> Unit,
    bottomBar: @Composable () -> Unit,
    floatingActionButton: @Composable () -> Unit,
    content: @Composable (PaddingValues) -> Unit,
) {
    val railMode = widthClass.usesNavigationRail
    Row(Modifier.fillMaxSize()) {
        if (railMode && showNavigation) rail(floatingActionButton)
        MainNavigationScaffold(
            bottomBar = { if (!railMode && showNavigation) bottomBar() },
            floatingActionButton = if (railMode) ({}) else floatingActionButton,
            modifier = Modifier.weight(1f).fillMaxHeight(),
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            containerColor = backgroundColor,
            content = content,
        )
    }
}
