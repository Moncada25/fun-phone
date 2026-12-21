package com.bookverse.contacts.ui.screens.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bookverse.contacts.data.model.Contact
import com.bookverse.contacts.data.model.ContactPhone
import com.bookverse.contacts.data.model.RecentOperation
import com.bookverse.contacts.data.model.RecentOperationSource
import com.bookverse.contacts.data.model.RecentType
import com.bookverse.contacts.data.model.historyKey
import com.bookverse.contacts.data.model.idsBySource
import com.bookverse.contacts.diagnostics.DiagnosticEvent
import com.bookverse.contacts.domain.call.CallNotePolicy
import com.bookverse.contacts.diagnostics.DiagnosticLog
import contacts.core.entities.PhoneEntity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class CallHistoryViewModel(
    private val callLogSource: CallLogSource,
    private val localHistory: LocalHistorySource,
    private val contactNames: HistoryContactNames,
    private val callNotes: CallNotesSource,
    private val pageSize: Int = PAGE_SIZE,
    private val now: () -> Long = System::currentTimeMillis,
) : ViewModel(), CallHistoryStore {

    private val _uiState = MutableStateFlow(CallHistoryUiState())
    override val uiState: StateFlow<CallHistoryUiState> = _uiState.asStateFlow()

    private val localLimit = MutableStateFlow(pageSize)
    private var localHasMore = false
    private var callLogHasMore = false
    private var oldestCallLogDate: Long? = null
    private var refreshJob: Job? = null

    init {
        viewModelScope.launch {
            localLimit.flatMapLatest { limit -> localHistory.observe(limit) }.collect { operations ->
                localHasMore = operations.size >= localLimit.value
                _uiState.update { it.copy(localOperations = operations, hasMore = hasMore()) }
            }
        }
        viewModelScope.launch {
            callNotes.observe().collect { notes -> _uiState.update { it.copy(notes = notes) } }
        }
        refresh()
    }

    override fun refresh() {
        DiagnosticLog.debug(DiagnosticEvent.CONTACT_RECENTS_REFRESHED)
        if (!callLogSource.canRead()) {
            refreshJob?.cancel()
            callLogHasMore = false
            oldestCallLogDate = null
            _uiState.update { it.copy(callLogs = emptyList(), isLoading = false, hasMore = hasMore()) }
            return
        }
        if (refreshJob?.isActive == true) return
        refreshJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            try {
                val page = loadCallLogPage(olderThan = null)
                callLogHasMore = page.size >= pageSize
                oldestCallLogDate = page.minOfOrNull { it.date }
                _uiState.update { it.copy(callLogs = page, hasMore = hasMore()) }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                DiagnosticLog.error(DiagnosticEvent.CONTACT_RECENTS_LOAD_FAILED)
            } finally {
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    override fun loadMore() {
        val state = _uiState.value
        if (state.isLoadingMore || !state.hasMore) return
        if (localHasMore) localLimit.update { it + pageSize }
        val anchor = oldestCallLogDate
        if (!callLogHasMore || anchor == null || !callLogSource.canRead()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingMore = true) }
            try {
                val page = loadCallLogPage(olderThan = anchor)
                callLogHasMore = page.size >= pageSize
                val merged = (_uiState.value.callLogs + page)
                    .distinctBy { it.historyKey }
                    .sortedByDescending { it.date }
                oldestCallLogDate = merged.minOfOrNull { it.date }
                _uiState.update { it.copy(callLogs = merged, hasMore = hasMore()) }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                DiagnosticLog.error(DiagnosticEvent.CONTACT_RECENTS_LOAD_MORE_FAILED)
            } finally {
                _uiState.update { it.copy(isLoadingMore = false) }
            }
        }
    }

    override fun addOperation(contact: Contact, type: RecentType, target: String) {
        viewModelScope.launch {
            localHistory.add(RecentOperation(contact = contact, date = now(), type = type, target = target))
            refresh()
        }
    }

    override fun deleteOperations(operations: List<RecentOperation>) {
        val ids = operations.idsBySource()
        viewModelScope.launch {
            if (ids.callLogIds.isNotEmpty()) callLogSource.delete(ids.callLogIds)
            if (ids.localIds.isNotEmpty()) localHistory.delete(ids.localIds)
            refreshJob?.cancel()
            refresh()
            clearSelection()
        }
    }

    override fun deleteSelected() {
        val selected = _uiState.value.selectedKeys
        if (selected.isEmpty()) return
        val state = _uiState.value
        deleteOperations((state.localOperations + state.callLogs).filter { it.historyKey in selected })
    }

    override fun toggleSelection(operation: RecentOperation) {
        val key = operation.historyKey
        _uiState.update { state ->
            val keys = if (key in state.selectedKeys) state.selectedKeys - key else state.selectedKeys + key
            state.copy(selectedKeys = keys)
        }
    }

    override fun clearSelection() {
        _uiState.update { it.copy(selectedKeys = emptySet()) }
    }

    override fun selectAll(operations: List<RecentOperation>) {
        _uiState.update { it.copy(selectedKeys = operations.map { op -> op.historyKey }.toSet()) }
    }

    override fun saveNote(operation: RecentOperation, text: String) {
        val key = CallNotePolicy.keyFor(operation) ?: return
        val cleaned = CallNotePolicy.cleanText(text)
        viewModelScope.launch {
            if (cleaned.isEmpty()) callNotes.delete(key) else callNotes.save(key, cleaned, now())
        }
    }

    private fun hasMore(): Boolean = callLogHasMore || localHasMore

    private suspend fun loadCallLogPage(olderThan: Long?): List<RecentOperation> {
        val entries = callLogSource.page(pageSize, olderThan)
        val numbers = entries.mapNotNull { entry -> entry.number?.takeIf { it.isNotBlank() } }.toSet()
        val contacts = if (numbers.isEmpty()) emptyMap() else contactNames.resolve(numbers)
        val unknownName = contactNames.unknownName()
        return entries.map { entry ->
            val number = entry.number?.takeIf { it.isNotBlank() }
            val target = number ?: unknownName
            RecentOperation(
                id = entry.id,
                contact = number?.let { contacts[it] } ?: unknownContact(unknownName, target),
                date = entry.date,
                type = entry.type,
                target = target,
                time = entry.duration,
                source = RecentOperationSource.CALL_LOG,
            )
        }
    }

    private fun unknownContact(name: String, number: String) = Contact(
        id = "",
        name = name,
        phones = listOf(ContactPhone(number, PhoneEntity.Type.MOBILE)),
        email = null,
        company = null,
        photoUri = null,
        isFavorite = false,
    )

    companion object {
        const val PAGE_SIZE = 150
    }
}
