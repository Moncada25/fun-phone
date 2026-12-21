package com.bookverse.contacts.data.calls

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CallNoteDao {
    @Query("SELECT * FROM call_notes WHERE normalizedNumber = :normalizedNumber ORDER BY callDate DESC")
    fun observeForNumber(normalizedNumber: String): Flow<List<CallNote>>

    @Query("SELECT * FROM call_notes WHERE normalizedNumber = :normalizedNumber AND callDate = :callDate LIMIT 1")
    fun observeForCall(normalizedNumber: String, callDate: Long): Flow<CallNote?>

    @Query("SELECT * FROM call_notes ORDER BY callDate DESC")
    fun observeAll(): Flow<List<CallNote>>

    @Query("SELECT * FROM call_notes ORDER BY callDate DESC")
    suspend fun getAll(): List<CallNote>

    @Query("SELECT * FROM call_notes WHERE normalizedNumber = :normalizedNumber AND callDate = :callDate LIMIT 1")
    suspend fun getForCall(normalizedNumber: String, callDate: Long): CallNote?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(note: CallNote): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertMissing(notes: List<CallNote>): List<Long>

    @Query("DELETE FROM call_notes WHERE normalizedNumber = :normalizedNumber AND callDate = :callDate")
    suspend fun delete(normalizedNumber: String, callDate: Long)
}
