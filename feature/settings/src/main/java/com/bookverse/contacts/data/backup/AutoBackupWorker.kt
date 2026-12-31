package com.bookverse.contacts.data.backup

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.bookverse.contacts.domain.backup.AutoBackupFrequency
import com.bookverse.contacts.domain.backup.AutoBackupPolicy
import com.bookverse.contacts.domain.backup.AutoBackupResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.util.concurrent.TimeUnit

interface AppBackupManagerProvider {
    val appBackupManager: AppBackupManager
}

class AutoBackupWorker(
    appContext: Context,
    workerParams: WorkerParameters,
) : CoroutineWorker(appContext, workerParams) {
    override suspend fun doWork(): Result {
        val manager = (applicationContext as? AppBackupManagerProvider)?.appBackupManager ?: return Result.failure()
        val requestedByUser = inputData.getBoolean(KEY_REQUESTED_BY_USER, false)
        val outcome = AutoBackupRunner(applicationContext, manager).run(requestedByUser) ?: return Result.success()
        if (outcome.result == AutoBackupResult.FAILED && !requestedByUser && runAttemptCount < MAX_RETRIES) {
            return Result.retry()
        }
        if (AutoBackupPolicy.shouldNotify(outcome.previous, outcome.result)) {
            AutoBackupNotifier(applicationContext).update(outcome.result)
        }
        return Result.success()
    }

    private companion object {
        const val MAX_RETRIES = 2
    }
}

private const val KEY_REQUESTED_BY_USER = "requested_by_user"

object AutoBackupScheduler {
    private const val UNIQUE_PERIODIC = "auto_backup_periodic"
    private const val UNIQUE_NOW = "auto_backup_now"
    private const val RETRY_DELAY_MINUTES = 30L

    suspend fun ensureScheduled(context: Context) {
        val settings = AutoBackupStore(context).current()
        if (settings.enabled) schedule(context, settings.frequency, ExistingPeriodicWorkPolicy.KEEP)
    }

    fun schedule(
        context: Context,
        frequency: AutoBackupFrequency,
        policy: ExistingPeriodicWorkPolicy = ExistingPeriodicWorkPolicy.UPDATE,
    ) {
        val request = PeriodicWorkRequestBuilder<AutoBackupWorker>(frequency.days, TimeUnit.DAYS)
            .setConstraints(
                Constraints.Builder()
                    .setRequiresBatteryNotLow(true)
                    .setRequiresStorageNotLow(true)
                    .build(),
            )
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, RETRY_DELAY_MINUTES, TimeUnit.MINUTES)
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(UNIQUE_PERIODIC, policy, request)
    }

    fun runNow(context: Context, requestedByUser: Boolean) {
        val request = OneTimeWorkRequestBuilder<AutoBackupWorker>()
            .setInputData(workDataOf(KEY_REQUESTED_BY_USER to requestedByUser))
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(UNIQUE_NOW, ExistingWorkPolicy.KEEP, request)
    }

    fun cancel(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(UNIQUE_PERIODIC)
        WorkManager.getInstance(context).cancelUniqueWork(UNIQUE_NOW)
    }

    fun isRunning(context: Context): Flow<Boolean> {
        val workManager = WorkManager.getInstance(context)
        return combine(
            workManager.getWorkInfosForUniqueWorkFlow(UNIQUE_PERIODIC),
            workManager.getWorkInfosForUniqueWorkFlow(UNIQUE_NOW),
        ) { periodic, now ->
            periodic.any { it.state == WorkInfo.State.RUNNING } || now.any { !it.state.isFinished }
        }
    }
}
