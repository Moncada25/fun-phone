package com.bookverse.contacts.ui.screens.settings

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInstaller
import android.content.pm.PackageManager
import android.os.Build

private const val GOOGLE_PLAY_PACKAGE = "com.android.vending"

internal fun dialerRoleDenialOutcome(
    sdkInt: Int,
    installedFromFile: Boolean,
    installerPackage: String?,
    installerIsSystemApp: Boolean,
): SetupOutcome {
    val installedByUserApp = installerPackage != null &&
        installerPackage != GOOGLE_PLAY_PACKAGE &&
        !installerIsSystemApp
    return if (sdkInt >= Build.VERSION_CODES.VANILLA_ICE_CREAM && (installedFromFile || installedByUserApp)) {
        SetupOutcome.RESTRICTED
    } else {
        SetupOutcome.DENIED
    }
}

internal fun readDialerRoleDenialOutcome(context: Context): SetupOutcome {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) return SetupOutcome.DENIED
    return try {
        val source = context.packageManager.getInstallSourceInfo(context.packageName)
        val installer = source.installingPackageName
        val installerFlags = installer?.let { context.packageManager.getApplicationInfo(it, 0).flags } ?: 0
        dialerRoleDenialOutcome(
            sdkInt = Build.VERSION.SDK_INT,
            installedFromFile = source.packageSource == PackageInstaller.PACKAGE_SOURCE_LOCAL_FILE ||
                source.packageSource == PackageInstaller.PACKAGE_SOURCE_DOWNLOADED_FILE,
            installerPackage = installer,
            installerIsSystemApp = installerFlags and ApplicationInfo.FLAG_SYSTEM != 0,
        )
    } catch (_: PackageManager.NameNotFoundException) {
        SetupOutcome.DENIED
    }
}
