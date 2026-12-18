package com.bookverse.contacts.data.repository

import android.content.Context
import android.net.Uri
import com.bookverse.contacts.data.model.Contact
import com.bookverse.contacts.data.model.ContactAccount
import com.bookverse.contacts.utils.JsonUtils

class ContactImportRepository(private val context: Context) {

    suspend fun importContactsFromJson(
        jsonUri: Uri,
        existing: List<Contact>,
        account: ContactAccount,
        contactRepository: ContactRepository,
    ): Int? = JsonUtils.importContactsFromJson(jsonUri, context, existing, account, contactRepository)
}
