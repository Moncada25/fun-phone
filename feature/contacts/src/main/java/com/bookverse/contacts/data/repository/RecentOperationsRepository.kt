package com.bookverse.contacts.data.repository

import android.content.Context
import com.bookverse.contacts.data.db.AppDatabase
import com.bookverse.contacts.data.model.RecentOperation
import kotlinx.coroutines.flow.Flow

class RecentOperationsRepository(context: Context) {

    private val database by lazy { AppDatabase.getInstance(context) }
    private val recentOperationDao get() = database.recentOperationDao()

    fun getLocalOperations(): Flow<List<RecentOperation>> = recentOperationDao.getLocalOperations()

    fun observeLatestOperations(limit: Int): Flow<List<RecentOperation>> =
        recentOperationDao.observeLatestOperations(limit)

    suspend fun addRecentOperation(operation: RecentOperation) =
        recentOperationDao.insertOperation(operation)

    suspend fun deleteRecentOperations(contactIds: List<Long>) =
        contactIds.chunked(QUERY_CHUNK_SIZE).forEach { recentOperationDao.deleteOperationsForContact(it) }

    suspend fun deleteRecentOperationsByIds(operationIds: List<Long>) =
        operationIds.chunked(QUERY_CHUNK_SIZE).forEach { recentOperationDao.deleteOperationsByIds(it) }

    suspend fun updateRecentOperation(operation: RecentOperation) =
        recentOperationDao.updateOperation(operation)

    private companion object {
        const val QUERY_CHUNK_SIZE = 500
    }
}
