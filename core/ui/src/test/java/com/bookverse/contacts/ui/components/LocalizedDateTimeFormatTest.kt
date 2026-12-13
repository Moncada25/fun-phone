package com.bookverse.contacts.ui.components

import java.time.LocalDateTime
import java.time.ZoneOffset
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalizedDateTimeFormatTest {
    private val epochMillis = LocalDateTime.of(2026, 12, 9, 18, 58)
        .toInstant(ZoneOffset.UTC)
        .toEpochMilli()

    private fun format(locale: Locale): String =
        localizedDateTimeFormatter(locale).formatEpochMillis(epochMillis, ZoneOffset.UTC)

    @Test
    fun englishSpellsTheMonthInsteadOfANumericMonthFirstDate() {
        val text = format(Locale.US)
        assertTrue(text, text.startsWith("Dec 9, 2026"))
        assertFalse(text, text.contains("12/09"))
    }

    @Test
    fun publishedLanguagesNeverPutTheMonthBeforeTheDayInNumbers() {
        listOf(Locale.US, Locale("es"), Locale.GERMAN, Locale.FRENCH, Locale("pt", "BR")).forEach { locale ->
            val text = format(locale)
            assertFalse("$locale: $text", Regex("""\b12[/.-]0?9\b""").containsMatchIn(text))
            assertTrue("$locale: $text", text.contains("2026"))
        }
    }

    @Test
    fun footerShowsUpdatedOnlyWhenItDiffersFromCreated() {
        assertEquals(
            listOf("Created: A"),
            timestampFooterLines("Created", "A", "Updated", "A"),
        )
        assertEquals(
            listOf("Created: A", "Updated: B"),
            timestampFooterLines("Created", "A", "Updated", "B"),
        )
    }
}
