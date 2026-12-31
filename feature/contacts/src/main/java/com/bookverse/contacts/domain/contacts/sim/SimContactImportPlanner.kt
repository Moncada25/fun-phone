package com.bookverse.contacts.domain.contacts.sim

import com.bookverse.contacts.data.model.Contact
import com.bookverse.contacts.data.model.ContactAccount
import com.bookverse.contacts.data.model.ContactPhone
import com.bookverse.contacts.domain.contacts.ContactDuplicatePolicy
import com.bookverse.contacts.domain.contacts.ContactImportPolicy

data class SimContactImportPlan(
    val toImport: List<Contact>,
    val skippedDuplicates: Int,
    val failed: Int,
)

object SimContactImportPlanner {
    private val simToken = Regex("u?sim(card)?\\d*|icc|servicedialingnumbers")
    private val tokenSeparator = Regex("[^a-z0-9]+")

    fun plan(
        selected: List<SimContact>,
        phoneContacts: List<Contact>,
        account: ContactAccount,
    ): SimContactImportPlan {
        val prepared = selected.mapNotNull { ContactImportPolicy.prepare(it.toContact(), account) }
        val plan = ContactDuplicatePolicy.plan(phoneContacts, prepared) { it }
        return SimContactImportPlan(
            toImport = plan.unique,
            skippedDuplicates = plan.duplicates,
            failed = selected.size - prepared.size,
        )
    }

    fun storedOnPhone(simContacts: List<SimContact>, phoneContacts: List<Contact>): Set<Long> =
        ContactDuplicatePolicy.alreadyStored(phoneContacts, simContacts) { it.toContact() }
            .map(SimContact::id)
            .toSet()

    fun withoutSimOnlyContacts(contacts: List<Contact>, simAccountTypes: Set<String>): List<Contact> =
        contacts.filterNot { contact ->
            val accounts = contact.accounts.orEmpty()
            accounts.isNotEmpty() && accounts.all { isSimAccount(it.type, simAccountTypes) }
        }

    fun importAccounts(accounts: List<ContactAccount>, simAccountTypes: Set<String>): List<ContactAccount> =
        accounts.filterNot { isSimAccount(it.type, simAccountTypes) }

    fun isSimAccount(type: String, simAccountTypes: Set<String>): Boolean =
        type in simAccountTypes || type.lowercase().split(tokenSeparator).any(simToken::matches)

    private fun SimContact.toContact(): Contact =
        Contact(name = name, phones = listOf(ContactPhone(number, null)))
}
