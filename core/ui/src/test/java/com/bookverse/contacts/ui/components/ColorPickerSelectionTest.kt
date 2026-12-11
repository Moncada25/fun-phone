package com.bookverse.contacts.ui.components

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ColorPickerSelectionTest {
    @Test
    fun matchesIdenticalAndRoundedColors() {
        assertTrue(argbColorsMatch(0xFF2196F3.toInt(), 0xFF2196F3.toInt()))
        assertTrue(argbColorsMatch(0xFF2196F3.toInt(), 0xFF2297F2.toInt()))
    }

    @Test
    fun rejectsDifferentColors() {
        assertFalse(argbColorsMatch(0xFF2196F3.toInt(), 0xFF1565C0.toInt()))
        assertFalse(argbColorsMatch(0xFF2196F3.toInt(), 0x002196F3))
    }
}
