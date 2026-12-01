package com.bookverse.contacts.ui.viewmodel.launcher

import android.app.Application
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.bookverse.contacts.data.launcher.LauncherIconSwitcher
import com.bookverse.contacts.domain.launcher.LauncherIcon
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@Immutable
data class LauncherIconUiState(
    val selected: LauncherIcon = LauncherIcon.DEFAULT,
    val options: List<LauncherIcon> = LauncherIcon.entries,
    val previews: Map<LauncherIcon, ImageBitmap> = emptyMap(),
)

sealed interface LauncherIconEvent {
    data object Scheduled : LauncherIconEvent
    data object Failed : LauncherIconEvent
}

class LauncherIconViewModel(
    application: Application,
    private val switcher: LauncherIconSwitcher = LauncherIconSwitcher(application),
) : AndroidViewModel(application) {
    private val _uiState = MutableStateFlow(LauncherIconUiState())
    val uiState: StateFlow<LauncherIconUiState> = _uiState.asStateFlow()

    private val _events = Channel<LauncherIconEvent>(Channel.BUFFERED)
    val events: Flow<LauncherIconEvent> = _events.receiveAsFlow()

    private var loadedPreviewSizePx: Int? = null

    init {
        viewModelScope.launch {
            val displayed = runCatching { switcher.displayedIcon() }.getOrDefault(LauncherIcon.DEFAULT)
            _uiState.update { it.copy(selected = displayed) }
        }
    }

    fun loadPreviews(sizePx: Int) {
        if (sizePx <= 0 || loadedPreviewSizePx == sizePx) return
        loadedPreviewSizePx = sizePx
        viewModelScope.launch {
            val previews = switcher.loadPreviews(sizePx)
            _uiState.update { it.copy(previews = previews) }
        }
    }

    fun select(icon: LauncherIcon) {
        if (icon == _uiState.value.selected) return
        viewModelScope.launch {
            val result = runCatching { switcher.request(icon) }
            if (result.isSuccess) {
                _uiState.update { it.copy(selected = icon) }
                if (switcher.hasPendingChange()) {
                    _events.send(LauncherIconEvent.Scheduled)
                }
            } else {
                _events.send(LauncherIconEvent.Failed)
            }
        }
    }

    companion object {
        fun provideFactory(application: Application): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    LauncherIconViewModel(application) as T
            }
    }
}
