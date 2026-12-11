package com.bookverse.contacts.service

import android.content.Context
import com.bookverse.contacts.data.db.AppDatabase
import com.bookverse.contacts.data.notes.Note
import com.bookverse.contacts.data.notes.ReminderData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

class ReminderReconciler(
    context: Context,
) {
    private val appContext = context.applicationContext

    suspend fun reconcile(
        catchUpMissed: Boolean,
        shouldReschedule: (note: Note, reminderData: ReminderData?, currentTime: Long) -> Boolean,
    ) {
        ReminderReconcileStore.deliveryMutex.withLock {
            val noteDao = AppDatabase.getInstance(appContext).noteDao()
            val notes = withContext(Dispatchers.IO) {
                noteDao.getAllNotesSync().filter { it.isReminder }
            }
            val currentTime = System.currentTimeMillis()
            val lastReconciledAt = if (catchUpMissed) {
                ReminderReconcileStore.lastReconciledAt(appContext)
            } else {
                null
            }
            val coordinator = ReminderDeliveryCoordinator(appContext)

            for (note in notes) {
                val reminderData = noteDao.getReminderDataForNote(note.id)
                val overdueOccurrence = overdueReminderOccurrence(
                    reminderData = reminderData,
                    isReminder = note.isReminder,
                    isDeleted = note.isDeleted,
                    lastReconciledAt = lastReconciledAt,
                    currentTime = currentTime,
                )
                if (overdueOccurrence != null && reminderData != null) {
                    coordinator.deliverCatchUp(note, reminderData)
                    ReminderReconcileStore.recordCaughtUp(note.id, overdueOccurrence)
                }
                if (reminderData != null && shouldReschedule(note, reminderData, currentTime)) {
                    NotificationService.scheduleNotification(
                        context = appContext,
                        note = note,
                        reminderData = reminderData,
                        dismissVisible = false,
                    )
                } else if (overdueOccurrence != null) {
                    NotificationService.cancelAlarms(appContext, note.id)
                }
            }
            ReminderReconcileStore.markReconciled(appContext, currentTime)
        }
    }
}
