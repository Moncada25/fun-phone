package com.bookverse.contacts.ui.screens.dialer

import android.graphics.Bitmap
import android.net.Uri
import com.bookverse.contacts.data.model.Contact
import com.bookverse.contacts.data.model.ContactUsageStats
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

interface DialerDirectory {
    val contacts: StateFlow<List<Contact>>
    val profile: StateFlow<Contact?>
    val topUsedContacts: Flow<List<ContactUsageStats>>

    fun recordCallUsage(phoneNumber: String, duration: Long = 0)

    suspend fun findContactByPhoneNumber(phoneNumber: String): Contact?

    suspend fun loadContactPhoto(uri: Uri): Bitmap?
}
