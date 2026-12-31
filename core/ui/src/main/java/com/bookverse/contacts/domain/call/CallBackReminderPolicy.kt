package com.bookverse.contacts.domain.call

import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.temporal.ChronoUnit

object CallBackReminderPolicy {
    private const val MIN_DIGITS = 3
    private const val MAX_DIGITS = 17
    private const val STEP_MINUTES = 5
    private const val PHONE_CHARACTERS = "+*#-(). "
    private val delay = Duration.ofHours(1)

    fun suggestedTime(nowMillis: Long, zone: ZoneId = ZoneId.systemDefault()): Long {
        val later = Instant.ofEpochMilli(nowMillis).plus(delay).atZone(zone).truncatedTo(ChronoUnit.MINUTES)
        val missing = (STEP_MINUTES - later.minute % STEP_MINUTES) % STEP_MINUTES
        return later.plusMinutes(missing.toLong()).toInstant().toEpochMilli()
    }

    fun numberIn(message: String?): String? {
        val text = message?.trim().orEmpty()
        val isPhoneNumber = text.all { it in '0'..'9' || it in PHONE_CHARACTERS } &&
            text.count { it in '0'..'9' } in MIN_DIGITS..MAX_DIGITS
        return text.takeIf { isPhoneNumber }
    }
}
