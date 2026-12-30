package com.bookverse.contacts.ui.viewmodel

import com.bookverse.contacts.data.model.Contact
import com.bookverse.contacts.data.model.ContactAccount
import com.bookverse.contacts.data.sim.SimContactDirectory
import com.bookverse.contacts.data.sim.SimDirectoryState
import com.bookverse.contacts.data.sim.SimSaveResult
import com.bookverse.contacts.domain.contacts.sim.SimContactPolicy
import com.bookverse.contacts.domain.contacts.sim.SimWriteResult
import com.bookverse.contacts.feature.contacts.R
import com.bookverse.contacts.ui.components.SnackbarType
import com.bookverse.contacts.ui.feedback.UiMessage
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ContactSimCoordinator(
    private val directory: SimContactDirectory,
    private val scope: CoroutineScope,
    private val phoneContacts: StateFlow<List<Contact>>,
    private val onSaved: (messageRes: Int, type: SnackbarType) -> Unit,
    private val onDeleted: (UiMessage) -> Unit,
    mergeDispatcher: CoroutineDispatcher = Dispatchers.Default,
) {
    val state: StateFlow<SimDirectoryState> = directory.state

    val contacts: StateFlow<List<Contact>> = combine(phoneContacts, directory.state) { phone, sim ->
        SimContactPolicy.merge(phone, sim.contacts)
    }.flowOn(mergeDispatcher).stateIn(scope, SharingStarted.Eagerly, phoneContacts.value)

    private val _deleting = MutableStateFlow(false)
    val deleting: StateFlow<Boolean> = _deleting.asStateFlow()

    fun currentContacts(): List<Contact> =
        SimContactPolicy.merge(phoneContacts.value, directory.state.value.contacts)

    fun refresh() {
        scope.launch { directory.refresh() }
    }

    fun save(
        contactId: String?,
        account: ContactAccount,
        name: String,
        number: String,
        onResult: (SimSaveResult) -> Unit,
    ) {
        scope.launch {
            val result = directory.save(contactId, account, name, number)
            when {
                result is SimSaveResult.Saved -> onSaved(
                    if (contactId == null) R.string.sim_contact_added else R.string.sim_contact_updated,
                    SnackbarType.Success,
                )
                result is SimSaveResult.Rejected && result.reason == SimWriteResult.CONTACT_CHANGED ->
                    onSaved(R.string.sim_contact_changed, SnackbarType.Error)
            }
            onResult(result)
        }
    }

    fun delete(contactIds: Set<String>, onResult: (Boolean) -> Unit = {}) {
        if (contactIds.isEmpty() || _deleting.value) return
        _deleting.value = true
        scope.launch {
            val failed = try {
                contactIds.size - directory.delete(contactIds)
            } finally {
                _deleting.value = false
            }
            onDeleted(
                if (failed == 0) {
                    UiMessage.plural(R.plurals.sim_contacts_deleted, contactIds.size, SnackbarType.Success)
                } else {
                    UiMessage.plural(R.plurals.sim_contacts_delete_failed, failed, SnackbarType.Error)
                },
            )
            onResult(failed == 0)
        }
    }
}
