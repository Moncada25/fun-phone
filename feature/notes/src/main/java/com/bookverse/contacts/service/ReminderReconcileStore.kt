package com.bookverse.contacts.service

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import com.bookverse.contacts.diagnostics.DiagnosticEvent
import com.bookverse.contacts.diagnostics.DiagnosticLog
import com.bookverse.contacts.settings.AppDataStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex

internal object ReminderReconcileStore {
    private val lastReconciledAtKey = longPreferencesKey("reminders_last_reconciled_at")

    val deliveryMutex = Mutex()

    private val caughtUpOccurrences = HashMap<Long, Long>()

    fun recordCaughtUp(noteId: Long, occurrence: Long) {
        caughtUpOccurrences[noteId] = occurrence
    }

    fun consumeCaughtUp(noteId: Long, occurrence: Long?): Boolean {
        if (occurrence == null || caughtUpOccurrences[noteId] != occurrence) return false
        caughtUpOccurrences.remove(noteId)
        return true
    }

    suspend fun lastReconciledAt(context: Context): Long? =
        try {
            AppDataStore.getDataStore(context.applicationContext).data.first()[lastReconciledAtKey]
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            DiagnosticLog.warning(DiagnosticEvent.REMINDER_RESCHEDULE_FAILED)
            null
        }

    suspend fun markReconciled(context: Context, currentTime: Long) {
        try {
            AppDataStore.getDataStore(context.applicationContext).edit { preferences ->
                preferences[lastReconciledAtKey] = currentTime
            }
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            DiagnosticLog.warning(DiagnosticEvent.REMINDER_RESCHEDULE_FAILED)
        }
    }
}
