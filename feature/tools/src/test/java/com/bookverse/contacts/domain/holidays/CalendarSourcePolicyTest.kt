package com.bookverse.contacts.domain.holidays

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CalendarSourcePolicyTest {
    private val staleWork = CalendarSource(4L, "Work", "ada@example.com", "com.google")
    private val liveWork = CalendarSource(40L, "Work", "ada@example.com", "com.google")
    private val unsynced = CalendarSource(7L, "Family", "ada@example.com", "com.google", isSynced = false)
    private val local = CalendarSource(9L, "Phone", "Phone", "LOCAL")

    @Test
    fun `a calendar is synced unless deleted or excluded from its account sync`() {
        assertTrue(CalendarSourcePolicy.isSynced("com.google", syncEvents = true, deleted = false))
        assertFalse(CalendarSourcePolicy.isSynced("com.google", syncEvents = false, deleted = false))
        assertFalse(CalendarSourcePolicy.isSynced("com.google", syncEvents = true, deleted = true))
        assertTrue(CalendarSourcePolicy.isSynced("LOCAL", syncEvents = false, deleted = false))
    }

    @Test
    fun `keeps the newest row of duplicated calendars and drops unsynced ones`() {
        val canonical = CalendarSourcePolicy.canonical(listOf(staleWork, unsynced, liveWork, local))

        assertEquals(listOf(liveWork, local), canonical)
    }

    @Test
    fun `moves a saved stale calendar to its live duplicate`() {
        val calendars = listOf(staleWork, liveWork, local)
        val canonical = CalendarSourcePolicy.canonical(calendars)

        val selected = CalendarSourcePolicy.resolveSelection(calendars, canonical, setOf(4L, 9L))

        assertEquals(setOf(40L, 9L), selected)
    }

    @Test
    fun `drops saved calendars that are gone or no longer synced`() {
        val calendars = listOf(unsynced, liveWork)
        val canonical = CalendarSourcePolicy.canonical(calendars)

        val selected = CalendarSourcePolicy.resolveSelection(calendars, canonical, setOf(7L, 99L))

        assertTrue(selected.isEmpty())
    }
}
