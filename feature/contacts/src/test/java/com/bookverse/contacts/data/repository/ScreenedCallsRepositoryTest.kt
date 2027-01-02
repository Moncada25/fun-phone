package com.bookverse.contacts.data.repository

import com.bookverse.contacts.data.db.ScreenedCallDao
import com.bookverse.contacts.data.model.ScreenedCall
import com.bookverse.contacts.domain.call.CallScreeningVerdict
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.concurrent.TimeUnit

class ScreenedCallsRepositoryTest {
    private val dao = FakeScreenedCallDao()
    private val repository = ScreenedCallsRepository(now = { NOW }) { dao }

    @Test
    fun aCallThatWasLetThroughIsNotStored() = runTest {
        repository.save(NUMBER, NOW, CallScreeningVerdict.ALLOW)

        assertEquals(emptyList<ScreenedCall>(), dao.calls)
    }

    @Test
    fun aBlockWinsOverTheSilenceOfTheSameCallInAnyOrder() = runTest {
        repository.save(NUMBER, NOW, CallScreeningVerdict.SILENCE_NOT_IN_CONTACTS)
        repository.save(NUMBER, NOW, CallScreeningVerdict.BLOCK_LISTED)
        repository.save(NUMBER, NOW, CallScreeningVerdict.SILENCE_NOT_IN_CONTACTS)

        assertEquals(listOf("blocked_list"), dao.calls.map(ScreenedCall::reason))
    }

    @Test
    fun callsOlderThanNinetyDaysAreForgotten() = runTest {
        val limit = NOW - TimeUnit.DAYS.toMillis(90)
        repository.save(NUMBER, limit - 1, CallScreeningVerdict.BLOCK_PREFIX)
        repository.save(NUMBER, limit, CallScreeningVerdict.BLOCK_PREFIX)

        assertEquals(listOf(limit), dao.calls.map(ScreenedCall::startedAt))
    }

    @Test
    fun onlyTheNewestFiveHundredCallsAreKept() = runTest {
        repeat(502) { repository.save(NUMBER, NOW - it, CallScreeningVerdict.BLOCK_HIDDEN) }

        assertEquals(500, dao.calls.size)
        assertEquals(NOW - 499, dao.calls.minOf(ScreenedCall::startedAt))
    }

    @Test
    fun everyStoredReasonIsReadBackAndAnUnknownOneIsNot() {
        val stored = CallScreeningVerdict.entries - CallScreeningVerdict.ALLOW

        assertEquals(stored, stored.map { CallScreeningVerdict.fromStoredReason(it.storedReason) })
        assertNull(CallScreeningVerdict.fromStoredReason("from_a_newer_version"))
        assertNull(CallScreeningVerdict.fromStoredReason(null))
    }

    private class FakeScreenedCallDao : ScreenedCallDao {
        var calls = listOf<ScreenedCall>()

        override suspend fun insertOrReplace(call: ScreenedCall) {
            calls = calls.filterNot { it.isSameCall(call) } + call
        }

        override suspend fun insertIfAbsent(call: ScreenedCall) {
            if (calls.none { it.isSameCall(call) }) calls = calls + call
        }

        override suspend fun latestFirst() = calls.sortedByDescending(ScreenedCall::startedAt)

        override suspend fun deleteByIds(ids: List<Long>) {
            calls = calls.filterNot { it.id in ids }
        }

        override suspend fun deleteOlderThan(oldestKept: Long) {
            calls = calls.filter { it.startedAt >= oldestKept }
        }

        override suspend fun keepLatest(maxRows: Int) {
            calls = latestFirst().take(maxRows)
        }

        private fun ScreenedCall.isSameCall(other: ScreenedCall) =
            number == other.number && startedAt == other.startedAt
    }

    private companion object {
        const val NUMBER = "+573005550100"
        const val NOW = 1_800_000_000_000L
    }
}
