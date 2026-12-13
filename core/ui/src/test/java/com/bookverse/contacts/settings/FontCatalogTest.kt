package com.bookverse.contacts.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FontCatalogTest {
    @Test
    fun retiredFontsResolveToTheirReplacements() {
        assertEquals("default", Fonts.canonicalFontKey("roboto"))
        assertEquals("noto_serif", Fonts.canonicalFontKey("roboto_serif"))
    }

    @Test
    fun availableFontsKeepTheirKey() {
        Fonts.getAvailableFonts().forEach { key ->
            assertEquals(key, Fonts.canonicalFontKey(key))
        }
    }

    @Test
    fun retiredFontsAreNotOffered() {
        val keys = FontCatalog.orderedKeys()
        listOf("roboto", "roboto_serif").forEach { assertFalse(it in keys) }
    }

    @Test
    fun catalogListsEveryAvailableFontOnce() {
        val keys = FontCatalog.orderedKeys()
        assertEquals(keys.toSet().size, keys.size)
        assertEquals(Fonts.getAvailableFonts().toSet(), keys.toSet())
    }

    @Test
    fun urbanistIsStillOffered() {
        assertEquals("urbanist", Fonts.canonicalFontKey("urbanist"))
        assertEquals(FontCategory.SANS, FontCatalog.category("urbanist"))
    }

    @Test
    fun atkinsonHyperlegibleIsRecommended() {
        assertTrue("atkinson_hyperlegible" in FontCatalog.recommended)
        assertEquals(FontCategory.RECOMMENDED, FontCatalog.category("atkinson_hyperlegible"))
    }
}
