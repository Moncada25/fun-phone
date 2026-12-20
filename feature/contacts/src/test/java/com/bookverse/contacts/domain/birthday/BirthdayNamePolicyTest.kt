package com.bookverse.contacts.domain.birthday

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class BirthdayNamePolicyTest {
    private val zone = ZoneId.of("America/Bogota")

    private fun birthday(date: LocalDate): Long = date.atStartOfDay(zone).toInstant().toEpochMilli()

    @Test
    fun `adds the cake on the birthday`() {
        val name = BirthdayNamePolicy.displayName("Ana", birthday(LocalDate.of(1990, 3, 14)), LocalDate.of(2026, 3, 14), zone)

        assertEquals("Ana 🎂", name)
    }

    @Test
    fun `keeps the name on the days before the birthday`() {
        val millis = birthday(LocalDate.of(1990, 3, 14))

        assertEquals("Ana", BirthdayNamePolicy.displayName("Ana", millis, LocalDate.of(2026, 3, 13), zone))
        assertEquals("Ana", BirthdayNamePolicy.displayName("Ana", millis, LocalDate.of(2026, 3, 12), zone))
        assertEquals("Ana", BirthdayNamePolicy.displayName("Ana", millis, LocalDate.of(2026, 3, 15), zone))
    }

    @Test
    fun `keeps the name without a birthday`() {
        assertEquals("Ana", BirthdayNamePolicy.displayName("Ana", null, LocalDate.of(2026, 3, 14), zone))
    }

    @Test
    fun `celebrates a leap day birthday on February 28 in common years`() {
        val millis = birthday(LocalDate.of(1992, 2, 29))

        assertEquals("Ana 🎂", BirthdayNamePolicy.displayName("Ana", millis, LocalDate.of(2026, 2, 28), zone))
        assertEquals("Ana 🎂", BirthdayNamePolicy.displayName("Ana", millis, LocalDate.of(2028, 2, 29), zone))
    }
}
