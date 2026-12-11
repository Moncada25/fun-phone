package com.bookverse.contacts.ui.screens.history

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

class HistoryDatesTest {
    private val bogota = ZoneId.of("America/Bogota")
    private val formatter = DateTimeFormatter.ofPattern("EEE, d MMM y", Locale.ENGLISH)

    @Test
    fun epochDayFollowsTheLocalCalendarDay() {
        val lateEvening = millis(LocalDateTime.of(2026, 3, 10, 23, 30))
        val afterMidnight = millis(LocalDateTime.of(2026, 3, 11, 0, 15))

        assertEquals(LocalDate.of(2026, 3, 10).toEpochDay(), historyEpochDay(lateEvening, bogota))
        assertEquals(LocalDate.of(2026, 3, 11).toEpochDay(), historyEpochDay(afterMidnight, bogota))
    }

    @Test
    fun labelsTodayYesterdayAndOlderDays() {
        val today = LocalDate.of(2026, 3, 11).toEpochDay()

        assertEquals("Today", label(today, today))
        assertEquals("Yesterday", label(today - 1, today))
        assertEquals("Mon, 9 Mar 2026", label(today - 2, today))
    }

    private fun label(epochDay: Long, today: Long) = historyDayLabel(
        epochDay = epochDay,
        todayEpochDay = today,
        todayLabel = "Today",
        yesterdayLabel = "Yesterday",
        formatter = formatter,
    )

    private fun millis(dateTime: LocalDateTime) = dateTime.atZone(bogota).toInstant().toEpochMilli()
}
