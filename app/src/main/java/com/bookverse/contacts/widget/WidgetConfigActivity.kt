package com.bookverse.contacts.widget

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bookverse.contacts.App
import com.bookverse.contacts.settings.AnimationSpeed.Companion.LocalAnimationSpeed
import com.bookverse.contacts.settings.Fonts
import com.bookverse.contacts.ui.activities.LocalizedAppCompatActivity
import com.bookverse.contacts.ui.auth.AppLockGate
import com.bookverse.contacts.ui.screens.widgets.WidgetConfigScreen
import com.bookverse.contacts.ui.system.configureTransparentSystemBars
import com.bookverse.contacts.ui.theme.ContactsAppTheme
import com.bookverse.contacts.ui.viewmodel.AppSettingsViewModel

class WidgetConfigActivity : LocalizedAppCompatActivity() {

    private val appWidgetId: Int by lazy {
        intent?.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
            ?: AppWidgetManager.INVALID_APPWIDGET_ID
    }
    private val appSettingsViewModel: AppSettingsViewModel by viewModels {
        (application as App).container.appSettingsViewModelFactory
    }
    private val configViewModel: WidgetConfigViewModel by viewModels {
        WidgetConfigViewModel.provideFactory(application, appWidgetId)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setResult(RESULT_CANCELED, resultIntent())
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }

        setContent {
            LaunchedEffect(Unit) {
                appSettingsViewModel.preloadSettings(this@WidgetConfigActivity)
            }
            LaunchedEffect(Unit) {
                configViewModel.events.collect { event ->
                    if (event == WidgetConfigEvent.SAVED) setResult(RESULT_OK, resultIntent())
                    finish()
                }
            }
            val themeMode by appSettingsViewModel.themeMode.collectAsStateWithLifecycle()
            val darkModeStyle by appSettingsViewModel.darkModeStyle.collectAsStateWithLifecycle()
            val accentSeed by appSettingsViewModel.accentColor.collectAsStateWithLifecycle()
            val accentBarStyle by appSettingsViewModel.accentBarStyle.collectAsStateWithLifecycle()
            val dynamicColor by appSettingsViewModel.dynamicColor.collectAsStateWithLifecycle()
            val themeSchedule by appSettingsViewModel.themeSchedule.collectAsStateWithLifecycle()
            val animationSpeed by appSettingsViewModel.animationSpeed.collectAsStateWithLifecycle()
            val fontType by appSettingsViewModel.fontType.collectAsStateWithLifecycle()
            val fontFamily = remember(fontType) { Fonts.getFontFamily(fontType) }
            val fontScale by appSettingsViewModel.fontScale.collectAsStateWithLifecycle()
            val glassEffects by appSettingsViewModel.glassEffects.collectAsStateWithLifecycle()
            val state by configViewModel.uiState.collectAsStateWithLifecycle()
            ContactsAppTheme(
                accentSeed = accentSeed,
                fontFamily = fontFamily,
                fontScale = fontScale,
                themeMode = themeMode,
                darkModeStyle = darkModeStyle,
                accentBarStyle = accentBarStyle,
                glassEffects = glassEffects,
                dynamicColor = dynamicColor,
                themeSchedule = themeSchedule,
            ) {
                val background = MaterialTheme.colorScheme.background
                LaunchedEffect(background) {
                    configureTransparentSystemBars(background, background)
                }
                CompositionLocalProvider(LocalAnimationSpeed provides animationSpeed) {
                    Surface(Modifier.fillMaxSize(), color = background) {
                        WidgetConfigScreen(
                            state = state,
                            onOptionsChange = configViewModel::updateOptions,
                            onSave = configViewModel::save,
                            onCancel = { finish() },
                        )
                        AppLockGate(
                            onCallScreen = false,
                            callActive = false,
                            onReturnToCall = {},
                        )
                    }
                }
            }
        }
    }

    private fun resultIntent(): Intent = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
}
