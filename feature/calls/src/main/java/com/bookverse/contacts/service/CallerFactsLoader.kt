package com.bookverse.contacts.service

import com.bookverse.contacts.domain.call.CallerContextPolicy
import com.bookverse.contacts.domain.call.CallerFact
import com.bookverse.contacts.domain.call.CallerVerification
import java.time.ZoneId

internal suspend fun loadCallerFacts(
    number: String,
    verification: CallerVerification,
    history: CallerHistorySource,
    nowMillis: Long = System.currentTimeMillis(),
    zone: ZoneId = ZoneId.systemDefault(),
): List<CallerFact> {
    if (number.isBlank()) return emptyList()
    val pastCalls = if (CallerContextPolicy.canSearchHistory(number)) history.callsWith(number) else null
    return CallerContextPolicy.facts(pastCalls, verification, nowMillis, zone)
}
