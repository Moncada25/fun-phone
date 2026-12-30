package com.bookverse.contacts.ui.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bookverse.contacts.data.model.ContactAccount
import com.bookverse.contacts.feature.contacts.R
import com.bookverse.contacts.ui.components.SnackbarType
import com.bookverse.contacts.ui.feedback.UiMessage
import com.bookverse.contacts.ui.feedback.UiMessageChannel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

fun interface ContactJsonImporter {
    suspend fun import(jsonUri: Uri, account: ContactAccount): Int?
}

class ContactImportViewModel(private val importer: ContactJsonImporter) : ViewModel() {
    private val _isImporting = MutableStateFlow(false)
    val isImporting: StateFlow<Boolean> = _isImporting.asStateFlow()

    private val _importResult = MutableStateFlow<Int?>(null)
    val importResult: StateFlow<Int?> = _importResult.asStateFlow()

    private val uiMessages = UiMessageChannel()
    val messages: Flow<UiMessage> = uiMessages.messages

    fun importContacts(jsonUri: Uri, account: ContactAccount) = runImport { importer.import(jsonUri, account) }

    internal fun runImport(import: suspend () -> Int?) {
        viewModelScope.launch {
            _isImporting.value = true
            _importResult.value = null
            try {
                val importedCount = import()
                if (importedCount == null) {
                    uiMessages.send(R.string.json_import_error, SnackbarType.Error)
                } else {
                    _importResult.value = importedCount
                }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                _importResult.value = 0
            } finally {
                _isImporting.value = false
            }
        }
    }

    fun clearImportResult() {
        _importResult.value = null
    }
}
