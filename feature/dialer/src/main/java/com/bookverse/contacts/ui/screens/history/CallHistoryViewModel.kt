package com.bookverse.contacts.ui.screens.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bookverse.contacts.data.model.Contact
import com.bookverse.contacts.data.model.ContactPhone
import com.bookverse.contacts.data.model.RecentOperation
import com.bookverse.contacts.data.model.RecentOperationSource
import com.bookverse.contacts.data.model.RecentType
import com.bookverse.contacts.data.model.ScreeningNote
import com.bookverse.contacts.data.model.historyKey
import com.bookverse.contacts.data.model.idsBySource
import com.bookverse.contacts.diagnostics.DiagnosticEvent
import com.bookverse.contacts.diagnostics.DiagnosticLog
import com.bookverse.contacts.domain.call.CallScreeningVerdict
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
    private val screeningReasons: ScreeningReasonSource,
    private val allowedNumbers: AllowedNumbersSource,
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
    private var loadedLog = emptyList<LoadedCall>()
    private var matchedReasons = emptyMap<String, ScreenedCallRecord>()

    init {
        viewModelScope.launch {
            localLimit.flatMapLatest { limit -> localHistory.observe(limit) }.collect { operations ->
                localHasMore = operations.size >= localLimit.value
                _uiState.update { it.copy(localOperations = operations.map(::explainLocalBlock), hasMore = hasMore()) }
            }
        }
        viewModelScope.launch {
            allowedNumbers.numbers.collect { numbers -> _uiState.update { it.copy(allowedNumbers = numbers) } }
        }
        viewModelScope.launch { contactNames.changes.collect { reloadNames() } }
        refresh()
    }

    private fun reloadNames() {
        if (_uiState.value.callLogs.isEmpty() && refreshJob?.isActive != true) return
        refreshJob?.cancel()
        refresh()
    }

    override fun refresh() {
        DiagnosticLog.debug(DiagnosticEvent.CONTACT_RECENTS_REFRESHED)
        if (!callLogSource.canRead()) {
            refreshJob?.cancel()
            callLogHasMore = false
            oldestCallLogDate = null
            loadedLog = emptyList()
            matchedReasons = emptyMap()
            _uiState.update { it.copy(callLogs = emptyList(), isLoading = false, hasMore = hasMore()) }
            return
        }
        if (refreshJob?.isActive == true) return
        refreshJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            try {
                val page = loadCallLogPage(olderThan = null)
                callLogHasMore = page.size >= pageSize
                oldestCallLogDate = page.minOfOrNull { it.operation.date }
                showCallLog(page)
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
                val merged = (loadedLog + page)
                    .distinctBy { it.operation.historyKey }
                    .sortedByDescending { it.operation.date }
                oldestCallLogDate = merged.minOfOrNull { it.operation.date }
                showCallLog(merged)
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
            forgetReasons(operations)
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

    override fun allowNumber(number: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch { onResult(allowedNumbers.add(number)) }
    }

    override fun stopAllowingNumber(number: String) {
        viewModelScope.launch { allowedNumbers.remove(number) }
    }

    private suspend fun showCallLog(calls: List<LoadedCall>) {
        val reasons = ScreeningReasonMatcher.match(
            calls = calls.filter { it.operation.type != RecentType.CALL_SENT }.map(LoadedCall::toLoggedCall),
            records = savedReasons(),
            isSameNumber = ::recentNumbersMatch,
        )
        loadedLog = calls
        matchedReasons = reasons
        val explained = calls.map { call ->
            call.operation.copy(screening = call.screeningNote(reasons[call.operation.historyKey]))
        }
        _uiState.update { it.copy(callLogs = explained, hasMore = hasMore()) }
    }

    private suspend fun savedReasons(): List<ScreenedCallRecord> = try {
        screeningReasons.records()
    } catch (cancellation: CancellationException) {
        throw cancellation
    } catch (_: Exception) {
        DiagnosticLog.warning(DiagnosticEvent.CALL_SCREENING_REASON_FAILED)
        emptyList()
    }

    private suspend fun forgetReasons(operations: List<RecentOperation>) {
        val deletedKeys = operations.map { it.historyKey }.toSet()
        val fromLog = matchedReasons.filterKeys { it in deletedKeys }.values.map(ScreenedCallRecord::id)
        val stillShown = matchedReasons.filterKeys { it !in deletedKeys }.values.map(ScreenedCallRecord::id).toSet()
        val localBlocks = _uiState.value.localOperations.filter { it.type == RecentType.CALL_BLOCKED }
        val fromLocal = if (localBlocks.none { it.historyKey in deletedKeys }) {
            emptyList()
        } else {
            ScreeningReasonMatcher.match(
                calls = localBlocks.map { LoggedCall(it.historyKey, it.target, it.date) },
                records = savedReasons(),
                isSameNumber = ::recentNumbersMatch,
            ).filterKeys { it in deletedKeys }.values.map(ScreenedCallRecord::id).filterNot { it in stillShown }
        }
        val forgotten = (fromLog + fromLocal).toSet()
        if (forgotten.isEmpty()) return
        try {
            screeningReasons.delete(forgotten)
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (_: Exception) {
            DiagnosticLog.warning(DiagnosticEvent.CALL_SCREENING_REASON_FAILED)
        }
    }

    private fun explainLocalBlock(operation: RecentOperation): RecentOperation {
        val reason = CallScreeningVerdict.BLOCK_LISTED.storedReason
        if (operation.type != RecentType.CALL_BLOCKED || reason == null) return operation
        return operation.copy(screening = ScreeningNote(reason, recordedByApp = true))
    }

    private fun hasMore(): Boolean = callLogHasMore || localHasMore

    private suspend fun loadCallLogPage(olderThan: Long?): List<LoadedCall> {
        val entries = callLogSource.page(pageSize, olderThan)
        val numbers = entries.mapNotNull { entry -> entry.number?.takeIf { it.isNotBlank() } }.toSet()
        val contacts = if (numbers.isEmpty()) emptyMap() else contactNames.resolve(numbers)
        val unknownName = contactNames.unknownName()
        return entries.map { entry ->
            val number = entry.number?.takeIf { it.isNotBlank() }
            val target = number ?: unknownName
            LoadedCall(
                operation = RecentOperation(
                    id = entry.id,
                    contact = number?.let { contacts[it] } ?: unknownContact(unknownName, target),
                    date = entry.date,
                    type = entry.type,
                    target = target,
                    time = entry.duration,
                    source = RecentOperationSource.CALL_LOG,
                    simLabel = entry.simLabel,
                ),
                number = number,
                systemReason = entry.systemReason,
            )
        }
    }

    private class LoadedCall(
        val operation: RecentOperation,
        val number: String?,
        val systemReason: CallScreeningVerdict?,
    ) {
        fun toLoggedCall() = LoggedCall(operation.historyKey, number, operation.date)

        fun screeningNote(record: ScreenedCallRecord?): ScreeningNote? {
            val reason = (record?.verdict ?: systemReason)?.storedReason ?: return null
            return ScreeningNote(reason, recordedByApp = record != null)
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
