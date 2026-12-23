package com.bookverse.contacts.ui.navigation

import com.bookverse.contacts.settings.NavigationLabelMode
import com.bookverse.contacts.ui.theme.AppChrome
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
    fun iconsAreLargerWithoutLabels() {
        assertEquals(DockIconSize, dockIconSize(NavigationLabelMode.ALWAYS))
        assertEquals(DockIconOnlySize, dockIconSize(NavigationLabelMode.NEVER))
    }

    @Test
    fun theIconOnlyDockIsShorterAndKeepsAccessibleTargets() {
        assertTrue(DockIconOnlyItemMinHeight < DockItemMinHeight)
        assertTrue(DockIconOnlyItemMinHeight >= AppChrome.touchTarget)
    }
}
