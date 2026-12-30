package com.bookverse.contacts.data.sim

import androidx.compose.runtime.Immutable
import com.bookverse.contacts.data.model.Contact
import com.bookverse.contacts.data.model.ContactAccount
import com.bookverse.contacts.domain.contacts.sim.SimCard
import com.bookverse.contacts.domain.contacts.sim.SimContact
import com.bookverse.contacts.domain.contacts.sim.SimContactInputPolicy
import com.bookverse.contacts.domain.contacts.sim.SimContactPolicy
import com.bookverse.contacts.domain.contacts.sim.SimPhonebook
import com.bookverse.contacts.domain.contacts.sim.SimWriteResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

@Immutable
data class SimDirectoryState(
    val records: Map<SimCard, List<SimContact>> = emptyMap(),
    val loaded: Boolean = false,
) {
    val accounts: List<ContactAccount> = records.keys.map(SimContactPolicy::account)

    val contacts: List<Contact> = records.flatMap { (card, contacts) ->
        contacts.map { SimContactPolicy.toContact(card, it) }
    }

    fun card(account: ContactAccount?): SimCard? =
        records.keys.firstOrNull { SimContactPolicy.account(it).name == account?.name }

    fun record(contactId: String): SimContact? = records.firstNotNullOfOrNull { (card, contacts) ->
        contacts.firstOrNull { SimContactPolicy.contactId(card, it) == contactId }
    }
}

sealed interface SimSaveResult {
    data class Saved(val contact: Contact) : SimSaveResult

    data class Rejected(val reason: SimWriteResult) : SimSaveResult
}

class SimContactDirectory(private val phonebook: SimPhonebook) {
    private val mutex = Mutex()
    private val _state = MutableStateFlow(SimDirectoryState())
    val state: StateFlow<SimDirectoryState> = _state.asStateFlow()

    suspend fun refresh() = mutex.withLock { read() }

    suspend fun contacts(): List<Contact> {
        if (!_state.value.loaded) mutex.withLock { if (!_state.value.loaded) read() }
        return _state.value.contacts
    }

    suspend fun save(contactId: String?, account: ContactAccount, name: String, number: String): SimSaveResult =
        mutex.withLock {
            val before = _state.value
            val card = before.card(account) ?: return@withLock SimSaveResult.Rejected(SimWriteResult.FAILED)
            val cleanName = SimContactInputPolicy.normalizeName(name)
            val cleanNumber = SimContactInputPolicy.normalizeNumber(number)
            val result = if (contactId == null) {
                phonebook.insert(card, cleanName, cleanNumber)
            } else {
                before.record(contactId)?.let { phonebook.update(card, it, cleanName, cleanNumber) }
                    ?: SimWriteResult.CONTACT_CHANGED
            }
            if (result == SimWriteResult.SAVED || result == SimWriteResult.CONTACT_CHANGED) read()
            if (result != SimWriteResult.SAVED) return@withLock SimSaveResult.Rejected(result)
            SimSaveResult.Saved(savedContact(before, contactId) ?: unreadContact(card, cleanName, cleanNumber))
        }

    suspend fun delete(contactIds: Set<String>): Int = mutex.withLock {
        val deleted = _state.value.records.entries.sumOf { (card, contacts) ->
            contacts
                .filter { SimContactPolicy.contactId(card, it) in contactIds }
                .count { phonebook.delete(card, it) == SimWriteResult.SAVED }
        }
        read()
        deleted
    }

    private suspend fun read() {
        val previous = _state.value
        val records = phonebook.cards()?.associateWith { card ->
            phonebook.contacts(card) ?: previous.records[card].orEmpty()
        }
        _state.value = SimDirectoryState(records = records ?: previous.records, loaded = true)
    }

    private fun savedContact(before: SimDirectoryState, contactId: String?): Contact? {
        val contacts = _state.value.contacts
        if (contactId != null) return contacts.firstOrNull { it.id == contactId }
        val knownIds = before.contacts.map(Contact::id).toSet()
        return contacts.firstOrNull { it.id !in knownIds }
    }

    private fun unreadContact(card: SimCard, name: String, number: String): Contact =
        SimContactPolicy.toContact(card, SimContact(id = -1, name = name, number = number)).copy(id = "")
}
