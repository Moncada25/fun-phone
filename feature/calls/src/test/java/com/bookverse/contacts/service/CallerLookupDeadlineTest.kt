package com.bookverse.contacts.service

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CallerLookupDeadlineTest {
    @Test
    fun shouldReturnTheCaller_whenLookupFinishesInTime() = runTest {
        val pending = async<String?> {
            delay(50)
            "Ada"
        }

        assertEquals("Ada", awaitCallerWithinDeadline(pending, timeoutMillis = 300))
    }

    @Test
    fun shouldReturnNothing_whenTheNumberIsNotAContact() = runTest {
        val pending = async<String?> { null }

        assertNull(awaitCallerWithinDeadline(pending, timeoutMillis = 300))
    }

    @Test
    fun shouldStopWaitingButKeepTheLookupRunning_whenItExceedsTheDeadline() = runTest {
        val pending = async<String?> {
            delay(5_000)
            "Ada"
        }

        assertNull(awaitCallerWithinDeadline(pending, timeoutMillis = 300))
        assertTrue(pending.isActive)
        assertEquals("Ada", pending.await())
    }
}
