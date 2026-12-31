package com.bookverse.contacts.domain.passwords.imports

import java.time.DateTimeException
import java.time.OffsetDateTime

internal object ImportDates {
    fun parse(value: String?): Long? {
        val text = value?.trim().orEmpty()
        if (text.isEmpty()) return null
        return try {
            OffsetDateTime.parse(text).toInstant().toEpochMilli().takeIf { it > 0L }
        } catch (_: DateTimeException) {
            null
        }
    }
}
