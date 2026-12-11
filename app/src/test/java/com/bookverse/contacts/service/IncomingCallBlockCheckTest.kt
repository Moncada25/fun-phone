package com.bookverse.contacts.service

import kotlinx.coroutines.delay
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class IncomingCallBlockCheckTest {
    @Test
    fun shouldReportBlocked_whenLookupMatchesInTime() = runTest {
        assertTrue(isBlockedWithinDeadline(scope = this, timeoutMillis = 1_000) { true })
    }

    @Test
    fun shouldLetTheCallRing_whenLookupFindsNoMatch() = runTest {
        assertFalse(isBlockedWithinDeadline(scope = this, timeoutMillis = 1_000) { false })
    }

    @Test
    fun shouldLetTheCallRing_whenLookupFails() = runTest {
        assertFalse(
            isBlockedWithinDeadline(scope = this, timeoutMillis = 1_000) {
                error("blocked number provider unavailable")
            },
        )
    }

    @Test
    fun shouldLetTheCallRing_whenLookupExceedsTheDeadline() = runTest {
        assertFalse(
            isBlockedWithinDeadline(scope = this, timeoutMillis = 100) {
                delay(5_000)
                true
            },
        )
    }
}
