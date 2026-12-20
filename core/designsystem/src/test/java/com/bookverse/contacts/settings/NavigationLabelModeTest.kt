package com.bookverse.contacts.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NavigationLabelModeTest {
    @Test
    fun onlyAlwaysShowsLabels() {
        assertTrue(NavigationLabelMode.ALWAYS.showsLabels)
        assertFalse(NavigationLabelMode.NEVER.showsLabels)
    }

    @Test
    fun missingOrUnknownStoredValuesShowIconsOnly() {
        assertEquals(NavigationLabelMode.NEVER, NavigationLabelMode.DEFAULT)
        assertEquals(NavigationLabelMode.NEVER, NavigationLabelMode.fromName(null))
        assertEquals(NavigationLabelMode.NEVER, NavigationLabelMode.fromName("LEGACY"))
        NavigationLabelMode.entries.forEach { assertEquals(it, NavigationLabelMode.fromName(it.name)) }
    }

    @Test
    fun theRetiredSelectedOnlyModeKeepsItsLabels() {
        assertEquals(NavigationLabelMode.ALWAYS, NavigationLabelMode.fromName("SELECTED"))
    }
}
