package com.bookverse.contacts.integration

import android.content.Context
import com.bookverse.contacts.core.ui.R as CoreUiR
import com.bookverse.contacts.data.model.Contact
import com.bookverse.contacts.data.model.RecentOperation
import com.bookverse.contacts.data.repository.ContactCacheRepository
import com.bookverse.contacts.data.repository.ContactRepository
import com.bookverse.contacts.data.repository.RecentOperationsRepository
import com.bookverse.contacts.data.repository.ScreenedCallsRepository
import com.bookverse.contacts.data.sim.SimContactDirectory
import com.bookverse.contacts.domain.call.CallScreeningVerdict
import com.bookverse.contacts.domain.contacts.ContactInputPolicy
import com.bookverse.contacts.domain.contacts.sim.SimContactPolicy
import com.bookverse.contacts.settings.LocaleController
import com.bookverse.contacts.ui.screens.history.HistoryContactNames
import com.bookverse.contacts.ui.screens.history.LocalHistorySource
import com.bookverse.contacts.ui.screens.history.ScreenedCallRecord
import com.bookverse.contacts.ui.screens.history.ScreeningReasonSource
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

class RepositoryLocalHistorySource(
    private val repository: RecentOperationsRepository,
) : LocalHistorySource {
    override fun observe(limit: Int): Flow<List<RecentOperation>> = repository.observeLatestOperations(limit)

    override suspend fun add(operation: RecentOperation) = repository.addRecentOperation(operation)

    override suspend fun delete(ids: List<Long>) = repository.deleteRecentOperationsByIds(ids)
}

class RepositoryScreeningReasons(
    private val repository: ScreenedCallsRepository,
) : ScreeningReasonSource {
    override suspend fun records(): List<ScreenedCallRecord> = repository.latestFirst().mapNotNull { call ->
        CallScreeningVerdict.fromStoredReason(call.reason)?.let { verdict ->
            ScreenedCallRecord(
                id = call.id,
                number = call.number,
                startedAtMillis = call.startedAt,
                verdict = verdict,
            )
        }
    }

    override suspend fun delete(ids: Collection<Long>) = repository.delete(ids)
}

class CachedHistoryContactNames(
    context: Context,
    private val contactRepository: ContactRepository,
    private val contactCacheRepository: ContactCacheRepository,
    private val simContactDirectory: SimContactDirectory,
) : HistoryContactNames {
    private val appContext = context.applicationContext

    override val changes: Flow<Unit> = simContactDirectory.state
        .map { it.contacts }
        .distinctUntilChanged()
        .drop(1)
        .map { }

    override suspend fun resolve(numbers: Collection<String>): Map<String, Contact> {
        val snapshot = buildList {
            contactCacheRepository.observeCachedProfile().first()?.let(::add)
            addAll(
                SimContactPolicy.merge(
                    phoneContacts = contactCacheRepository.observeCachedContacts().first(),
                    simContacts = simContactDirectory.state.value.contacts,
                ),
            )
        }
        val cache = mutableMapOf<String, Contact?>()
        return numbers.mapNotNull { number ->
            lookup(snapshot, number, cache)?.let { number to it }
        }.toMap()
    }

    override fun unknownName(): String =
        LocaleController.localizedContext(appContext).getString(CoreUiR.string.unknown)

    private suspend fun lookup(
        snapshot: List<Contact>,
        number: String,
        cache: MutableMap<String, Contact?>,
    ): Contact? {
        val keys = lookupKeys(number)
        keys.forEach { key -> if (cache.containsKey(key)) return cache[key] }
        val found = contactRepository.findContactByPhoneNumber(snapshot, number)
        keys.forEach { key -> cache[key] = found }
        return found
    }

    private fun lookupKeys(number: String): Set<String> {
        val keys = LinkedHashSet<String>()
        val trimmed = number.trim()
        if (trimmed.isNotEmpty()) keys.add(trimmed)
        val normalized = ContactInputPolicy.normalizePhoneForLookup(trimmed)
        normalized?.let { keys.add(it) }
        val digitsOnly = normalized?.filter { it.isDigit() } ?: trimmed.filter { it.isDigit() }
        if (digitsOnly.isNotEmpty()) {
            keys.add(digitsOnly)
            if (digitsOnly.length > 10) keys.add(digitsOnly.takeLast(10))
            if (digitsOnly.length > 7) keys.add(digitsOnly.takeLast(7))
        }
        return keys
    }
}
