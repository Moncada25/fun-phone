package com.bookverse.contacts.ui.viewmodel.backup

import android.app.Application
import android.net.Uri
import androidx.compose.runtime.Immutable
import androidx.core.net.toUri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.bookverse.contacts.data.backup.AutoBackupFolder
import com.bookverse.contacts.data.backup.AutoBackupNotifier
import com.bookverse.contacts.data.backup.AutoBackupScheduler
import com.bookverse.contacts.data.backup.AutoBackupStore
import com.bookverse.contacts.domain.backup.AutoBackupFrequency
import com.bookverse.contacts.domain.backup.AutoBackupResult
import com.bookverse.contacts.domain.backup.AutoBackupSettings
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Immutable
data class AutoBackupUiState(
    val settings: AutoBackupSettings = AutoBackupSettings(),
    val folderName: String? = null,
    val running: Boolean = false,
)

class AutoBackupViewModel(application: Application) : AndroidViewModel(application) {
    private val store = AutoBackupStore(application)
    private val _uiState = MutableStateFlow(AutoBackupUiState())
    val uiState: StateFlow<AutoBackupUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            store.settings.collect { settings ->
                val name = withContext(Dispatchers.IO) { settings.folderUri?.let { folder(it).displayName() } }
                _uiState.update { it.copy(settings = settings, folderName = name) }
            }
        }
        viewModelScope.launch {
            AutoBackupScheduler.isRunning(application).collect { running ->
                _uiState.update { it.copy(running = running) }
            }
        }
    }

    fun savePassphrase(passphrase: CharArray, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val saved = try {
                store.savePassphrase(passphrase)
                true
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                false
            } finally {
                passphrase.fill('\u0000')
            }
            val settings = store.current()
            if (saved && settings.enabled && settings.hasProblem) {
                AutoBackupScheduler.runNow(getApplication(), requestedByUser = true)
            }
            onResult(saved)
        }
    }

    fun useFolder(uri: Uri, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val previousSettings = store.current()
            val previous = previousSettings.folderUri
            val usable = withContext(Dispatchers.IO) {
                runCatching {
                    AutoBackupFolder(getApplication(), uri).run {
                        keepAccess()
                        isWritable()
                    }
                }.getOrDefault(false)
            }
            if (usable) {
                store.enable(uri.toString())
                if (previous != null && previous != uri.toString()) folder(previous).releaseAccess()
                AutoBackupNotifier(getApplication()).update(AutoBackupResult.SUCCESS)
                AutoBackupScheduler.schedule(getApplication(), store.current().frequency)
                AutoBackupScheduler.runNow(getApplication(), requestedByUser = previousSettings.hasProblem)
            }
            onResult(usable)
        }
    }

    fun turnOff() {
        viewModelScope.launch {
            val previous = store.current().folderUri
            AutoBackupScheduler.cancel(getApplication())
            store.disable()
            previous?.let { folder(it).releaseAccess() }
            AutoBackupNotifier(getApplication()).update(AutoBackupResult.SUCCESS)
        }
    }

    fun setFrequency(frequency: AutoBackupFrequency) {
        viewModelScope.launch {
            store.setFrequency(frequency)
            if (store.current().enabled) AutoBackupScheduler.schedule(getApplication(), frequency)
        }
    }

    fun setCopiesToKeep(copies: Int) {
        viewModelScope.launch { store.setCopiesToKeep(copies) }
    }

    fun setIncludeVault(include: Boolean) {
        viewModelScope.launch { store.setIncludeVault(include) }
    }

    fun backUpNow() {
        AutoBackupScheduler.runNow(getApplication(), requestedByUser = true)
    }

    private fun folder(uri: String) = AutoBackupFolder(getApplication(), uri.toUri())

    companion object {
        fun provideFactory(application: Application): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T = AutoBackupViewModel(application) as T
            }
    }
}
