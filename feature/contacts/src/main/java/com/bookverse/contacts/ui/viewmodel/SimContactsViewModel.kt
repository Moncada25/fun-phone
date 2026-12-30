package com.bookverse.contacts.ui.viewmodel

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bookverse.contacts.data.model.Contact
import com.bookverse.contacts.data.model.ContactAccount
import com.bookverse.contacts.domain.contacts.sim.SimCard
import com.bookverse.contacts.domain.contacts.sim.SimContact
import com.bookverse.contacts.domain.contacts.sim.SimContactImportPlanner
import com.bookverse.contacts.domain.contacts.sim.SimContactInputPolicy
import com.bookverse.contacts.domain.contacts.sim.SimPhonebook
import com.bookverse.contacts.domain.contacts.sim.SimWriteResult
import com.bookverse.contacts.domain.contacts.vcard.VCardImportSummary
import com.bookverse.contacts.feature.contacts.R
import com.bookverse.contacts.ui.components.SnackbarType
import com.bookverse.contacts.ui.feedback.UiMessage
import com.bookverse.contacts.ui.feedback.UiMessageChannel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class SimContactsStatus { LOADING, READY, NO_SIM, ERROR }

enum class SimContactsWork { IMPORTING, SAVING, DELETING }

@Immutable
data class SimContactForm(
    val original: SimContact? = null,
    val initialName: String = "",
    val initialNumber: String = "",
    val error: SimWriteResult? = null,
)

@Immutable
data class SimContactsUiState(
    val status: SimContactsStatus = SimContactsStatus.LOADING,
    val cards: List<SimCard> = emptyList(),
    val selectedCard: SimCard? = null,
    val contacts: List<SimContact> = emptyList(),
    val storedOnPhone: Set<Long> = emptySet(),
    val selectedIds: Set<Long> = emptySet(),
    val work: SimContactsWork? = null,
    val form: SimContactForm? = null,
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

    private val messageChannel = UiMessageChannel()
    val messages: Flow<UiMessage> = messageChannel.messages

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
        if (state.work != null || state.selectedCard == card) return
        loadJob?.cancel()
        loadJob = viewModelScope.launch(workerDispatcher) {
            _uiState.update {
                it.copy(
                    status = SimContactsStatus.LOADING,
                    selectedCard = card,
                    contacts = emptyList(),
                    storedOnPhone = emptySet(),
                    selectedIds = emptySet(),
                    form = it.form?.copy(error = null),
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

    fun openNewContact(name: String = "", number: String = "") = _uiState.update {
        it.copy(form = SimContactForm(initialName = name, initialNumber = number))
    }

    fun openContact(contact: SimContact) = _uiState.update {
        it.copy(
            form = SimContactForm(
                original = contact,
                initialName = contact.name,
                initialNumber = contact.number,
            ),
        )
    }

    fun closeForm() = _uiState.update { it.copy(form = null) }

    fun clearFormError() = _uiState.update { state ->
        if (state.form?.error == null) state else state.copy(form = state.form.copy(error = null))
    }

    fun clearImportSummary() = _uiState.update { it.copy(importSummary = null) }

    fun save(name: String, number: String) {
        val form = _uiState.value.form ?: return
        launchWork(SimContactsWork.SAVING) { card ->
            val cleanName = SimContactInputPolicy.normalizeName(name)
            val cleanNumber = SimContactInputPolicy.normalizeNumber(number)
            val result = if (form.original == null) {
                phonebook.insert(card, cleanName, cleanNumber)
            } else {
                phonebook.update(card, form.original, cleanName, cleanNumber)
            }
            when (result) {
                SimWriteResult.SAVED -> finishSave(
                    card,
                    if (form.original == null) R.string.sim_contact_added else R.string.sim_contact_updated,
                    SnackbarType.Success,
                )

                SimWriteResult.CONTACT_CHANGED -> finishSave(
                    card,
                    R.string.sim_contact_changed,
                    SnackbarType.Error,
                )

                else -> _uiState.update { state -> state.copy(form = state.form?.copy(error = result)) }
            }
        }
    }

    private suspend fun finishSave(card: SimCard, messageRes: Int, type: SnackbarType) {
        closeForm()
        messageChannel.send(messageRes, type)
        reload(card)
    }

    fun delete(contacts: List<SimContact>) {
        if (contacts.isEmpty()) return
        launchWork(SimContactsWork.DELETING) { card ->
            val deleted = contacts.count { phonebook.delete(card, it) == SimWriteResult.SAVED }
            val failed = contacts.size - deleted
            _uiState.update { it.copy(selectedIds = emptySet()) }
            messageChannel.send(
                if (failed == 0) {
                    UiMessage.plural(R.plurals.sim_contacts_deleted, deleted, SnackbarType.Success)
                } else {
                    UiMessage.plural(R.plurals.sim_contacts_delete_failed, failed, SnackbarType.Error)
                },
            )
            reload(card)
        }
    }

    fun import(contacts: List<SimContact>, account: ContactAccount, onImported: () -> Unit) {
        if (contacts.isEmpty()) return
        launchWork(SimContactsWork.IMPORTING) {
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

    private suspend fun reload(card: SimCard) = showCard(_uiState.value.cards, card)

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

    private fun launchWork(work: SimContactsWork, block: suspend (SimCard) -> Unit) {
        val state = _uiState.value
        val card = state.selectedCard ?: return
        if (state.work != null || state.status != SimContactsStatus.READY) return
        _uiState.update { it.copy(work = work) }
        viewModelScope.launch(workerDispatcher) {
            try {
                block(card)
            } finally {
                _uiState.update { it.copy(work = null) }
            }
        }
    }

    private companion object {
        val contactOrder = compareBy(String.CASE_INSENSITIVE_ORDER) { contact: SimContact ->
            contact.name.ifBlank { contact.number }
        }
    }
}
