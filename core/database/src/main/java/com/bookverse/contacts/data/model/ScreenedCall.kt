package com.bookverse.contacts.data.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "screened_calls",
    indices = [
        Index(value = ["number", "startedAt"], unique = true),
        Index(value = ["startedAt"]),
    ],
)
data class ScreenedCall(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val number: String,
    val startedAt: Long,
    val reason: String,
)
