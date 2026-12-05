package com.bookverse.contacts.domain.holidays

import com.bookverse.contacts.data.notes.Note
import com.bookverse.contacts.data.notes.ReminderData
import com.bookverse.contacts.data.notes.ReminderRepeat
import com.bookverse.contacts.data.notes.ReminderType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.ZoneId

class ReminderCalendarPolicyTest {
    private val zone = ZoneId.of("America/Bogota")

    private fun at(year: Int, month: Int, day: Int, hour: Int, minute: Int = 0): Long =
        LocalDateTime.of(year, month, day, hour, minute).atZone(zone).toInstant().toEpochMilli()

    private fun note(id: Long, title: String, isDeleted: Boolean = false, isLocked: Boolean = false) =
        Note(id = id, title = title, isReminder = true, isDeleted = isDeleted, isLocked = isLocked)

    private fun reminder(
        noteId: Long,
        date: Long,
        repeat: ReminderRepeat = ReminderRepeat.NONE,
        every: Int = 1,
        type: ReminderType = ReminderType.SINGLE_EVENT,
    ) = ReminderData(
        noteId = noteId,
        date = date,
        interval = if (type == ReminderType.PERIODIC) 60 else every,
        message = "",
        type = type,
        repeatMode = repeat,
    )

    @Test
    fun workspaceEntryUsesReminderMessageAsTitle() {
        val notes = listOf(Note(id = 9, title = "Private first line", isWorkspace = true, isReminder = true))
        val reminders = mapOf(
            9L to ReminderData(
                noteId = 9,
                date = at(2026, 5, 10, 9),
                interval = 1,
                message = "Call mom",
                type = ReminderType.SINGLE_EVENT,
            ),
        )
        val entries = ReminderCalendarPolicy.entriesForMonth(notes, reminders, YearMonth.of(2026, 5), zone)
        assertEquals(listOf("Call mom"), entries.map { it.title })
    }

    @Test
    fun monthEntriesExpandRepeatsAndSkipDeletedOrOrphanNotes() {
        val notes = listOf(
            note(1, "Water plants"),
            note(2, "Dentist"),
            note(3, "Deleted", isDeleted = true),
            note(4, "No data"),
            note(5, "Rent"),
        )
        val reminders = mapOf(
            1L to reminder(1, at(2026, 12, 1, 8), ReminderRepeat.DAILY, every = 10),
            2L to reminder(2, at(2026, 12, 15, 16)),
            3L to reminder(3, at(2026, 12, 15, 9)),
            5L to reminder(5, at(2026, 11, 30, 9), ReminderRepeat.MONTHLY),
        )

        val entries = ReminderCalendarPolicy.entriesForMonth(
            notes = notes,
            remindersByNoteId = reminders,
            month = YearMonth.of(2026, 12),
            zoneId = zone,
        )

        assertEquals(
            listOf(
                1 to "Water plants",
                11 to "Water plants",
                15 to "Dentist",
                21 to "Water plants",
                30 to "Rent",
                31 to "Water plants",
            ),
            entries.map { it.date.dayOfMonth to it.title },
        )
    }

    @Test
    fun periodicReminderIsMarkedOnItsEndDate() {
        val entries = ReminderCalendarPolicy.entriesForMonth(
            notes = listOf(note(1, "Stretch", isLocked = true)),
            remindersByNoteId = mapOf(
                1L to reminder(1, at(2026, 12, 20, 18), type = ReminderType.PERIODIC),
            ),
            month = YearMonth.of(2026, 12),
            zoneId = zone,
        )

        assertEquals(listOf(LocalDate.of(2026, 12, 20)), entries.map { it.date })
        assertTrue(entries.single().isLocked)
    }

    @Test
    fun defaultTimeUsesMorningForFutureDaysAndNextHourForToday() {
        val now = LocalDateTime.of(2026, 12, 3, 14, 25).atZone(zone)

        assertEquals(
            at(2026, 12, 10, 9),
            ReminderCalendarPolicy.defaultReminderTime(LocalDate.of(2026, 12, 10), now),
        )
        assertEquals(
            at(2026, 12, 3, 15),
            ReminderCalendarPolicy.defaultReminderTime(LocalDate.of(2026, 12, 3), now),
        )
        assertNull(ReminderCalendarPolicy.defaultReminderTime(LocalDate.of(2026, 12, 2), now))
        assertFalse(
            ReminderCalendarPolicy.canCreateReminder(LocalDate.of(2026, 12, 2), now.toLocalDate()),
        )
    }

    @Test
    fun lateTonightStaysOnTheSelectedDay() {
        val now = LocalDateTime.of(2026, 12, 3, 23, 20).atZone(zone)

        assertEquals(
            at(2026, 12, 3, 23, 59),
            ReminderCalendarPolicy.defaultReminderTime(LocalDate.of(2026, 12, 3), now),
        )
    }
}
