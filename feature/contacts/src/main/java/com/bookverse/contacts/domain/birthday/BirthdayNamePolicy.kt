package com.bookverse.contacts.domain.birthday

import java.time.LocalDate
import java.time.ZoneId

object BirthdayNamePolicy {
    const val BIRTHDAY_EMOJI = "🎂"

    fun displayName(
        name: String,
        birthdayMillis: Long?,
        today: LocalDate,
        zoneId: ZoneId,
    ): String {
        val isBirthday = birthdayMillis != null &&
            BirthdayReminderPolicy.daysUntilReminder(birthdayMillis, today, zoneId) == 0
        return if (isBirthday) "$name $BIRTHDAY_EMOJI" else name
    }
}
