package com.bookverse.contacts.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeSchedulePolicyTest {
    private val overnight = ThemeSchedule(darkStartMinutes = 19 * 60, darkEndMinutes = 7 * 60)
    private val daytime = ThemeSchedule(darkStartMinutes = 9 * 60, darkEndMinutes = 17 * 60)

    @Test
    fun overnightRangeIsDarkAcrossMidnight() {
        assertTrue(ThemeSchedulePolicy.isDark(23 * 60, overnight))
        assertTrue(ThemeSchedulePolicy.isDark(0, overnight))
        assertTrue(ThemeSchedulePolicy.isDark(6 * 60 + 59, overnight))
        assertFalse(ThemeSchedulePolicy.isDark(12 * 60, overnight))
    }

    @Test
    fun startIsInclusiveAndEndIsExclusive() {
        assertFalse(ThemeSchedulePolicy.isDark(19 * 60 - 1, overnight))
        assertTrue(ThemeSchedulePolicy.isDark(19 * 60, overnight))
        assertFalse(ThemeSchedulePolicy.isDark(7 * 60, overnight))
        assertTrue(ThemeSchedulePolicy.isDark(9 * 60, daytime))
        assertFalse(ThemeSchedulePolicy.isDark(17 * 60, daytime))
    }

    @Test
    fun sameDayRangeIsLightOutsideIt() {
        assertFalse(ThemeSchedulePolicy.isDark(8 * 60, daytime))
        assertTrue(ThemeSchedulePolicy.isDark(12 * 60, daytime))
        assertFalse(ThemeSchedulePolicy.isDark(22 * 60, daytime))
    }

    @Test
    fun equalStartAndEndCoverTheWholeDay() {
        val allDay = ThemeSchedule(darkStartMinutes = 8 * 60, darkEndMinutes = 8 * 60)

        assertTrue(ThemeSchedulePolicy.isDark(0, allDay))
        assertTrue(ThemeSchedulePolicy.isDark(8 * 60, allDay))
        assertTrue(ThemeSchedulePolicy.isDark(20 * 60, allDay))
    }

    @Test
    fun minutesOutsideTheDayWrapAround() {
        assertTrue(ThemeSchedulePolicy.isDark(ThemeSchedule.MINUTES_PER_DAY + 20 * 60, overnight))
        assertTrue(ThemeSchedulePolicy.isDark(-60, overnight))
    }

    @Test
    fun invalidStoredValuesFallBackToTheDefaults() {
        assertEquals(ThemeSchedule(), ThemeSchedule.of(null, null))
        assertEquals(ThemeSchedule(), ThemeSchedule.of(-5, 2000))
        assertEquals(ThemeSchedule(60, 120), ThemeSchedule.of(60, 120))
    }

    @Test
    fun unknownModeNamesFallBackToSystem() {
        assertEquals(ThemeMode.SCHEDULED, ThemeMode.fromName("SCHEDULED"))
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromName("NOPE"))
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromName(null))
    }
}
