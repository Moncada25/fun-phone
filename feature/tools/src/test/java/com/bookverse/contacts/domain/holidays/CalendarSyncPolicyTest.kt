package com.bookverse.contacts.domain.holidays

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CalendarSyncPolicyTest {
    private val sources = listOf(
        CalendarSource(1L, "Personal", "ada@example.com", "com.google"),
        CalendarSource(2L, "Work", "ada@example.com", "com.google"),
        CalendarSource(3L, "Team", "grace@example.com", "com.google"),
        CalendarSource(4L, "Phone", "Phone", "LOCAL"),
        CalendarSource(5L, "Broken", "", "com.google"),
    )

    @Test
    fun syncsEachAccountOfTheSelectedCalendarsOnce() {
        assertEquals(
            setOf(CalendarAccount("ada@example.com", "com.google")),
            CalendarSyncPolicy.accountsToSync(sources, setOf(1L, 2L)),
        )
    }

    @Test
    fun ignoresCalendarsThatAreNotSelected() {
        assertEquals(
            setOf(CalendarAccount("grace@example.com", "com.google")),
            CalendarSyncPolicy.accountsToSync(sources, setOf(3L)),
        )
    }

    @Test
    fun skipsLocalCalendarsAndAccountsWithoutAName() {
        assertTrue(CalendarSyncPolicy.accountsToSync(sources, setOf(4L, 5L)).isEmpty())
    }
}
