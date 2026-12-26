package com.bookverse.contacts.ui.screens.calls

import android.app.Activity
import android.view.Window
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsControllerCompat
import java.util.WeakHashMap

@Composable
internal fun CallSystemBars(overBackground: Boolean) {
    val isDarkTheme = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val view = LocalView.current

    DisposableEffect(view, overBackground, isDarkTheme) {
        val window = (view.context as? Activity)?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        if (controller != null) {
            CallSystemBarsOwners.acquire(window, controller)
            val useDarkIcons = !overBackground && !isDarkTheme
            controller.isAppearanceLightStatusBars = useDarkIcons
            controller.isAppearanceLightNavigationBars = useDarkIcons
        }
        onDispose {
            if (controller != null) {
                CallSystemBarsOwners.release(window, controller)
            }
        }
    }
}

private object CallSystemBarsOwners {
    private class Entry(val lightStatusBars: Boolean, val lightNavigationBars: Boolean, var owners: Int = 0)

    private val entries = WeakHashMap<Window, Entry>()

    fun acquire(window: Window, controller: WindowInsetsControllerCompat) {
        val entry = entries.getOrPut(window) {
            Entry(controller.isAppearanceLightStatusBars, controller.isAppearanceLightNavigationBars)
        }
        entry.owners++
    }

    fun release(window: Window, controller: WindowInsetsControllerCompat) {
        val entry = entries[window] ?: return
        entry.owners--
        if (entry.owners > 0) return
        entries.remove(window)
        controller.isAppearanceLightStatusBars = entry.lightStatusBars
        controller.isAppearanceLightNavigationBars = entry.lightNavigationBars
    }
}
