package com.bookverse.contacts.ui.screens.notes

import com.bookverse.contacts.data.notes.ChecklistItem
import org.junit.Assert.assertEquals
import org.junit.Test

class NoteEditorPoliciesTest {
    @Test
    fun aPermanentlyDeniedNotificationPermissionLeadsToSettings() {
        assertEquals(
            ReminderPermissionAction.OPEN_NOTIFICATION_SETTINGS,
            resolveNotificationDenialAction(canAskAgain = false),
        )
        assertEquals(
            ReminderPermissionAction.REQUEST_NOTIFICATION_PERMISSION,
            resolveNotificationDenialAction(canAskAgain = true),
        )
    }

    @Test
    fun wholeMinutesAreShownAsMinutesAndTheRestAsSeconds() {
        assertEquals(ReminderIntervalParts(1, inMinutes = true), reminderIntervalParts(60))
        assertEquals(ReminderIntervalParts(60, inMinutes = true), reminderIntervalParts(3600))
        assertEquals(ReminderIntervalParts(90, inMinutes = false), reminderIntervalParts(90))
        assertEquals(ReminderIntervalParts(45, inMinutes = false), reminderIntervalParts(45))
    }

    @Test
    fun aChecklistDraftSurvivesBeingSavedAndRestored() {
        val items = listOf(
            ChecklistItem(id = 7, noteId = 3, text = "Milk, eggs", isChecked = true),
            ChecklistItem(id = 0, noteId = 3, text = "", isChecked = false),
        )

        assertEquals(items, decodeChecklistDraft(encodeChecklistDraft(items)))
    }
}
