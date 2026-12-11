package com.bookverse.contacts.service

import com.bookverse.contacts.data.notes.ReminderData
import com.bookverse.contacts.data.notes.ReminderRepeat
import com.bookverse.contacts.data.notes.ReminderType
import com.bookverse.contacts.data.notes.effectiveRepeat
import com.bookverse.contacts.data.notes.effectiveRepeatEvery
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.temporal.ChronoUnit

internal fun latestReminderOccurrenceAtOrBefore(
    reminderData: ReminderData,
    currentTime: Long,
    zone: ZoneId = ZoneId.systemDefault(),
): Long? {
    if (reminderData.type != ReminderType.SINGLE_EVENT) return null
    val anchorMillis = reminderData.date
    if (anchorMillis > currentTime) return null
    val unit = when (reminderData.effectiveRepeat) {
        ReminderRepeat.NONE -> return anchorMillis
        ReminderRepeat.DAILY -> ChronoUnit.DAYS
        ReminderRepeat.WEEKLY -> ChronoUnit.WEEKS
        ReminderRepeat.MONTHLY -> ChronoUnit.MONTHS
    }
    val every = reminderData.effectiveRepeatEvery.toLong()
    val anchorLocal = Instant.ofEpochMilli(anchorMillis).atZone(zone).toLocalDateTime()
    val currentLocal = Instant.ofEpochMilli(currentTime).atZone(zone).toLocalDateTime()
    var cycle = (unit.between(anchorLocal, currentLocal) / every).coerceAtLeast(0L)
    var adjustments = 0
    while (
        adjustments < MAX_CYCLE_ADJUSTMENTS &&
        cycle > 0L &&
        occurrenceAtCycle(anchorLocal, unit, cycle * every, zone) > currentTime
    ) {
        cycle--
        adjustments++
    }
    while (
        adjustments < MAX_CYCLE_ADJUSTMENTS &&
        occurrenceAtCycle(anchorLocal, unit, (cycle + 1L) * every, zone) <= currentTime
    ) {
        cycle++
        adjustments++
    }
    return occurrenceAtCycle(anchorLocal, unit, cycle * every, zone).takeIf { it <= currentTime }
}

internal fun overdueReminderOccurrence(
    reminderData: ReminderData?,
    isReminder: Boolean,
    isDeleted: Boolean,
    lastReconciledAt: Long?,
    currentTime: Long,
    zone: ZoneId = ZoneId.systemDefault(),
): Long? {
    if (!isReminder || isDeleted || reminderData == null) return null
    if (lastReconciledAt == null || currentTime <= lastReconciledAt) return null
    val occurrence = latestReminderOccurrenceAtOrBefore(reminderData, currentTime, zone) ?: return null
    return occurrence.takeIf { it > lastReconciledAt }
}

private fun occurrenceAtCycle(
    anchorLocal: LocalDateTime,
    unit: ChronoUnit,
    step: Long,
    zone: ZoneId,
): Long = anchorLocal.plus(step, unit).atZone(zone).toInstant().toEpochMilli()

private const val MAX_CYCLE_ADJUSTMENTS = 8
