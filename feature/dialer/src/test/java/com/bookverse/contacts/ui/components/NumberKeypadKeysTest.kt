package com.bookverse.contacts.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test

class NumberKeypadKeysTest {
    @Test
    fun lettersFollowTheTelephoneKeypadLayout() {
        assertEquals("ABC", keypadKeyLetters("2"))
        assertEquals("PQRS", keypadKeyLetters("7"))
        assertEquals("WXYZ", keypadKeyLetters("9"))
        assertEquals("", keypadKeyLetters("0"))
        assertEquals("", keypadKeyLetters("1"))
        assertEquals("", keypadKeyLetters("*"))
    }

    @Test
    fun spokenLabelNamesSymbolsAndIncludesLetters() {
        assertEquals("Star", spoken("*"))
        assertEquals("Pound", spoken("#"))
        assertEquals("1, Voicemail", spoken("1"))
        assertEquals("5, JKL", spoken("5"))
        assertEquals("0", spoken("0"))
    }

    private fun spoken(key: String) = keypadKeySpokenLabel(
        key = key,
        starLabel = "Star",
        poundLabel = "Pound",
        voicemailLabel = "Voicemail",
    )
}
