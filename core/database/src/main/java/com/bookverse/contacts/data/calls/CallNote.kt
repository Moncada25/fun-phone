package com.bookverse.contacts.data.calls

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "call_notes",
    indices = [
        Index(value = ["normalizedNumber"]),
        Index(value = ["normalizedNumber", "callDate"], unique = true),
    ],
)
data class CallNote(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val normalizedNumber: String,
    val callDate: Long,
    val text: String,
    val createdAt: Long,
    val updatedAt: Long,
)
