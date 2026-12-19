package com.bookverse.contacts.service

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.RingtoneManager
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.bookverse.contacts.feature.notes.R
import com.bookverse.contacts.navigation.AppEntryPoints
import com.bookverse.contacts.data.db.AppDatabase
import com.bookverse.contacts.data.notes.Note
import com.bookverse.contacts.data.notes.ReminderData
import com.bookverse.contacts.data.notes.nextOccurrence
import com.bookverse.contacts.data.notes.repeats
import com.bookverse.contacts.diagnostics.DiagnosticEvent
import com.bookverse.contacts.diagnostics.DiagnosticLog
import com.bookverse.contacts.settings.LocaleController
import com.bookverse.contacts.core.ui.R as CoreUiR
import kotlinx.coroutines.sync.withLock

internal fun reminderNotificationTitle(
    note: Note,
    reminderData: ReminderData,
    lockedTitle: String,
): String = when {
    note.isLocked -> lockedTitle
    note.isWorkspace -> reminderData.message
    else -> note.title
}

internal fun reminderNotificationBody(
    note: Note,
    reminderData: ReminderData,
    lockedBody: String,
): String = when {
    note.isLocked -> lockedBody
    note.isWorkspace -> ""
    else -> reminderData.message
}

internal fun reminderAdvanceSubject(
    note: Note,
    reminderData: ReminderData,
    lockedTitle: String,
): String = if (note.isLocked) lockedTitle else reminderData.message

class ReminderDeliveryCoordinator(
    private val context: Context,
) {
    suspend fun deliver(noteId: Long, notificationType: String) {
        ReminderReconcileStore.deliveryMutex.withLock {
            deliverLocked(noteId, notificationType)
        }
    }

    internal fun deliverCatchUp(note: Note, reminderData: ReminderData) {
        NotificationService.createNotificationChannels(context)
        showAlarmNotification(
            noteId = note.id,
            title = notificationTitle(note, reminderData),
            message = notificationBody(note, reminderData),
            isLocked = note.isLocked,
        )
    }

    private suspend fun deliverLocked(noteId: Long, notificationType: String) {
        NotificationService.createNotificationChannels(context)
        val noteDao = AppDatabase.getInstance(context).noteDao()
        val note = noteDao.getNoteById(noteId)
        val reminderData = noteDao.getReminderDataForNote(noteId)

        if (
            !shouldDeliverStoredReminder(
                noteExists = note != null,
                isReminder = note?.isReminder == true,
                isDeleted = note?.isDeleted == true,
                hasReminderData = reminderData != null,
            )
        ) {
            NotificationService.cancelNotification(context, noteId)
            return
        }

        note ?: return
        reminderData ?: return
        val currentTime = System.currentTimeMillis()

        when (
            resolveReminderDeliveryAction(
                notificationType = notificationType,
                currentTime = currentTime,
                expirationDate = reminderData.nextOccurrence(currentTime) ?: reminderData.date,
            )
        ) {
            ReminderDeliveryAction.CANCEL -> NotificationService.cancelNotification(context, noteId)
            ReminderDeliveryAction.SHOW_PERIODIC -> {
                showPeriodicNotification(
                    noteId = noteId,
                    title = notificationTitle(note, reminderData),
                    message = notificationBody(note, reminderData),
                    isLocked = note.isLocked,
                )
                resolveNextPeriodicNotificationTime(
                    currentTime = currentTime,
                    intervalSeconds = reminderData.interval,
                    expirationDate = reminderData.date,
                    anchorTime = reminderData.creationDate,
                )?.let { nextNotificationTime ->
                    NotificationService.scheduleNextNotification(
                        context,
                        note,
                        reminderData,
                        nextNotificationTime,
                    )
                }
            }
            ReminderDeliveryAction.SHOW_ALARM -> {
                val dueOccurrence = latestReminderOccurrenceAtOrBefore(reminderData, currentTime)
                if (!ReminderReconcileStore.consumeCaughtUp(noteId, dueOccurrence)) {
                    showAlarmNotification(
                        noteId = noteId,
                        title = notificationTitle(note, reminderData),
                        message = notificationBody(note, reminderData),
                        isLocked = note.isLocked,
                    )
                    ReminderReconcileStore.markReconciled(context, currentTime)
                }
                if (reminderData.repeats) {
                    NotificationService.scheduleEventOccurrence(
                        context,
                        note,
                        reminderData,
                        currentTime,
                    )
                }
            }
            ReminderDeliveryAction.SHOW_ADVANCE -> {
                val localizedResources = LocaleController.localizedContext(context).resources
                val message = localizedResources.getQuantityString(
                    R.plurals.reminder_advance_notification,
                    reminderData.advanceNotificationMinutes,
                    reminderAdvanceSubject(note, reminderData, lockedTitle()),
                    reminderData.advanceNotificationMinutes,
                )
                showAdvanceNotification(
                    noteId = noteId,
                    title = notificationTitle(note, reminderData),
                    message = message,
                    isLocked = note.isLocked,
                )
            }
            ReminderDeliveryAction.IGNORE -> Unit
        }
    }

    private fun lockedTitle(): String =
        LocaleController.localizedContext(context).getString(R.string.reminder_locked_notification_title)

    private fun lockedBody(): String =
        LocaleController.localizedContext(context).getString(R.string.reminder_locked_notification_body)

    private fun notificationTitle(note: Note, reminderData: ReminderData): String =
        reminderNotificationTitle(note, reminderData, lockedTitle())

    private fun notificationBody(note: Note, reminderData: ReminderData): String =
        reminderNotificationBody(note, reminderData, lockedBody())

    private fun NotificationCompat.Builder.redactWhenLocked(
        isLocked: Boolean,
        channelId: String,
    ): NotificationCompat.Builder {
        if (!isLocked) return this
        val publicVersion = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(CoreUiR.drawable.ic_notification_reminder)
            .setContentTitle(lockedTitle())
            .setContentText(lockedBody())
            .build()
        return setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setPublicVersion(publicVersion)
    }

    private fun showPeriodicNotification(
        noteId: Long,
        title: String,
        message: String,
        isLocked: Boolean,
    ) {
        val notification = NotificationCompat.Builder(
            context,
            NotificationService.PERIODIC_CHANNEL_ID,
        )
            .setSmallIcon(CoreUiR.drawable.ic_notification_reminder)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(createContentIntent(noteId))
            .setAutoCancel(true)
            .setVibrate(longArrayOf(0, 250, 250, 250))
            .redactWhenLocked(isLocked, NotificationService.PERIODIC_CHANNEL_ID)
            .build()

        postNotification(
            channelId = NotificationService.PERIODIC_CHANNEL_ID,
            kind = REMINDER_KIND_PERIODIC,
            noteId = noteId,
            notification = notification,
        )
    }

    private fun showAlarmNotification(
        noteId: Long,
        title: String,
        message: String,
        isLocked: Boolean,
    ) {
        val notification = NotificationCompat.Builder(
            context,
            NotificationService.ALARM_CHANNEL_ID,
        )
            .setSmallIcon(CoreUiR.drawable.ic_notification_reminder)
            .setContentTitle("🚨 $title")
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(createContentIntent(noteId))
            .setAutoCancel(true)
            .setVibrate(longArrayOf(0, 500, 250, 500, 250, 500))
            .setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM))
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .redactWhenLocked(isLocked, NotificationService.ALARM_CHANNEL_ID)
            .build()

        postNotification(
            channelId = NotificationService.ALARM_CHANNEL_ID,
            kind = REMINDER_KIND_ALARM,
            noteId = noteId,
            notification = notification,
        )
    }

    private fun showAdvanceNotification(
        noteId: Long,
        title: String,
        message: String,
        isLocked: Boolean,
    ) {
        val notification = NotificationCompat.Builder(
            context,
            NotificationService.ADVANCE_CHANNEL_ID,
        )
            .setSmallIcon(CoreUiR.drawable.ic_notification_reminder)
            .setContentTitle("⏰ $title")
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(createContentIntent(noteId))
            .setAutoCancel(true)
            .setVibrate(longArrayOf(0, 150, 150, 150))
            .redactWhenLocked(isLocked, NotificationService.ADVANCE_CHANNEL_ID)
            .build()

        postNotification(
            channelId = NotificationService.ADVANCE_CHANNEL_ID,
            kind = REMINDER_KIND_ADVANCE,
            noteId = noteId,
            notification = notification,
        )
    }

    private fun postNotification(
        channelId: String,
        kind: String,
        noteId: Long,
        notification: android.app.Notification,
    ) {
        if (!NotificationService.isReminderChannelEnabled(context, channelId)) {
            DiagnosticLog.warning(DiagnosticEvent.REMINDER_NOTIFICATION_SKIPPED)
            return
        }
        notificationManager().notify(
            reminderNotificationTag(kind),
            reminderNotificationId(noteId),
            notification,
        )
    }

    private fun createContentIntent(noteId: Long): PendingIntent {
        val intent = AppEntryPoints.mainActivityIntent(context).apply {
            action = reminderContentAction(noteId)
            flags = REMINDER_CONTENT_INTENT_FLAGS
            putExtra("open_note", true)
            putExtra("note_id", noteId)
        }
        return PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun notificationManager(): NotificationManager =
        ContextCompat.getSystemService(context, NotificationManager::class.java) as NotificationManager

    companion object {
        internal const val KEY_NOTE_ID = "noteId"
        internal const val KEY_NOTIFICATION_TYPE = "notificationType"
    }
}

internal const val REMINDER_CONTENT_INTENT_FLAGS =
    Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP

internal fun reminderContentAction(noteId: Long): String = "com.bookverse.contacts.action.OPEN_REMINDER_$noteId"
