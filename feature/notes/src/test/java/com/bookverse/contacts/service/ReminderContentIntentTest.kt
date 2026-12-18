package com.bookverse.contacts.service

import android.content.Intent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class ReminderContentIntentTest {
    @Test
    fun openingAReminderNeverClearsTheTaskTheUserIsWorkingIn() {
        assertEquals(0, REMINDER_CONTENT_INTENT_FLAGS and Intent.FLAG_ACTIVITY_CLEAR_TASK)
        assertNotEquals(0, REMINDER_CONTENT_INTENT_FLAGS and Intent.FLAG_ACTIVITY_SINGLE_TOP)
    }

    @Test
    fun eachReminderHasItsOwnIntentAction() {
        assertNotEquals(reminderContentAction(1), reminderContentAction(2))
    }
}
