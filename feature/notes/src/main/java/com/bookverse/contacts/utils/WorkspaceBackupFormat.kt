package com.bookverse.contacts.utils

import com.bookverse.contacts.data.notes.Note
import com.bookverse.contacts.data.notes.ReminderData
import com.bookverse.contacts.data.notes.ReminderRepeat
import com.bookverse.contacts.data.notes.ReminderType
import com.bookverse.contacts.data.notes.WorkspaceBlock
import com.bookverse.contacts.data.notes.WorkspaceBlockType
import com.bookverse.contacts.data.notes.htmlToPlainText
import org.json.JSONArray
import org.json.JSONObject

internal const val NOTES_BACKUP_WORKSPACES_ENTRY = "workspaces.json"
internal const val NOTES_BACKUP_AUDIO_DIRECTORY = "audio/"
private const val MAX_BACKUP_BLOCKS = 2_000

internal data class WorkspaceBackupNote(
    val note: Note,
    val tagIds: List<Long>,
    val blocks: List<WorkspaceBlock>,
    val reminder: ReminderData? = null,
)

internal data class WorkspaceBackupBlockRaw(
    val position: Int,
    val type: String,
    val text: String,
    val isChecked: Boolean,
    val fileName: String,
    val durationMs: Long = 0,
)

private val NOTES_BACKUP_BLOCK_TYPES = setOf(
    WorkspaceBlockType.TEXT,
    WorkspaceBlockType.TODO,
    WorkspaceBlockType.IMAGE,
)

internal fun List<WorkspaceBlock>.exportableForNotesBackup(includeMedia: Boolean = false): List<WorkspaceBlock> =
    filter { includeMedia || it.type in NOTES_BACKUP_BLOCK_TYPES }.sortedBy { it.position }

internal fun WorkspaceBlock.toBackupRaw(): WorkspaceBackupBlockRaw =
    WorkspaceBackupBlockRaw(position, type.name, text, isChecked, fileName, durationMs)

internal fun sanitizeWorkspaceBackupBlocks(
    raw: List<WorkspaceBackupBlockRaw>,
    allowMedia: Boolean = false,
): List<WorkspaceBlock> {
    var reminderSeen = false
    return raw.asSequence()
        .take(MAX_BACKUP_BLOCKS)
        .sortedBy { it.position }
        .mapNotNull { block ->
            val type = WorkspaceBlockType.entries.firstOrNull { it.name == block.type } ?: return@mapNotNull null
            when (type) {
                WorkspaceBlockType.TEXT -> WorkspaceBlock(noteId = 0, position = 0, type = type, text = block.text)
                WorkspaceBlockType.TODO -> WorkspaceBlock(
                    noteId = 0,
                    position = 0,
                    type = type,
                    text = block.text,
                    isChecked = block.isChecked,
                )
                WorkspaceBlockType.IMAGE -> block.fileName.takeIf(NotesImageStore::isValidFileName)?.let {
                    WorkspaceBlock(noteId = 0, position = 0, type = type, fileName = it)
                }
                WorkspaceBlockType.AUDIO -> block.fileName
                    .takeIf { allowMedia && WorkspaceAudioStore.isValidFileName(it) }
                    ?.let {
                        WorkspaceBlock(
                            noteId = 0,
                            position = 0,
                            type = type,
                            fileName = it,
                            durationMs = block.durationMs.coerceAtLeast(0),
                        )
                    }
                WorkspaceBlockType.REMINDER -> if (allowMedia && !reminderSeen) {
                    reminderSeen = true
                    WorkspaceBlock(noteId = 0, position = 0, type = type)
                } else {
                    null
                }
            }
        }
        .toList()
        .mapIndexed { index, block -> block.copy(position = index) }
}

internal fun reconcileWorkspaceReminder(blocks: List<WorkspaceBlock>, hasReminder: Boolean): List<WorkspaceBlock> =
    if (hasReminder) {
        blocks
    } else {
        blocks.filter { it.type != WorkspaceBlockType.REMINDER }
            .mapIndexed { index, block -> block.copy(position = index) }
    }

internal fun encodeWorkspacesBackup(items: List<WorkspaceBackupNote>, includeMedia: Boolean = false): String {
    val workspaces = JSONArray()
    items.forEach { item ->
        val blocks = JSONArray()
        item.blocks.exportableForNotesBackup(includeMedia).forEach { block ->
            blocks.put(
                JSONObject().apply {
                    put("position", block.position)
                    put("type", block.type.name)
                    put("text", block.text)
                    put("isChecked", block.isChecked)
                    put("fileName", block.fileName)
                    put("durationMs", block.durationMs)
                },
            )
        }
        workspaces.put(
            JSONObject().apply {
                put("title", item.note.title)
                put("content", item.note.content)
                put("timestamp", item.note.timestamp)
                put("createdAt", item.note.createdAt)
                put("isLocked", item.note.isLocked)
                put("isPinned", item.note.isPinned)
                item.note.folderId?.let { put("folderId", it) }
                put("tagIds", JSONArray().apply { item.tagIds.forEach { put(it) } })
                put("blocks", blocks)
                item.reminder?.takeIf { includeMedia }?.let { reminder ->
                    put(
                        "reminder",
                        JSONObject().apply {
                            put("date", reminder.date)
                            put("interval", reminder.interval)
                            put("message", reminder.message)
                            put("creationDate", reminder.creationDate)
                            put("type", reminder.type.name)
                            put("advanceNotificationMinutes", reminder.advanceNotificationMinutes)
                            put("repeatMode", reminder.repeatMode.name)
                        },
                    )
                }
            },
        )
    }
    return JSONObject().apply {
        put("type", "workspaces")
        put("version", 1)
        put("workspaces", workspaces)
    }.toString(2)
}

internal fun decodeWorkspacesBackup(json: String, allowMedia: Boolean = false): List<WorkspaceBackupNote> = try {
    val root = JSONObject(json)
    val workspaces = root.optJSONArray("workspaces") ?: JSONArray()
    (0 until workspaces.length()).mapNotNull { index ->
        val item = workspaces.optJSONObject(index) ?: return@mapNotNull null
        val blocksArray = item.optJSONArray("blocks") ?: JSONArray()
        val reminderObject = item.optJSONObject("reminder").takeIf { allowMedia }
        val sanitized = sanitizeWorkspaceBackupBlocks(
            (0 until blocksArray.length()).mapNotNull { blockIndex ->
                val block = blocksArray.optJSONObject(blockIndex) ?: return@mapNotNull null
                WorkspaceBackupBlockRaw(
                    position = block.optInt("position", blockIndex),
                    type = block.optString("type"),
                    text = block.optString("text"),
                    isChecked = block.optBoolean("isChecked", false),
                    fileName = block.optString("fileName"),
                    durationMs = block.optLong("durationMs", 0L),
                )
            },
            allowMedia,
        )
        val reminder = reminderObject
            ?.takeIf { sanitized.any { block -> block.type == WorkspaceBlockType.REMINDER } }
            ?.takeIf { it.optString("message").isNotBlank() && it.optLong("date", 0L) > 0L }
            ?.let {
                ReminderData(
                    noteId = 0,
                    date = it.optLong("date"),
                    interval = it.optInt("interval", 0).coerceAtLeast(0),
                    message = it.optString("message"),
                    creationDate = it.optLong("creationDate", System.currentTimeMillis()),
                    type = ReminderType.entries.firstOrNull { type -> type.name == it.optString("type") }
                        ?: ReminderType.SINGLE_EVENT,
                    advanceNotificationMinutes = it.optInt("advanceNotificationMinutes", 0).coerceAtLeast(0),
                    repeatMode = ReminderRepeat.entries.firstOrNull { mode -> mode.name == it.optString("repeatMode") }
                        ?: ReminderRepeat.NONE,
                )
            }
        val blocks = reconcileWorkspaceReminder(sanitized, reminder != null)
        if (blocks.isEmpty()) return@mapNotNull null
        val tagIdsArray = item.optJSONArray("tagIds") ?: JSONArray()
        val now = System.currentTimeMillis()
        val timestamp = item.optLong("timestamp", now).takeIf { it > 0L } ?: now
        WorkspaceBackupNote(
            note = Note(
                id = 0,
                title = item.optString("title"),
                content = item.optString("content"),
                timestamp = timestamp,
                isWorkspace = true,
                isReminder = reminder != null,
                folderId = if (item.has("folderId")) item.optLong("folderId") else null,
                isLocked = item.optBoolean("isLocked", false),
                isPinned = item.optBoolean("isPinned", false),
                createdAt = item.optLong("createdAt", timestamp),
                updatedAt = timestamp,
            ),
            tagIds = (0 until tagIdsArray.length()).map { tagIdsArray.optLong(it, -1L) }.filter { it > 0L },
            blocks = blocks,
            reminder = reminder,
        )
    }
} catch (_: Exception) {
    emptyList()
}

fun buildWorkspaceShareText(title: String, blocks: List<WorkspaceBlock>): String {
    val lines = blocks.sortedBy { it.position }.mapNotNull { block ->
        when (block.type) {
            WorkspaceBlockType.TEXT -> htmlToPlainText(block.text).trim().takeIf { it.isNotEmpty() }
            WorkspaceBlockType.TODO -> "${if (block.isChecked) "[x]" else "[ ]"} ${block.text.trim()}"
            else -> null
        }
    }
    val body = lines.joinToString("\n")
    val heading = title.trim()
    return when {
        heading.isEmpty() || lines.firstOrNull() == heading -> body
        body.isEmpty() -> heading
        else -> "$heading\n\n$body"
    }
}
