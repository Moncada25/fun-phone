package com.bookverse.contacts.ui.screens.notes

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReminderDraftChangesTest {
    private val initial = mapOf("title" to "", "message" to "", "date" to "1000", "repeat" to "NONE")

    @Test
    fun untouchedDraft_hasNoChanges() {
        assertFalse(reminderDraftHasChanges(editable = true, initial = initial, current = HashMap(initial)))
    }

    @Test
    fun editedField_hasChanges() {
        assertTrue(
            reminderDraftHasChanges(
                editable = true,
                initial = initial,
                current = initial + ("title" to "Pay rent"),
            ),
        )
        assertTrue(
            reminderDraftHasChanges(
                editable = true,
                initial = initial,
                current = initial + ("repeat" to "DAILY"),
            ),
        )
    }

    @Test
    fun readOnlyReminder_neverHasChanges() {
        assertFalse(
            reminderDraftHasChanges(
                editable = false,
                initial = initial,
                current = initial + ("title" to "Pay rent"),
            ),
        )
    }
}
