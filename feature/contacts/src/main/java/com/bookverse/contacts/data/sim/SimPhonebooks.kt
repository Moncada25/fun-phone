package com.bookverse.contacts.data.sim

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.os.Build
import android.telephony.SubscriptionManager
import com.bookverse.contacts.domain.contacts.sim.SimPhonebook
import com.bookverse.contacts.utils.PermissionUtils

object SimPhonebooks {
    fun create(context: Context): SimPhonebook {
        val appContext = context.applicationContext
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ModernSimPhonebook(appContext)
        } else {
            LegacySimPhonebook(appContext)
        }
    }
}

internal object SimCarrierNames {
    @SuppressLint("MissingPermission")
    fun read(context: Context): Map<Int, String> {
        if (!PermissionUtils.hasPermission(context, Manifest.permission.READ_PHONE_STATE)) return emptyMap()
        return try {
            context.getSystemService(SubscriptionManager::class.java)
                ?.activeSubscriptionInfoList
                .orEmpty()
                .mapNotNull { info ->
                    info.displayName?.toString()?.takeIf(String::isNotBlank)
                        ?.let { info.subscriptionId to it }
                }
                .toMap()
        } catch (_: RuntimeException) {
            emptyMap()
        }
    }
}
