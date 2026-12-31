package com.bookverse.contacts.ui.auth

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.view.WindowManager
import android.view.Window
import java.util.WeakHashMap
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bookverse.contacts.core.ui.R
import com.bookverse.contacts.security.AppLockPolicy
import com.bookverse.contacts.security.AppLockSession
import com.bookverse.contacts.security.AppLockSettings
import com.bookverse.contacts.ui.components.EmptyState
import com.bookverse.contacts.ui.components.StateAction
import com.bookverse.contacts.ui.viewmodel.AppSettingsViewModel
import com.bookverse.contacts.utils.SecondaryScreen
import kotlinx.coroutines.flow.map

/** Owns the visibility boundary; state restoration cannot bypass authentication. */
@Composable
fun ProtectedScreenHost(
    screen: SecondaryScreen,
    lockedNote: Boolean,
    settings: AppSettingsViewModel,
    passwordAuthState: PasswordAuthState,
    onCancel: () -> Unit,
    onLock: () -> Unit,
    content: @Composable () -> Unit,
) {
    val unlocked by settings.protectedSessionUnlocked.collectAsStateWithLifecycle(minActiveState = Lifecycle.State.CREATED)
    val sensitiveLock by settings.sensitiveSectionsLockEnabled.collectAsStateWithLifecycle()
    val authMethod by settings.passwordAuthMethod.collectAsStateWithLifecycle()
    val enabled by settings.passwordManagerEnabled.collectAsStateWithLifecycle()
    val vault = screen in setOf(SecondaryScreen.PASSWORD_LIST, SecondaryScreen.PASSWORDS_NEW, SecondaryScreen.PASSWORD_FOLDERS, SecondaryScreen.PASSWORD_RECYCLE_BIN)
    val sensitive = (lockedNote && screen in setOf(SecondaryScreen.NOTE, SecondaryScreen.CHECKLIST, SecondaryScreen.REMINDER, SecondaryScreen.RECORDING, SecondaryScreen.WORKSPACE)) || vault || (sensitiveLock && screen in setOf(SecondaryScreen.EXPENSES, SecondaryScreen.MENSTRUAL_CALENDAR))
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val stateHolder = rememberSaveableStateHolder()
    DisposableEffect(sensitive, lifecycle) {
        val window = (context as? Activity)?.window
        if (sensitive && window != null) SecureWindows.acquire(window)
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) { settings.lockProtectedSession(); onLock() }
        }
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) { settings.lockProtectedSession(); onLock() }
        }
        lifecycle.addObserver(observer)
        ContextCompat.registerReceiver(context, receiver, IntentFilter(Intent.ACTION_SCREEN_OFF), ContextCompat.RECEIVER_NOT_EXPORTED)
        onDispose {
            lifecycle.removeObserver(observer)
            context.unregisterReceiver(receiver)
            if (sensitive && window != null) SecureWindows.release(window)
        }
    }
    val appLockEnabledFlow = remember(context) { AppLockSettings.enabled(context).map<Boolean, Boolean?> { it } }
    val appLockEnabled by appLockEnabledFlow.collectAsStateWithLifecycle(null, minActiveState = Lifecycle.State.CREATED)
    val appLocked by AppLockSession.locked.collectAsStateWithLifecycle(minActiveState = Lifecycle.State.CREATED)
    val waitsForAppLock = AppLockPolicy.holdsOtherPrompts(appLockEnabled, appLocked)
    LaunchedEffect(sensitive, unlocked, waitsForAppLock) {
        if (sensitive && !unlocked && !waitsForAppLock && lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
            passwordAuthState.handleProtectedAction(if (vault) enabled else true, authMethod) {}
        }
    }
    if (!sensitive || (unlocked && (!vault || enabled))) {
        stateHolder.SaveableStateProvider(screen.name) { content() }
    } else {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            EmptyState(
                title = stringResource(R.string.auth_required),
                modifier = Modifier.fillMaxSize(),
                icon = Icons.Outlined.Lock,
                description = stringResource(R.string.auth_required_message),
                primaryAction = StateAction(
                    label = stringResource(R.string.app_lock_unlock_action),
                    onClick = { passwordAuthState.handleProtectedAction(if (vault) enabled else true, authMethod) {} },
                ),
                secondaryAction = StateAction(
                    label = stringResource(R.string.cancel),
                    onClick = onCancel,
                ),
            )
        }
    }
}

// AnimatedContent may keep two protected destinations alive during a transition.
internal object SecureWindows {
    private data class Lease(var count: Int, val alreadySecure: Boolean)
    private val leases = WeakHashMap<Window, Lease>()
    fun acquire(window: Window) {
        val lease = leases.getOrPut(window) {
            Lease(0, window.attributes.flags and WindowManager.LayoutParams.FLAG_SECURE != 0)
        }
        lease.count++
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
    }
    fun release(window: Window) {
        val lease = leases[window] ?: return
        lease.count--
        if (lease.count == 0) {
            if (!lease.alreadySecure) window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
            leases.remove(window)
        }
    }
}
