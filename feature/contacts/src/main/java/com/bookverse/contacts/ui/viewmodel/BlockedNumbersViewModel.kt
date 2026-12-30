package com.bookverse.contacts.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bookverse.contacts.data.model.Contact
import com.bookverse.contacts.data.repository.BlockedNumberInfo
import com.bookverse.contacts.data.repository.BlockedNumbersStore
import com.bookverse.contacts.feature.contacts.R
import com.bookverse.contacts.ui.blocking.NumberBlocking
import com.bookverse.contacts.ui.components.SnackbarType
import com.bookverse.contacts.utils.ContactDisplay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class BlockedNumbersViewModel(
    private val store: BlockedNumbersStore,
    private val text: (Int, Array<out Any>) -> String,
) : ViewModel(), NumberBlocking {

    override val blockedNumbers: StateFlow<List<BlockedNumberInfo>> = store.state
        .map { it.blockedNumbers }
        .stateIn(viewModelScope, SharingStarted.Eagerly, store.state.value.blockedNumbers)

    private val _events = MutableSharedFlow<ContactSnackEvent>(extraBufferCapacity = 1)
    override val events: SharedFlow<ContactSnackEvent> = _events.asSharedFlow()

    override fun blockContact(contact: Contact) = setBlocked(contact, blocked = true)

    override fun unblockContact(contact: Contact) = setBlocked(contact, blocked = false)

    override fun blockNumber(number: String) {
        viewModelScope.launch {
            val success = store.blockNumber(number)
            emit(if (success) R.string.blocked_number_added else R.string.blocked_number_add_error, success)
        }
    }

    override fun unblockNumber(number: String) {
        viewModelScope.launch {
            val success = store.unblockNumber(number)
            emit(if (success) R.string.blocked_number_unblocked else R.string.blocked_number_unblock_error, success)
        }
    }

    private fun setBlocked(contact: Contact, blocked: Boolean) {
        viewModelScope.launch {
            val success = store.setContactBlocked(contact, blocked)
            val firstName = ContactDisplay.getFirstName(contact.name)
            val message = when {
                blocked && success -> text(R.string.contact_block_success, arrayOf(firstName))
                blocked -> text(R.string.contact_block_error, emptyArray())
                success -> text(R.string.contact_unblock_success, arrayOf(firstName))
                else -> text(R.string.contact_unblock_error, emptyArray())
            }
            _events.tryEmit(ContactSnackEvent(message, if (success) SnackbarType.Success else SnackbarType.Error))
        }
    }

    private fun emit(resourceId: Int, success: Boolean) {
        _events.tryEmit(
            ContactSnackEvent(
                message = text(resourceId, emptyArray()),
                kind = if (success) SnackbarType.Success else SnackbarType.Error,
            ),
        )
    }
}
