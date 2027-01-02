package com.bookverse.contacts.ui.screens.history

import com.bookverse.contacts.domain.call.CallScreeningVerdict
import kotlin.math.abs

data class ScreenedCallRecord(
    val id: Long,
    val number: String,
    val startedAtMillis: Long,
    val verdict: CallScreeningVerdict,
)

internal data class LoggedCall(
    val key: String,
    val number: String?,
    val startedAtMillis: Long,
)

internal object ScreeningReasonMatcher {
    const val TOLERANCE_MILLIS = 60_000L

    fun match(
        calls: List<LoggedCall>,
        records: List<ScreenedCallRecord>,
        isSameNumber: (String, String) -> Boolean,
    ): Map<String, ScreenedCallRecord> {
        if (calls.isEmpty() || records.isEmpty()) return emptyMap()
        val callsByMinute = calls.groupBy { it.startedAtMillis.floorDiv(TOLERANCE_MILLIS) }
        val candidates = records.flatMap { record ->
            val minute = record.startedAtMillis.floorDiv(TOLERANCE_MILLIS)
            (minute - 1..minute + 1)
                .flatMap { callsByMinute[it].orEmpty() }
                .filter { call -> call.distanceTo(record) <= TOLERANCE_MILLIS && call.matches(record, isSameNumber) }
                .map { call -> call to record }
        }.sortedBy { (call, record) -> call.distanceTo(record) }

        val matched = mutableMapOf<String, ScreenedCallRecord>()
        val usedRecords = mutableSetOf<Long>()
        candidates.forEach { (call, record) ->
            if (call.key !in matched && usedRecords.add(record.id)) matched[call.key] = record
        }
        return matched
    }

    private fun LoggedCall.distanceTo(record: ScreenedCallRecord): Long =
        abs(startedAtMillis - record.startedAtMillis)

    private fun LoggedCall.matches(
        record: ScreenedCallRecord,
        isSameNumber: (String, String) -> Boolean,
    ): Boolean = if (number == null) {
        record.number.isBlank() || record.verdict == CallScreeningVerdict.BLOCK_HIDDEN
    } else {
        record.number.isNotBlank() && isSameNumber(number, record.number)
    }
}
