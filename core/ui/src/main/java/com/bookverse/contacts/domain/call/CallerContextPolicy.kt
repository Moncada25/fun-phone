package com.bookverse.contacts.domain.call

import androidx.compose.runtime.Immutable
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

@Immutable
sealed interface CallerFact {
    data object VerificationFailed : CallerFact
    data class LastDialed(val date: LocalDate, val daysAgo: Long) : CallerFact
    data class RecentCalls(val count: Int) : CallerFact
    data object NoPreviousCalls : CallerFact
    data object Verified : CallerFact
}

@Immutable
data class PastCall(val outgoing: Boolean, val startedAtMillis: Long)

object CallerContextPolicy {
    const val MAX_FACTS = 2
    const val RECENT_DAYS = 7
    private const val RECENT_WINDOW_MILLIS = RECENT_DAYS * 24L * 60L * 60L * 1_000L

    fun canSearchHistory(number: String): Boolean =
        number.any(Char::isDigit) && number.none { it.isLetter() || it == '@' }

    fun facts(
        history: List<PastCall>?,
        verification: CallerVerification,
        nowMillis: Long,
        zone: ZoneId,
    ): List<CallerFact> = listOfNotNull(
        CallerFact.VerificationFailed.takeIf { verification == CallerVerification.FAILED },
        history?.let { lastDialed(it, nowMillis, zone) },
        history?.let { recentCalls(it, nowMillis) },
        CallerFact.NoPreviousCalls.takeIf { history != null && history.isEmpty() },
        CallerFact.Verified.takeIf { verification == CallerVerification.PASSED },
    ).take(MAX_FACTS)

    private fun lastDialed(history: List<PastCall>, nowMillis: Long, zone: ZoneId): CallerFact.LastDialed? {
        val startedAt = history.filter { it.outgoing && it.startedAtMillis <= nowMillis }
            .maxOfOrNull(PastCall::startedAtMillis) ?: return null
        val date = Instant.ofEpochMilli(startedAt).atZone(zone).toLocalDate()
        val today = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate()
        return CallerFact.LastDialed(date = date, daysAgo = today.toEpochDay() - date.toEpochDay())
    }

    private fun recentCalls(history: List<PastCall>, nowMillis: Long): CallerFact.RecentCalls? {
        val window = nowMillis - RECENT_WINDOW_MILLIS..nowMillis
        val count = history.count { !it.outgoing && it.startedAtMillis in window }
        return if (count > 0) CallerFact.RecentCalls(count) else null
    }
}
