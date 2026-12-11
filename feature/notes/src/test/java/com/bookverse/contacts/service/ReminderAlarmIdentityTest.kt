package com.bookverse.contacts.service

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class ReminderAlarmIdentityTest {
    @Test
    fun alarmData_isUniquePerNoteAndKind() {
        val identities = listOf(1L, 501L, 1001L).flatMap { noteId ->
            REMINDER_ALARM_KINDS.map { kind -> reminderAlarmDataString(kind, noteId) }
        }

        assertEquals(identities.size, identities.toSet().size)
        assertEquals("funphone://reminder/alarm/7", reminderAlarmDataString(REMINDER_KIND_ALARM, 7L))
    }

    @Test
    fun notificationIdentity_doesNotCollideAcrossNotes() {
        val mainOfNote501 = reminderNotificationTag(REMINDER_KIND_ALARM) to reminderNotificationId(501L)
        val advanceOfNote1 = reminderNotificationTag(REMINDER_KIND_ADVANCE) to reminderNotificationId(1L)

        assertNotEquals(mainOfNote501, advanceOfNote1)
    }

    @Test
    fun notificationTag_sharesMainSlotBetweenPeriodicAndAlarm() {
        assertEquals(
            reminderNotificationTag(REMINDER_KIND_PERIODIC),
            reminderNotificationTag(REMINDER_KIND_ALARM),
        )
        assertNotEquals(
            reminderNotificationTag(REMINDER_KIND_ALARM),
            reminderNotificationTag(REMINDER_KIND_ADVANCE),
        )
    }
}
