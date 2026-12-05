package com.bookverse.contacts.ui.viewmodel

import com.bookverse.contacts.data.notes.Note
import com.bookverse.contacts.data.notes.ReminderData
import com.bookverse.contacts.data.notes.ReminderRepeat
import com.bookverse.contacts.data.notes.ReminderType
import com.bookverse.contacts.data.notes.WorkspaceBlock
import com.bookverse.contacts.data.notes.WorkspaceBlockType
import com.bookverse.contacts.data.notes.WorkspaceBlockUi
import com.bookverse.contacts.data.notes.deriveWorkspacePlainContent
import com.bookverse.contacts.data.notes.deriveWorkspaceTitle
import com.bookverse.contacts.data.notes.hasContent
import com.bookverse.contacts.data.notes.toEntities

data class WorkspaceSavePlan(
    val note: Note,
    val blocks: List<WorkspaceBlock>,
    val reminder: ReminderData?,
    val imageFileNames: List<String>,
    val audioFilesToDelete: List<String>,
)

fun buildWorkspaceSavePlan(
    original: Note?,
    originalBlocks: List<WorkspaceBlock>,
    blocks: List<WorkspaceBlockUi>,
    reminder: ReminderData?,
    folderId: Long?,
    now: Long,
): WorkspaceSavePlan? {
    val hasReminderBlock = blocks.any { it.type == WorkspaceBlockType.REMINDER }
    val effectiveReminder = reminder.takeIf { hasReminderBlock }
    val effectiveBlocks = if (effectiveReminder == null) {
        blocks.filterNot { it.type == WorkspaceBlockType.REMINDER }
    } else {
        blocks
    }
    if (!effectiveBlocks.hasContent()) return null
    val noteId = original?.id ?: 0L
    val entities = effectiveBlocks.toEntities(noteId)
    val note = (original ?: Note(createdAt = now)).copy(
        title = deriveWorkspaceTitle(effectiveBlocks),
        content = deriveWorkspacePlainContent(effectiveBlocks),
        timestamp = now,
        createdAt = original?.createdAt?.takeIf { it > 0L } ?: now,
        updatedAt = now,
        folderId = folderId,
        isWorkspace = true,
        isReminder = effectiveReminder != null,
        isChecklist = false,
        isRecording = false,
    )
    val keptAudio = entities.filter { it.type == WorkspaceBlockType.AUDIO }.map { it.fileName }.toSet()
    return WorkspaceSavePlan(
        note = note,
        blocks = entities,
        reminder = effectiveReminder?.copy(id = 0, noteId = noteId),
        imageFileNames = entities.filter { it.type == WorkspaceBlockType.IMAGE }.map { it.fileName },
        audioFilesToDelete = originalBlocks
            .filter { it.type == WorkspaceBlockType.AUDIO && it.fileName !in keptAudio }
            .map { it.fileName },
    )
}

data class WorkspaceDraft(
    val blocks: List<WorkspaceBlockUi>,
    val reminder: ReminderData?,
    val folderId: Long?,
)

private const val MAX_DRAFT_BLOCKS = 10_000

fun encodeWorkspaceDraft(
    blocks: List<WorkspaceBlockUi>,
    reminder: ReminderData?,
    folderId: Long?,
): Map<String, String> = buildMap {
    put("count", blocks.size.toString())
    blocks.forEachIndexed { index, block ->
        put("$index.key", block.key.toString())
        put("$index.type", block.type.name)
        put("$index.text", block.text)
        put("$index.checked", block.isChecked.toString())
        put("$index.file", block.fileName)
        put("$index.duration", block.durationMs.toString())
    }
    folderId?.let { put("folder", it.toString()) }
    reminder?.let {
        put("reminder.date", it.date.toString())
        put("reminder.interval", it.interval.toString())
        put("reminder.message", it.message)
        put("reminder.created", it.creationDate.toString())
        put("reminder.type", it.type.name)
        put("reminder.advance", it.advanceNotificationMinutes.toString())
        put("reminder.repeat", it.repeatMode.name)
    }
}

fun decodeWorkspaceDraft(fields: Map<String, String>): WorkspaceDraft? {
    val count = fields["count"]?.toIntOrNull()?.takeIf { it in 0..MAX_DRAFT_BLOCKS } ?: return null
    val blocks = (0 until count).map { index ->
        val key = fields["$index.key"]?.toLongOrNull() ?: return null
        val type = WorkspaceBlockType.entries.firstOrNull { it.name == fields["$index.type"] } ?: return null
        WorkspaceBlockUi(
            key = key,
            type = type,
            text = fields["$index.text"].orEmpty(),
            isChecked = fields["$index.checked"].toBoolean(),
            fileName = fields["$index.file"].orEmpty(),
            durationMs = fields["$index.duration"]?.toLongOrNull() ?: 0L,
        )
    }
    val reminder = fields["reminder.date"]?.toLongOrNull()?.let { date ->
        ReminderData(
            noteId = 0,
            date = date,
            interval = fields["reminder.interval"]?.toIntOrNull() ?: 0,
            message = fields["reminder.message"].orEmpty(),
            creationDate = fields["reminder.created"]?.toLongOrNull() ?: date,
            type = ReminderType.entries.firstOrNull { it.name == fields["reminder.type"] }
                ?: ReminderType.SINGLE_EVENT,
            advanceNotificationMinutes = fields["reminder.advance"]?.toIntOrNull() ?: 0,
            repeatMode = ReminderRepeat.entries.firstOrNull { it.name == fields["reminder.repeat"] }
                ?: ReminderRepeat.NONE,
        )
    }
    return WorkspaceDraft(blocks, reminder, fields["folder"]?.toLongOrNull())
}
