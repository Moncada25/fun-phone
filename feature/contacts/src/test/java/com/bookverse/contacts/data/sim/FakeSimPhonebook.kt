package com.bookverse.contacts.data.sim

import com.bookverse.contacts.domain.contacts.sim.SimCard
import com.bookverse.contacts.domain.contacts.sim.SimContact
import com.bookverse.contacts.domain.contacts.sim.SimPhonebook
import com.bookverse.contacts.domain.contacts.sim.SimWriteResult

class FakeSimPhonebook(
    var cards: List<SimCard>?,
    vararg records: Pair<Int, List<SimContact>>,
) : SimPhonebook {
    val records = records.associate { (card, contacts) -> card to contacts.toMutableList() }.toMutableMap()
    var nextResult = SimWriteResult.SAVED
    var reads = 0
        private set

    override suspend fun cards() = cards.also { reads++ }

    override suspend fun contacts(card: SimCard) = records[card.id]?.toList()

    override suspend fun insert(card: SimCard, name: String, number: String): SimWriteResult {
        if (nextResult == SimWriteResult.SAVED) {
            val contacts = records.getOrPut(card.id) { mutableListOf() }
            contacts += SimContact((contacts.maxOfOrNull(SimContact::id) ?: 0) + 1, name, number)
        }
        return nextResult
    }

    override suspend fun update(
        card: SimCard,
        original: SimContact,
        name: String,
        number: String,
    ): SimWriteResult {
        if (nextResult == SimWriteResult.SAVED) {
            val contacts = records.getValue(card.id)
            contacts[contacts.indexOf(original)] = original.copy(name = name, number = number)
        }
        return nextResult
    }

    override suspend fun delete(card: SimCard, contact: SimContact): SimWriteResult {
        if (nextResult == SimWriteResult.SAVED) records.getValue(card.id) -= contact
        return nextResult
    }

    override suspend fun accountTypes() = emptySet<String>()
}
