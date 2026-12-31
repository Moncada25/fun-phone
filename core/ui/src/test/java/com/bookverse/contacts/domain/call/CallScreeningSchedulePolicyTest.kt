package com.bookverse.contacts.domain.call

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

class CallScreeningSchedulePolicyTest {
    private val bogota = ZoneId.of("America/Bogota")
    private val fridayNight = ScreeningWindow(setOf(DayOfWeek.FRIDAY), startMinute = 22 * 60, endMinute = 7 * 60)

    private fun isActive(window: ScreeningWindow, at: String, zone: ZoneId = bogota) =
        CallScreeningSchedulePolicy.isActive(
            CallScreeningSchedule(enabled = true, windows = listOf(window)),
            LocalDateTime.parse(at).atZone(zone),
        )

    @Test
    fun withoutAScheduleOrWindowsTheFilterIsAlwaysOn() {
        val noon = LocalDateTime.parse("2027-01-01T12:00").atZone(bogota)

        assertTrue(CallScreeningSchedulePolicy.isActive(CallScreeningSchedule(), noon))
        assertTrue(CallScreeningSchedulePolicy.isActive(CallScreeningSchedule(enabled = true), noon))
        assertTrue(
            CallScreeningSchedulePolicy.isActive(CallScreeningSchedule(enabled = false, windows = listOf(fridayNight)), noon),
        )
    }

    @Test
    fun aWindowInsideADayIncludesItsStartAndNotItsEnd() {
        val office = ScreeningWindow(setOf(DayOfWeek.MONDAY), startMinute = 9 * 60, endMinute = 17 * 60)

        assertFalse(isActive(office, "2027-01-04T08:59"))
        assertTrue(isActive(office, "2027-01-04T09:00"))
        assertTrue(isActive(office, "2027-01-04T16:59:59"))
        assertFalse(isActive(office, "2027-01-04T17:00"))
        assertFalse(isActive(office, "2027-01-05T10:00"))
    }

    @Test
    fun aWindowThatCrossesMidnightBelongsToTheDayItStarts() {
        assertFalse(isActive(fridayNight, "2027-01-01T03:00"))
        assertFalse(isActive(fridayNight, "2027-01-01T21:59"))
        assertTrue(isActive(fridayNight, "2027-01-01T23:00"))
        assertTrue(isActive(fridayNight, "2027-01-02T06:59"))
        assertFalse(isActive(fridayNight, "2027-01-02T07:00"))
        assertFalse(isActive(fridayNight, "2027-01-02T23:00"))
    }

    @Test
    fun sundayNightReachesMonday() {
        val window = fridayNight.copy(days = setOf(DayOfWeek.SUNDAY))

        assertTrue(isActive(window, "2027-01-03T22:00"))
        assertTrue(isActive(window, "2027-01-04T00:00"))
    }

    @Test
    fun equalHoursCoverAFullDayFromTheStart() {
        val window = ScreeningWindow(setOf(DayOfWeek.FRIDAY), startMinute = 600, endMinute = 600)

        assertFalse(isActive(window, "2027-01-01T09:59"))
        assertTrue(isActive(window, "2027-01-01T10:00"))
        assertTrue(isActive(window, "2027-01-02T09:59"))
        assertFalse(isActive(window, "2027-01-02T10:00"))
    }

    @Test
    fun theSameInstantFollowsTheTimeZoneOfThePhone() {
        val schedule = CallScreeningSchedule(enabled = true, windows = listOf(fridayNight))
        val instant = Instant.parse("2027-01-02T04:00:00Z")

        assertTrue(CallScreeningSchedulePolicy.isActive(schedule, instant.atZone(bogota)))
        assertTrue(CallScreeningSchedulePolicy.isActive(schedule, instant.atZone(ZoneId.of("Europe/Madrid"))))
        assertFalse(CallScreeningSchedulePolicy.isActive(schedule, instant.atZone(ZoneId.of("Asia/Tokyo"))))
        assertFalse(CallScreeningSchedulePolicy.isActive(schedule, instant.atZone(ZoneId.of("Pacific/Honolulu"))))
    }

    @Test
    fun theHourSkippedByDaylightSavingDoesNotEndTheWindow() {
        val madrid = ZoneId.of("Europe/Madrid")
        val window = fridayNight.copy(days = setOf(DayOfWeek.SATURDAY))

        assertTrue(isActive(window, "2027-03-28T01:59", madrid))
        assertTrue(isActive(window, "2027-03-28T03:00", madrid))
        assertFalse(isActive(window, "2027-03-28T07:00", madrid))
    }

    @Test
    fun windowsSurviveStorageAndDamagedOnesAreDropped() {
        val schedule = CallScreeningSchedule(enabled = true, windows = listOf(fridayNight, ScreeningWindow()))
        val stored = CallScreeningSchedulePolicy.encode(schedule)

        assertEquals(schedule.windows, CallScreeningSchedulePolicy.decodeWindows(stored))
        assertEquals(
            listOf(fridayNight),
            CallScreeningSchedulePolicy.decodeWindows("x;0000000,1,2;1111111,-1,5;1111111,5,1440;111,1,2;0000100,1320,420"),
        )
        assertEquals(emptyList<ScreeningWindow>(), CallScreeningSchedulePolicy.decodeWindows(null))
    }
}
