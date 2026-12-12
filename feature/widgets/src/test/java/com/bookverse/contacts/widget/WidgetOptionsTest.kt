package com.bookverse.contacts.widget

import androidx.datastore.preferences.core.mutablePreferencesOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WidgetOptionsTest {
    private data class FakeNote(val id: Int, val folderId: Long?)

    private data class FakeCall(val id: Int, val missed: Boolean)

    @Test
    fun emptyPreferencesKeepTheCurrentWidgetBehavior() {
        val options = mutablePreferencesOf().toWidgetOptions()

        assertEquals(WidgetOptions(), options)
        assertEquals(100, options.backgroundOpacity)
        assertEquals(1f, options.backgroundAlpha)
        assertEquals(WidgetColorSource.SYSTEM, options.colorSource)
        assertNull(options.notesFolderId)
        assertEquals(12, options.notesCount)
        assertEquals(true, options.showFavoriteNames)
        assertEquals(false, options.onlyMissedCalls)
    }

    @Test
    fun optionsRoundTripThroughPreferences() {
        val options = WidgetOptions(
            backgroundOpacity = 70,
            colorSource = WidgetColorSource.APP_ACCENT,
            notesFolderId = 7L,
            notesCount = 4,
            showFavoriteNames = false,
            onlyMissedCalls = true,
        )
        val preferences = mutablePreferencesOf().apply { putWidgetOptions(options) }

        assertEquals(options, preferences.toWidgetOptions())
    }

    @Test
    fun savingAllFoldersRemovesTheStoredFolder() {
        val preferences = mutablePreferencesOf().apply {
            putWidgetOptions(WidgetOptions(notesFolderId = 7L))
            putWidgetOptions(WidgetOptions(notesFolderId = null))
        }

        assertNull(preferences[WidgetOptionKeys.notesFolderId])
        assertNull(preferences.toWidgetOptions().notesFolderId)
    }

    @Test
    fun outOfRangeValuesSnapToTheNearestChoice() {
        val preferences = mutablePreferencesOf().apply {
            this[WidgetOptionKeys.backgroundOpacity] = 0
            this[WidgetOptionKeys.notesCount] = 99
            this[WidgetOptionKeys.notesFolderId] = -1L
            this[WidgetOptionKeys.colorSource] = "RAINBOW"
        }
        val options = preferences.toWidgetOptions()

        assertEquals(50, options.backgroundOpacity)
        assertEquals(12, options.notesCount)
        assertNull(options.notesFolderId)
        assertEquals(WidgetColorSource.SYSTEM, options.colorSource)
        assertEquals(85, WidgetOptions(backgroundOpacity = 90).normalized().backgroundOpacity)
        assertEquals(4, WidgetOptions(notesCount = 1).normalized().notesCount)
        assertEquals(8, WidgetOptions(notesCount = 7).normalized().notesCount)
    }

    @Test
    fun missingFolderFallsBackToAllFolders() {
        val options = WidgetOptions(notesFolderId = 7L)

        assertEquals(7L, options.effectiveNotesFolderId(setOf(3L, 7L)))
        assertNull(options.effectiveNotesFolderId(setOf(3L)))
        assertNull(WidgetOptions().effectiveNotesFolderId(setOf(3L)))
    }

    @Test
    fun defaultNotesSelectionTakesTheFirstTwelve() {
        val notes = (1..30).map { FakeNote(it, if (it % 2 == 0) 2L else null) }

        val selected = selectWidgetNotes(notes, setOf(2L), WidgetOptions(), FakeNote::folderId)

        assertEquals(notes.take(12), selected)
    }

    @Test
    fun notesSelectionFiltersByFolderAndCount() {
        val notes = (1..30).map { FakeNote(it, if (it % 2 == 0) 2L else 5L) }
        val options = WidgetOptions(notesFolderId = 2L, notesCount = 4)

        val selected = selectWidgetNotes(notes, setOf(2L, 5L), options, FakeNote::folderId)

        assertEquals(listOf(2, 4, 6, 8), selected.map { it.id })
    }

    @Test
    fun notesSelectionIgnoresADeletedFolder() {
        val notes = (1..6).map { FakeNote(it, 5L) }
        val options = WidgetOptions(notesFolderId = 2L, notesCount = 4)

        val selected = selectWidgetNotes(notes, setOf(5L), options, FakeNote::folderId)

        assertEquals(listOf(1, 2, 3, 4), selected.map { it.id })
    }

    @Test
    fun noteCandidatesGiveTheSameSelectionAsTheFullList() {
        val notes = (1..200).map { FakeNote(it, listOf(null, 1L, 2L, 3L)[it % 4]) }
        val candidates = widgetNoteCandidates(notes, FakeNote::folderId)
        val folderIds = setOf(1L, 2L, 3L)

        assertEquals(12 + 3 * 12 - 9, candidates.size)
        for (folderId in listOf(null, 1L, 2L, 3L, 9L)) {
            for (count in WidgetOptions.NOTES_COUNT_CHOICES) {
                val options = WidgetOptions(notesFolderId = folderId, notesCount = count)
                assertEquals(
                    selectWidgetNotes(notes, folderIds, options, FakeNote::folderId),
                    selectWidgetNotes(candidates, folderIds, options, FakeNote::folderId),
                )
            }
        }
    }

    @Test
    fun callsSelectionKeepsRecentCallsByDefault() {
        val recent = listOf(FakeCall(1, false), FakeCall(2, true))

        assertEquals(recent, selectWidgetCalls(recent, null, onlyMissed = false, isMissed = FakeCall::missed))
    }

    @Test
    fun callsSelectionPrefersTheMissedQuery() {
        val recent = listOf(FakeCall(1, false), FakeCall(2, true))
        val missed = listOf(FakeCall(2, true), FakeCall(9, true))

        assertEquals(missed, selectWidgetCalls(recent, missed, onlyMissed = true, isMissed = FakeCall::missed))
        assertEquals(
            listOf(FakeCall(2, true)),
            selectWidgetCalls(recent, null, onlyMissed = true, isMissed = FakeCall::missed),
        )
    }

    @Test
    fun providerClassNamesMapToWidgetKinds() {
        assertEquals(
            WidgetKind.FAVORITES,
            WidgetKind.fromProviderClassName("com.bookverse.contacts.widget.FavoritesWidgetProvider"),
        )
        assertEquals(
            WidgetKind.NOTES,
            WidgetKind.fromProviderClassName("com.bookverse.contacts.widget.NotesWidgetReceiver"),
        )
        assertEquals(
            WidgetKind.RECENT_CALLS,
            WidgetKind.fromProviderClassName("com.bookverse.contacts.widget.RecentCallsWidgetReceiver"),
        )
        assertEquals(
            WidgetKind.EXPENSES,
            WidgetKind.fromProviderClassName("com.bookverse.contacts.widget.ExpensesWidgetReceiver"),
        )
        assertNull(WidgetKind.fromProviderClassName("com.example.Other"))
        assertNull(WidgetKind.fromProviderClassName(null))
    }
}
