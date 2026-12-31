package com.bookverse.contacts.data.sim

import android.content.ContentValues
import android.content.Context
import android.telephony.SubscriptionManager
import android.telephony.TelephonyManager
import androidx.core.net.toUri
import com.bookverse.contacts.domain.contacts.sim.SimCard
import com.bookverse.contacts.domain.contacts.sim.SimContact
import com.bookverse.contacts.domain.contacts.sim.SimContactInputPolicy
import com.bookverse.contacts.domain.contacts.sim.SimPhonebook
import com.bookverse.contacts.domain.contacts.sim.SimWriteResult

class LegacySimPhonebook(private val context: Context) : SimPhonebook {
    private val resolver = context.contentResolver

    override suspend fun cards(): List<SimCard>? = readSim {
        val telephony = context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager
        if (telephony?.simState != TelephonyManager.SIM_STATE_READY) return@readSim emptyList()
        val subscriptionId = SubscriptionManager.getDefaultSubscriptionId()
        listOf(
            SimCard(
                id = subscriptionId,
                slotIndex = SubscriptionManager.getSlotIndex(subscriptionId).coerceAtLeast(0),
                carrierName = SimCarrierNames.read(context)[subscriptionId],
            ),
        )
    }

    override suspend fun contacts(card: SimCard): List<SimContact>? = readSim(::queryContacts)

    override suspend fun insert(card: SimCard, name: String, number: String): SimWriteResult = writeSim {
        val simName = SimContactInputPolicy.toGsmName(name) ?: return@writeSim SimWriteResult.NAME_UNSUPPORTED
        SimContactInputPolicy.check(card, simName, number) { null }?.let { return@writeSim it }
        val before = queryContacts()?.size ?: return@writeSim SimWriteResult.FAILED
        val values = ContentValues().apply {
            put(TAG, simName)
            put(NUMBER, number)
        }
        val inserted = resolver.insert(ADN_URI, values) != null
        savedWhen(inserted && (queryContacts()?.size ?: 0) > before)
    }

    override suspend fun update(
        card: SimCard,
        original: SimContact,
        name: String,
        number: String,
    ): SimWriteResult = writeSim {
        val simName = SimContactInputPolicy.toGsmName(name) ?: return@writeSim SimWriteResult.NAME_UNSUPPORTED
        SimContactInputPolicy.check(card, simName, number) { null }?.let { return@writeSim it }
        replace(original, simName, number)
    }

    override suspend fun delete(card: SimCard, contact: SimContact): SimWriteResult = writeSim {
        replace(contact, name = "", number = "")
    }

    override suspend fun accountTypes(): Set<String> = emptySet()

    private fun replace(original: SimContact, name: String, number: String): SimWriteResult {
        val matches = queryContacts().orEmpty().any {
            it.name == original.name && it.number == original.number
        }
        if (!matches) return SimWriteResult.CONTACT_CHANGED
        val values = ContentValues().apply {
            put(TAG, original.name)
            put(NUMBER, original.number)
            put(NEW_TAG, name)
            put(NEW_NUMBER, number)
        }
        return savedWhen(resolver.update(ADN_URI, values, null, null) > 0)
    }

    private fun queryContacts(): List<SimContact>? =
        resolver.query(ADN_URI, null, null, null, null)?.use { cursor ->
            val idIndex = cursor.getColumnIndexOrThrow("_id")
            val nameIndex = cursor.getColumnIndexOrThrow("name")
            val numberIndex = cursor.getColumnIndexOrThrow(NUMBER)
            buildList {
                while (cursor.moveToNext()) {
                    val contact = SimContact(
                        id = cursor.getLong(idIndex),
                        name = cursor.getString(nameIndex).orEmpty(),
                        number = cursor.getString(numberIndex).orEmpty(),
                    )
                    if (contact.name.isNotBlank() || contact.number.isNotBlank()) add(contact)
                }
            }
        }

    private companion object {
        val ADN_URI = "content://icc/adn".toUri()
        const val TAG = "tag"
        const val NUMBER = "number"
        const val NEW_TAG = "newTag"
        const val NEW_NUMBER = "newNumber"
    }
}
