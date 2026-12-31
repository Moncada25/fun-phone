package com.bookverse.contacts.data.backup

import com.bookverse.contacts.data.model.Contact
import com.bookverse.contacts.data.model.ContactAccount
import com.bookverse.contacts.data.model.ContactPhone
import com.bookverse.contacts.domain.contacts.ContactDraft
import com.bookverse.contacts.domain.contacts.ContactDuplicatePolicy
import com.bookverse.contacts.domain.contacts.ContactImportPolicy
import com.bookverse.contacts.domain.contacts.ContactNamePolicy
import com.google.gson.annotations.SerializedName
import contacts.core.entities.PhoneEntity

data class ContactPhoneBackup(
    @SerializedName("number") val number: String? = null,
    @SerializedName("type") val type: String? = null,
)

data class ContactBackup(
    @SerializedName("name") val name: String? = null,
    @SerializedName("phones") val phones: List<ContactPhoneBackup>? = null,
    @SerializedName("emails") val emails: List<String>? = null,
    @SerializedName("company") val company: String? = null,
    @SerializedName("notes") val notes: String? = null,
    @SerializedName("birthday") val birthday: Long? = null,
    @SerializedName("links") val links: List<String>? = null,
    @SerializedName("isFavorite") val isFavorite: Boolean = false,
)

data class ContactsBackup(
    @SerializedName("items") val items: List<ContactBackup>? = null,
)

object ContactsBackupMapper {
    fun toBackup(contact: Contact, emails: List<String>): ContactBackup = ContactBackup(
        name = contact.name.trim().takeIf { ContactNamePolicy.hasRealName(contact) },
        phones = contact.phones.map { ContactPhoneBackup(it.number, it.type?.name) },
        emails = (listOfNotNull(contact.email) + emails).filter(String::isNotBlank).distinct(),
        company = contact.company?.takeIf(String::isNotBlank),
        notes = contact.notes?.takeIf(String::isNotBlank),
        birthday = contact.birthday,
        links = contact.socialMedia.filter(String::isNotBlank),
        isFavorite = contact.isFavorite,
    )

    fun missingContacts(
        backup: ContactsBackup,
        existing: List<Contact>,
        account: ContactAccount,
    ): List<ContactDraft> {
        val drafts = backup.items.orEmpty().mapNotNull { item -> toDraft(item, account) }
        return ContactDuplicatePolicy.plan(existing, drafts, ContactDraft::contact).unique
    }

    private fun toDraft(item: ContactBackup, account: ContactAccount): ContactDraft? {
        val emails = item.emails.orEmpty().filter(String::isNotBlank)
        val contact = Contact(
            id = "",
            name = item.name.orEmpty(),
            phones = item.phones.orEmpty().mapNotNull { phone ->
                phone.number?.let { number ->
                    ContactPhone(number, PhoneEntity.Type.entries.firstOrNull { it.name == phone.type })
                }
            },
            birthday = item.birthday,
            email = emails.firstOrNull(),
            company = item.company,
            isFavorite = item.isFavorite,
            socialMedia = item.links.orEmpty().filter(String::isNotBlank),
            notes = item.notes,
        )
        return ContactImportPolicy.prepare(contact, account)?.let { ContactDraft(it, emails.drop(1)) }
    }
}
