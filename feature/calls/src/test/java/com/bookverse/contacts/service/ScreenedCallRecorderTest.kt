package com.bookverse.contacts.service

import com.bookverse.contacts.data.repository.ScreenedCallStore
import com.bookverse.contacts.domain.call.CallScreeningVerdict
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ScreenedCallRecorderTest {
    private val store = FakeStore()

    @Test
    fun recordingReturnsBeforeTheStoreIsTouched() = runTest {
        recorder().record("+15550100", 1_000L, CallScreeningVerdict.BLOCK_PREFIX)
        assertEquals(emptyList<Saved>(), store.saved)

        runCurrent()

        assertEquals(listOf(Saved("+15550100", 1_000L, CallScreeningVerdict.BLOCK_PREFIX)), store.saved)
    }

    @Test
    fun aCallThatWasLetThroughIsNotRecorded() = runTest {
        recorder().record("+15550100", 1_000L, CallScreeningVerdict.ALLOW)
        runCurrent()

        assertEquals(emptyList<Saved>(), store.saved)
    }

    @Test
    fun aHiddenCallWithoutATimeUsesTheCurrentOne() = runTest {
        recorder().record(null, 0L, CallScreeningVerdict.BLOCK_HIDDEN)
        runCurrent()

        assertEquals(listOf(Saved("", NOW, CallScreeningVerdict.BLOCK_HIDDEN)), store.saved)
    }

    @Test
    fun aFailedSaveDoesNotStopTheNextOne() = runTest {
        val recorder = recorder()
        store.failure = IllegalStateException("disk full")
        recorder.record("+15550100", 1_000L, CallScreeningVerdict.BLOCK_LISTED)
        runCurrent()

        store.failure = null
        recorder.record("+15550100", 2_000L, CallScreeningVerdict.BLOCK_LISTED)
        runCurrent()

        assertEquals(listOf(2_000L), store.saved.map(Saved::startedAt))
    }

    private fun TestScope.recorder() = ScreenedCallRecorder(store, backgroundScope, now = { NOW })

    private data class Saved(val number: String, val startedAt: Long, val verdict: CallScreeningVerdict)

    private class FakeStore : ScreenedCallStore {
        val saved = mutableListOf<Saved>()
        var failure: Exception? = null

        override suspend fun save(number: String, startedAtMillis: Long, verdict: CallScreeningVerdict) {
            failure?.let { throw it }
            saved += Saved(number, startedAtMillis, verdict)
        }

        override suspend fun prune() = Unit
    }

    private companion object {
        const val NOW = 9_000L
    }
}
