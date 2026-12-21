package com.bookverse.contacts.ui.blocking

import com.bookverse.contacts.data.model.Contact
import com.bookverse.contacts.data.repository.BlockedNumberInfo
import com.bookverse.contacts.ui.viewmodel.ContactSnackEvent
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow

interface NumberBlocking {
    val blockedNumbers: StateFlow<List<BlockedNumberInfo>>
    val events: SharedFlow<ContactSnackEvent>

    fun blockContact(contact: Contact)

    fun unblockContact(contact: Contact)

    fun blockNumber(number: String)

    fun unblockNumber(number: String)
}
