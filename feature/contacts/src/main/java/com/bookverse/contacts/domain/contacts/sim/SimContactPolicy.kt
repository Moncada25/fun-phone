package com.bookverse.contacts.domain.contacts.sim

import com.bookverse.contacts.data.model.Contact
import com.bookverse.contacts.data.model.ContactAccount
import com.bookverse.contacts.data.model.ContactPhone
import com.bookverse.contacts.domain.contacts.ContactDuplicatePolicy

object SimContactPolicy {
    const val ACCOUNT_TYPE = "com.bookverse.contacts.sim"
    private const val PREFIX = "sim:"

    fun isSimContact(contact: Contact): Boolean = isSimContactId(contact.id)

    fun isSimContactId(id: String): Boolean = id.startsWith(PREFIX)

    fun isSimAccount(account: ContactAccount): Boolean = account.type == ACCOUNT_TYPE

    fun account(card: SimCard): ContactAccount =
        ContactAccount(name = "$PREFIX${card.id}", type = ACCOUNT_TYPE, displayName = card.label)

    fun contactId(card: SimCard, contact: SimContact): String = "$PREFIX${card.id}:${contact.recordNumber}"

    fun toContact(card: SimCard, contact: SimContact): Contact = Contact(
        id = contactId(card, contact),
        name = contact.name.ifBlank { contact.number },
        phones = listOf(ContactPhone(contact.number, null)),
        accounts = listOf(account(card)),
    )

    fun merge(phoneContacts: List<Contact>, simContacts: List<Contact>): List<Contact> {
        if (simContacts.isEmpty()) return phoneContacts
        return phoneContacts + ContactDuplicatePolicy.plan(phoneContacts, simContacts) { it }.unique
    }
}
