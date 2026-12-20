package com.bookverse.contacts.ui.navigation

import com.bookverse.contacts.settings.NavigationLabelMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DockAnimatedIconTest {
    @Test
    fun heartBeatStartsAndEndsAtRest() {
        assertEquals(1f, heartBeatScale(0f), 0.001f)
        assertEquals(1f, heartBeatScale(1f), 0.001f)
        assertEquals(1f, heartBeatScale(2f), 0.001f)
    }

    @Test
    fun heartBeatsTwiceWithTheFirstBeatStronger() {
        val first = heartBeatScale(0.18f)
        val dip = heartBeatScale(0.36f)
        val second = heartBeatScale(0.56f)

        assertTrue(first > second)
        assertTrue(second > 1.1f)
        assertTrue(dip < 1f)
    }

    @Test
    fun selectedLabelModeShrinksOnlyTheSelectedIcon() {
        assertEquals(DockIconOnlySize, dockIconSize(NavigationLabelMode.SELECTED, emphasis = 0f))
        assertEquals(DockIconSize, dockIconSize(NavigationLabelMode.SELECTED, emphasis = 1f))
        assertEquals(DockIconSize, dockIconSize(NavigationLabelMode.ALWAYS, emphasis = 0f))
        assertEquals(DockIconOnlySize, dockIconSize(NavigationLabelMode.NEVER, emphasis = 1f))
    }

    @Test
    fun labelShowsWithTheSelectionOnlyInSelectedMode() {
        assertEquals(1f, dockLabelPresence(NavigationLabelMode.ALWAYS, emphasis = 0f), 0f)
        assertEquals(0.25f, dockLabelPresence(NavigationLabelMode.SELECTED, emphasis = 0.25f), 0f)
        assertEquals(0f, dockLabelPresence(NavigationLabelMode.NEVER, emphasis = 1f), 0f)
    }
}
