package com.bookverse.contacts.service

import android.content.Context
import androidx.lifecycle.ViewModelProvider
import com.bookverse.contacts.data.repository.ContactRepository
import com.bookverse.contacts.domain.call.CallContactLookup
import com.bookverse.contacts.ui.viewmodel.ContactsViewModel

interface CallDependencies {
    val callRepository: CallRepository
    val contactRepository: ContactRepository
    val missedCallContactLookup: MissedCallContactLookup
    val screenedCallRecorder: ScreenedCallRecorder
    val appSettingsViewModelFactory: ViewModelProvider.Factory
    val contactsViewModelFactory: ViewModelProvider.Factory

    fun callContactLookup(contactsViewModel: ContactsViewModel): CallContactLookup

    fun callPhoneNumberWithSim(context: Context, phoneNumber: String, accountId: String)

    fun recordConnectedCall(context: Context)

    suspend fun refreshSimContacts()
}

interface CallDependenciesProvider {
    val callDependencies: CallDependencies
}

val Context.callDependencies: CallDependencies
    get() = (applicationContext as CallDependenciesProvider).callDependencies
