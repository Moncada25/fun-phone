package com.bookverse.contacts.data.backup

import com.bookverse.contacts.data.notes.Note
import org.junit.Assert.assertEquals
import org.junit.Test

class BackupNoteSectionsTest {
    private val notes = listOf(
        Note(id = 1, title = "Reminder", isReminder = true),
        Note(id = 2, title = "Workspace with reminder", isReminder = true, isWorkspace = true),
        Note(id = 3, title = "Recording", isRecording = true),
        Note(id = 4, title = "Workspace", isWorkspace = true),
        Note(id = 5, title = "Text"),
    )

    @Test
    fun existingReminderSection_excludesWorkspaces() {
        assertEquals(listOf(1L), notes.standaloneReminderNotes().map { it.id })
    }

    @Test
    fun existingRecordingSection_excludesWorkspaces() {
        assertEquals(listOf(3L), notes.standaloneRecordingNotes().map { it.id })
    }
}
