package com.bookverse.contacts.integration

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.bookverse.contacts.data.repository.ContactCacheRepository
import com.bookverse.contacts.data.repository.ContactRepository
import com.bookverse.contacts.data.repository.RecentOperationsRepository
import com.bookverse.contacts.data.repository.ScreenedCallsRepository
import com.bookverse.contacts.data.sim.SimContactDirectory
import com.bookverse.contacts.ui.screens.history.AndroidCallLogSource
import com.bookverse.contacts.ui.screens.history.CallHistoryViewModel
import com.bookverse.contacts.ui.screens.history.PreferencesAllowedNumbers

class CallHistoryViewModelFactory(
    private val application: Application,
    private val contactRepository: ContactRepository,
    private val simContactDirectory: SimContactDirectory,
    private val screenedCallsRepository: ScreenedCallsRepository,
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        require(modelClass.isAssignableFrom(CallHistoryViewModel::class.java)) {
            "Unknown ViewModel class: ${modelClass.name}"
        }
        @Suppress("UNCHECKED_CAST")
        return CallHistoryViewModel(
            callLogSource = AndroidCallLogSource(application),
            localHistory = RepositoryLocalHistorySource(RecentOperationsRepository(application)),
            contactNames = CachedHistoryContactNames(
                context = application,
                contactRepository = contactRepository,
                contactCacheRepository = ContactCacheRepository(application),
                simContactDirectory = simContactDirectory,
            ),
            screeningReasons = RepositoryScreeningReasons(screenedCallsRepository),
            allowedNumbers = PreferencesAllowedNumbers(application),
        ) as T
    }
}
