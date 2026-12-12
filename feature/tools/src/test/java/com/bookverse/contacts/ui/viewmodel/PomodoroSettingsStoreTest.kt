package com.bookverse.contacts.ui.viewmodel

import org.junit.Assert.assertEquals
import org.junit.Test

class PomodoroSettingsStoreTest {
    @Test
    fun missingValuesFallBackToDefaults() {
        assertEquals(PomodoroSettings(), pomodoroSettingsFromStored(null, null, null, null))
    }

    @Test
    fun storedValuesInsideTheirRangesAreKept() {
        assertEquals(
            PomodoroSettings(
                workMinutes = 50,
                breakMinutes = 10,
                longBreakMinutes = 30,
                sessionsUntilLongBreak = 6,
            ),
            pomodoroSettingsFromStored(50, 10, 30, 6),
        )
    }

    @Test
    fun rangeBoundsAreAccepted() {
        assertEquals(PomodoroSettings(1, 1, 1, 2), pomodoroSettingsFromStored(1, 1, 1, 2))
        assertEquals(PomodoroSettings(90, 30, 60, 10), pomodoroSettingsFromStored(90, 30, 60, 10))
    }

    @Test
    fun valuesBelowTheirRangeFallBackToTheFieldDefault() {
        assertEquals(PomodoroSettings(), pomodoroSettingsFromStored(0, 0, -5, 1))
    }

    @Test
    fun valuesAboveTheirRangeFallBackToTheFieldDefault() {
        assertEquals(PomodoroSettings(), pomodoroSettingsFromStored(91, 31, 61, 11))
    }

    @Test
    fun eachFieldFallsBackIndependently() {
        assertEquals(
            PomodoroSettings(
                workMinutes = 45,
                breakMinutes = 5,
                longBreakMinutes = 20,
                sessionsUntilLongBreak = 4,
            ),
            pomodoroSettingsFromStored(45, 99, 20, null),
        )
    }
}
