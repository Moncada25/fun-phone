package com.bookverse.contacts.integration

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.bookverse.contacts.data.repository.BlockedNumbersStore
import com.bookverse.contacts.data.repository.ContactCacheRepository
import com.bookverse.contacts.data.repository.ContactImportRepository
import com.bookverse.contacts.data.repository.ContactRepository
import com.bookverse.contacts.settings.LocaleController
import com.bookverse.contacts.ui.viewmodel.BlockedNumbersViewModel
import com.bookverse.contacts.ui.viewmodel.ContactImportViewModel
import com.bookverse.contacts.ui.viewmodel.ContactJsonImporter

class BlockedNumbersViewModelFactory(
    private val application: Application,
    private val store: BlockedNumbersStore,
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        require(modelClass.isAssignableFrom(BlockedNumbersViewModel::class.java)) {
            "Unknown ViewModel class: ${modelClass.name}"
        }
        @Suppress("UNCHECKED_CAST")
        return BlockedNumbersViewModel(store) { resourceId, args ->
            LocaleController.localizedContext(application).getString(resourceId, *args)
        } as T
    }
}

class ContactImportViewModelFactory(
    private val application: Application,
    private val contactRepository: ContactRepository,
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        require(modelClass.isAssignableFrom(ContactImportViewModel::class.java)) {
            "Unknown ViewModel class: ${modelClass.name}"
        }
        val importRepository = ContactImportRepository(application)
        val cache = ContactCacheRepository(application)
        @Suppress("UNCHECKED_CAST")
        return ContactImportViewModel(
            ContactJsonImporter { uri, account ->
                importRepository.importContactsFromJson(uri, cache.getCachedContacts(), account, contactRepository)
            },
        ) as T
    }
}
