package com.bookverse.contacts.security

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.bookverse.contacts.settings.AppDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

object AppLockSettings {
    private val enabledKey = booleanPreferencesKey("global_app_lock")

    fun enabled(context: Context): Flow<Boolean> =
        AppDataStore.getDataStore(context.applicationContext).data
            .map { it[enabledKey] ?: false }
            .distinctUntilChanged()

    suspend fun setEnabled(context: Context, enabled: Boolean) {
        AppDataStore.getDataStore(context.applicationContext).edit { it[enabledKey] = enabled }
    }

    fun timeout(context: Context): Flow<AppLockTimeout> =
        AppDataStore.getDataStore(context.applicationContext).data
            .map { AppLockTimeout.fromName(it[timeoutKey]) }
            .distinctUntilChanged()

    suspend fun setTimeout(context: Context, timeout: AppLockTimeout) {
        AppDataStore.getDataStore(context.applicationContext).edit { it[timeoutKey] = timeout.name }
    }

    private val timeoutKey = stringPreferencesKey("app_lock_timeout")
}

enum class AppLockTimeout(val millis: Long) {
    IMMEDIATE(0L),
    ONE_MINUTE(60_000L),
    FIVE_MINUTES(5 * 60_000L),
    FIFTEEN_MINUTES(15 * 60_000L),
    ;

    companion object {
        fun fromName(name: String?): AppLockTimeout = entries.firstOrNull { it.name == name } ?: IMMEDIATE
    }
}

class AppLockBackgroundTimer {
    private var backgroundedAt: Long? = null

    fun shouldLockOnStop(nowMillis: Long, timeout: AppLockTimeout): Boolean {
        if (timeout == AppLockTimeout.IMMEDIATE) {
            backgroundedAt = null
            return true
        }
        backgroundedAt = nowMillis
        return false
    }

    fun shouldLockOnStart(nowMillis: Long, timeout: AppLockTimeout): Boolean {
        val since = backgroundedAt ?: return false
        backgroundedAt = null
        return nowMillis - since >= timeout.millis
    }
}

object AppLockSession {
    private val _locked = MutableStateFlow(true)
    val locked: StateFlow<Boolean> = _locked.asStateFlow()
    private val ownResult = AppLockResultTracker()
    private val backgroundTimer = AppLockBackgroundTimer()

    @Volatile
    var timeout: AppLockTimeout = AppLockTimeout.IMMEDIATE

    fun lock() {
        _locked.value = true
    }

    fun unlock() {
        _locked.value = false
    }

    fun onOwnActivityLaunchedForResult(requestCode: Int, nowMillis: Long) {
        if (requestCode >= 0) ownResult.onLaunched(nowMillis)
    }

    fun onStopped(nowMillis: Long) {
        if (ownResult.shouldLockOnStop(nowMillis) && backgroundTimer.shouldLockOnStop(nowMillis, timeout)) lock()
    }

    fun onStarted(nowMillis: Long) {
        val resultOverdue = ownResult.shouldLockOnStart(nowMillis)
        val backgroundElapsed = backgroundTimer.shouldLockOnStart(nowMillis, timeout)
        if (resultOverdue || backgroundElapsed) lock()
    }

    fun onOwnActivityResult(nowMillis: Long) {
        if (ownResult.shouldLockOnResult(nowMillis)) lock()
    }
}

class AppLockResultTracker(
    private val graceMillis: Long = DEFAULT_GRACE_MILLIS,
    private val launchWindowMillis: Long = DEFAULT_LAUNCH_WINDOW_MILLIS,
) {
    private var launchedAt: Long? = null
    private var awaitingSince: Long? = null

    fun onLaunched(nowMillis: Long) {
        launchedAt = nowMillis
    }

    fun shouldLockOnStop(nowMillis: Long): Boolean {
        val launched = launchedAt
        launchedAt = null
        if (launched != null && nowMillis - launched <= launchWindowMillis) {
            awaitingSince = nowMillis
            return false
        }
        awaitingSince = null
        return true
    }

    fun shouldLockOnStart(nowMillis: Long): Boolean {
        val since = awaitingSince ?: return false
        if (nowMillis - since <= graceMillis) return false
        awaitingSince = null
        return true
    }

    fun shouldLockOnResult(nowMillis: Long): Boolean {
        val since = awaitingSince
        launchedAt = null
        awaitingSince = null
        return since != null && nowMillis - since > graceMillis
    }

    companion object {
        const val DEFAULT_GRACE_MILLIS = 3 * 60 * 1000L
        const val DEFAULT_LAUNCH_WINDOW_MILLIS = 10 * 1000L
    }
}

enum class AppLockSurface { NONE, COVER, LOCK }

object AppLockPolicy {
    fun shouldFailOpen(canAuthenticate: Boolean, deviceSecure: Boolean): Boolean =
        !canAuthenticate && !deviceSecure

    fun holdsOtherPrompts(enabled: Boolean?, locked: Boolean): Boolean = enabled != false && locked

    fun recentsScreenshotEnabled(lockEnabled: Boolean?): Boolean = lockEnabled == false

    fun secureWindowRequired(lockEnabled: Boolean?, platformHidesRecents: Boolean): Boolean =
        !platformHidesRecents && !recentsScreenshotEnabled(lockEnabled)

    fun surface(
        enabled: Boolean?,
        locked: Boolean,
        onCallScreen: Boolean,
        callActive: Boolean,
        callGraceElapsed: Boolean,
    ): AppLockSurface = when {
        onCallScreen -> AppLockSurface.NONE
        callActive && !callGraceElapsed -> AppLockSurface.NONE
        enabled == null -> AppLockSurface.COVER
        enabled && locked -> AppLockSurface.LOCK
        else -> AppLockSurface.NONE
    }
}
