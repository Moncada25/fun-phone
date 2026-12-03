package com.bookverse.contacts.data.notes

import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.temporal.ChronoUnit

const val REMINDER_REPEAT_EVERY_MAX = 365

val ReminderData.effectiveRepeat: ReminderRepeat
    get() = if (type == ReminderType.SINGLE_EVENT) repeatMode else ReminderRepeat.NONE

val ReminderData.repeats: Boolean
    get() = effectiveRepeat != ReminderRepeat.NONE

val ReminderData.effectiveRepeatEvery: Int
    get() = if (repeats) normalizedRepeatEvery(interval) else 1

fun normalizedRepeatEvery(repeatEvery: Int): Int =
    repeatEvery.coerceIn(1, REMINDER_REPEAT_EVERY_MAX)

fun ReminderData.nextOccurrence(
    afterMillis: Long,
    zone: ZoneId = ZoneId.systemDefault(),
): Long? = nextReminderOccurrence(date, effectiveRepeat, afterMillis, zone, effectiveRepeatEvery)

fun ReminderData.occurrencesBetween(
    startMillis: Long,
    endMillisExclusive: Long,
    zone: ZoneId = ZoneId.systemDefault(),
    limit: Int = MAX_RANGE_OCCURRENCES,
): List<Long> {
    if (endMillisExclusive <= startMillis) return emptyList()
    val occurrences = mutableListOf<Long>()
    var cursor = nextOccurrence(startMillis - 1L, zone)
    while (cursor != null && cursor < endMillisExclusive && occurrences.size < limit) {
        occurrences += cursor
        cursor = nextOccurrence(cursor, zone)
    }
    return occurrences
}

fun nextReminderOccurrence(
    anchorMillis: Long,
    repeatMode: ReminderRepeat,
    afterMillis: Long,
    zone: ZoneId,
    repeatEvery: Int = 1,
): Long? {
    if (anchorMillis > afterMillis) return anchorMillis
    val unit = when (repeatMode) {
        ReminderRepeat.NONE -> return null
        ReminderRepeat.DAILY -> ChronoUnit.DAYS
        ReminderRepeat.WEEKLY -> ChronoUnit.WEEKS
        ReminderRepeat.MONTHLY -> ChronoUnit.MONTHS
    }
    val every = normalizedRepeatEvery(repeatEvery).toLong()
    val anchorLocal = Instant.ofEpochMilli(anchorMillis).atZone(zone).toLocalDateTime()
    val afterLocal = Instant.ofEpochMilli(afterMillis).atZone(zone).toLocalDateTime()
    var cycle = (unit.between(anchorLocal, afterLocal) / every - 1L).coerceAtLeast(1L)
    for (attempt in 0 until MAX_ROLL_FORWARD_STEPS) {
        val candidate = reminderOccurrenceAt(anchorLocal, unit, cycle * every, zone)
        if (candidate > afterMillis) return candidate
        cycle++
    }
    return null
}

private fun reminderOccurrenceAt(
    anchorLocal: LocalDateTime,
    unit: ChronoUnit,
    step: Long,
    zone: ZoneId,
): Long = anchorLocal.plus(step, unit).atZone(zone).toInstant().toEpochMilli()

private const val MAX_ROLL_FORWARD_STEPS = 8
private const val MAX_RANGE_OCCURRENCES = 64
