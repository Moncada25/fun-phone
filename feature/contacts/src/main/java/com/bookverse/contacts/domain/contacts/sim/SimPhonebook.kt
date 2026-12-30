package com.bookverse.contacts.domain.contacts.sim

import androidx.compose.runtime.Immutable

@Immutable
data class SimCard(
    val id: Int,
    val slotIndex: Int,
    val carrierName: String? = null,
    val capacity: Int? = null,
    val nameMaxLength: Int? = null,
    val numberMaxLength: Int? = null,
) {
    val label: String
        get() {
            val slot = "SIM ${slotIndex + 1}"
            return if (carrierName == null || carrierName == slot) slot else "$slot · $carrierName"
        }
}

@Immutable
data class SimContact(
    val id: Long,
    val name: String,
    val number: String,
    val recordNumber: Int = id.toInt(),
)

enum class SimWriteResult {
    SAVED,
    INVALID_NUMBER,
    NUMBER_TOO_LONG,
    NAME_TOO_LONG,
    NAME_UNSUPPORTED,
    SIM_FULL,
    CONTACT_CHANGED,
    FAILED,
}

interface SimPhonebook {
    suspend fun cards(): List<SimCard>?

    suspend fun contacts(card: SimCard): List<SimContact>?

    suspend fun insert(card: SimCard, name: String, number: String): SimWriteResult

    suspend fun update(card: SimCard, original: SimContact, name: String, number: String): SimWriteResult

    suspend fun delete(card: SimCard, contact: SimContact): SimWriteResult

    suspend fun accountTypes(): Set<String>
}
