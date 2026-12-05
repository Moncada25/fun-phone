package com.bookverse.contacts.data.notes

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NoteListPreviewTest {
    @Test
    fun notePreview_returnsTextAfterTheTitle() {
        assertEquals(
            "second line and more",
            notePreview("First line", "<p>First line</p><p>second line</p><p>and more</p>"),
        )
    }

    @Test
    fun notePreview_contentEqualToTitle_isNull() {
        assertNull(notePreview("Only this", "<p>Only this</p>"))
    }

    @Test
    fun notePreview_titleCutMidSentence_continuesFromTheCut() {
        assertEquals("fox jumps", notePreview("The quick brown", "<p>The quick brown fox jumps</p>"))
    }

    @Test
    fun notePreview_titleNotAPrefix_returnsWholeText() {
        assertEquals("Body & more", notePreview("Custom title", "<p>Body &amp; more</p>"))
    }

    @Test
    fun notePreview_titleSpanningTwoLines_startsAfterTheFirstLine() {
        assertEquals(
            "Milk, bread and eggs",
            notePreview("Shopping today\nMilk, bread an", "<p>Shopping today</p><p>Milk, bread and eggs</p>"),
        )
    }

    @Test
    fun notePreview_isCappedInLength() {
        val preview = notePreview("T", "<p>T ${"a".repeat(500)}</p>")
        assertEquals(NOTE_PREVIEW_MAX_LENGTH, preview?.length)
    }
}
