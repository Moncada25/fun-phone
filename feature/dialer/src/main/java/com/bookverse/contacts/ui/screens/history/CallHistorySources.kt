package com.bookverse.contacts.ui.screens.history

import com.bookverse.contacts.data.model.Contact
import com.bookverse.contacts.data.model.RecentOperation
import com.bookverse.contacts.data.model.RecentType
import kotlinx.coroutines.flow.Flow

data class CallLogEntry(
    val id: Long,
    val number: String?,
    val date: Long,
    val duration: Long,
    val type: RecentType,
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

interface HistoryContactNames {
    val changes: Flow<Unit>

    suspend fun resolve(numbers: Collection<String>): Map<String, Contact>

    fun unknownName(): String
}
