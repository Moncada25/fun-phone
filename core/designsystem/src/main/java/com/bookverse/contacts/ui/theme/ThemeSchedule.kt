package com.bookverse.contacts.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import java.time.LocalTime
import kotlinx.coroutines.delay

@Immutable
data class ThemeSchedule(
    val darkStartMinutes: Int = DEFAULT_DARK_START_MINUTES,
    val darkEndMinutes: Int = DEFAULT_DARK_END_MINUTES,
) {
    companion object {
        const val MINUTES_PER_DAY = 24 * 60
        const val DEFAULT_DARK_START_MINUTES = 19 * 60
        const val DEFAULT_DARK_END_MINUTES = 7 * 60

        fun of(darkStartMinutes: Int?, darkEndMinutes: Int?): ThemeSchedule = ThemeSchedule(
            darkStartMinutes = darkStartMinutes.validMinutesOr(DEFAULT_DARK_START_MINUTES),
            darkEndMinutes = darkEndMinutes.validMinutesOr(DEFAULT_DARK_END_MINUTES),
        )

        private fun Int?.validMinutesOr(fallback: Int): Int =
            this?.takeIf { it in 0 until MINUTES_PER_DAY } ?: fallback
    }
}

object ThemeSchedulePolicy {
    fun isDark(nowMinutes: Int, schedule: ThemeSchedule): Boolean {
        val now = Math.floorMod(nowMinutes, ThemeSchedule.MINUTES_PER_DAY)
        val start = schedule.darkStartMinutes
        val end = schedule.darkEndMinutes
        return when {
            start == end -> true
            start < end -> now in start until end
            else -> now >= start || now < end
        }
    }
}

@Composable
fun isDarkTheme(
    themeMode: ThemeMode,
    schedule: ThemeSchedule = ThemeSchedule(),
): Boolean = when (themeMode) {
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
    ThemeMode.SCHEDULED -> ThemeSchedulePolicy.isDark(rememberMinuteOfDay(), schedule)
}

@Composable
private fun rememberMinuteOfDay(): Int {
    var minuteOfDay by remember { mutableIntStateOf(currentMinuteOfDay()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(MINUTE_REFRESH_MILLIS)
            minuteOfDay = currentMinuteOfDay()
        }
    }
    return minuteOfDay
}

private fun currentMinuteOfDay(): Int = LocalTime.now().let { it.hour * 60 + it.minute }

private const val MINUTE_REFRESH_MILLIS = 15_000L
