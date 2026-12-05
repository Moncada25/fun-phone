package com.bookverse.contacts.data.notes

import androidx.compose.runtime.Immutable
import com.mohamedrejeb.ksoup.entities.KsoupEntities

@Immutable
data class WorkspaceBlockUi(
    val key: Long,
    val type: WorkspaceBlockType,
    val text: String = "",
    val isChecked: Boolean = false,
    val fileName: String = "",
    val durationMs: Long = 0,
)

const val WORKSPACE_TITLE_MAX_LENGTH = 30

private val LINE_BREAK_TAGS = Regex("(?i)<br\\s*/?>|</(p|div|li|h[1-6]|ul|ol|blockquote)>")
private val ANY_TAG = Regex("<[^>]*>")

fun htmlToPlainText(html: String): String {
    if (html.isEmpty()) return ""
    val decoded = KsoupEntities.decodeHtml(html.replace(LINE_BREAK_TAGS, "\n").replace(ANY_TAG, ""))
        .replace('\u00A0', ' ')
    return decoded.lines().map { it.trim() }.filter { it.isNotEmpty() }.joinToString("\n")
}

fun WorkspaceBlockUi.plainText(): String = when (type) {
    WorkspaceBlockType.TEXT -> htmlToPlainText(text)
    WorkspaceBlockType.TODO -> text.trim()
    else -> ""
}

private fun WorkspaceBlockUi.isBlankText(): Boolean =
    type == WorkspaceBlockType.TEXT && plainText().isEmpty()

fun List<WorkspaceBlockUi>.hasReminder(): Boolean = any { it.type == WorkspaceBlockType.REMINDER }

fun List<WorkspaceBlockUi>.hasContent(): Boolean = any { block ->
    when (block.type) {
        WorkspaceBlockType.TEXT, WorkspaceBlockType.TODO -> block.plainText().isNotEmpty()
        else -> true
    }
}

fun List<WorkspaceBlockUi>.normalized(newKey: () -> Long): List<WorkspaceBlockUi> {
    val result = ArrayList<WorkspaceBlockUi>(size + 1)
    var reminderSeen = false
    for (block in this) {
        if (block.type == WorkspaceBlockType.REMINDER) {
            if (reminderSeen) continue
            reminderSeen = true
        }
        val previous = result.lastOrNull()
        if (block.type == WorkspaceBlockType.TEXT && previous?.type == WorkspaceBlockType.TEXT) {
            result[result.lastIndex] = previous.copy(text = previous.text + block.text)
        } else {
            result += block
        }
    }
    if (result.lastOrNull()?.type != WorkspaceBlockType.TEXT) {
        result += WorkspaceBlockUi(key = newKey(), type = WorkspaceBlockType.TEXT)
    }
    return result
}

fun List<WorkspaceBlockUi>.insertAfter(
    focusedKey: Long?,
    block: WorkspaceBlockUi,
    newKey: () -> Long,
): List<WorkspaceBlockUi> {
    if (block.type == WorkspaceBlockType.REMINDER && hasReminder()) return this
    val focusedIndex = indexOfFirst { it.key == focusedKey }
    val insertIndex = when {
        focusedIndex >= 0 -> focusedIndex + 1
        lastOrNull()?.isBlankText() == true -> lastIndex
        else -> size
    }
    return toMutableList().apply { add(insertIndex, block) }.normalized(newKey)
}

fun List<WorkspaceBlockUi>.removeBlock(key: Long, newKey: () -> Long): List<WorkspaceBlockUi> {
    if (none { it.key == key }) return this
    return filterNot { it.key == key }.normalized(newKey)
}

fun List<WorkspaceBlockUi>.restoreBlock(
    block: WorkspaceBlockUi,
    index: Int,
    newKey: () -> Long,
): List<WorkspaceBlockUi> {
    if (any { it.key == block.key }) return this
    if (block.type == WorkspaceBlockType.REMINDER && hasReminder()) return this
    return toMutableList().apply { add(index.coerceIn(0, size), block) }.normalized(newKey)
}

fun List<WorkspaceBlockUi>.moveBlock(
    fromIndex: Int,
    toIndex: Int,
    newKey: () -> Long,
): List<WorkspaceBlockUi> {
    if (fromIndex !in indices || toIndex !in indices || fromIndex == toIndex) return this
    return toMutableList().apply { add(toIndex, removeAt(fromIndex)) }.normalized(newKey)
}

fun List<WorkspaceBlockUi>.toEntities(noteId: Long): List<WorkspaceBlock> =
    filter { block ->
        when (block.type) {
            WorkspaceBlockType.TEXT, WorkspaceBlockType.TODO -> block.plainText().isNotEmpty()
            WorkspaceBlockType.IMAGE, WorkspaceBlockType.AUDIO -> block.fileName.isNotEmpty()
            WorkspaceBlockType.REMINDER -> true
        }
    }.mapIndexed { index, block ->
        WorkspaceBlock(
            noteId = noteId,
            position = index,
            type = block.type,
            text = if (block.type == WorkspaceBlockType.TODO) block.text.trim() else block.text,
            isChecked = block.isChecked,
            fileName = block.fileName,
            durationMs = block.durationMs,
        )
    }

fun List<WorkspaceBlock>.toUi(newKey: () -> Long): List<WorkspaceBlockUi> =
    sortedBy { it.position }.map { block ->
        WorkspaceBlockUi(
            key = if (block.id > 0) block.id else newKey(),
            type = block.type,
            text = block.text,
            isChecked = block.isChecked,
            fileName = block.fileName,
            durationMs = block.durationMs,
        )
    }.normalized(newKey)

fun deriveWorkspaceTitle(blocks: List<WorkspaceBlockUi>): String =
    blocks.firstNotNullOfOrNull { block ->
        block.plainText().lineSequence().firstOrNull { it.isNotBlank() }
    }?.trim()?.take(WORKSPACE_TITLE_MAX_LENGTH).orEmpty()

fun deriveWorkspacePlainContent(blocks: List<WorkspaceBlockUi>): String =
    blocks.map { it.plainText() }.filter { it.isNotEmpty() }.joinToString("\n")

fun todoProgress(blocks: List<WorkspaceBlock>): Pair<Int, Int>? {
    val todos = blocks.filter { it.type == WorkspaceBlockType.TODO }
    if (todos.isEmpty()) return null
    return todos.count { it.isChecked } to todos.size
}
