package com.bookverse.contacts.service

import com.bookverse.contacts.domain.call.CallState
import com.bookverse.contacts.domain.call.CallerFact
import com.bookverse.contacts.domain.call.CallerVerification
import com.bookverse.contacts.domain.call.PastCall
import com.bookverse.contacts.domain.call.UiCall
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.ZoneOffset

class CallerFactsLoaderTest {
    private val searched = mutableListOf<String>()

    @After
    fun clearCalls() {
        DefaultCallRepository.calls.value.forEach { DefaultCallRepository.remove(it.id) }
    }

    @Test
    fun aVisibleNumberIsSearchedInTheHistory() = runTest {
        val facts = load("+57 300 555 0100", history = listOf(PastCall(outgoing = false, startedAtMillis = NOW - 1_000L)))

        assertEquals(listOf(CallerFact.RecentCalls(1)), facts)
        assertEquals(listOf("+57 300 555 0100"), searched)
    }

    @Test
    fun aHiddenNumberIsNotSearchedAndShowsNothing() = runTest {
        assertEquals(emptyList<CallerFact>(), load("", CallerVerification.FAILED, emptyList()))
        assertEquals(emptyList<String>(), searched)
    }

    @Test
    fun anInternetAddressOnlyShowsItsVerification() = runTest {
        assertEquals(
            listOf(CallerFact.Verified),
            load("alice@example.com", CallerVerification.PASSED, emptyList()),
        )
        assertEquals(emptyList<String>(), searched)
    }

    @Test
    fun withoutAccessToTheHistoryNothingIsClaimed() = runTest {
        assertEquals(emptyList<CallerFact>(), load("+57 300 555 0100", history = null))
    }

    @Test
    fun telecomUpdatesKeepTheFactsAlreadyFound() {
        val ringing = UiCall(id = "call", number = "+573005550100", state = CallState.RINGING)
        DefaultCallRepository.upsert("call", ringing.copy(callerFacts = listOf(CallerFact.NoPreviousCalls)))

        DefaultCallRepository.upsert("call", ringing.copy(canRespondViaText = true))

        assertEquals(listOf(CallerFact.NoPreviousCalls), DefaultCallRepository.calls.value.single().callerFacts)
    }

    private suspend fun load(
        number: String,
        verification: CallerVerification = CallerVerification.NOT_VERIFIED,
        history: List<PastCall>?,
    ) = loadCallerFacts(
        number = number,
        verification = verification,
        history = { searchedNumber ->
            searched += searchedNumber
            history
        },
        nowMillis = NOW,
        zone = ZoneOffset.UTC,
    )

    private companion object {
        const val NOW = 1_800_000_000_000L
    }
}
