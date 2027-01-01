package com.bookverse.contacts.integration

import android.content.Context
import androidx.lifecycle.ViewModelProvider
import com.bookverse.contacts.data.repository.ContactRepository
import com.bookverse.contacts.domain.call.CallContactLookup
import com.bookverse.contacts.domain.review.ReviewEligibilityStore
import com.bookverse.contacts.service.CallDependencies
import com.bookverse.contacts.service.CallRepository
import com.bookverse.contacts.service.MissedCallContactLookup
import com.bookverse.contacts.service.ScreenedCallRecorder
import com.bookverse.contacts.ui.viewmodel.ContactsViewModel
import com.bookverse.contacts.utils.PhoneActions

class AppCallDependencies(private val container: AppContainer) : CallDependencies {
    override val callRepository: CallRepository get() = container.callRepository
    override val contactRepository: ContactRepository get() = container.contactRepository
    override val missedCallContactLookup: MissedCallContactLookup get() = container.missedCallContactLookup
    override val screenedCallRecorder: ScreenedCallRecorder get() = container.screenedCallRecorder
    override val appSettingsViewModelFactory: ViewModelProvider.Factory get() = container.appSettingsViewModelFactory
    override val contactsViewModelFactory: ViewModelProvider.Factory get() = container.contactsViewModelFactory

    override fun callContactLookup(contactsViewModel: ContactsViewModel): CallContactLookup =
        container.callContactLookupFactory.create(contactsViewModel)

    override fun callPhoneNumberWithSim(context: Context, phoneNumber: String, accountId: String) =
        PhoneActions.callPhoneNumberWithSim(context, phoneNumber, accountId)

    override fun recordConnectedCall(context: Context) = ReviewEligibilityStore.recordConnectedCall(context)

    override suspend fun refreshSimContacts() = container.simContactDirectory.refresh()
}
