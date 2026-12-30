package com.bookverse.contacts.ui.activities

import com.bookverse.contacts.service.callDependencies
import com.bookverse.contacts.navigation.AppEntryPoints
import android.app.KeyguardManager
import android.os.PowerManager
import com.bookverse.contacts.domain.call.IncomingCallDisplay
import com.bookverse.contacts.service.CallNotificationManager
import com.bookverse.contacts.service.IncomingCallAlertPolicy
import com.bookverse.contacts.service.IncomingCallScreenVisibility
import android.content.Intent
import android.os.Build
import androidx.activity.enableEdgeToEdge
import android.os.Bundle
import android.os.SystemClock
import android.view.KeyEvent
import android.view.View
import android.view.ViewTreeObserver
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.lifecycle.Lifecycle
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.bookverse.contacts.domain.call.CallScreen
import com.bookverse.contacts.domain.call.CallScreenPolicy
import com.bookverse.contacts.domain.call.CallState
import com.bookverse.contacts.domain.call.IncomingCallKeyAction
import com.bookverse.contacts.domain.call.IncomingCallKeyPolicy
import com.bookverse.contacts.service.CallController
import com.bookverse.contacts.service.DefaultCallRepository
import com.bookverse.contacts.service.updateOngoingNotificationAfterCallEnded
import com.bookverse.contacts.settings.AnimationSpeed.Companion.LocalAnimationSpeed
import com.bookverse.contacts.settings.Fonts
import com.bookverse.contacts.ui.navigation.EXTRA_ADD_CALL
import com.bookverse.contacts.ui.screens.calls.CallScreenHost
import com.bookverse.contacts.ui.screens.calls.SimSelectionHost
import com.bookverse.contacts.ui.theme.ContactsAppTheme
import com.bookverse.contacts.ui.system.configureTransparentSystemBars
import com.bookverse.contacts.ui.viewmodel.ContactsViewModel
import com.bookverse.contacts.ui.viewmodel.AppSettingsViewModel
import com.bookverse.contacts.ui.theme.ThemeMode
import com.bookverse.contacts.ui.viewmodel.calls.CallScreenViewModel
import com.bookverse.contacts.utils.AppVisibility
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

class IncomingCallActivity : LocalizedAppCompatActivity() {

    companion object {
        const val EXTRA_CALL_ID = "call_id"
        const val EXTRA_PHONE_NUMBER = "phone_number"
        private const val INCOMING_FRAME_DEADLINE_MILLIS = 300L
        private const val OUTGOING_FRAME_DEADLINE_MILLIS = 600L
    }

    private val dependencies by lazy { callDependencies }
    private val appSettingsViewModel: AppSettingsViewModel by viewModels {
        dependencies.appSettingsViewModelFactory
    }
    private var answerWithVolumeUpEnabled = false
    private var declineWithVolumeDownEnabled = false
    private var volumeKeysAvailable = false
    private var firstFrameReady by mutableStateOf(false)
    private val callScreenViewModel: CallScreenViewModel by viewModels {
        CallScreenViewModel.provideFactory(dependencies.callRepository)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setupWindowFlags()
        if (savedInstanceState == null || callScreenViewModel.requestedCallId == null) {
            callScreenViewModel.open(intent.getStringExtra(EXTRA_CALL_ID))
        }
        holdFirstFrameUntilReady()

        setContent {
            val appSettingsViewModel = this@IncomingCallActivity.appSettingsViewModel

            var settingsLoaded by remember { mutableStateOf(false) }
            var backgroundReady by remember { mutableStateOf(false) }
            androidx.compose.runtime.LaunchedEffect(Unit) {
                appSettingsViewModel.preloadSettings(this@IncomingCallActivity)
                settingsLoaded = true
            }
            androidx.compose.runtime.LaunchedEffect(settingsLoaded, backgroundReady) {
                if (settingsLoaded && backgroundReady) {
                    withFrameNanos { }
                    firstFrameReady = true
                }
            }

            val themeMode by appSettingsViewModel.themeMode.collectAsStateWithLifecycle(initialValue = ThemeMode.SYSTEM)
            val darkModeStyle by appSettingsViewModel.darkModeStyle.collectAsStateWithLifecycle()
            val accentBarStyle by appSettingsViewModel.accentBarStyle.collectAsStateWithLifecycle()
            val accentSeed by appSettingsViewModel.accentColor.collectAsStateWithLifecycle()
            val dynamicColor by appSettingsViewModel.dynamicColor.collectAsStateWithLifecycle()
            val themeSchedule by appSettingsViewModel.themeSchedule.collectAsStateWithLifecycle()
            val fontType by appSettingsViewModel.fontType.collectAsStateWithLifecycle()
            val fontFamily = androidx.compose.runtime.remember(fontType) { Fonts.getFontFamily(fontType) }
            val fontScale by appSettingsViewModel.fontScale.collectAsStateWithLifecycle()
            val animationSpeed by appSettingsViewModel.animationSpeed.collectAsStateWithLifecycle()
            val glassEffects by appSettingsViewModel.glassEffects.collectAsStateWithLifecycle()

            ContactsAppTheme(
                accentSeed = accentSeed,
                dynamicColor = dynamicColor,
                themeSchedule = themeSchedule,
                fontFamily = fontFamily,
                fontScale = fontScale,
                themeMode = themeMode,
                darkModeStyle = darkModeStyle,
                accentBarStyle = accentBarStyle,
                glassEffects = glassEffects,
            ) {
                val systemBarBackground = MaterialTheme.colorScheme.background
                androidx.compose.runtime.LaunchedEffect(systemBarBackground) {
                    configureTransparentSystemBars(systemBarBackground)
                }
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val contactsViewModel: ContactsViewModel = viewModel(
                        factory = dependencies.contactsViewModelFactory,
                    )
                    val callContactLookup = remember(contactsViewModel) {
                        dependencies.callContactLookup(contactsViewModel)
                    }

                    val callScreen by callScreenViewModel.shownScreen.collectAsStateWithLifecycle()
                    CompositionLocalProvider(LocalAnimationSpeed provides animationSpeed) {
                        CallScreenHost(
                            screen = callScreen,
                            visible = firstFrameReady,
                            onBackgroundReady = { backgroundReady = true },
                            onAnswer = callScreenViewModel::onAnswered,
                            onDismiss = ::closeUnlessHostingACall,
                            onAddCall = { callId -> openInApp(callId, addCall = true) },
                            onLeaveCall = { moveTaskToBack(true) },
                            callContactLookup = callContactLookup,
                            appSettingsViewModel = appSettingsViewModel,
                        )
                    }
                    SimSelectionHost(acceptsNewCalls = false)
                }
            }
        }

        lifecycleScope.launch {
            combine(callScreenViewModel.screen, AppVisibility.foreground) { screen, appInForeground ->
                screen to appInForeground
            }.collect { (screen, appInForeground) -> followCallScreen(screen, appInForeground) }
        }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    callScreenViewModel.screen.collect { screen ->
                        if (screen is CallScreen.InCall) {
                            CallNotificationManager.stopOngoing(this@IncomingCallActivity)
                        }
                    }
                }
                launch {
                    appSettingsViewModel.incomingCallDisplay.collect { display ->
                        volumeKeysAvailable = display == IncomingCallDisplay.FULL_SCREEN
                    }
                }
                launch {
                    appSettingsViewModel.answerWithVolumeUpEnabled.collect { enabled ->
                        answerWithVolumeUpEnabled = enabled
                    }
                }
                launch {
                    appSettingsViewModel.declineWithVolumeDownEnabled.collect { enabled ->
                        declineWithVolumeDownEnabled = enabled
                    }
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        IncomingCallScreenVisibility.isVisible = true
        quietRingingCall()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        callScreenViewModel.open(intent.getStringExtra(EXTRA_CALL_ID))
        quietRingingCall()
    }

    override fun onStop() {
        super.onStop()
        IncomingCallScreenVisibility.isVisible = false
        if (isChangingConfigurations) return
        updateOngoingNotificationAfterCallEnded(this, endedCallId = null)
        val screen = callScreenViewModel.screen.value
        if (CallScreenPolicy.yieldsToApp(screen, AppVisibility.isForeground, callScreenVisible = false)) {
            finishAndRemoveTask()
        }
        if (screen !is CallScreen.Incoming) return
        val popUp = IncomingCallAlertPolicy.popUpAfterLeaving(
            closing = isFinishing,
            screenOn = getSystemService(PowerManager::class.java)?.isInteractive == true,
            deviceLocked = isDeviceLocked(),
        )
        if (popUp) CallNotificationManager.popUpIncoming(this, screen.callId)
    }

    private fun followCallScreen(screen: CallScreen, appInForeground: Boolean) {
        if (isFinishing) return
        val visible = lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
        when (screen) {
            CallScreen.Closed -> finishAndRemoveTask()
            is CallScreen.OpenInApp -> {
                if (visible) openInApp(screen.callId, addCall = false)
                finishAndRemoveTask()
            }
            is CallScreen.InCall ->
                if (CallScreenPolicy.yieldsToApp(screen, appInForeground, visible)) finishAndRemoveTask()
            is CallScreen.Incoming -> Unit
        }
    }

    private fun closeUnlessHostingACall() {
        if (!callScreenViewModel.hostsCall) finishAndRemoveTask()
    }

    private fun openInApp(callId: String, addCall: Boolean) {
        val number = DefaultCallRepository.calls.value.firstOrNull { it.id == callId }?.number
        startActivity(
            AppEntryPoints.mainActivityIntent(this).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
                putExtra("open_incall", true)
                putExtra("incall_call_id", callId)
                putExtra("incall_number", number)
                putExtra(EXTRA_ADD_CALL, addCall)
            },
        )
    }

    private fun quietRingingCall() {
        val screen = callScreenViewModel.screen.value
        if (screen is CallScreen.Incoming && !isDeviceLocked()) CallNotificationManager.quietIncoming(screen.callId)
    }

    private fun isDeviceLocked(): Boolean =
        getSystemService(KeyguardManager::class.java)?.isKeyguardLocked == true

    override fun onKeyUp(keyCode: Int, event: KeyEvent?): Boolean {
        if (handleIncomingCallKey(keyCode)) return true
        return super.onKeyUp(keyCode, event)
    }

    private fun holdFirstFrameUntilReady() {
        val content = findViewById<View>(android.R.id.content)
        val ringing = callScreenViewModel.screen.value is CallScreen.Incoming
        val deadline = SystemClock.uptimeMillis() +
            if (ringing) INCOMING_FRAME_DEADLINE_MILLIS else OUTGOING_FRAME_DEADLINE_MILLIS
        content.viewTreeObserver.addOnPreDrawListener(
            object : ViewTreeObserver.OnPreDrawListener {
                override fun onPreDraw(): Boolean {
                    val draw = firstFrameReady || SystemClock.uptimeMillis() >= deadline
                    if (draw) {
                        content.viewTreeObserver.removeOnPreDrawListener(this)
                        firstFrameReady = true
                    }
                    return draw
                }
            },
        )
    }

    private fun setupWindowFlags() {
        setShowWhenLocked(true)
        setTurnScreenOn(true)

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            @Suppress("DEPRECATION")
            window.addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN)
        }
        @Suppress("DEPRECATION")
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }

    private fun handleIncomingCallKey(keyCode: Int): Boolean {
        val ringing = callScreenViewModel.screen.value as? CallScreen.Incoming ?: return false
        val action = IncomingCallKeyPolicy.actionFor(
            keyCode = keyCode,
            answerWithVolumeUp = volumeKeysAvailable && answerWithVolumeUpEnabled,
            declineWithVolumeDown = volumeKeysAvailable && declineWithVolumeDownEnabled,
        ) ?: return false
        val call = DefaultCallRepository.activeCall.value
        val callId = when {
            call != null && call.state == CallState.RINGING -> call.id
            call == null -> ringing.callId
            else -> return false
        }
        when (action) {
            IncomingCallKeyAction.ANSWER -> CallController.answer(callId)
            IncomingCallKeyAction.DECLINE -> CallController.reject(callId)
        }
        return true
    }
}
