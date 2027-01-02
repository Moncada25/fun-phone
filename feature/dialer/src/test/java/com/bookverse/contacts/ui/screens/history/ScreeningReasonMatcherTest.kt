package com.bookverse.contacts.ui.screens.history

import com.bookverse.contacts.domain.call.CallScreeningVerdict
import org.junit.Assert.assertEquals
import org.junit.Test

class ScreeningReasonMatcherTest {
    @Test
    fun aReasonGoesToTheCallOfTheSameNumberAtTheSameTime() {
        val calls = listOf(call("a", "3005550100", START), call("b", "3005550199", START))

        assertEquals(mapOf("a" to 1L), match(calls, record(1, "3005550100", START + 500)))
    }

    @Test
    fun twoCallsInARowKeepTheirOwnReasons() {
        val calls = listOf(call("first", NUMBER, START), call("second", NUMBER, START + 20_000))
        val records = arrayOf(record(2, NUMBER, START + 20_300), record(1, NUMBER, START + 300))

        assertEquals(mapOf("first" to 1L, "second" to 2L), match(calls, *records))
    }

    @Test
    fun oneReasonNeverExplainsTwoCalls() {
        val calls = listOf(call("filtered", NUMBER, START), call("answered", NUMBER, START + 30_000))

        assertEquals(mapOf("filtered" to 1L), match(calls, record(1, NUMBER, START)))
    }

    @Test
    fun theToleranceIsOneMinuteAlsoAcrossMinuteBoundaries() {
        val calls = listOf(call("a", NUMBER, START))

        assertEquals(mapOf("a" to 1L), match(calls, record(1, NUMBER, START + 60_000)))
        assertEquals(mapOf("a" to 1L), match(calls, record(1, NUMBER, START - 60_000)))
        assertEquals(emptyMap<String, Long>(), match(calls, record(1, NUMBER, START + 60_001)))
    }

    @Test
    fun aHiddenCallIsMatchedByItsTime() {
        val calls = listOf(call("hidden", null, START), call("visible", NUMBER, START))

        assertEquals(
            mapOf("hidden" to 1L),
            match(calls, record(1, "", START, CallScreeningVerdict.BLOCK_HIDDEN)),
        )
        assertEquals(emptyMap<String, Long>(), match(listOf(call("hidden", null, START)), record(1, NUMBER, START)))
    }

    private fun match(calls: List<LoggedCall>, vararg records: ScreenedCallRecord): Map<String, Long> =
        ScreeningReasonMatcher.match(calls, records.toList()) { first, second -> first == second }
            .mapValues { it.value.id }

    private fun call(key: String, number: String?, startedAt: Long) = LoggedCall(key, number, startedAt)

    private fun record(
        id: Long,
        number: String,
        startedAt: Long,
        verdict: CallScreeningVerdict = CallScreeningVerdict.BLOCK_PREFIX,
    ) = ScreenedCallRecord(id, number, startedAt, verdict)

    private companion object {
        const val NUMBER = "3005550100"
        const val START = 1_800_000_030_000L
    }
}
