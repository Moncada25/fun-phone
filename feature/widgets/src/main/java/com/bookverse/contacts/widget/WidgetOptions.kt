package com.bookverse.contacts.widget

import androidx.compose.runtime.Immutable
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlin.math.abs

enum class WidgetKind {
    FAVORITES,
    NOTES,
    RECENT_CALLS,
    EXPENSES,
    ;

    companion object {
        fun fromProviderClassName(className: String?): WidgetKind? = when (className) {
            FavoritesWidgetProvider::class.java.name -> FAVORITES
            NotesWidgetReceiver::class.java.name -> NOTES
            RecentCallsWidgetReceiver::class.java.name -> RECENT_CALLS
            ExpensesWidgetReceiver::class.java.name -> EXPENSES
            else -> null
        }
    }
}

enum class WidgetColorSource {
    SYSTEM,
    APP_ACCENT,
    ;

    companion object {
        fun fromName(name: String?): WidgetColorSource = entries.firstOrNull { it.name == name } ?: SYSTEM
    }
}

@Immutable
data class WidgetOptions(
    val backgroundOpacity: Int = DEFAULT_OPACITY,
    val colorSource: WidgetColorSource = WidgetColorSource.SYSTEM,
    val notesFolderId: Long? = null,
    val notesCount: Int = DEFAULT_NOTES_COUNT,
    val showFavoriteNames: Boolean = true,
    val onlyMissedCalls: Boolean = false,
) {
    val backgroundAlpha: Float
        get() = backgroundOpacity / 100f

    fun normalized(): WidgetOptions = copy(
        backgroundOpacity = nearest(OPACITY_CHOICES, backgroundOpacity),
        notesFolderId = notesFolderId?.takeIf { it > 0 },
        notesCount = nearest(NOTES_COUNT_CHOICES, notesCount),
    )

    fun effectiveNotesFolderId(existingFolderIds: Collection<Long>): Long? =
        notesFolderId?.takeIf { it in existingFolderIds }

    companion object {
        const val DEFAULT_OPACITY = 100
        const val DEFAULT_NOTES_COUNT = 12
        val OPACITY_CHOICES = listOf(100, 85, 70, 50)
        val NOTES_COUNT_CHOICES = listOf(4, 8, 12)

        private fun nearest(choices: List<Int>, value: Int): Int = choices.minBy { abs(it - value) }
    }
}

object WidgetOptionKeys {
    val backgroundOpacity = intPreferencesKey("widget_background_opacity")
    val colorSource = stringPreferencesKey("widget_color_source")
    val notesFolderId = longPreferencesKey("widget_notes_folder_id")
    val notesCount = intPreferencesKey("widget_notes_count")
    val showFavoriteNames = booleanPreferencesKey("widget_favorites_show_names")
    val onlyMissedCalls = booleanPreferencesKey("widget_calls_only_missed")
}

fun Preferences.toWidgetOptions(): WidgetOptions = WidgetOptions(
    backgroundOpacity = this[WidgetOptionKeys.backgroundOpacity] ?: WidgetOptions.DEFAULT_OPACITY,
    colorSource = WidgetColorSource.fromName(this[WidgetOptionKeys.colorSource]),
    notesFolderId = this[WidgetOptionKeys.notesFolderId],
    notesCount = this[WidgetOptionKeys.notesCount] ?: WidgetOptions.DEFAULT_NOTES_COUNT,
    showFavoriteNames = this[WidgetOptionKeys.showFavoriteNames] ?: true,
    onlyMissedCalls = this[WidgetOptionKeys.onlyMissedCalls] ?: false,
).normalized()

fun MutablePreferences.putWidgetOptions(options: WidgetOptions) {
    val normalized = options.normalized()
    this[WidgetOptionKeys.backgroundOpacity] = normalized.backgroundOpacity
    this[WidgetOptionKeys.colorSource] = normalized.colorSource.name
    val folderId = normalized.notesFolderId
    if (folderId == null) remove(WidgetOptionKeys.notesFolderId) else this[WidgetOptionKeys.notesFolderId] = folderId
    this[WidgetOptionKeys.notesCount] = normalized.notesCount
    this[WidgetOptionKeys.showFavoriteNames] = normalized.showFavoriteNames
    this[WidgetOptionKeys.onlyMissedCalls] = normalized.onlyMissedCalls
}

internal fun <T> widgetNoteCandidates(notes: List<T>, folderOf: (T) -> Long?): List<T> {
    val limit = WidgetOptions.NOTES_COUNT_CHOICES.max()
    val perFolder = HashMap<Long, Int>()
    return notes.filterIndexed { index, note ->
        val folderId = folderOf(note)
        val folderCount = if (folderId == null) 0 else (perFolder[folderId] ?: 0) + 1
        if (folderId != null) perFolder[folderId] = folderCount
        index < limit || folderCount in 1..limit
    }
}

internal fun <T> selectWidgetNotes(
    notes: List<T>,
    existingFolderIds: Collection<Long>,
    options: WidgetOptions,
    folderOf: (T) -> Long?,
): List<T> {
    val folderId = options.effectiveNotesFolderId(existingFolderIds)
    val inFolder = if (folderId == null) notes else notes.filter { folderOf(it) == folderId }
    return inFolder.take(options.normalized().notesCount)
}

internal fun <T> selectWidgetCalls(recent: List<T>, missed: List<T>?, onlyMissed: Boolean, isMissed: (T) -> Boolean): List<T> =
    if (onlyMissed) missed ?: recent.filter(isMissed) else recent
