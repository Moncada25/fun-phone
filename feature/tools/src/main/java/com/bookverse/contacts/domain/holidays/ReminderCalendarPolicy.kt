package com.bookverse.contacts.domain.holidays

import com.bookverse.contacts.data.notes.Note
import com.bookverse.contacts.data.notes.ReminderData
import com.bookverse.contacts.data.notes.occurrencesBetween
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit

data class ReminderAgendaEntry(
    val noteId: Long,
    val title: String,
    val isLocked: Boolean,
    val occurrenceMillis: Long,
    val date: LocalDate,
)

object ReminderCalendarPolicy {
    private val DEFAULT_REMINDER_TIME: LocalTime = LocalTime.of(9, 0)
    private val LAST_REMINDER_TIME: LocalTime = LocalTime.of(23, 59)

    fun entriesForMonth(
        notes: List<Note>,
        remindersByNoteId: Map<Long, ReminderData>,
        month: YearMonth,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): List<ReminderAgendaEntry> {
        val start = month.atDay(1).atStartOfDay(zoneId).toInstant().toEpochMilli()
        val end = month.plusMonths(1).atDay(1).atStartOfDay(zoneId).toInstant().toEpochMilli()
        return notes.asSequence()
            .filter { it.isReminder && !it.isDeleted }
            .flatMap { note ->
                val reminder = remindersByNoteId[note.id] ?: return@flatMap emptySequence()
                reminder.occurrencesBetween(start, end, zoneId).asSequence().map { occurrence ->
                    ReminderAgendaEntry(
                        noteId = note.id,
                        title = if (note.isWorkspace) reminder.message else note.title,
                        isLocked = note.isLocked,
                        occurrenceMillis = occurrence,
                        date = Instant.ofEpochMilli(occurrence).atZone(zoneId).toLocalDate(),
                    )
                }
            }
            .sortedWith(
                compareBy(ReminderAgendaEntry::occurrenceMillis, ReminderAgendaEntry::title),
            )
            .toList()
    }

    fun canCreateReminder(date: LocalDate, today: LocalDate): Boolean = !date.isBefore(today)

    fun defaultReminderTime(date: LocalDate, now: ZonedDateTime): Long? {
        val today = now.toLocalDate()
        if (!canCreateReminder(date, today)) return null
        val zone = now.zone
        if (date.isAfter(today)) {
            return date.atTime(DEFAULT_REMINDER_TIME).atZone(zone).toInstant().toEpochMilli()
        }
        val nextHour = now.truncatedTo(ChronoUnit.HOURS).plusHours(1)
        val candidate = if (nextHour.toLocalDate() == date) {
            nextHour
        } else {
            date.atTime(LAST_REMINDER_TIME).atZone(zone)
        }
        return candidate.toInstant().toEpochMilli()
    }
}
