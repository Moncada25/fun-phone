package com.bookverse.contacts.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QRContentClassifierTest {
    @Test
    fun shouldClassifyHttpUrlAsWebUrl() {
        assertEquals(
            QRContentType.WEB_URL,
            QRContentClassifier.classify("https://www.crunchyroll.com/activate"),
        )
    }

    @Test
    fun shouldClassifyCustomSchemeAsAppDeepLink() {
        assertEquals(
            QRContentType.APP_DEEP_LINK,
            QRContentClassifier.classify("crunchyroll://login?code=abc"),
        )
    }

    @Test
    fun shouldTreatLabelledTextAndContactCardsAsText() {
        val texts = listOf(
            "BEGIN:VCARD\nVERSION:3.0\nFN:Ada\nEND:VCARD",
            "MECARD:N:Ada;TEL:123;;",
            "Note: hi",
            "Total: 25 EUR",
            "Meeting:5pm",
        )
        for (text in texts) {
            assertEquals(text, QRContentType.TEXT, QRContentClassifier.classify(text))
        }
    }

    @Test
    fun shouldKeepWellKnownOpaqueSchemesOpenable() {
        for (link in listOf("tel:+123", "mailto:a@b.c", "geo:4.6,-74.0", "myapp://x", "otpauth://totp/a?secret=b")) {
            assertEquals(link, QRContentType.APP_DEEP_LINK, QRContentClassifier.classify(link))
        }
    }

    @Test
    fun shouldClassifyIntentUriAsIntentUri() {
        assertEquals(
            QRContentType.INTENT_URI,
            QRContentClassifier.classify(
                "intent://login#Intent;scheme=crunchyroll;package=com.crunchyroll.crunchyroid;end",
            ),
        )
    }

    @Test
    fun shouldRecognizeSchemelessWebUrl() {
        assertEquals(
            QRContentType.WEB_URL,
            QRContentClassifier.classify("www.crunchyroll.com/activate"),
        )
        assertEquals(
            "https://www.crunchyroll.com/activate",
            QRContentClassifier.normalizeForOpening("www.crunchyroll.com/activate"),
        )
    }

    @Test
    fun shouldAddASchemeToAWebAddressWithAPort() {
        assertEquals(
            "https://example.com:8080/activate",
            QRContentClassifier.normalizeForOpening("example.com:8080/activate"),
        )
        assertEquals(
            "http://example.com:8080/activate",
            QRContentClassifier.normalizeForOpening("http://example.com:8080/activate"),
        )
    }

    @Test
    fun shouldUseTheReaderUrlHintForSchemelessUrl() {
        assertEquals(
            QRContentType.WEB_URL,
            QRContentClassifier.classify("activate.example", detectedAsUrl = true),
        )
        assertTrue(
            QRContentClassifier.isOpenable("activate.example", detectedAsUrl = true),
        )
    }

    @Test
    fun shouldKeepPlainTextAsNonOpenable() {
        assertEquals(
            QRContentType.TEXT,
            QRContentClassifier.classify("login code 123456"),
        )
        assertFalse(QRContentClassifier.isOpenable("login code 123456"))
        assertEquals(null, QRContentClassifier.normalizeForOpening("login code 123456"))
    }
}
