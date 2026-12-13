package com.bookverse.contacts.ui.screens.settings

import org.junit.Assert.assertEquals
import org.junit.Test

class SettingsValuePlacementTest {
    private fun place(titleWidth: Int, valueWidth: Int) = settingsValuePlacement(
        availableWidth = 600,
        titleWidth = titleWidth,
        valueWidth = valueWidth,
        gap = 20,
        minInlineWidth = 180,
    )

    @Test
    fun shortValueStaysBesideTheTitle() {
        assertEquals(SettingsValuePlacement(inline = true, valueMaxWidth = 280), place(300, 120))
    }

    @Test
    fun longValueIsTruncatedBesideTheTitleWithoutTakingTitleSpace() {
        assertEquals(SettingsValuePlacement(inline = true, valueMaxWidth = 280), place(300, 900))
    }

    @Test
    fun valueMovesBelowWhenTheTitleLeavesNoUsefulRoom() {
        assertEquals(SettingsValuePlacement(inline = false, valueMaxWidth = 600), place(500, 900))
    }

    @Test
    fun valueMovesBelowWhenTheTitleWraps() {
        assertEquals(SettingsValuePlacement(inline = false, valueMaxWidth = 600), place(600, 60))
    }
}
