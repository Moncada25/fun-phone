package com.bookverse.contacts.data.repository

import com.bookverse.contacts.data.db.ScreenedCallDao
import com.bookverse.contacts.data.model.ScreenedCall
import com.bookverse.contacts.domain.call.CallScreeningVerdict
import java.util.concurrent.TimeUnit

interface ScreenedCallStore {
    suspend fun save(number: String, startedAtMillis: Long, verdict: CallScreeningVerdict)

    suspend fun prune()
}

class ScreenedCallsRepository(
    private val now: () -> Long = System::currentTimeMillis,
    openDao: () -> ScreenedCallDao,
) : ScreenedCallStore {
    private val dao by lazy(openDao)

    override suspend fun save(number: String, startedAtMillis: Long, verdict: CallScreeningVerdict) {
        val reason = verdict.storedReason ?: return
        val call = ScreenedCall(number = number, startedAt = startedAtMillis, reason = reason)
        if (verdict.blocksCall) dao.insertOrReplace(call) else dao.insertIfAbsent(call)
        prune()
    }

    suspend fun latestFirst(): List<ScreenedCall> = dao.latestFirst()

    suspend fun delete(ids: Collection<Long>) = dao.deleteByIds(ids.toList())

    override suspend fun prune() {
        dao.deleteOlderThan(now() - RETENTION_MILLIS)
        dao.keepLatest(MAX_CALLS)
    }

    companion object {
        const val MAX_CALLS = 500
        const val RETENTION_DAYS = 90L
        private val RETENTION_MILLIS = TimeUnit.DAYS.toMillis(RETENTION_DAYS)
    }
}
