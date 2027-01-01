package com.bookverse.contacts.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.bookverse.contacts.data.model.ScreenedCall

@Dao
interface ScreenedCallDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrReplace(call: ScreenedCall)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIfAbsent(call: ScreenedCall)

    @Query("SELECT * FROM screened_calls ORDER BY startedAt DESC, id DESC")
    suspend fun latestFirst(): List<ScreenedCall>

    @Query("DELETE FROM screened_calls WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<Long>)

    @Query("DELETE FROM screened_calls WHERE startedAt < :oldestKept")
    suspend fun deleteOlderThan(oldestKept: Long)

    @Query(
        """
        DELETE FROM screened_calls WHERE id NOT IN (
            SELECT id FROM screened_calls ORDER BY startedAt DESC, id DESC LIMIT :maxRows
        )
        """,
    )
    suspend fun keepLatest(maxRows: Int)
}
