package com.bookverse.contacts.domain.holidays

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CalendarEventSelectionTest {
    @Test
    fun `binds one placeholder per calendar`() {
        val selection = CalendarEventSelection.forCalendars(3)

        assertTrue(selection.startsWith("calendar_id IN (?,?,?)"))
        assertEquals(3, selection.count { it == '?' })
    }

    @Test
    fun `skips deleted, cancelled and declined events`() {
        val selection = CalendarEventSelection.forCalendars(1)

        assertTrue(selection.contains("deleted = 0"))
        assertTrue(selection.contains("(eventStatus IS NULL OR eventStatus != 2)"))
        assertTrue(selection.contains("(selfAttendeeStatus IS NULL OR selfAttendeeStatus != 2)"))
    }

    @Test(expected = IllegalArgumentException::class)
    fun `rejects an empty calendar set`() {
        CalendarEventSelection.forCalendars(0)
    }
}
