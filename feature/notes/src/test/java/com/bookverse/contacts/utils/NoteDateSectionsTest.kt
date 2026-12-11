package com.bookverse.contacts.utils

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NoteDateSectionsTest {
    private val zone = ZoneId.of("UTC")

    private fun millis(day: Int, hour: Int): Long =
        LocalDateTime.of(2026, 3, day, hour, 0).atZone(zone).toInstant().toEpochMilli()

    private fun sections(timestamps: List<Long>, zoneId: ZoneId = zone): List<Pair<String, Int>> =
        noteDateSections(timestamps, zoneId) { date -> date.toString() }

    @Test
    fun emptyList_hasNoSections() {
        assertTrue(sections(emptyList()).isEmpty())
    }

    @Test
    fun groupsByDay_withIndexOfFirstNoteOfEachDay() {
        val timestamps = listOf(
            millis(12, 18),
            millis(12, 9),
            millis(11, 23),
            millis(9, 7),
            millis(9, 1),
        )

        assertEquals(
            listOf("2026-03-12" to 0, "2026-03-11" to 2, "2026-03-09" to 3),
            sections(timestamps),
        )
    }

    @Test
    fun unsortedList_keepsFirstOccurrenceOrder() {
        val timestamps = listOf(millis(9, 7), millis(12, 9), millis(9, 1), millis(12, 18))

        assertEquals(
            listOf("2026-03-09" to 0, "2026-03-12" to 1),
            sections(timestamps),
        )
    }

    @Test
    fun dayBoundary_followsTheGivenZone() {
        val timestamps = listOf(millis(10, 23), millis(11, 1))

        assertEquals(2, sections(timestamps).size)
        assertEquals(
            listOf("2026-03-11" to 0),
            sections(timestamps, ZoneId.of("Asia/Tokyo")),
        )
    }

    @Test
    fun labelIsComputedOncePerDay() {
        val labelled = mutableListOf<LocalDate>()

        noteDateSections(listOf(millis(12, 18), millis(12, 9), millis(11, 23)), zone) { date ->
            labelled += date
            date.toString()
        }

        assertEquals(listOf(LocalDate.of(2026, 3, 12), LocalDate.of(2026, 3, 11)), labelled)
    }
}
