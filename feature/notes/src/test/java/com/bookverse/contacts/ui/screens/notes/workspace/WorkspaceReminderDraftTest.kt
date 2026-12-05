package com.bookverse.contacts.ui.screens.notes.workspace

import com.bookverse.contacts.data.notes.ReminderData
import com.bookverse.contacts.data.notes.ReminderRepeat
import com.bookverse.contacts.data.notes.ReminderType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WorkspaceReminderDraftTest {
    private val now = 1_000_000L

    @Test
    fun validate_blankMessage_returnsEmptyMessage() {
        val draft = WorkspaceReminderDraft("   ", now + 60_000, ReminderRepeat.NONE, 0)

        assertEquals(WorkspaceReminderError.EMPTY_MESSAGE, draft.validate(now))
    }

    @Test
    fun validate_pastDate_returnsDateInPast() {
        val draft = WorkspaceReminderDraft("Call", now, ReminderRepeat.NONE, 0)

        assertEquals(WorkspaceReminderError.DATE_IN_PAST, draft.validate(now))
    }

    @Test
    fun validate_futureDate_returnsNull() {
        val draft = WorkspaceReminderDraft("Call", now + 1, ReminderRepeat.NONE, 0)

        assertNull(draft.validate(now))
    }

    @Test
    fun toReminderData_isSingleEventWithRepeatAndAdvance() {
        val draft = WorkspaceReminderDraft("  Call  ", now + 60_000, ReminderRepeat.WEEKLY, 15)

        val data = draft.toReminderData(noteId = 9, now = now)

        assertEquals(9L, data.noteId)
        assertEquals("Call", data.message)
        assertEquals(now + 60_000, data.date)
        assertEquals(0, data.interval)
        assertEquals(ReminderType.SINGLE_EVENT, data.type)
        assertEquals(ReminderRepeat.WEEKLY, data.repeatMode)
        assertEquals(15, data.advanceNotificationMinutes)
        assertEquals(now, data.creationDate)
    }

    @Test
    fun toReminderData_keepsExistingIdAndCreationDate() {
        val existing = ReminderData(id = 4, noteId = 9, date = 5, interval = 0, message = "Old", creationDate = 77)
        val draft = WorkspaceReminderDraft("Call", now + 60_000, ReminderRepeat.NONE, 0)

        val data = draft.toReminderData(noteId = 9, now = now, existing = existing)

        assertEquals(4L, data.id)
        assertEquals(77L, data.creationDate)
    }

    @Test
    fun draftFrom_existingReminder_copiesFields() {
        val existing = ReminderData(
            noteId = 9,
            date = now + 5,
            interval = 0,
            message = "Old",
            type = ReminderType.SINGLE_EVENT,
            advanceNotificationMinutes = 10,
            repeatMode = ReminderRepeat.DAILY,
        )

        assertEquals(
            WorkspaceReminderDraft("Old", now + 5, ReminderRepeat.DAILY, 10),
            workspaceReminderDraft(existing, defaultDateMillis = 0),
        )
    }

    @Test
    fun validate_repeatingReminderWithPastBaseDate_returnsNull() {
        val draft = WorkspaceReminderDraft("Call", now - 86_400_000L, ReminderRepeat.DAILY, 0)

        assertNull(draft.validate(now))
    }
}
