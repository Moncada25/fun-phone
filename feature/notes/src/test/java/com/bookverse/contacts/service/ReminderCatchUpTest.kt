package com.bookverse.contacts.service

import com.bookverse.contacts.data.notes.ReminderData
import com.bookverse.contacts.data.notes.ReminderRepeat
import com.bookverse.contacts.data.notes.ReminderType
import java.time.LocalDateTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReminderCatchUpTest {
    private val zone = ZoneId.of("UTC")

    private fun millis(day: Int, hour: Int = 9, minute: Int = 0): Long =
        LocalDateTime.of(2026, 3, day, hour, minute).atZone(zone).toInstant().toEpochMilli()

    private fun reminder(
        date: Long,
        repeatMode: ReminderRepeat = ReminderRepeat.NONE,
        every: Int = 0,
        type: ReminderType = ReminderType.SINGLE_EVENT,
    ) = ReminderData(
        noteId = 1,
        date = date,
        interval = every,
        message = "Call the bank",
        type = type,
        repeatMode = repeatMode,
    )

    private fun overdue(
        reminder: ReminderData?,
        lastReconciledAt: Long?,
        currentTime: Long,
        isReminder: Boolean = true,
        isDeleted: Boolean = false,
    ): Long? = overdueReminderOccurrence(
        reminderData = reminder,
        isReminder = isReminder,
        isDeleted = isDeleted,
        lastReconciledAt = lastReconciledAt,
        currentTime = currentTime,
        zone = zone,
    )

    @Test
    fun oneShot_dueInsideWindow_isOverdue() {
        val due = millis(10)

        assertEquals(due, overdue(reminder(due), millis(9), millis(11)))
    }

    @Test
    fun oneShot_dueExactlyNow_isOverdue() {
        val due = millis(10)

        assertEquals(due, overdue(reminder(due), millis(9), due))
    }

    @Test
    fun oneShot_dueExactlyAtLastReconcile_isNotOverdue() {
        val due = millis(10)

        assertNull(overdue(reminder(due), due, millis(11)))
    }

    @Test
    fun oneShot_dueBeforeWindow_isNotOverdue() {
        assertNull(overdue(reminder(millis(5)), millis(9), millis(11)))
    }

    @Test
    fun oneShot_dueInFuture_isNotOverdue() {
        assertNull(overdue(reminder(millis(12)), millis(9), millis(11)))
    }

    @Test
    fun firstRun_withoutStoredTimestamp_deliversNothing() {
        assertNull(overdue(reminder(millis(10)), null, millis(11)))
    }

    @Test
    fun clockMovedBackwards_deliversNothing() {
        assertNull(overdue(reminder(millis(8)), millis(11), millis(9)))
        assertNull(overdue(reminder(millis(10)), millis(11), millis(11)))
    }

    @Test
    fun disabledReminder_isNotOverdue() {
        val due = millis(10)

        assertNull(overdue(reminder(due), millis(9), millis(11), isReminder = false))
        assertNull(overdue(reminder(due), millis(9), millis(11), isDeleted = true))
        assertNull(overdue(null, millis(9), millis(11)))
    }

    @Test
    fun periodicReminder_isNeverCaughtUp() {
        val periodic = reminder(millis(10), every = 60, type = ReminderType.PERIODIC)

        assertNull(overdue(periodic, millis(9), millis(11)))
    }

    @Test
    fun repeating_returnsOnlyLatestMissedOccurrence() {
        val daily = reminder(millis(1), repeatMode = ReminderRepeat.DAILY, every = 1)

        assertEquals(millis(11), overdue(daily, millis(8, hour = 12), millis(11, hour = 12)))
    }

    @Test
    fun repeating_withoutOccurrenceInWindow_isNotOverdue() {
        val daily = reminder(millis(1), repeatMode = ReminderRepeat.DAILY, every = 1)

        assertNull(overdue(daily, millis(10, hour = 10), millis(10, hour = 20)))
    }

    @Test
    fun repeating_beforeFirstOccurrence_isNotOverdue() {
        val weekly = reminder(millis(20), repeatMode = ReminderRepeat.WEEKLY, every = 1)

        assertNull(overdue(weekly, millis(9), millis(11)))
    }

    @Test
    fun latestOccurrence_respectsRepeatEvery() {
        val everyThreeDays = reminder(millis(1), repeatMode = ReminderRepeat.DAILY, every = 3)

        assertEquals(
            millis(7),
            latestReminderOccurrenceAtOrBefore(everyThreeDays, millis(9, hour = 23), zone),
        )
        assertEquals(
            millis(10),
            latestReminderOccurrenceAtOrBefore(everyThreeDays, millis(10), zone),
        )
    }

    @Test
    fun latestOccurrence_weeklyAndMonthly() {
        val weekly = reminder(millis(2), repeatMode = ReminderRepeat.WEEKLY, every = 1)
        val monthly = reminder(millis(2), repeatMode = ReminderRepeat.MONTHLY, every = 1)
        val now = LocalDateTime.of(2026, 5, 20, 0, 0).atZone(zone).toInstant().toEpochMilli()
        val expectedMonthly = LocalDateTime.of(2026, 5, 2, 9, 0).atZone(zone).toInstant().toEpochMilli()

        assertEquals(millis(16), latestReminderOccurrenceAtOrBefore(weekly, millis(22), zone))
        assertEquals(expectedMonthly, latestReminderOccurrenceAtOrBefore(monthly, now, zone))
    }

    @Test
    fun latestOccurrence_oneShot() {
        val oneShot = reminder(millis(10))

        assertEquals(millis(10), latestReminderOccurrenceAtOrBefore(oneShot, millis(11), zone))
        assertNull(latestReminderOccurrenceAtOrBefore(oneShot, millis(9), zone))
    }
}
