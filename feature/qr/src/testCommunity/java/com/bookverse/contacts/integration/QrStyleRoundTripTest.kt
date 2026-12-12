package com.bookverse.contacts.integration

import com.bookverse.contacts.utils.QR_DEFAULT_SIZE
import com.bookverse.contacts.utils.QR_QUIET_ZONE_MODULES
import com.bookverse.contacts.utils.QrModuleShape
import com.bookverse.contacts.utils.QrPresetColor
import com.bookverse.contacts.utils.QrStyle
import com.bookverse.contacts.utils.encodeQrModules
import com.bookverse.contacts.utils.renderQrPixels
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class QrStyleRoundTripTest {
    private val reader = ZxingQrReader(tryHarder = true)

    @Test
    fun everyShapeAndPresetColorDecodesBackToTheContent() {
        CONTENTS.forEach { content ->
            QrModuleShape.entries.forEach { shape ->
                QrPresetColor.entries.forEach { preset ->
                    val pixels = renderQrPixels(content, QrStyle(preset.argb, shape), SIZE)
                    val decoded = reader.decodeArgb(pixels, SIZE, SIZE)
                    assertEquals("$shape ${preset.name}", content, decoded?.rawValue)
                }
            }
        }
    }

    @Test
    fun everyShapeDecodesAtTheDefaultExportSize() {
        QrModuleShape.entries.forEach { shape ->
            val pixels = renderQrPixels(CONTENTS.last(), QrStyle(moduleShape = shape))
            val decoded = reader.decodeArgb(pixels, QR_DEFAULT_SIZE, QR_DEFAULT_SIZE)
            assertEquals(shape.name, CONTENTS.last(), decoded?.rawValue)
        }
    }

    @Test
    fun quietZoneStaysWhiteAndOutputIsOpaque() {
        val content = CONTENTS.first()
        val totalModules = encodeQrModules(content).size + QR_QUIET_ZONE_MODULES * 2
        val quietPixels = SIZE * QR_QUIET_ZONE_MODULES / totalModules - 1
        QrModuleShape.entries.forEach { shape ->
            val pixels = renderQrPixels(content, QrStyle(QrPresetColor.NAVY.argb, shape), SIZE)
            assertTrue(pixels.all { it ushr 24 == 0xFF })
            for (y in 0 until SIZE) {
                for (x in 0 until SIZE) {
                    val inQuietZone = x < quietPixels || y < quietPixels ||
                        x >= SIZE - quietPixels || y >= SIZE - quietPixels
                    if (inQuietZone) {
                        assertEquals("$shape $x,$y", WHITE, pixels[y * SIZE + x])
                    }
                }
            }
        }
    }

    private companion object {
        const val SIZE = 512
        const val WHITE = 0xFFFFFFFF.toInt()
        val CONTENTS = listOf(
            "Hola Fun Phone",
            "https://example.com/fun-phone?ref=qr&lang=es",
            "WIFI:T:WPA;S:Casa Ñandú;P:contraseña-segura-123;;",
        )
    }
}
