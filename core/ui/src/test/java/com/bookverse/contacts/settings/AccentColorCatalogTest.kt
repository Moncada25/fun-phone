package com.bookverse.contacts.settings

import androidx.compose.ui.graphics.Color
import com.bookverse.contacts.ui.theme.MonochromeAccentSeed
import org.junit.Assert.assertEquals
import org.junit.Test

class AccentColorCatalogTest {
    private val blue = Color(0xFF1E88E5)

    @Test
    fun missingNameResolvesToDefaultBlue() {
        assertEquals(blue, AccentColorCatalog.resolve(null, null))
    }

    @Test
    fun paletteNameResolvesToItsColor() {
        assertEquals(Color(0xFF009688), AccentColorCatalog.resolve("teal", null))
    }

    @Test
    fun paletteNameIgnoresStoredCustomValue() {
        val stored = Color(0xFF123456).value.toString()
        assertEquals(Color(0xFF43A047), AccentColorCatalog.resolve("green", stored))
    }

    @Test
    fun unknownNameFallsBackToBlue() {
        assertEquals(blue, AccentColorCatalog.resolve("not_a_color", null))
    }

    @Test
    fun customNameParsesStoredValue() {
        val custom = Color(0xFF123456)
        assertEquals(custom, AccentColorCatalog.resolve("custom", custom.value.toString()))
    }

    @Test
    fun customNameWithInvalidValueFallsBackToBlue() {
        assertEquals(blue, AccentColorCatalog.resolve("custom", "not-a-number"))
    }

    @Test
    fun customNameWithoutValueFallsBackToBlue() {
        assertEquals(blue, AccentColorCatalog.resolve("custom", null))
    }

    @Test
    fun monochromeNameResolvesToTheMonochromeSeed() {
        assertEquals(MonochromeAccentSeed, AccentColorCatalog.resolve("monochrome", null))
    }

    @Test
    fun catalogKeepsEveryPaletteEntry() {
        assertEquals(34, AccentColorCatalog.colors.size)
        assertEquals(blue, AccentColorCatalog.colors["blue"])
        assertEquals(Color(0xFF62666D), AccentColorCatalog.colors["graphite"])
    }
}
