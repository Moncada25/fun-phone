package com.bookverse.contacts.integration

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.bookverse.contacts.data.repository.ContactRepository
import com.bookverse.contacts.domain.contacts.sim.SimPhonebook
import com.bookverse.contacts.ui.viewmodel.SimContactsViewModel

class SimContactsViewModelFactory(
    private val phonebook: SimPhonebook,
    private val contactRepository: ContactRepository,
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        require(modelClass.isAssignableFrom(SimContactsViewModel::class.java)) {
            "Unknown ViewModel class: ${modelClass.name}"
        }
        @Suppress("UNCHECKED_CAST")
        return SimContactsViewModel(
            phonebook = phonebook,
            readPhoneContacts = contactRepository::getContacts,
            insertContact = { contact, account ->
                contactRepository.insertContact(contact, account, favorite = null)
            },
        ) as T
    }
}
