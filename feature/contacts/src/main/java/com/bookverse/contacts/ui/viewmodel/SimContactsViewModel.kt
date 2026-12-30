package com.bookverse.contacts.ui.viewmodel

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bookverse.contacts.data.model.Contact
import com.bookverse.contacts.data.model.ContactAccount
import com.bookverse.contacts.domain.contacts.sim.SimCard
import com.bookverse.contacts.domain.contacts.sim.SimContact
import com.bookverse.contacts.domain.contacts.sim.SimContactImportPlanner
import com.bookverse.contacts.domain.contacts.sim.SimPhonebook
import com.bookverse.contacts.domain.contacts.vcard.VCardImportSummary
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class SimContactsStatus { LOADING, READY, NO_SIM, ERROR }

@Immutable
data class SimContactsUiState(
    val status: SimContactsStatus = SimContactsStatus.LOADING,
    val cards: List<SimCard> = emptyList(),
    val selectedCard: SimCard? = null,
    val contacts: List<SimContact> = emptyList(),
    val storedOnPhone: Set<Long> = emptySet(),
    val selectedIds: Set<Long> = emptySet(),
    val importing: Boolean = false,
    val importSummary: VCardImportSummary? = null,
) {
    val pendingImport: List<SimContact>
        get() = contacts.filter { it.id !in storedOnPhone && it.number.isNotBlank() }
}

class SimContactsViewModel(
    private val phonebook: SimPhonebook,
    private val readPhoneContacts: suspend () -> List<Contact>,
    private val insertContact: suspend (Contact, ContactAccount) -> Boolean,
    private val workerDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : ViewModel() {
    private val _uiState = MutableStateFlow(SimContactsUiState())
    val uiState: StateFlow<SimContactsUiState> = _uiState.asStateFlow()

    private val phoneContacts = MutableStateFlow<List<Contact>>(emptyList())
    private val _simAccountTypes = MutableStateFlow<Set<String>>(emptySet())
    val simAccountTypes: StateFlow<Set<String>> = _simAccountTypes.asStateFlow()
    private var loadJob: Job? = null

    fun load() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch(workerDispatcher) {
            _uiState.update { state ->
                if (state.status == SimContactsStatus.READY) state else state.copy(status = SimContactsStatus.LOADING)
            }
            _simAccountTypes.value = phonebook.accountTypes()
            val cards = phonebook.cards()
            if (cards.isNullOrEmpty()) {
                val status = if (cards == null) SimContactsStatus.ERROR else SimContactsStatus.NO_SIM
                _uiState.update { SimContactsUiState(status = status) }
                return@launch
            }
            val selectedId = _uiState.value.selectedCard?.id
            showCard(cards, cards.firstOrNull { it.id == selectedId } ?: cards.first())
        }
    }

    fun selectCard(card: SimCard) {
        val state = _uiState.value
        if (state.importing || state.selectedCard == card) return
        loadJob?.cancel()
        loadJob = viewModelScope.launch(workerDispatcher) {
            _uiState.update {
                it.copy(
                    status = SimContactsStatus.LOADING,
                    selectedCard = card,
                    contacts = emptyList(),
                    storedOnPhone = emptySet(),
                    selectedIds = emptySet(),
                )
            }
            showCard(state.cards, card)
        }
    }

    fun onPhoneContactsChanged(contacts: List<Contact>) {
        phoneContacts.value = contacts
        viewModelScope.launch(workerDispatcher) { refreshStoredOnPhone() }
    }

    fun toggleSelection(contact: SimContact) = _uiState.update { state ->
        val ids = state.selectedIds
        state.copy(
            selectedIds = if (contact.id in ids) ids - contact.id else ids + contact.id,
        )
    }

    fun selectAll() = _uiState.update { state ->
        state.copy(selectedIds = state.contacts.map(SimContact::id).toSet())
    }

    fun clearSelection() = _uiState.update { it.copy(selectedIds = emptySet()) }

    fun clearImportSummary() = _uiState.update { it.copy(importSummary = null) }

    fun import(contacts: List<SimContact>, account: ContactAccount, onImported: () -> Unit) {
        if (contacts.isEmpty()) return
        launchImport {
            val plan = SimContactImportPlanner.plan(contacts, currentPhoneContacts(), account)
            var imported = 0
            for (contact in plan.toImport) {
                if (insertSafely(contact, account)) imported++
            }
            _uiState.update {
                it.copy(
                    selectedIds = emptySet(),
                    importSummary = VCardImportSummary(
                        imported = imported,
                        skippedDuplicates = plan.skippedDuplicates,
                        failed = plan.failed + plan.toImport.size - imported,
                    ),
                )
            }
            if (imported > 0) withContext(Dispatchers.Main) { onImported() }
        }
    }

    private suspend fun insertSafely(contact: Contact, account: ContactAccount): Boolean = try {
        insertContact(contact, account)
    } catch (error: CancellationException) {
        throw error
    } catch (_: Exception) {
        false
    }

    private suspend fun showCard(cards: List<SimCard>, card: SimCard) {
        val contacts = phonebook.contacts(card)
        _uiState.update { state ->
            state.copy(
                status = if (contacts == null) SimContactsStatus.ERROR else SimContactsStatus.READY,
                cards = cards,
                selectedCard = card,
                contacts = contacts.orEmpty().sortedWith(contactOrder),
                selectedIds = emptySet(),
            )
        }
        refreshStoredOnPhone()
    }

    private fun refreshStoredOnPhone() {
        val phone = withoutSimOnlyContacts(phoneContacts.value)
        _uiState.update { state ->
            state.copy(storedOnPhone = SimContactImportPlanner.storedOnPhone(state.contacts, phone))
        }
    }

    private suspend fun currentPhoneContacts(): List<Contact> {
        val contacts = try {
            readPhoneContacts()
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            phoneContacts.value
        }
        return withoutSimOnlyContacts(contacts)
    }

    private fun withoutSimOnlyContacts(contacts: List<Contact>): List<Contact> =
        SimContactImportPlanner.withoutSimOnlyContacts(contacts, simAccountTypes.value)

    private fun launchImport(block: suspend () -> Unit) {
        val state = _uiState.value
        if (state.importing || state.status != SimContactsStatus.READY) return
        _uiState.update { it.copy(importing = true) }
        viewModelScope.launch(workerDispatcher) {
            try {
                block()
            } finally {
                _uiState.update { it.copy(importing = false) }
            }
        }
    }

    private companion object {
        val contactOrder = compareBy(String.CASE_INSENSITIVE_ORDER) { contact: SimContact ->
            contact.name.ifBlank { contact.number }
        }
    }
}
