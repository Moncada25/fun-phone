package com.bookverse.contacts.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

class ShortDateLabelTest {
    private val utc = TimeZone.getTimeZone("UTC")

    private fun millis(year: Int, month: Int, day: Int, hour: Int, minute: Int): Long =
        Calendar.getInstance(utc).apply {
            clear()
            set(year, month - 1, day, hour, minute)
        }.timeInMillis

    @Test
    fun sameDay_showsTime() {
        val label = shortDateLabel(millis(2026, 12, 5, 15, 5), millis(2026, 12, 5, 20, 0), Locale.US, utc)
        assertTrue(label, label.startsWith("3:05"))
    }

    @Test
    fun sameYear_showsDayAndMonth() {
        assertEquals("4 Dec", shortDateLabel(millis(2026, 12, 4, 23, 59), millis(2026, 12, 5, 0, 1), Locale.US, utc))
    }

    @Test
    fun otherYear_includesYear() {
        assertEquals("4 Dec 2025", shortDateLabel(millis(2025, 12, 4, 10, 0), millis(2026, 12, 5, 0, 1), Locale.US, utc))
    }
}
