package com.bookverse.contacts.ui.navigation

import com.bookverse.contacts.ui.theme.AppChrome
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DockSlotsTest {
    @Test
    fun theToolTakesTheMiddleOfFourTabs() {
        assertEquals(2, dockToolSlot(tabCount = 4))
    }

    @Test
    fun theToolSitsAfterTheSecondOfThreeTabs() {
        assertEquals(2, dockToolSlot(tabCount = 3))
    }

    @Test
    fun withoutAToolTheLensFollowsThePager() {
        listOf(0f, 0.5f, 1f, 2.25f, 3f).forEach { assertEquals(it, dockSlotPosition(it, null), 0.001f) }
    }

    @Test
    fun theLensRestsOnEveryTabAndCrossesTheTool() {
        assertEquals(0f, dockSlotPosition(0f, 2), 0.001f)
        assertEquals(1f, dockSlotPosition(1f, 2), 0.001f)
        assertEquals(2f, dockSlotPosition(1.5f, 2), 0.001f)
        assertEquals(3f, dockSlotPosition(2f, 2), 0.001f)
        assertEquals(4f, dockSlotPosition(3f, 2), 0.001f)
    }

    @Test
    fun theShorterDockKeepsAccessibleTargets() {
        assertTrue(DockIconOnlyItemMinHeight >= AppChrome.touchTarget)
        assertTrue(DockToolButtonSize < DockIconOnlyItemMinHeight)
    }
}
