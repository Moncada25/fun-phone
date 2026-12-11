package com.bookverse.contacts.ui.screens.history

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

internal fun historyEpochDay(timestamp: Long, zone: ZoneId): Long =
    Instant.ofEpochMilli(timestamp).atZone(zone).toLocalDate().toEpochDay()

internal fun historyDayLabel(
    epochDay: Long,
    todayEpochDay: Long,
    todayLabel: String,
    yesterdayLabel: String,
    formatter: DateTimeFormatter,
): String = when (epochDay) {
    todayEpochDay -> todayLabel
    todayEpochDay - 1 -> yesterdayLabel
    else -> LocalDate.ofEpochDay(epochDay).format(formatter)
}
