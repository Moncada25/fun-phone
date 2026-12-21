package com.bookverse.contacts.ui.screens.history

import com.bookverse.contacts.data.calls.CallNote
import com.bookverse.contacts.data.calls.CallNoteDao
import com.bookverse.contacts.domain.call.CallNoteKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

interface CallNotesSource {
    fun observe(): Flow<Map<CallNoteKey, String>>

    suspend fun save(key: CallNoteKey, text: String, now: Long)

    suspend fun delete(key: CallNoteKey)
}

class RoomCallNotesSource(private val dao: CallNoteDao) : CallNotesSource {
    override fun observe(): Flow<Map<CallNoteKey, String>> = dao.observeAll().map { notes ->
        notes.associate { CallNoteKey(it.normalizedNumber, it.callDate) to it.text }
    }

    override suspend fun save(key: CallNoteKey, text: String, now: Long) {
        val existing = dao.getForCall(key.number, key.callDate)
        dao.upsert(
            CallNote(
                id = existing?.id ?: 0,
                normalizedNumber = key.number,
                callDate = key.callDate,
                text = text,
                createdAt = existing?.createdAt ?: now,
                updatedAt = now,
            ),
        )
    }

    override suspend fun delete(key: CallNoteKey) = dao.delete(key.number, key.callDate)
}
