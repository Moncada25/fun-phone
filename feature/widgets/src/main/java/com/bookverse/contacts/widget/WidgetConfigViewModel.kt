package com.bookverse.contacts.widget

import android.app.Application
import android.appwidget.AppWidgetManager
import androidx.compose.runtime.Immutable
import androidx.glance.GlanceId
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.bookverse.contacts.data.db.AppDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Immutable
data class WidgetFolderChoice(
    val id: Long,
    val name: String,
)

@Immutable
data class WidgetConfigUiState(
    val loading: Boolean = true,
    val saving: Boolean = false,
    val kind: WidgetKind? = null,
    val options: WidgetOptions = WidgetOptions(),
    val folders: List<WidgetFolderChoice> = emptyList(),
)

enum class WidgetConfigEvent {
    SAVED,
    UNAVAILABLE,
}

class WidgetConfigViewModel(
    application: Application,
    private val appWidgetId: Int,
) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(WidgetConfigUiState())
    val uiState: StateFlow<WidgetConfigUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<WidgetConfigEvent>(replay = 1)
    val events: SharedFlow<WidgetConfigEvent> = _events.asSharedFlow()

    private var glanceId: GlanceId? = null

    init {
        viewModelScope.launch { load() }
    }

    fun updateOptions(options: WidgetOptions) {
        _uiState.update { it.copy(options = options.normalized()) }
    }

    fun save() {
        val state = _uiState.value
        val id = glanceId
        val kind = state.kind
        if (state.loading || state.saving || id == null || kind == null) return
        _uiState.update { it.copy(saving = true) }
        viewModelScope.launch {
            val context = getApplication<Application>()
            val saved = runCatching {
                updateAppWidgetState(context, id) { preferences -> preferences.putWidgetOptions(state.options) }
                widgetFor(kind).update(context, id)
            }.isSuccess
            if (saved) WidgetUpdateHelper.refreshAfterSessionStart(context, widgetFor(kind), id)
            _uiState.update { it.copy(saving = false) }
            _events.emit(if (saved) WidgetConfigEvent.SAVED else WidgetConfigEvent.UNAVAILABLE)
        }
    }

    private suspend fun load() {
        val context = getApplication<Application>()
        val provider = runCatching {
            AppWidgetManager.getInstance(context).getAppWidgetInfo(appWidgetId)?.provider?.className
        }.getOrNull()
        val kind = WidgetKind.fromProviderClassName(provider)
        val id = runCatching { GlanceAppWidgetManager(context).getGlanceIdBy(appWidgetId) }.getOrNull()
        if (kind == null || id == null) {
            _events.emit(WidgetConfigEvent.UNAVAILABLE)
            return
        }
        glanceId = id
        val folders = if (kind == WidgetKind.NOTES) loadFolders() else emptyList()
        val stored = loadWidgetOptions(context, id)
        val options = stored.copy(notesFolderId = stored.effectiveNotesFolderId(folders.map { it.id }))
        _uiState.value = WidgetConfigUiState(loading = false, kind = kind, options = options, folders = folders)
    }

    private suspend fun loadFolders(): List<WidgetFolderChoice> = withContext(Dispatchers.IO) {
        runCatching {
            AppDatabase.getInstance(getApplication()).noteDao().getNoteFoldersSync()
                .map { folder -> WidgetFolderChoice(id = folder.id, name = folder.name) }
        }.getOrDefault(emptyList())
    }

    private fun widgetFor(kind: WidgetKind): GlanceAppWidget = when (kind) {
        WidgetKind.FAVORITES -> FavoritesWidget()
        WidgetKind.NOTES -> NotesWidget()
        WidgetKind.RECENT_CALLS -> RecentCallsWidget()
        WidgetKind.EXPENSES -> ExpensesWidget()
    }

    companion object {
        fun provideFactory(application: Application, appWidgetId: Int): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    WidgetConfigViewModel(application, appWidgetId) as T
            }
    }
}
