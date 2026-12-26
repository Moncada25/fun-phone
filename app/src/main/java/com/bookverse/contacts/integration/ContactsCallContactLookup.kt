package com.bookverse.contacts.integration

import android.graphics.Bitmap
import android.net.Uri
import com.bookverse.contacts.data.repository.ContactRepository
import com.bookverse.contacts.domain.call.CallBackgroundPolicy
import com.bookverse.contacts.domain.call.CallContactLookup
import com.bookverse.contacts.domain.call.CallContactPresentation
import com.bookverse.contacts.domain.call.CallPhonePresentation
import com.bookverse.contacts.domain.call.CallPhoneType
import com.bookverse.contacts.ui.viewmodel.ContactsViewModel
import contacts.core.entities.PhoneEntity

class ContactsCallContactLookup(
    private val contactsViewModel: ContactsViewModel,
    private val contactRepository: ContactRepository,
) : CallContactLookup {
    override suspend fun findByPhoneNumber(phoneNumber: String): CallContactPresentation? {
        val contact = contactsViewModel.findContactByPhoneNumber(phoneNumber)
            ?: contactRepository.findContactByPhoneNumber(phoneNumber)
            ?: return null
        val backgrounds = CallBackgroundPolicy.forWholeCall(
            incoming = contactsViewModel.getIncomingCallBackgroundUri(contact.id),
            inCall = contactsViewModel.getInCallBackgroundUri(contact.id),
        )
        return CallContactPresentation(
            name = contact.name,
            photoUri = contact.photoUri,
            incomingCallBackgroundUri = backgrounds.incoming,
            inCallBackgroundUri = backgrounds.inCall,
            phones = contact.phones.map { phone ->
                CallPhonePresentation(
                    number = phone.number,
                    type = phone.type.toCallPhoneType(),
                )
            },
        )
    }

    override suspend fun loadPhoto(uri: Uri): Bitmap? = contactsViewModel.loadContactPhotoFullSize(uri)
}

internal fun PhoneEntity.Type?.toCallPhoneType(): CallPhoneType = when (this) {
    PhoneEntity.Type.MOBILE -> CallPhoneType.MOBILE
    PhoneEntity.Type.WORK -> CallPhoneType.WORK
    PhoneEntity.Type.HOME -> CallPhoneType.HOME
    PhoneEntity.Type.MAIN -> CallPhoneType.MAIN
    else -> CallPhoneType.OTHER
}
