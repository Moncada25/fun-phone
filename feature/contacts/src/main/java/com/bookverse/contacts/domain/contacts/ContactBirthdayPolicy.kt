package com.bookverse.contacts.domain.contacts

import java.time.DateTimeException
import java.time.LocalDate
import java.time.YearMonth

object ContactBirthdayPolicy {
    fun localDate(year: Int?, zeroBasedMonth: Int, dayOfMonth: Int, fallbackYear: Int): LocalDate? {
        if (dayOfMonth < 1) return null
        return try {
            val month = YearMonth.of(year ?: fallbackYear, zeroBasedMonth + 1)
            month.atDay(minOf(dayOfMonth, month.lengthOfMonth()))
        } catch (_: DateTimeException) {
            null
        }
    }
}
