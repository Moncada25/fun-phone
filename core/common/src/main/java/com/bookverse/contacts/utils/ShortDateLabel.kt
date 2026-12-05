package com.bookverse.contacts.utils

import java.text.DateFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

fun shortDateLabel(
    timestamp: Long,
    now: Long,
    locale: Locale,
    zone: TimeZone = TimeZone.getDefault(),
): String {
    val then = Calendar.getInstance(zone).apply { timeInMillis = timestamp }
    val today = Calendar.getInstance(zone).apply { timeInMillis = now }
    val sameYear = then.get(Calendar.YEAR) == today.get(Calendar.YEAR)
    val sameDay = sameYear && then.get(Calendar.DAY_OF_YEAR) == today.get(Calendar.DAY_OF_YEAR)
    val formatter = when {
        sameDay -> DateFormat.getTimeInstance(DateFormat.SHORT, locale)
        sameYear -> SimpleDateFormat("d MMM", locale)
        else -> SimpleDateFormat("d MMM yyyy", locale)
    }
    formatter.timeZone = zone
    return formatter.format(Date(timestamp))
}
