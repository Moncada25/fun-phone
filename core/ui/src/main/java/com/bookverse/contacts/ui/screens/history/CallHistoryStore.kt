package com.bookverse.contacts.ui.screens.history

import androidx.compose.runtime.Immutable
import com.bookverse.contacts.data.model.Contact
import com.bookverse.contacts.data.model.RecentOperation
import com.bookverse.contacts.data.model.RecentType
import kotlinx.coroutines.flow.StateFlow

@Immutable
data class CallHistoryUiState(
    val localOperations: List<RecentOperation> = emptyList(),
    val callLogs: List<RecentOperation> = emptyList(),
    val selectedKeys: Set<String> = emptySet(),
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val hasMore: Boolean = false,
    val allowedNumbers: List<String> = emptyList(),
)

interface CallHistoryStore {
    val uiState: StateFlow<CallHistoryUiState>

    fun refresh()

    fun loadMore()

    fun addOperation(contact: Contact, type: RecentType, target: String)

    fun deleteOperations(operations: List<RecentOperation>)

    fun deleteSelected()

    fun toggleSelection(operation: RecentOperation)

    fun clearSelection()

    fun selectAll(operations: List<RecentOperation>)

    fun allowNumber(number: String, onResult: (Boolean) -> Unit)

    fun stopAllowingNumber(number: String)
}
