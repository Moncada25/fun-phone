package com.bookverse.contacts.data.db

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.bookverse.contacts.data.model.ScreenedCall
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ScreenedCallDaoTest {
    private val database = Room.inMemoryDatabaseBuilder(
        InstrumentationRegistry.getInstrumentation().targetContext,
        AppDatabase::class.java,
    ).build()
    private val dao = database.screenedCallDao()

    @After
    fun close() = database.close()

    @Test
    fun theSameCallKeepsOneRow() = runBlocking {
        dao.insertIfAbsent(call(startedAt = 1_000L, reason = "silenced"))
        dao.insertIfAbsent(call(startedAt = 1_000L, reason = "late"))
        assertEquals(listOf("silenced"), reasons())

        dao.insertOrReplace(call(startedAt = 1_000L, reason = "blocked"))
        assertEquals(listOf("blocked"), reasons())
    }

    @Test
    fun callsOlderThanTheLimitAreDeleted() = runBlocking {
        dao.insertOrReplace(call(startedAt = 999L, reason = "old"))
        dao.insertOrReplace(call(startedAt = 1_000L, reason = "kept"))

        dao.deleteOlderThan(1_000L)

        assertEquals(listOf("kept"), reasons())
    }

    @Test
    fun onlyTheNewestCallsAreKept() = runBlocking {
        listOf(3_000L, 1_000L, 2_000L).forEach { dao.insertOrReplace(call(startedAt = it, reason = "at $it")) }

        dao.keepLatest(2)

        assertEquals(listOf("at 3000", "at 2000"), reasons())
    }

    @Test
    fun onlyTheChosenCallsAreDeleted() = runBlocking {
        listOf(1_000L, 2_000L).forEach { dao.insertOrReplace(call(startedAt = it, reason = "at $it")) }

        dao.deleteByIds(listOf(dao.latestFirst().first().id))

        assertEquals(listOf("at 1000"), reasons())
    }

    private suspend fun reasons() = dao.latestFirst().map(ScreenedCall::reason)

    private fun call(startedAt: Long, reason: String) =
        ScreenedCall(number = "+15550100", startedAt = startedAt, reason = reason)
}
