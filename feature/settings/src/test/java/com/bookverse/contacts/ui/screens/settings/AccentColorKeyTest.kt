package com.bookverse.contacts.ui.screens.settings

import androidx.compose.ui.graphics.Color
import com.bookverse.contacts.settings.AccentColorCatalog
import com.bookverse.contacts.ui.theme.DarkBackgroundColor
import com.bookverse.contacts.ui.theme.DarkSurfaceColor
import com.bookverse.contacts.ui.theme.DarkTextColor
import com.bookverse.contacts.ui.theme.LightBackgroundColor
import com.bookverse.contacts.ui.theme.LightSurfaceColor
import com.bookverse.contacts.ui.theme.LightTextColor
import com.bookverse.contacts.ui.theme.MonochromeAccentSeed
import com.bookverse.contacts.ui.theme.createAccentPalette
import org.junit.Assert.assertEquals
import org.junit.Test

class AccentColorKeyTest {
    @Test
    fun monochromeStaysSelectedInLightAndDarkThemes() {
        listOf(
            Triple(LightBackgroundColor, LightSurfaceColor, LightTextColor) to false,
            Triple(DarkBackgroundColor, DarkSurfaceColor, DarkTextColor) to true,
        ).forEach { (colors, isDark) ->
            val palette = createAccentPalette(
                seed = MonochromeAccentSeed,
                background = colors.first,
                surface = colors.second,
                onBackground = colors.third,
                isDark = isDark,
            )

            assertEquals(
                AccentColorCatalog.MONOCHROME_NAME,
                accentColorKey(palette.requestedSeed, AccentColorCatalog.colors, dynamicColor = false),
            )
        }
    }

    @Test
    fun nestedThemeKeepsMonochromeWhenFedTheOuterRequestedSeed() {
        val outer = createAccentPalette(
            seed = MonochromeAccentSeed,
            background = DarkBackgroundColor,
            surface = DarkSurfaceColor,
            onBackground = DarkTextColor,
            isDark = true,
        )
        val inner = createAccentPalette(
            seed = outer.requestedSeed,
            background = DarkBackgroundColor,
            surface = DarkSurfaceColor,
            onBackground = DarkTextColor,
            isDark = true,
        )

        assertEquals(
            AccentColorCatalog.MONOCHROME_NAME,
            accentColorKey(inner.requestedSeed, AccentColorCatalog.colors, dynamicColor = false),
        )
    }

    @Test
    fun unknownSeedIsCustomAndWallpaperWinsWhenDynamic() {
        val custom = Color(0xFF123456)

        assertEquals(ACCENT_KEY_CUSTOM, accentColorKey(custom, AccentColorCatalog.colors, dynamicColor = false))
        assertEquals(ACCENT_KEY_WALLPAPER, accentColorKey(custom, AccentColorCatalog.colors, dynamicColor = true))
    }
}
