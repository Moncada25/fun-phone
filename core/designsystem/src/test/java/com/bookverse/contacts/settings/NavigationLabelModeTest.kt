package com.bookverse.contacts.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NavigationLabelModeTest {
    @Test
    fun alwaysShowsEveryLabel() {
        assertTrue(NavigationLabelMode.ALWAYS.showsLabel(selected = true))
        assertTrue(NavigationLabelMode.ALWAYS.showsLabel(selected = false))
    }

    @Test
    fun selectedShowsOnlyTheActiveTabLabel() {
        assertTrue(NavigationLabelMode.SELECTED.showsLabel(selected = true))
        assertFalse(NavigationLabelMode.SELECTED.showsLabel(selected = false))
    }

    @Test
    fun neverHidesEveryLabel() {
        assertFalse(NavigationLabelMode.NEVER.showsLabel(selected = true))
        assertFalse(NavigationLabelMode.NEVER.showsLabel(selected = false))
    }

    @Test
    fun missingOrUnknownStoredValuesShowIconsOnly() {
        assertEquals(NavigationLabelMode.NEVER, NavigationLabelMode.DEFAULT)
        assertEquals(NavigationLabelMode.NEVER, NavigationLabelMode.fromName(null))
        assertEquals(NavigationLabelMode.NEVER, NavigationLabelMode.fromName("LEGACY"))
        NavigationLabelMode.entries.forEach { assertEquals(it, NavigationLabelMode.fromName(it.name)) }
    }
}
