package com.bookverse.contacts.data.notes

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

class NotesListPreferences(
    private val dataStore: DataStore<Preferences>,
) {
    val viewMode: Flow<NotesViewMode> = dataStore.data
        .map { preferences -> NotesViewMode.fromName(preferences[VIEW_MODE_KEY]) }
        .distinctUntilChanged()

    val sortOrder: Flow<NotesSortOrder> = dataStore.data
        .map { preferences -> NotesSortOrder.fromName(preferences[SORT_ORDER_KEY]) }
        .distinctUntilChanged()

    suspend fun setViewMode(mode: NotesViewMode) {
        dataStore.edit { preferences -> preferences[VIEW_MODE_KEY] = mode.name }
    }

    suspend fun setSortOrder(order: NotesSortOrder) {
        dataStore.edit { preferences -> preferences[SORT_ORDER_KEY] = order.name }
    }

    private companion object {
        val VIEW_MODE_KEY = stringPreferencesKey("notes_view_mode")
        val SORT_ORDER_KEY = stringPreferencesKey("notes_sort_order")
    }
}
