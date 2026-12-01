package com.bookverse.contacts.data.launcher

import android.content.ComponentName
import android.content.Context
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import com.bookverse.contacts.domain.launcher.LauncherIcon
import com.bookverse.contacts.domain.launcher.LauncherIconComponentState
import com.bookverse.contacts.domain.launcher.LauncherIconPolicy
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicReference

class LauncherIconSwitcher(
    context: Context,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) {
    private val appContext = context.applicationContext
    private val packageManager: PackageManager
        get() = appContext.packageManager

    suspend fun appliedIcon(): LauncherIcon = withContext(ioDispatcher) {
        LauncherIconPolicy.resolveSelected(
            LauncherIcon.entries.associateWith { icon -> readState(icon) },
        )
    }

    suspend fun displayedIcon(): LauncherIcon =
        LauncherIconPolicy.displayed(pendingIcon.get(), appliedIcon())

    suspend fun request(icon: LauncherIcon) {
        pendingIcon.set(LauncherIconPolicy.pendingAfterRequest(icon, appliedIcon()))
    }

    fun hasPendingChange(): Boolean = pendingIcon.get() != null

    suspend fun applyPending(): Boolean {
        val target = pendingIcon.getAndSet(null) ?: return false
        apply(target)
        return true
    }

    private suspend fun apply(target: LauncherIcon) = withContext(ioDispatcher) {
        LauncherIconPolicy.changesFor(target).forEach { change ->
            packageManager.setComponentEnabledSetting(
                componentName(change.icon),
                change.state.toPlatformState(),
                PackageManager.DONT_KILL_APP,
            )
        }
    }

    suspend fun loadPreviews(sizePx: Int): Map<LauncherIcon, ImageBitmap> = withContext(ioDispatcher) {
        LauncherIcon.entries.mapNotNull { icon ->
            runCatching {
                val drawable = activityInfo(icon).loadIcon(packageManager)
                icon to drawable.toBitmap(sizePx, sizePx).asImageBitmap()
            }.getOrNull()
        }.toMap()
    }

    private fun readState(icon: LauncherIcon): LauncherIconComponentState =
        when (packageManager.getComponentEnabledSetting(componentName(icon))) {
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED -> LauncherIconComponentState.ENABLED
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED_USER,
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED_UNTIL_USED,
            -> LauncherIconComponentState.DISABLED
            else -> LauncherIconComponentState.DEFAULT
        }

    private fun activityInfo(icon: LauncherIcon): ActivityInfo {
        val component = componentName(icon)
        val flags = PackageManager.MATCH_DISABLED_COMPONENTS
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packageManager.getActivityInfo(component, PackageManager.ComponentInfoFlags.of(flags.toLong()))
        } else {
            @Suppress("DEPRECATION")
            packageManager.getActivityInfo(component, flags)
        }
    }

    private fun componentName(icon: LauncherIcon): ComponentName =
        ComponentName(appContext.packageName, icon.aliasClassName)

    private companion object {
        val pendingIcon = AtomicReference<LauncherIcon?>(null)
    }

    private fun LauncherIconComponentState.toPlatformState(): Int = when (this) {
        LauncherIconComponentState.DEFAULT -> PackageManager.COMPONENT_ENABLED_STATE_DEFAULT
        LauncherIconComponentState.ENABLED -> PackageManager.COMPONENT_ENABLED_STATE_ENABLED
        LauncherIconComponentState.DISABLED -> PackageManager.COMPONENT_ENABLED_STATE_DISABLED
    }
}
