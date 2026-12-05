package com.bookverse.contacts.utils

import com.bookverse.contacts.data.notes.WorkspaceBlock
import com.bookverse.contacts.data.notes.WorkspaceBlockType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WorkspaceBackupFormatTest {
    private val image = "a1b2c3d4-0000-4000-8000-000000000001.jpg"

    private fun raw(position: Int, type: String, text: String = "", checked: Boolean = false, file: String = "") =
        WorkspaceBackupBlockRaw(position, type, text, checked, file)

    @Test
    fun roundTrip_preservesTextTodoAndImageBlocksInOrder() {
        val blocks = listOf(
            WorkspaceBlock(noteId = 1, position = 0, type = WorkspaceBlockType.TEXT, text = "<p>Hello</p>"),
            WorkspaceBlock(noteId = 1, position = 1, type = WorkspaceBlockType.TODO, text = "Milk", isChecked = true),
            WorkspaceBlock(noteId = 1, position = 2, type = WorkspaceBlockType.IMAGE, fileName = image),
        )

        val restored = sanitizeWorkspaceBackupBlocks(blocks.exportableForNotesBackup().map { it.toBackupRaw() })

        assertEquals(
            blocks.map { listOf(it.position, it.type, it.text, it.isChecked, it.fileName) },
            restored.map { listOf(it.position, it.type, it.text, it.isChecked, it.fileName) },
        )
        assertTrue(restored.all { it.id == 0L && it.noteId == 0L })
    }

    @Test
    fun export_omitsAudioAndReminderBlocks() {
        val blocks = listOf(
            WorkspaceBlock(noteId = 1, position = 0, type = WorkspaceBlockType.AUDIO, fileName = "ws_a.m4a"),
            WorkspaceBlock(noteId = 1, position = 1, type = WorkspaceBlockType.TEXT, text = "<p>A</p>"),
            WorkspaceBlock(noteId = 1, position = 2, type = WorkspaceBlockType.REMINDER),
        )

        assertEquals(listOf(WorkspaceBlockType.TEXT), blocks.exportableForNotesBackup().map { it.type })
    }

    @Test
    fun sanitize_unknownAudioAndReminderTypes_areSkipped() {
        val restored = sanitizeWorkspaceBackupBlocks(
            listOf(
                raw(0, "TABLE", "x"),
                raw(1, "AUDIO", file = "ws_a.m4a"),
                raw(2, "REMINDER"),
                raw(3, "TEXT", "<p>Keep</p>"),
            ),
        )

        assertEquals(listOf("<p>Keep</p>"), restored.map { it.text })
        assertEquals(listOf(0), restored.map { it.position })
    }

    @Test
    fun sanitize_invalidImageFileName_isSkipped() {
        val restored = sanitizeWorkspaceBackupBlocks(
            listOf(raw(0, "IMAGE", file = "../../databases/app.db"), raw(1, "IMAGE", file = image)),
        )

        assertEquals(listOf(image), restored.map { it.fileName })
    }

    @Test
    fun sanitize_duplicatePositions_renumbersFromZero() {
        val restored = sanitizeWorkspaceBackupBlocks(
            listOf(raw(5, "TODO", "b"), raw(5, "TODO", "c"), raw(-3, "TODO", "a")),
        )

        assertEquals(listOf("a", "b", "c"), restored.map { it.text })
        assertEquals(listOf(0, 1, 2), restored.map { it.position })
    }

    @Test
    fun shareText_rendersTodosWithCheckboxMarkers() {
        val text = buildWorkspaceShareText(
            title = "Trip",
            blocks = listOf(
                WorkspaceBlock(noteId = 1, position = 0, type = WorkspaceBlockType.TEXT, text = "<p>Pack <b>light</b></p>"),
                WorkspaceBlock(noteId = 1, position = 1, type = WorkspaceBlockType.TODO, text = "Passport", isChecked = true),
                WorkspaceBlock(noteId = 1, position = 2, type = WorkspaceBlockType.TODO, text = "Tickets"),
                WorkspaceBlock(noteId = 1, position = 3, type = WorkspaceBlockType.AUDIO, fileName = "ws_a.m4a"),
                WorkspaceBlock(noteId = 1, position = 4, type = WorkspaceBlockType.TEXT, text = "<p></p>"),
            ),
        )

        assertEquals("Trip\n\nPack light\n[x] Passport\n[ ] Tickets", text)
    }

    @Test
    fun shareText_titleEqualToFirstLine_isNotRepeated() {
        val text = buildWorkspaceShareText(
            title = "Pack light",
            blocks = listOf(
                WorkspaceBlock(noteId = 1, position = 0, type = WorkspaceBlockType.TEXT, text = "<p>Pack light</p>"),
            ),
        )

        assertEquals("Pack light", text)
    }

    @Test
    fun exportWithMedia_keepsAudioAndReminderBlocks() {
        val blocks = listOf(
            WorkspaceBlock(noteId = 1, position = 0, type = WorkspaceBlockType.AUDIO, fileName = "ws_a.m4a", durationMs = 900),
            WorkspaceBlock(noteId = 1, position = 1, type = WorkspaceBlockType.REMINDER),
        )

        val restored = sanitizeWorkspaceBackupBlocks(
            blocks.exportableForNotesBackup(includeMedia = true).map { it.toBackupRaw() },
            allowMedia = true,
        )

        assertEquals(listOf(WorkspaceBlockType.AUDIO, WorkspaceBlockType.REMINDER), restored.map { it.type })
        assertEquals("ws_a.m4a", restored.first().fileName)
        assertEquals(900L, restored.first().durationMs)
    }

    @Test
    fun sanitizeWithMedia_invalidAudioNameAndExtraReminders_areSkipped() {
        val restored = sanitizeWorkspaceBackupBlocks(
            listOf(
                raw(0, "AUDIO", file = "../shared_prefs/x.m4a"),
                raw(1, "REMINDER"),
                raw(2, "REMINDER"),
                raw(3, "AUDIO", file = "recording_1.m4a"),
            ),
            allowMedia = true,
        )

        assertEquals(listOf(WorkspaceBlockType.REMINDER), restored.map { it.type })
    }

    @Test
    fun reconcileReminder_dropsBlockWithoutDataAndDataWithoutBlock() {
        val reminderBlock = WorkspaceBlock(noteId = 0, position = 0, type = WorkspaceBlockType.REMINDER)
        val text = WorkspaceBlock(noteId = 0, position = 1, type = WorkspaceBlockType.TEXT, text = "a")

        assertEquals(listOf(WorkspaceBlockType.TEXT), reconcileWorkspaceReminder(listOf(reminderBlock, text), false).map { it.type })
        assertEquals(listOf(0), reconcileWorkspaceReminder(listOf(reminderBlock, text), false).map { it.position })
        assertEquals(2, reconcileWorkspaceReminder(listOf(reminderBlock, text), true).size)
    }
}
