package com.bookverse.contacts.data.notes

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Locale

class NotesListOrderTest {
    private fun note(
        id: Long,
        title: String = "",
        timestamp: Long = 0L,
        createdAt: Long = 0L,
        updatedAt: Long = 0L,
        pinned: Boolean = false,
    ) = Note(
        id = id,
        title = title,
        timestamp = timestamp,
        createdAt = createdAt,
        updatedAt = updatedAt,
        isPinned = pinned,
    )

    private fun ids(notes: List<Note>, order: NotesSortOrder) =
        sortNotes(notes, order, Locale.ENGLISH).map { it.id }

    @Test
    fun viewModeFromName_unknownOrNull_fallsBackToList() {
        assertEquals(NotesViewMode.LIST, NotesViewMode.fromName(null))
        assertEquals(NotesViewMode.LIST, NotesViewMode.fromName("TABLE"))
        assertEquals(NotesViewMode.GRID, NotesViewMode.fromName("GRID"))
    }

    @Test
    fun sortOrderFromName_unknownOrNull_fallsBackToModified() {
        assertEquals(NotesSortOrder.MODIFIED, NotesSortOrder.fromName(null))
        assertEquals(NotesSortOrder.MODIFIED, NotesSortOrder.fromName(""))
        assertEquals(NotesSortOrder.TITLE, NotesSortOrder.fromName("TITLE"))
        assertEquals(NotesSortOrder.CREATED, NotesSortOrder.fromName("CREATED"))
    }

    @Test
    fun sortNotes_everyOrder_keepsPinnedFirst() {
        val notes = listOf(
            note(1, title = "Alpha", timestamp = 300, createdAt = 300, updatedAt = 300),
            note(2, title = "Zulu", timestamp = 100, createdAt = 100, updatedAt = 100, pinned = true),
            note(3, title = "Mike", timestamp = 200, createdAt = 200, updatedAt = 200),
        )

        NotesSortOrder.entries.forEach { order ->
            assertEquals(order.name, 2L, ids(notes, order).first())
        }
    }

    @Test
    fun sortNotes_modified_usesUpdatedAtNewestFirst() {
        val notes = listOf(
            note(1, timestamp = 100, updatedAt = 100),
            note(2, timestamp = 50, updatedAt = 400),
            note(3, timestamp = 300, updatedAt = 300),
        )

        assertEquals(listOf(2L, 3L, 1L), ids(notes, NotesSortOrder.MODIFIED))
    }

    @Test
    fun sortNotes_modified_fallsBackToTimestampWhenUpdatedAtIsZero() {
        val notes = listOf(
            note(1, timestamp = 100),
            note(2, timestamp = 300),
            note(3, timestamp = 50, updatedAt = 200),
        )

        assertEquals(listOf(2L, 3L, 1L), ids(notes, NotesSortOrder.MODIFIED))
    }

    @Test
    fun sortNotes_modified_keepsIncomingOrderOnTies() {
        val notes = listOf(
            note(1, timestamp = 100, pinned = true),
            note(2, timestamp = 100, pinned = true),
            note(3, timestamp = 100),
            note(4, timestamp = 100),
        )

        assertEquals(listOf(1L, 2L, 3L, 4L), ids(notes, NotesSortOrder.MODIFIED))
    }

    @Test
    fun sortNotes_created_fallsBackToTimestampWhenCreatedAtIsZero() {
        val notes = listOf(
            note(1, timestamp = 500, createdAt = 100, updatedAt = 500),
            note(2, timestamp = 300),
            note(3, timestamp = 400, createdAt = 200, updatedAt = 400),
        )

        assertEquals(listOf(2L, 3L, 1L), ids(notes, NotesSortOrder.CREATED))
    }

    @Test
    fun sortNotes_title_ignoresCaseAndAccents() {
        val notes = listOf(
            note(1, title = "zebra"),
            note(2, title = "Émile"),
            note(3, title = "apple"),
            note(4, title = "Banana"),
            note(5, title = "eagle"),
        )

        assertEquals(listOf(3L, 4L, 5L, 2L, 1L), ids(notes, NotesSortOrder.TITLE))
    }

    @Test
    fun sortNotes_title_putsBlankTitlesLast() {
        val notes = listOf(
            note(1, title = "   ", timestamp = 900),
            note(2, title = "beta"),
            note(3, title = ""),
            note(4, title = "Alpha"),
        )

        assertEquals(listOf(4L, 2L, 1L, 3L), ids(notes, NotesSortOrder.TITLE))
    }

    @Test
    fun sortNotes_title_breaksTiesByNewest() {
        val notes = listOf(
            note(1, title = "Café", timestamp = 100),
            note(2, title = "cafe", timestamp = 300),
            note(3, title = "CAFE", timestamp = 50, updatedAt = 200),
        )

        assertEquals(listOf(2L, 3L, 1L), ids(notes, NotesSortOrder.TITLE))
    }

    @Test
    fun sortNotes_title_usesOnlyTheFirstLine() {
        val notes = listOf(
            note(1, title = "b\naaa"),
            note(2, title = "a\nzzz"),
        )

        assertEquals(listOf(2L, 1L), ids(notes, NotesSortOrder.TITLE))
    }
}
