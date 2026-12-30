package com.bookverse.contacts.service

import android.provider.Settings
import android.content.Intent
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import androidx.core.app.NotificationManagerCompat
import com.bookverse.contacts.core.ui.R
import com.bookverse.contacts.domain.call.CallState
import com.bookverse.contacts.settings.LocaleController
import com.bookverse.contacts.utils.PermissionUtils

data class CallNotificationAvailability(
    val permissionGranted: Boolean,
    val appNotificationsEnabled: Boolean,
    val incomingChannelEnabled: Boolean,
    val ongoingChannelEnabled: Boolean,
) {
    val canShowIncoming: Boolean
        get() = permissionGranted && appNotificationsEnabled && incomingChannelEnabled

    val canShowOngoing: Boolean
        get() = permissionGranted && appNotificationsEnabled && ongoingChannelEnabled

    val isReady: Boolean
        get() = canShowIncoming && canShowOngoing
}

fun resolveCallNotificationAvailability(
    permissionGranted: Boolean,
    appNotificationsEnabled: Boolean,
    incomingChannelImportance: Int?,
    ongoingChannelImportance: Int?,
): CallNotificationAvailability = CallNotificationAvailability(
    permissionGranted = permissionGranted,
    appNotificationsEnabled = appNotificationsEnabled,
    incomingChannelEnabled = incomingChannelImportance != NotificationManager.IMPORTANCE_NONE,
    ongoingChannelEnabled = ongoingChannelImportance != NotificationManager.IMPORTANCE_NONE,
)

enum class CallSurface {
    IN_APP_INCOMING,
    IN_APP_ONGOING,
    CALL_SCREEN,
    OUTGOING_CALL_SCREEN,
    INCOMING_NOTIFICATION,
    ONGOING_NOTIFICATION,
    NONE,
}

fun resolveCallSurface(
    state: CallState,
    appInForeground: Boolean,
    notificationAvailability: CallNotificationAvailability,
    outgoingCallStarting: Boolean = false,
    callScreenVisible: Boolean = false,
    appShowsOutgoingCalls: Boolean = appInForeground,
): CallSurface = when (state) {
    CallState.RINGING -> when {
        appInForeground -> CallSurface.IN_APP_INCOMING
        notificationAvailability.canShowIncoming -> CallSurface.INCOMING_NOTIFICATION
        else -> CallSurface.NONE
    }

    CallState.DIALING, CallState.ACTIVE, CallState.ON_HOLD -> when {
        outgoingCallStarting && state == CallState.DIALING ->
            if (appShowsOutgoingCalls) CallSurface.IN_APP_ONGOING else CallSurface.OUTGOING_CALL_SCREEN
        callScreenVisible -> CallSurface.CALL_SCREEN
        appInForeground -> CallSurface.IN_APP_ONGOING
        notificationAvailability.canShowOngoing -> CallSurface.ONGOING_NOTIFICATION
        else -> CallSurface.NONE
    }

    CallState.DISCONNECTED -> CallSurface.NONE
}

object CallNotificationChannels {
    const val INCOMING_CHANNEL_ID = "incoming_call_channel"
    const val INCOMING_QUIET_CHANNEL_ID = "incoming_call_quiet_channel"
    private const val LEGACY_INCOMING_SILENT_CHANNEL_ID = "incoming_call_channel_silent"
    const val ONGOING_CHANNEL_ID = "ongoing_call_channel"

    fun ensureCreated(context: Context) {
        val notificationManager = context.getSystemService(NotificationManager::class.java)
        val localizedContext = LocaleController.localizedContext(context)

        notificationManager.createNotificationChannel(
            NotificationChannel(
                INCOMING_CHANNEL_ID,
                localizedContext.getString(R.string.incoming_calls_channel_name),
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = localizedContext.getString(R.string.incoming_calls_channel_description)
                enableVibration(false)
                enableLights(true)
                setSound(null, null)
            },
        )
        notificationManager.createNotificationChannel(
            NotificationChannel(
                INCOMING_QUIET_CHANNEL_ID,
                localizedContext.getString(R.string.incoming_calls_quiet_channel_name),
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = localizedContext.getString(R.string.incoming_calls_quiet_channel_description)
            },
        )
        if (notificationManager.getNotificationChannel(LEGACY_INCOMING_SILENT_CHANNEL_ID) != null) {
            notificationManager.deleteNotificationChannel(LEGACY_INCOMING_SILENT_CHANNEL_ID)
        }
        notificationManager.createNotificationChannel(
            NotificationChannel(
                ONGOING_CHANNEL_ID,
                localizedContext.getString(R.string.ongoing_calls_channel_name),
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = localizedContext.getString(R.string.ongoing_calls_channel_description)
                setSound(null, null)
            },
        )
    }

    fun readAvailability(context: Context): CallNotificationAvailability {
        ensureCreated(context)
        val notificationManager = context.getSystemService(NotificationManager::class.java)
        val incomingImportance = notificationManager
            .getNotificationChannel(INCOMING_CHANNEL_ID)
            ?.importance
        val ongoingImportance = notificationManager
            .getNotificationChannel(ONGOING_CHANNEL_ID)
            ?.importance
        return resolveCallNotificationAvailability(
            permissionGranted = PermissionUtils.hasNotificationPermission(context),
            appNotificationsEnabled = NotificationManagerCompat.from(context).areNotificationsEnabled(),
            incomingChannelImportance = incomingImportance,
            ongoingChannelImportance = ongoingImportance,
        )
    }

    fun openSettings(context: Context) {
        val availability = readAvailability(context.applicationContext)
        val intent = if (
            availability.appNotificationsEnabled &&
            (!availability.incomingChannelEnabled || !availability.ongoingChannelEnabled)
        ) {
            Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                putExtra(
                    Settings.EXTRA_CHANNEL_ID,
                    if (!availability.incomingChannelEnabled) {
                        INCOMING_CHANNEL_ID
                    } else {
                        ONGOING_CHANNEL_ID
                    },
                )
            }
        } else {
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            }
        }.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }
}
