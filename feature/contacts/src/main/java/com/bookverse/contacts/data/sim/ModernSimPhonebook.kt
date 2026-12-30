package com.bookverse.contacts.data.sim

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.provider.ContactsContract
import android.provider.SimPhonebookContract.ElementaryFiles
import android.provider.SimPhonebookContract.SimRecords
import androidx.annotation.RequiresApi
import com.bookverse.contacts.domain.contacts.sim.SimCard
import com.bookverse.contacts.domain.contacts.sim.SimContact
import com.bookverse.contacts.domain.contacts.sim.SimContactInputPolicy
import com.bookverse.contacts.domain.contacts.sim.SimPhonebook
import com.bookverse.contacts.domain.contacts.sim.SimWriteResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@RequiresApi(Build.VERSION_CODES.S)
class ModernSimPhonebook(private val context: Context) : SimPhonebook {
    private val resolver = context.contentResolver

    override suspend fun cards(): List<SimCard>? = readSim {
        val projection = arrayOf(
            ElementaryFiles.SUBSCRIPTION_ID,
            ElementaryFiles.SLOT_INDEX,
            ElementaryFiles.EF_TYPE,
            ElementaryFiles.MAX_RECORDS,
            ElementaryFiles.NAME_MAX_LENGTH,
            ElementaryFiles.PHONE_NUMBER_MAX_LENGTH,
        )
        val carriers = SimCarrierNames.read(context)
        resolver.query(ElementaryFiles.CONTENT_URI, projection, null, null)?.use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    val capacity = cursor.getInt(3)
                    if (cursor.getInt(2) == ElementaryFiles.EF_ADN && capacity > 0) {
                        val subscriptionId = cursor.getInt(0)
                        add(
                            SimCard(
                                id = subscriptionId,
                                slotIndex = cursor.getInt(1),
                                carrierName = carriers[subscriptionId],
                                capacity = capacity,
                                nameMaxLength = cursor.getInt(4),
                                numberMaxLength = cursor.getInt(5),
                            ),
                        )
                    }
                }
            }.sortedBy(SimCard::slotIndex)
        }.orEmpty()
    }

    override suspend fun contacts(card: SimCard): List<SimContact>? = readSim {
        resolver.query(contentUri(card), RECORD_PROJECTION, null, null)?.use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    val contact = SimContact(
                        id = cursor.position.toLong(),
                        recordNumber = cursor.getInt(0),
                        name = cursor.getString(1).orEmpty(),
                        number = cursor.getString(2).orEmpty(),
                    )
                    if (contact.name.isNotBlank() || contact.number.isNotBlank()) add(contact)
                }
            }
        }
    }

    override suspend fun insert(card: SimCard, name: String, number: String): SimWriteResult {
        val result = writeSim {
            invalidInput(card, name, number)
                ?: savedWhen(resolver.insert(contentUri(card), recordValues(name, number)) != null)
        }
        if (result != SimWriteResult.FAILED || card.capacity == null) return result
        val used = contacts(card)?.size ?: return result
        return if (used >= card.capacity) SimWriteResult.SIM_FULL else result
    }

    override suspend fun update(
        card: SimCard,
        original: SimContact,
        name: String,
        number: String,
    ): SimWriteResult = writeSim {
        invalidInput(card, name, number)?.let { return@writeSim it }
        if (!isUnchanged(card, original)) return@writeSim SimWriteResult.CONTACT_CHANGED
        savedWhen(resolver.update(itemUri(card, original), recordValues(name, number), null, null) > 0)
    }

    override suspend fun delete(card: SimCard, contact: SimContact): SimWriteResult = writeSim {
        if (!isUnchanged(card, contact)) return@writeSim SimWriteResult.CONTACT_CHANGED
        val accepted = resolver.delete(itemUri(card, contact), null, null) > 0
        savedWhen(accepted && !isUnchanged(card, contact))
    }

    override suspend fun accountTypes(): Set<String> = readSim {
        ContactsContract.SimContacts.getSimAccounts(resolver).map { it.accountType }.toSet()
    }.orEmpty()

    private fun invalidInput(card: SimCard, name: String, number: String): SimWriteResult? =
        SimContactInputPolicy.check(card, name, number) { candidate ->
            val length = SimRecords.getEncodedNameLength(resolver, candidate)
            if (length == SimRecords.ERROR_NAME_UNSUPPORTED) {
                SimContactInputPolicy.UNSUPPORTED_NAME_LENGTH
            } else {
                length
            }
        }

    private fun isUnchanged(card: SimCard, original: SimContact): Boolean =
        resolver.query(itemUri(card, original), RECORD_PROJECTION, null, null)?.use { cursor ->
            cursor.moveToFirst() &&
                cursor.getString(1).orEmpty() == original.name &&
                cursor.getString(2).orEmpty() == original.number
        } == true

    private fun contentUri(card: SimCard) = SimRecords.getContentUri(card.id, ElementaryFiles.EF_ADN)

    private fun itemUri(card: SimCard, contact: SimContact) =
        SimRecords.getItemUri(card.id, ElementaryFiles.EF_ADN, contact.recordNumber)

    private fun recordValues(name: String, number: String) = ContentValues().apply {
        put(SimRecords.NAME, name)
        put(SimRecords.PHONE_NUMBER, number)
    }

    private companion object {
        val RECORD_PROJECTION = arrayOf(
            SimRecords.RECORD_NUMBER,
            SimRecords.NAME,
            SimRecords.PHONE_NUMBER,
        )
    }
}

internal suspend fun <T> readSim(block: () -> T?): T? = withContext(Dispatchers.IO) {
    try {
        block()
    } catch (_: RuntimeException) {
        null
    }
}

internal suspend fun writeSim(block: () -> SimWriteResult): SimWriteResult =
    withContext(Dispatchers.IO) {
        try {
            block()
        } catch (_: RuntimeException) {
            SimWriteResult.FAILED
        }
    }

internal fun savedWhen(saved: Boolean): SimWriteResult =
    if (saved) SimWriteResult.SAVED else SimWriteResult.FAILED
