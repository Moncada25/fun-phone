package com.bookverse.contacts.service

import android.app.NotificationManager
import android.content.Context
import android.net.Uri
import android.os.Build
import android.telecom.PhoneAccount

internal object DoNotDisturbAccess {
    fun letsThrough(context: Context, number: String): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU || number.isBlank()) return false
        val manager = context.getSystemService(NotificationManager::class.java) ?: return false
        if (manager.currentInterruptionFilter != NotificationManager.INTERRUPTION_FILTER_PRIORITY) return false
        return runCatching {
            manager.matchesCallFilter(Uri.fromParts(PhoneAccount.SCHEME_TEL, number, null))
        }.getOrDefault(false)
    }
}
