package com.bookverse.contacts.data.launcher

import android.app.Activity
import android.app.Application
import android.os.Bundle
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class LauncherIconBackgroundApplier(
    private val switcher: LauncherIconSwitcher,
    private val canApply: () -> Boolean,
    private val onApplied: suspend () -> Unit,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate),
) : Application.ActivityLifecycleCallbacks {
    private var startedActivities = 0

    override fun onActivityStarted(activity: Activity) {
        startedActivities += 1
    }

    override fun onActivityStopped(activity: Activity) {
        startedActivities = (startedActivities - 1).coerceAtLeast(0)
        if (startedActivities > 0 || activity.isChangingConfigurations) return
        if (!switcher.hasPendingChange() || !canApply()) return
        scope.launch {
            val applied = runCatching { switcher.applyPending() }.getOrDefault(false)
            if (applied) runCatching { onApplied() }
        }
    }

    override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit

    override fun onActivityResumed(activity: Activity) = Unit

    override fun onActivityPaused(activity: Activity) = Unit

    override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit

    override fun onActivityDestroyed(activity: Activity) = Unit

    companion object {
        fun register(
            application: Application,
            canApply: () -> Boolean,
            onApplied: suspend () -> Unit,
        ) {
            application.registerActivityLifecycleCallbacks(
                LauncherIconBackgroundApplier(LauncherIconSwitcher(application), canApply, onApplied),
            )
        }
    }
}
