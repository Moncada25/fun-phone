package com.bookverse.contacts.service

import com.bookverse.contacts.data.repository.ScreenedCallStore
import com.bookverse.contacts.diagnostics.DiagnosticEvent
import com.bookverse.contacts.diagnostics.DiagnosticLog
import com.bookverse.contacts.domain.call.CallScreeningVerdict
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

class ScreenedCallRecorder(
    private val store: ScreenedCallStore,
    private val processScope: CoroutineScope,
    private val now: () -> Long = System::currentTimeMillis,
) {
    fun record(number: String?, startedAtMillis: Long, verdict: CallScreeningVerdict) {
        if (verdict == CallScreeningVerdict.ALLOW) return
        val startedAt = startedAtMillis.takeIf { it > 0L } ?: now()
        launchSafely { store.save(number.orEmpty(), startedAt, verdict) }
    }

    fun pruneOldCalls() = launchSafely { store.prune() }

    private fun launchSafely(work: suspend () -> Unit) {
        processScope.launch {
            try {
                work()
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                DiagnosticLog.warning(DiagnosticEvent.CALL_SCREENING_REASON_FAILED)
            }
        }
    }
}
