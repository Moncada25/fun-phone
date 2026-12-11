package com.bookverse.contacts.data.service

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.Operation
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.bookverse.contacts.data.notes.repeats
import com.bookverse.contacts.data.repository.ContactCacheRepository
import com.bookverse.contacts.diagnostics.DiagnosticEvent
import com.bookverse.contacts.diagnostics.DiagnosticLog
import com.bookverse.contacts.service.ReminderReconciler
import com.bookverse.contacts.service.birthday.BirthdayReminderNotifier
import com.bookverse.contacts.service.birthday.BirthdayReminderScheduler
import kotlin.coroutines.cancellation.CancellationException

internal fun shouldRescheduleReminderAfterBoot(
    isReminder: Boolean,
    isDeleted: Boolean,
    reminderDate: Long?,
    currentTime: Long,
    repeats: Boolean = false,
): Boolean =
    isReminder &&
        !isDeleted &&
        reminderDate != null &&
        (repeats || reminderDate > currentTime)

class ReminderBootWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        return try {
            ReminderReconciler(applicationContext).reconcile(
                catchUpMissed = inputData.getBoolean(KEY_CATCH_UP_MISSED, false),
            ) { note, reminderData, currentTime ->
                shouldRescheduleReminderAfterBoot(
                    isReminder = note.isReminder,
                    isDeleted = note.isDeleted,
                    reminderDate = reminderData?.date,
                    currentTime = currentTime,
                    repeats = reminderData?.repeats == true,
                )
            }
            BirthdayReminderNotifier(applicationContext).createChannel()
            val birthdayScheduler = BirthdayReminderScheduler(applicationContext)
            if (
                ContactCacheRepository(applicationContext)
                    .getCachedContacts()
                    .any { it.birthday != null }
            ) {
                birthdayScheduler.scheduleNext(catchUpToday = true)
            } else {
                birthdayScheduler.cancel()
            }
            Result.success()
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            DiagnosticLog.error(DiagnosticEvent.REMINDER_RESCHEDULE_FAILED)
            Result.retry()
        }
    }

    companion object {
        internal const val UNIQUE_WORK = "reminder_boot_reschedule"
        private const val KEY_CATCH_UP_MISSED = "catch_up_missed"

        fun enqueueReschedule(context: Context, catchUpMissed: Boolean = true): Operation {
            val workRequest = OneTimeWorkRequestBuilder<ReminderBootWorker>()
                .setInputData(workDataOf(KEY_CATCH_UP_MISSED to catchUpMissed))
                .build()

            return WorkManager.getInstance(context).enqueueUniqueWork(
                UNIQUE_WORK,
                ExistingWorkPolicy.APPEND_OR_REPLACE,
                workRequest
            )
        }
    }
}
