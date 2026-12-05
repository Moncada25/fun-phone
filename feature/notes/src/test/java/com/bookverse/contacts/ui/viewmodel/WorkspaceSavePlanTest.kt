package com.bookverse.contacts.ui.viewmodel

import com.bookverse.contacts.data.notes.Note
import com.bookverse.contacts.data.notes.ReminderData
import com.bookverse.contacts.data.notes.ReminderRepeat
import com.bookverse.contacts.data.notes.ReminderType
import com.bookverse.contacts.data.notes.WorkspaceBlock
import com.bookverse.contacts.data.notes.WorkspaceBlockType
import com.bookverse.contacts.data.notes.WorkspaceBlockUi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WorkspaceSavePlanTest {
    private fun text(key: Long, html: String) =
        WorkspaceBlockUi(key = key, type = WorkspaceBlockType.TEXT, text = html)

    private fun image(key: Long, fileName: String) =
        WorkspaceBlockUi(key = key, type = WorkspaceBlockType.IMAGE, fileName = fileName)

    private fun audio(key: Long, fileName: String) =
        WorkspaceBlockUi(key = key, type = WorkspaceBlockType.AUDIO, fileName = fileName, durationMs = 1000)

    private val reminderBlock = WorkspaceBlockUi(key = 50, type = WorkspaceBlockType.REMINDER)

    private val reminder = ReminderData(
        noteId = 0,
        date = 9_000L,
        interval = 0,
        message = "call mom",
        creationDate = 100L,
        type = ReminderType.SINGLE_EVENT,
        advanceNotificationMinutes = 10,
        repeatMode = ReminderRepeat.WEEKLY,
    )

    private fun plan(
        blocks: List<WorkspaceBlockUi>,
        original: Note? = null,
        originalBlocks: List<WorkspaceBlock> = emptyList(),
        reminder: ReminderData? = null,
        folderId: Long? = null,
    ) = buildWorkspaceSavePlan(original, originalBlocks, blocks, reminder, folderId, now = 5_000L)

    @Test
    fun emptyDocument_returnsNull() {
        assertNull(plan(listOf(text(1, "<p><br></p>"))))
    }

    @Test
    fun setsWorkspaceFlagAndDerivedTitle() {
        val result = plan(listOf(text(1, "<p>Hola mundo</p>")), folderId = 4)!!
        assertTrue(result.note.isWorkspace)
        assertFalse(result.note.isChecklist)
        assertFalse(result.note.isRecording)
        assertEquals("Hola mundo", result.note.title)
        assertEquals("Hola mundo", result.note.content)
        assertEquals(4L, result.note.folderId)
        assertEquals(5_000L, result.note.timestamp)
        assertEquals(5_000L, result.note.createdAt)
        assertEquals(5_000L, result.note.updatedAt)
    }

    @Test
    fun reminderPresent_setsIsReminderTrue() {
        val result = plan(listOf(text(1, "<p>x</p>"), reminderBlock), reminder = reminder)!!
        assertTrue(result.note.isReminder)
        assertNotNull(result.reminder)
        assertEquals("call mom", result.reminder!!.message)
    }

    @Test
    fun reminderDataWithoutBlock_isDropped() {
        val result = plan(listOf(text(1, "<p>x</p>")), reminder = reminder)!!
        assertFalse(result.note.isReminder)
        assertNull(result.reminder)
    }

    @Test
    fun reminderBlockWithoutData_isDropped() {
        val result = plan(listOf(text(1, "<p>x</p>"), reminderBlock))!!
        assertFalse(result.note.isReminder)
        assertTrue(result.blocks.none { it.type == WorkspaceBlockType.REMINDER })
    }

    @Test
    fun removedAudioBlock_isListedForDeletion() {
        val original = Note(id = 3, isWorkspace = true, createdAt = 1L)
        val originalBlocks = listOf(
            WorkspaceBlock(id = 1, noteId = 3, position = 0, type = WorkspaceBlockType.AUDIO, fileName = "a.m4a"),
            WorkspaceBlock(id = 2, noteId = 3, position = 1, type = WorkspaceBlockType.AUDIO, fileName = "b.m4a"),
        )
        val result = plan(listOf(audio(2, "b.m4a")), original, originalBlocks)!!
        assertEquals(listOf("a.m4a"), result.audioFilesToDelete)
    }

    @Test
    fun imageFileNames_matchImageBlocksInOrder() {
        val result = plan(listOf(image(1, "b.jpg"), text(2, "<p>x</p>"), image(3, "a.jpg")))!!
        assertEquals(listOf("b.jpg", "a.jpg"), result.imageFileNames)
    }

    @Test
    fun preservesIdentityOfExistingNote() {
        val original = Note(
            id = 3, isWorkspace = true, createdAt = 77L, isPinned = true, isLocked = true, folderId = 2,
        )
        val result = plan(listOf(text(1, "<p>x</p>")), original, folderId = 2)!!
        assertEquals(3L, result.note.id)
        assertEquals(77L, result.note.createdAt)
        assertTrue(result.note.isPinned)
        assertTrue(result.note.isLocked)
        assertEquals(5_000L, result.note.updatedAt)
    }

    @Test
    fun draft_roundTripsBlocksAndReminder() {
        val blocks = listOf(
            text(-1, "<p>a=b&c</p>"),
            WorkspaceBlockUi(key = 9, type = WorkspaceBlockType.TODO, text = "milk", isChecked = true),
            audio(-3, "x.m4a"),
            reminderBlock,
        )
        val decoded = decodeWorkspaceDraft(encodeWorkspaceDraft(blocks, reminder, folderId = 8))!!
        assertEquals(blocks, decoded.blocks)
        assertEquals(reminder, decoded.reminder)
        assertEquals(8L, decoded.folderId)
    }

    @Test
    fun draft_withoutReminderOrFolder_roundTrips() {
        val blocks = listOf(text(1, "<p>a</p>"))
        val decoded = decodeWorkspaceDraft(encodeWorkspaceDraft(blocks, null, null))!!
        assertEquals(blocks, decoded.blocks)
        assertNull(decoded.reminder)
        assertNull(decoded.folderId)
    }

    @Test
    fun draft_malformedFields_returnsNull() {
        assertNull(decodeWorkspaceDraft(emptyMap()))
        assertNull(decodeWorkspaceDraft(mapOf("count" to "2", "0.key" to "1", "0.type" to "BOGUS")))
        assertNull(decodeWorkspaceDraft(mapOf("count" to "-4")))
    }
}
