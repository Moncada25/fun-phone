package com.bookverse.contacts.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class QrStyleContrastTest {
    @Test
    fun blackHasMaximumContrastAndPasses() {
        assertEquals(21.0, qrContrastAgainstWhite(BLACK), 0.001)
        assertTrue(isScannableQrColor(BLACK))
    }

    @Test
    fun lightColorsFail() {
        assertFalse(isScannableQrColor(WHITE))
        assertFalse(isScannableQrColor(YELLOW))
        assertFalse(isScannableQrColor(LIGHT_GRAY))
    }

    @Test
    fun translucentColorsFail() {
        assertFalse(isScannableQrColor(0x80000000.toInt()))
    }

    @Test
    fun thresholdSitsAtFourAndAHalfToOne() {
        assertTrue(isScannableQrColor(0xFF767676.toInt()))
        assertFalse(isScannableQrColor(0xFF777777.toInt()))
    }

    @Test
    fun everyPresetPasses() {
        QrPresetColor.entries.forEach { preset ->
            assertTrue(preset.name, isScannableQrColor(preset.argb))
        }
    }

    @Test
    fun defaultStyleIsBlackSquares() {
        assertEquals(QrStyle(QrPresetColor.BLACK.argb, QrModuleShape.SQUARE), QrStyle())
    }

    @Test
    fun rendererRejectsColorsThatFailTheRule() {
        assertThrows(IllegalArgumentException::class.java) {
            renderQrPixels("content", QrStyle(colorArgb = YELLOW), size = 256)
        }
    }

    private companion object {
        const val BLACK = 0xFF000000.toInt()
        const val WHITE = 0xFFFFFFFF.toInt()
        const val YELLOW = 0xFFFFEB3B.toInt()
        const val LIGHT_GRAY = 0xFFBDBDBD.toInt()
    }
}
