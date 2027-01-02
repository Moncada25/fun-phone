package com.bookverse.contacts.ui.screens.history

import com.bookverse.contacts.data.model.Contact
import com.bookverse.contacts.data.model.RecentOperation
import com.bookverse.contacts.data.model.RecentType
import com.bookverse.contacts.domain.call.CallScreeningVerdict
import kotlinx.coroutines.flow.Flow

data class CallLogEntry(
    val id: Long,
    val number: String?,
    val date: Long,
    val duration: Long,
    val type: RecentType,
    val systemReason: CallScreeningVerdict? = null,
    val simLabel: String? = null,
)

interface CallLogSource {
    fun canRead(): Boolean

    suspend fun page(limit: Int, olderThan: Long?): List<CallLogEntry>

    suspend fun delete(ids: List<Long>)
}

interface LocalHistorySource {
    fun observe(limit: Int): Flow<List<RecentOperation>>

    suspend fun add(operation: RecentOperation)

    suspend fun delete(ids: List<Long>)
}

interface ScreeningReasonSource {
    suspend fun records(): List<ScreenedCallRecord>

    suspend fun delete(ids: Collection<Long>)
}

interface AllowedNumbersSource {
    val numbers: Flow<List<String>>

    suspend fun add(number: String): Boolean

    suspend fun remove(number: String)
}

interface HistoryContactNames {
    val changes: Flow<Unit>

    suspend fun resolve(numbers: Collection<String>): Map<String, Contact>

    fun unknownName(): String
}
