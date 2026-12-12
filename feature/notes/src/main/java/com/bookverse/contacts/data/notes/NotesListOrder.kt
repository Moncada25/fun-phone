package com.bookverse.contacts.data.notes

import java.text.CollationKey
import java.text.Collator
import java.util.Locale

enum class NotesViewMode {
    LIST,
    GRID,
    ;

    companion object {
        fun fromName(name: String?): NotesViewMode = entries.firstOrNull { it.name == name } ?: LIST
    }
}

enum class NotesSortOrder {
    MODIFIED,
    CREATED,
    TITLE,
    ;

    companion object {
        fun fromName(name: String?): NotesSortOrder = entries.firstOrNull { it.name == name } ?: MODIFIED
    }
}

val Note.sortModifiedAt: Long
    get() = if (updatedAt > 0L) updatedAt else timestamp

val Note.sortCreatedAt: Long
    get() = if (createdAt > 0L) createdAt else timestamp

fun Note.sortDate(order: NotesSortOrder): Long? = when (order) {
    NotesSortOrder.MODIFIED -> sortModifiedAt
    NotesSortOrder.CREATED -> sortCreatedAt
    NotesSortOrder.TITLE -> null
}

fun sortNotes(
    notes: List<Note>,
    order: NotesSortOrder,
    locale: Locale = Locale.getDefault(),
): List<Note> {
    val pinnedFirst = compareByDescending<Note> { it.isPinned }
    return when (order) {
        NotesSortOrder.MODIFIED -> notes.sortedWith(pinnedFirst.thenByDescending { it.sortModifiedAt })
        NotesSortOrder.CREATED -> notes.sortedWith(pinnedFirst.thenByDescending { it.sortCreatedAt })
        NotesSortOrder.TITLE -> {
            val collator = Collator.getInstance(locale).apply { strength = Collator.PRIMARY }
            notes
                .map { note ->
                    val title = note.title.substringBefore('\n').trim()
                    TitleSortEntry(note, title.isEmpty(), collator.getCollationKey(title))
                }
                .sortedWith(
                    compareByDescending<TitleSortEntry> { it.note.isPinned }
                        .thenBy { it.blank }
                        .thenBy { it.key }
                        .thenByDescending { it.note.sortModifiedAt },
                )
                .map { it.note }
        }
    }
}

private class TitleSortEntry(
    val note: Note,
    val blank: Boolean,
    val key: CollationKey,
)
