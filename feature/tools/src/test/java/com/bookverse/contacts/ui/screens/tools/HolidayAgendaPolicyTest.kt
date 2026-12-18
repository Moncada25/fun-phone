package com.bookverse.contacts.ui.screens.tools

import com.bookverse.contacts.data.model.CalendarEvent
import com.bookverse.contacts.domain.holidays.BirthdayAgendaEntry
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneOffset

class HolidayAgendaPolicyTest {
    @Test
    fun sectionsShowTodayAndFutureBeforeEarlierItems() {
        val today = LocalDate.of(2026, 8, 20)
        val items = listOf(
            birthday(day = 28),
            birthday(day = 1),
            birthday(day = 20),
        )

        val sections = HolidayAgendaPolicy.sections(items, today)

        assertEquals(listOf(20, 28), sections.upcoming.map { it.date.dayOfMonth })
        assertEquals(listOf(1), sections.past.map { it.date.dayOfMonth })
    }

    @Test
    fun allDayEventsOfTheNeighbouringMonthsStayOutOfTheAgenda() {
        val december = YearMonth.of(2026, 12)

        assertEquals(false, HolidayAgendaPolicy.occursInMonth(allDay("2027-01-01", "2027-01-02"), december))
        assertEquals(false, HolidayAgendaPolicy.occursInMonth(allDay("2026-11-30", "2026-12-01"), december))
        assertEquals(true, HolidayAgendaPolicy.occursInMonth(allDay("2026-12-31", "2027-01-01"), december))
        assertEquals(true, HolidayAgendaPolicy.occursInMonth(allDay("2026-11-29", "2026-12-02"), december))
        assertEquals(true, HolidayAgendaPolicy.occursInMonth(allDay("2027-01-01", "2027-01-02").copy(allDay = false), december))
    }

    private fun allDay(start: String, endExclusive: String) = CalendarEvent(
        id = start,
        title = "Event",
        description = null,
        location = null,
        startDate = LocalDate.parse(start).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        endDate = LocalDate.parse(endExclusive).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        calendarId = "1",
        calendarName = "Calendar",
        accountName = "Account",
        allDay = true,
    )

    private fun birthday(day: Int): HolidayAgendaItem.Birthday {
        val date = LocalDate.of(2026, 8, day)
        return HolidayAgendaItem.Birthday(
            value = BirthdayAgendaEntry(
                contactId = day.toString(),
                contactName = "Contact $day",
                date = date,
            ),
            date = date,
        )
    }
}
