package com.bookverse.contacts.ui.screens.calls

import android.app.Activity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.bookverse.contacts.ui.theme.ContactsAppTheme
import com.bookverse.contacts.ui.theme.ThemeMode
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class CallSystemBarsTest {
    @get:Rule
    val rule = createComposeRule()

    private var inCall by mutableStateOf(false)
    private var overBackground by mutableStateOf(true)
    private lateinit var bars: WindowInsetsControllerCompat

    @Test
    fun aCallBackgroundInTheLightThemeUsesLightIconsAndLeavingRestoresThem() {
        rule.setContent {
            val view = LocalView.current
            bars = WindowCompat.getInsetsController((view.context as Activity).window, view)
            ContactsAppTheme(themeMode = ThemeMode.LIGHT) {
                if (inCall) CallSystemBars(overBackground = overBackground)
            }
        }
        rule.runOnIdle {
            bars.isAppearanceLightStatusBars = true
            inCall = true
        }
        rule.runOnIdle { assertFalse(bars.isAppearanceLightStatusBars) }
        rule.runOnIdle { overBackground = false }
        rule.runOnIdle { assertTrue(bars.isAppearanceLightStatusBars) }
        rule.runOnIdle { overBackground = true }
        rule.runOnIdle { inCall = false }
        rule.runOnIdle { assertTrue(bars.isAppearanceLightStatusBars) }
    }
}
