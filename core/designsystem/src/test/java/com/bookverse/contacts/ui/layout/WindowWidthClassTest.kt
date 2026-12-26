package com.bookverse.contacts.ui.layout

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WindowWidthClassTest {
    @Test
    fun phonesInPortraitAndLandscapeAreCompactUpTo599dp() {
        listOf(0f, 360f, 411f, 599.9f).forEach { width ->
            assertEquals(WindowWidthClass.COMPACT, WindowWidthClass.from(width))
        }
    }

    @Test
    fun smallTabletsAndUnfoldedPortraitAreMedium() {
        listOf(600f, 673f, 800f, 839.9f).forEach { width ->
            assertEquals(WindowWidthClass.MEDIUM, WindowWidthClass.from(width))
        }
    }

    @Test
    fun largeTabletsAndLandscapeFoldablesAreExpanded() {
        listOf(840f, 1000f, 1280f).forEach { width ->
            assertEquals(WindowWidthClass.EXPANDED, WindowWidthClass.from(width))
        }
    }

    @Test
    fun onlyCompactKeepsTheBottomDockAndOnlyExpandedSplitsTheScreen() {
        assertFalse(WindowWidthClass.COMPACT.usesNavigationRail)
        assertTrue(WindowWidthClass.MEDIUM.usesNavigationRail)
        assertTrue(WindowWidthClass.EXPANDED.usesNavigationRail)
        assertFalse(WindowWidthClass.COMPACT.showsTwoPanes)
        assertFalse(WindowWidthClass.MEDIUM.showsTwoPanes)
        assertTrue(WindowWidthClass.EXPANDED.showsTwoPanes)
    }
}
