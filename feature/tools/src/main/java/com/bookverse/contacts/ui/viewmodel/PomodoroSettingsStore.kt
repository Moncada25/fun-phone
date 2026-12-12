package com.bookverse.contacts.ui.viewmodel

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import kotlinx.coroutines.flow.first

val POMODORO_WORK_MINUTES_RANGE = 1..90
val POMODORO_BREAK_MINUTES_RANGE = 1..30
val POMODORO_LONG_BREAK_MINUTES_RANGE = 1..60
val POMODORO_SESSIONS_UNTIL_LONG_BREAK_RANGE = 2..10

fun pomodoroSettingsFromStored(
    workMinutes: Int?,
    breakMinutes: Int?,
    longBreakMinutes: Int?,
    sessionsUntilLongBreak: Int?,
): PomodoroSettings {
    val defaults = PomodoroSettings()
    return PomodoroSettings(
        workMinutes = workMinutes.inRangeOr(POMODORO_WORK_MINUTES_RANGE, defaults.workMinutes),
        breakMinutes = breakMinutes.inRangeOr(POMODORO_BREAK_MINUTES_RANGE, defaults.breakMinutes),
        longBreakMinutes = longBreakMinutes.inRangeOr(
            POMODORO_LONG_BREAK_MINUTES_RANGE,
            defaults.longBreakMinutes,
        ),
        sessionsUntilLongBreak = sessionsUntilLongBreak.inRangeOr(
            POMODORO_SESSIONS_UNTIL_LONG_BREAK_RANGE,
            defaults.sessionsUntilLongBreak,
        ),
    )
}

private fun Int?.inRangeOr(range: IntRange, default: Int): Int =
    this?.takeIf { it in range } ?: default

class PomodoroSettingsStore(private val dataStore: DataStore<Preferences>) {
    private val workMinutesKey = intPreferencesKey("pomodoro_work_minutes")
    private val breakMinutesKey = intPreferencesKey("pomodoro_break_minutes")
    private val longBreakMinutesKey = intPreferencesKey("pomodoro_long_break_minutes")
    private val sessionsUntilLongBreakKey = intPreferencesKey("pomodoro_sessions_until_long_break")

    suspend fun load(): PomodoroSettings {
        val prefs = dataStore.data.first()
        return pomodoroSettingsFromStored(
            workMinutes = prefs[workMinutesKey],
            breakMinutes = prefs[breakMinutesKey],
            longBreakMinutes = prefs[longBreakMinutesKey],
            sessionsUntilLongBreak = prefs[sessionsUntilLongBreakKey],
        )
    }

    suspend fun save(settings: PomodoroSettings) {
        dataStore.edit { prefs ->
            prefs[workMinutesKey] = settings.workMinutes
            prefs[breakMinutesKey] = settings.breakMinutes
            prefs[longBreakMinutesKey] = settings.longBreakMinutes
            prefs[sessionsUntilLongBreakKey] = settings.sessionsUntilLongBreak
        }
    }
}
