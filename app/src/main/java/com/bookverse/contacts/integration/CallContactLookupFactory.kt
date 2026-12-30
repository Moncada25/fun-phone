package com.bookverse.contacts.integration

import com.bookverse.contacts.data.repository.ContactRepository
import com.bookverse.contacts.domain.call.CallContactLookup
import com.bookverse.contacts.ui.viewmodel.ContactsViewModel

class CallContactLookupFactory(private val contactRepository: ContactRepository) {
    fun create(contactsViewModel: ContactsViewModel): CallContactLookup =
        ContactsCallContactLookup(contactsViewModel, contactRepository)
}
