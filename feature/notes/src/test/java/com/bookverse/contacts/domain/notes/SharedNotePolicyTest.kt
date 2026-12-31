package com.bookverse.contacts.domain.notes

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SharedNotePolicyTest {
    private val send = "android.intent.action.SEND"

    private fun draft(
        subject: String? = null,
        text: String? = null,
        action: String? = send,
        type: String? = "text/plain",
    ) = SharedNotePolicy.draft("id", action, type, subject, text)

    @Test
    fun putsTheSubjectAsTheFirstLine() {
        val draft = checkNotNull(draft(subject = "  Trip\n to  Cali ", text = "Bring\r\nwater\n"))

        assertEquals("Trip to Cali", draft.subject)
        assertEquals("Trip to Cali\n\nBring\nwater", draft.body)
        assertFalse(draft.shortened)
    }

    @Test
    fun doesNotRepeatASubjectThatTheTextAlreadyStartsWith() {
        assertEquals("Trip\nwater", draft(subject = "Trip", text = "Trip\nwater")?.body)
    }

    @Test
    fun worksWithOnlyTextOrOnlyASubject() {
        assertEquals("https://a.example", draft(text = "https://a.example", type = "Text/Plain; charset=utf-8")?.body)
        assertEquals("Trip", draft(subject = "Trip")?.body)
    }

    @Test
    fun ignoresEmptyTextAndOtherActionsOrTypes() {
        assertNull(draft(subject = " ", text = "\n"))
        assertNull(draft(text = "x", action = "android.intent.action.VIEW"))
        assertNull(draft(text = "x", type = "image/png"))
        assertNull(draft(text = "x", type = null))
    }

    @Test
    fun shortensVeryLongTextAndSaysSo() {
        val draft = checkNotNull(
            draft(subject = "s".repeat(SharedNotePolicy.SUBJECT_LIMIT * 2), text = "x".repeat(SharedNotePolicy.TEXT_LIMIT + 1)),
        )

        assertEquals(SharedNotePolicy.SUBJECT_LIMIT, draft.subject.length)
        assertEquals(SharedNotePolicy.TEXT_LIMIT, draft.text.length)
        assertTrue(draft.shortened)
    }

    @Test
    fun aPendingDraftIsTakenOnce() {
        val draft = checkNotNull(draft(text = "once"))
        PendingSharedNote.offer(draft)

        assertEquals(draft, PendingSharedNote.take())
        assertNull(PendingSharedNote.take())
    }

    @Test
    fun aNoteKeepsItsTitleWhileItsFirstLineIsTheSame() {
        val subject = "Notes from the meeting about the new office"

        assertEquals(subject, NoteTitlePolicy.titleFor("$subject\n\nBring water", subject))
        assertEquals("Another first line\nBring water", NoteTitlePolicy.titleFor("Another first line\nBring water home", subject))
        assertEquals("Short", NoteTitlePolicy.titleFor("Short", null))
        assertEquals("x".repeat(NoteTitlePolicy.DERIVED_TITLE_LENGTH), NoteTitlePolicy.titleFor("x".repeat(80), ""))
    }
}
