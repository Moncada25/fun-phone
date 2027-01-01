package com.bookverse.contacts.domain.call

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

class CallerContextPolicyTest {
    private val zone = ZoneId.of("America/Bogota")
    private val now = ZonedDateTime.of(2027, 1, 12, 9, 0, 0, 0, zone)

    @Test
    fun aNumberWithoutCallsSaysTheHistoryHasNone() {
        assertEquals(listOf(CallerFact.NoPreviousCalls), facts(history = emptyList()))
    }

    @Test
    fun anUnreadableHistoryClaimsNothing() {
        assertEquals(emptyList<CallerFact>(), facts(history = null))
        assertEquals(
            listOf(CallerFact.Verified),
            facts(history = null, verification = CallerVerification.PASSED),
        )
    }

    @Test
    fun onlyCallsReceivedInTheLastSevenDaysAreCounted() {
        val history = listOf(
            incoming(now.minusMinutes(5)),
            incoming(now.minusDays(7)),
            incoming(now.minusDays(7).minusSeconds(1)),
            incoming(now.plusHours(1)),
        )

        assertEquals(listOf(CallerFact.RecentCalls(2)), facts(history))
    }

    @Test
    fun olderCallsAreNeitherRecentNorMissingFromTheHistory() {
        assertEquals(emptyList<CallerFact>(), facts(listOf(incoming(now.minusDays(30)))))
    }

    @Test
    fun theLatestCallYouMadeUsesCalendarDays() {
        val history = listOf(outgoing(now.minusDays(20)), outgoing(now.minusHours(10)))

        assertEquals(
            listOf(CallerFact.LastDialed(LocalDate.of(2027, 1, 11), daysAgo = 1)),
            facts(history),
        )
    }

    @Test
    fun aCallDatedInTheFutureIsNotTheLastOneYouMade() {
        assertEquals(emptyList<CallerFact>(), facts(listOf(outgoing(now.plusDays(1)))))
    }

    @Test
    fun theMostUsefulFactsComeFirstAndNoMoreThanTwoAreKept() {
        val history = listOf(outgoing(now.minusDays(2)), incoming(now.minusDays(1)))
        val lastDialed = CallerFact.LastDialed(LocalDate.of(2027, 1, 10), daysAgo = 2)

        assertEquals(
            listOf(CallerFact.VerificationFailed, lastDialed),
            facts(history, CallerVerification.FAILED),
        )
        assertEquals(
            listOf(lastDialed, CallerFact.RecentCalls(1)),
            facts(history, CallerVerification.PASSED),
        )
        assertEquals(
            listOf(CallerFact.NoPreviousCalls, CallerFact.Verified),
            facts(emptyList(), CallerVerification.PASSED),
        )
    }

    @Test
    fun hiddenNumbersAndInternetAddressesAreNotSearched() {
        assertFalse(CallerContextPolicy.canSearchHistory(""))
        assertFalse(CallerContextPolicy.canSearchHistory("alice@example.com"))
        assertFalse(CallerContextPolicy.canSearchHistory("5550100@example.com"))
        assertTrue(CallerContextPolicy.canSearchHistory("+57 (300) 555-0100"))
        assertTrue(CallerContextPolicy.canSearchHistory("123"))
    }

    private fun facts(
        history: List<PastCall>?,
        verification: CallerVerification = CallerVerification.NOT_VERIFIED,
    ) = CallerContextPolicy.facts(history, verification, now.toInstant().toEpochMilli(), zone)

    private fun incoming(at: ZonedDateTime) = PastCall(outgoing = false, startedAtMillis = at.toInstant().toEpochMilli())

    private fun outgoing(at: ZonedDateTime) = PastCall(outgoing = true, startedAtMillis = at.toInstant().toEpochMilli())
}
