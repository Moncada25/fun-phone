package com.bookverse.contacts.domain.call

import androidx.compose.runtime.Immutable
import java.time.DayOfWeek
import java.time.ZonedDateTime

@Immutable
data class ScreeningWindow(
    val days: Set<DayOfWeek> = DayOfWeek.entries.toSet(),
    val startMinute: Int = DEFAULT_START_MINUTE,
    val endMinute: Int = DEFAULT_END_MINUTE,
) {
    val endsNextDay: Boolean get() = endMinute <= startMinute

    companion object {
        const val DEFAULT_START_MINUTE = 22 * 60
        const val DEFAULT_END_MINUTE = 7 * 60
    }
}

@Immutable
data class CallScreeningSchedule(
    val enabled: Boolean = false,
    val windows: List<ScreeningWindow> = emptyList(),
)

object CallScreeningSchedulePolicy {
    const val MAX_WINDOWS = 4
    private const val MINUTES_PER_DAY = 24 * 60

    fun isActive(schedule: CallScreeningSchedule, at: ZonedDateTime): Boolean {
        if (!schedule.enabled || schedule.windows.isEmpty()) return true
        val minute = at.hour * 60 + at.minute
        return schedule.windows.any { it.contains(at.dayOfWeek, minute) }
    }

    fun encode(schedule: CallScreeningSchedule): String = schedule.windows
        .filter { it.days.isNotEmpty() }
        .take(MAX_WINDOWS)
        .joinToString(";") { window ->
            val days = DayOfWeek.entries.joinToString("") { if (it in window.days) "1" else "0" }
            "$days,${window.startMinute},${window.endMinute}"
        }

    fun decodeWindows(stored: String?): List<ScreeningWindow> =
        stored.orEmpty().split(';').mapNotNull(::decodeWindow).take(MAX_WINDOWS)

    private fun decodeWindow(stored: String): ScreeningWindow? {
        val parts = stored.split(',')
        if (parts.size != 3 || parts[0].length != DayOfWeek.entries.size) return null
        val days = DayOfWeek.entries.filterIndexed { index, _ -> parts[0][index] == '1' }.toSet()
        val start = parts[1].toIntOrNull()?.takeIf { it in 0 until MINUTES_PER_DAY } ?: return null
        val end = parts[2].toIntOrNull()?.takeIf { it in 0 until MINUTES_PER_DAY } ?: return null
        return if (days.isEmpty()) null else ScreeningWindow(days, start, end)
    }

    private fun ScreeningWindow.contains(day: DayOfWeek, minute: Int): Boolean = if (endsNextDay) {
        (day in days && minute >= startMinute) || (day.minus(1) in days && minute < endMinute)
    } else {
        day in days && minute in startMinute until endMinute
    }
}
