package com.bookverse.contacts.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class DatePickerDateMathTest {
    private val zones = listOf("Europe/Madrid", "Pacific/Auckland", "America/Bogota", "UTC").map(ZoneId::of)

    private fun millis(dateTime: LocalDateTime, zone: ZoneId) = dateTime.atZone(zone).toInstant().toEpochMilli()

    @Test
    fun thePickerOpensOnTheLocalDayInEveryZone() {
        for (zone in zones) {
            val midnight = millis(LocalDate.of(2026, 12, 18).atStartOfDay(), zone)
            val lateEvening = millis(LocalDateTime.of(2026, 12, 18, 23, 30), zone)

            assertEquals(zone.id, LocalDate.of(2026, 12, 18), pickerMillisToLocalDate(localMillisToPickerMillis(midnight, zone)))
            assertEquals(zone.id, LocalDate.of(2026, 12, 18), pickerMillisToLocalDate(localMillisToPickerMillis(lateEvening, zone)))
        }
    }

    @Test
    fun confirmingWithoutChangingTheDayKeepsTheSameInstant() {
        for (zone in zones) {
            val original = millis(LocalDateTime.of(2026, 12, 1, 0, 0), zone)

            assertEquals(zone.id, original, applyPickedDate(original, localMillisToPickerMillis(original, zone), zone))
        }
    }

    @Test
    fun pickingAnotherDayKeepsTheTimeOfDay() {
        for (zone in zones) {
            val original = millis(LocalDateTime.of(2026, 12, 18, 9, 45), zone)
            val picked = localMillisToPickerMillis(millis(LocalDate.of(2027, 1, 2).atStartOfDay(), zone), zone)

            assertEquals(zone.id, millis(LocalDateTime.of(2027, 1, 2, 9, 45), zone), applyPickedDate(original, picked, zone))
        }
    }

    @Test
    fun aDayWithADaylightSavingChangeStillLandsOnThePickedDay() {
        val madrid = ZoneId.of("Europe/Madrid")
        val original = millis(LocalDateTime.of(2027, 3, 20, 2, 30), madrid)
        val picked = localMillisToPickerMillis(millis(LocalDate.of(2027, 3, 28).atStartOfDay(), madrid), madrid)

        val result = java.time.Instant.ofEpochMilli(applyPickedDate(original, picked, madrid)).atZone(madrid)

        assertEquals(LocalDate.of(2027, 3, 28), result.toLocalDate())
    }

    @Test
    fun theMaxSelectableDayIsTheSamePickerDayAsTodayInEveryZone() {
        val today = LocalDate.of(2026, 12, 19)
        for (zone in zones) {
            val todayAtMidnight = millis(today.atStartOfDay(), zone)

            assertEquals(zone.id, localMillisToPickerMillis(todayAtMidnight, zone), localDateToPickerMillis(today))
        }
    }
}
