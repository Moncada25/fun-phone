package com.bookverse.contacts.data.backup

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import androidx.annotation.StringRes
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.bookverse.contacts.core.ui.R as CoreUiR
import com.bookverse.contacts.domain.backup.AutoBackupResult
import com.bookverse.contacts.feature.settings.R
import com.bookverse.contacts.settings.LocaleController
import com.bookverse.contacts.ui.navigation.DynamicShortcuts
import com.bookverse.contacts.ui.navigation.HomeShortcutDestination
import com.bookverse.contacts.utils.PermissionUtils

class AutoBackupNotifier(context: Context) {
    private val appContext = context.applicationContext

    fun update(result: AutoBackupResult) {
        val manager = NotificationManagerCompat.from(appContext)
        val messageRes = autoBackupProblemRes(result)
        if (messageRes == null) {
            manager.cancel(NOTIFICATION_ID)
            return
        }
        if (!PermissionUtils.hasNotificationPermission(appContext)) return
        val strings = LocaleController.localizedContext(appContext)
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID,
                strings.getString(R.string.auto_backup_title),
                NotificationManager.IMPORTANCE_DEFAULT,
            ),
        )
        val openSettings = PendingIntent.getActivity(
            appContext,
            NOTIFICATION_ID,
            DynamicShortcuts.launchIntent(appContext, HomeShortcutDestination.SETTINGS),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val message = strings.getString(messageRes)
        val notification = NotificationCompat.Builder(appContext, CHANNEL_ID)
            .setSmallIcon(CoreUiR.drawable.ic_notification_reminder)
            .setContentTitle(strings.getString(autoBackupProblemTitleRes(result)))
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setContentIntent(openSettings)
            .setAutoCancel(true)
            .setOnlyAlertOnce(true)
            .build()
        try {
            manager.notify(NOTIFICATION_ID, notification)
        } catch (_: SecurityException) {
            return
        }
    }

    private companion object {
        const val CHANNEL_ID = "auto_backup"
        const val NOTIFICATION_ID = 7401
    }
}

@StringRes
internal fun autoBackupProblemRes(result: AutoBackupResult?): Int? = when (result) {
    AutoBackupResult.FOLDER_UNAVAILABLE -> R.string.auto_backup_folder_unavailable
    AutoBackupResult.PASSPHRASE_UNAVAILABLE -> R.string.auto_backup_passphrase_unavailable
    AutoBackupResult.FAILED -> R.string.auto_backup_failed
    AutoBackupResult.CONTACTS_MISSING -> R.string.auto_backup_contacts_missing
    AutoBackupResult.SUCCESS, null -> null
}

@StringRes
private fun autoBackupProblemTitleRes(result: AutoBackupResult): Int =
    if (result == AutoBackupResult.CONTACTS_MISSING) {
        R.string.auto_backup_contacts_missing_title
    } else {
        R.string.auto_backup_problem_title
    }
