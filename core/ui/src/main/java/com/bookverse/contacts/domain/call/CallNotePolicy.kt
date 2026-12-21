package com.bookverse.contacts.domain.call

import com.bookverse.contacts.data.model.RecentOperation
import com.bookverse.contacts.data.model.RecentType

data class CallNoteKey(val number: String, val callDate: Long)

object CallNotePolicy {
    const val MAX_LENGTH = 2_000
    private const val SUBSCRIBER_DIGITS = 10

    private val CALL_TYPES = setOf(
        RecentType.CALL_SENT,
        RecentType.CALL_RECEIVED,
        RecentType.CALL_MISSED,
        RecentType.CALL_REJECTED,
        RecentType.CALL_BLOCKED,
        RecentType.CALL_UNKNOWN,
    )

    fun normalizeNumber(number: String?): String? {
        val digits = number?.filter(Char::isDigit).orEmpty()
        return digits.takeIf { it.isNotEmpty() }?.takeLast(SUBSCRIBER_DIGITS)
    }

    fun keyFor(operation: RecentOperation): CallNoteKey? {
        if (operation.type !in CALL_TYPES || operation.date <= 0) return null
        val number = normalizeNumber(operation.target) ?: return null
        return CallNoteKey(number, operation.date)
    }

    fun cleanText(text: String): String = text.trim().take(MAX_LENGTH)
}
