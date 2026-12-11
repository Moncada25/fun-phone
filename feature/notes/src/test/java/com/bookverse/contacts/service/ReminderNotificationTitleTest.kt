package com.bookverse.contacts.service

import com.bookverse.contacts.data.notes.Note
import com.bookverse.contacts.data.notes.ReminderData
import com.bookverse.contacts.data.notes.ReminderType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class ReminderNotificationTitleTest {
    private val reminder = ReminderData(
        noteId = 7,
        date = 1_000L,
        interval = 0,
        message = "Call the bank",
        type = ReminderType.SINGLE_EVENT,
    )

    @Test
    fun title_workspace_usesReminderMessage() {
        val note = Note(id = 7, title = "Trip plan", content = "secret body", isReminder = true, isWorkspace = true)

        assertEquals("Call the bank", reminderNotificationTitle(note, reminder, LOCKED_TITLE))
        assertEquals("", reminderNotificationBody(note, reminder, LOCKED_BODY))
    }

    @Test
    fun title_lockedWorkspace_doesNotContainNoteTitle() {
        val note = Note(
            id = 7,
            title = "Trip plan",
            content = "secret body",
            isReminder = true,
            isWorkspace = true,
            isLocked = true,
        )

        assertFalse(reminderNotificationTitle(note, reminder, LOCKED_TITLE).contains("Trip plan"))
        assertFalse(reminderNotificationBody(note, reminder, LOCKED_BODY).contains("secret"))
    }

    @Test
    fun title_plainReminder_usesNoteTitle() {
        val note = Note(id = 7, title = "Pay rent", content = "Call the bank", isReminder = true)

        assertEquals("Pay rent", reminderNotificationTitle(note, reminder, LOCKED_TITLE))
        assertEquals("Call the bank", reminderNotificationBody(note, reminder, LOCKED_BODY))
    }

    @Test
    fun title_lockedPlainReminder_usesGenericText() {
        val note = Note(
            id = 7,
            title = "Pay rent",
            content = "Call the bank",
            isReminder = true,
            isLocked = true,
        )

        assertEquals(LOCKED_TITLE, reminderNotificationTitle(note, reminder, LOCKED_TITLE))
        assertEquals(LOCKED_BODY, reminderNotificationBody(note, reminder, LOCKED_BODY))
    }

    @Test
    fun title_lockedWorkspace_usesGenericTextInsteadOfMessage() {
        val note = Note(
            id = 7,
            title = "Trip plan",
            content = "secret body",
            isReminder = true,
            isWorkspace = true,
            isLocked = true,
        )

        assertEquals(LOCKED_TITLE, reminderNotificationTitle(note, reminder, LOCKED_TITLE))
        assertEquals(LOCKED_BODY, reminderNotificationBody(note, reminder, LOCKED_BODY))
    }

    @Test
    fun advanceSubject_locked_doesNotContainMessage() {
        val locked = Note(id = 7, title = "Pay rent", isReminder = true, isLocked = true)
        val unlocked = Note(id = 7, title = "Pay rent", isReminder = true)

        assertEquals(LOCKED_TITLE, reminderAdvanceSubject(locked, reminder, LOCKED_TITLE))
        assertEquals("Call the bank", reminderAdvanceSubject(unlocked, reminder, LOCKED_TITLE))
    }

    private companion object {
        const val LOCKED_TITLE = "Protected reminder"
        const val LOCKED_BODY = "Open the app to see it"
    }
}
