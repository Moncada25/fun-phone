package com.bookverse.contacts.data.notes

import org.junit.Assert.assertEquals
import org.junit.Test

class NoteKindTest {
    @Test
    fun kind_workspaceWithReminder_isWorkspace() {
        assertEquals(NoteKind.WORKSPACE, Note(isWorkspace = true, isReminder = true).kind)
    }

    @Test
    fun kind_reminder_isReminder() {
        assertEquals(NoteKind.REMINDER, Note(isReminder = true).kind)
    }

    @Test
    fun kind_plainNote_isText() {
        assertEquals(NoteKind.TEXT, Note().kind)
    }

    @Test
    fun kind_checklist_isChecklist() {
        assertEquals(NoteKind.CHECKLIST, Note(isChecklist = true).kind)
    }

    @Test
    fun kind_recording_isRecording() {
        assertEquals(NoteKind.RECORDING, Note(isRecording = true).kind)
    }

    @Test
    fun searchText_workspaceWithReminder_usesPlainContent() {
        val note = Note(title = "Trip", content = "pack bags\nbuy milk", isWorkspace = true, isReminder = true)
        val reminder = ReminderData(noteId = 0, date = 1, interval = 0, message = "call mom")
        assertEquals("trip pack bags buy milk", buildNoteSearchText(note, reminder = reminder))
    }
}
