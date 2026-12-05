package com.bookverse.contacts.data.notes

import androidx.compose.runtime.Immutable
import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

enum class WorkspaceBlockType {
    TEXT,
    TODO,
    IMAGE,
    AUDIO,
    REMINDER,
}

@Immutable
@Entity(
    tableName = "workspace_blocks",
    foreignKeys = [
        ForeignKey(
            entity = Note::class,
            parentColumns = ["id"],
            childColumns = ["noteId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["noteId"])],
)
data class WorkspaceBlock(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val noteId: Long,
    val position: Int,
    val type: WorkspaceBlockType,
    @ColumnInfo(defaultValue = "") val text: String = "",
    @ColumnInfo(defaultValue = "0") val isChecked: Boolean = false,
    @ColumnInfo(defaultValue = "") val fileName: String = "",
    @ColumnInfo(defaultValue = "0") val durationMs: Long = 0,
)
