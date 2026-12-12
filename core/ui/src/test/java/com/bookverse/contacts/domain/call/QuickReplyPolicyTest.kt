package com.bookverse.contacts.domain.call

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class QuickReplyPolicyTest {
    @Test
    fun normalizeTrimsDropsBlanksAndDuplicates() {
        val replies = listOf("  On my way  ", "", "   ", "on MY way", "Call\n you   later")

        assertEquals(listOf("On my way", "Call you later"), QuickReplyPolicy.normalize(replies))
    }

    @Test
    fun normalizeKeepsAtMostSixRepliesAndLimitsTheirLength() {
        val replies = (1..9).map { "Reply $it" } + "x".repeat(500)

        val normalized = QuickReplyPolicy.normalize(replies)

        assertEquals(QuickReplyPolicy.MAX_REPLIES, normalized.size)
        assertEquals("Reply 1", normalized.first())
        assertEquals(
            RejectMessagePolicy.MAX_LENGTH,
            QuickReplyPolicy.normalize(listOf("x".repeat(500))).single().length,
        )
    }

    @Test
    fun encodedRepliesSurviveARoundTrip() {
        val replies = listOf("Can't talk, \"busy\"", "¿Te llamo luego?", "[1, 2]")

        assertEquals(replies, QuickReplyPolicy.decode(QuickReplyPolicy.encode(replies)))
    }

    @Test
    fun missingValueMeansDefaultsAndAnEmptyListStaysEmpty() {
        assertNull(QuickReplyPolicy.decode(null))
        assertNull(QuickReplyPolicy.decode(""))
        assertEquals(emptyList<String>(), QuickReplyPolicy.decode("[]"))
    }

    @Test
    fun corruptValuesFallBackToDefaults() {
        assertNull(QuickReplyPolicy.decode("not json"))
        assertNull(QuickReplyPolicy.decode("{\"a\":1}"))
        assertEquals(listOf("ok"), QuickReplyPolicy.decode("[1, \"ok\", null]"))
    }

    @Test
    fun addingStopsAtTheLimit() {
        assertTrue(QuickReplyPolicy.canAdd((1..5).map { "r$it" }))
        assertFalse(QuickReplyPolicy.canAdd((1..6).map { "r$it" }))
    }
}
