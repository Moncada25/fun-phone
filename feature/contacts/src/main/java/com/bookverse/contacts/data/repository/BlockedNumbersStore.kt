package com.bookverse.contacts.data.repository

import com.bookverse.contacts.data.model.Contact
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class ContactBlockState(
    val blockedNumbers: List<BlockedNumberInfo> = emptyList(),
    val loaded: Boolean = false,
    val pending: Map<String, Boolean> = emptyMap(),
) {
    private val blockedIds: Set<String> = blockedNumbers.mapNotNull { it.contact?.id }.toSet()

    fun isBlocked(contactId: String): Boolean? = pending[contactId] ?: if (loaded) contactId in blockedIds else null

    fun applyTo(contact: Contact): Contact {
        val blocked = isBlocked(contact.id) ?: return contact
        return if (contact.isBlocked == blocked) contact else contact.copy(isBlocked = blocked)
    }
}

interface BlockedNumbersGateway {
    suspend fun blockedNumbers(): List<BlockedNumberInfo>

    suspend fun blockContact(contact: Contact): Boolean

    suspend fun unblockContact(contact: Contact): Boolean

    suspend fun blockNumber(number: String): Boolean

    suspend fun unblockNumber(number: String): Boolean
}

class BlockedNumbersStore(
    private val gateway: BlockedNumbersGateway,
    private val onBlocked: suspend (List<String>) -> Unit = {},
) {
    private val _state = MutableStateFlow(ContactBlockState())
    val state: StateFlow<ContactBlockState> = _state.asStateFlow()

    suspend fun refresh() {
        val blockedNumbers = gateway.blockedNumbers()
        _state.update { it.copy(blockedNumbers = blockedNumbers, loaded = true) }
    }

    suspend fun setContactBlocked(contact: Contact, blocked: Boolean): Boolean {
        val wasBlocked = _state.value.isBlocked(contact.id) ?: contact.isBlocked
        if (wasBlocked != blocked) _state.update { it.copy(pending = it.pending + (contact.id to blocked)) }
        val success = runCatching {
            if (blocked) gateway.blockContact(contact) else gateway.unblockContact(contact)
        }.getOrDefault(false)
        if (success && blocked) runCatching { onBlocked(contact.phones.map { it.number }) }
        if (success) runCatching { refresh() }
        _state.update { it.copy(pending = it.pending - contact.id) }
        return success
    }

    suspend fun blockNumber(number: String): Boolean {
        val success = runCatching { gateway.blockNumber(number) }.getOrDefault(false)
        if (success) runCatching { onBlocked(listOf(number)) }
        if (success) runCatching { refresh() }
        return success
    }

    suspend fun unblockNumber(number: String): Boolean {
        val success = gateway.unblockNumber(number)
        if (success) runCatching { refresh() }
        return success
    }
}

class RepositoryBlockedNumbersGateway(
    private val contactRepository: ContactRepository,
    private val contactCacheRepository: ContactCacheRepository,
) : BlockedNumbersGateway {
    override suspend fun blockedNumbers(): List<BlockedNumberInfo> {
        val contacts = buildList {
            addAll(contactCacheRepository.getCachedContacts())
            contactCacheRepository.getCachedProfile()?.let(::add)
        }
        return contactRepository.getBlockedNumberInfos(contacts)
    }

    override suspend fun blockContact(contact: Contact): Boolean = contactRepository.blockContact(contact)

    override suspend fun unblockContact(contact: Contact): Boolean = contactRepository.unblockContact(contact)

    override suspend fun blockNumber(number: String): Boolean = contactRepository.blockNumber(number)

    override suspend fun unblockNumber(number: String): Boolean = contactRepository.unblockNumber(number)
}
