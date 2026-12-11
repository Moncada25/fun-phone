package com.bookverse.contacts.utils

import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.bookverse.contacts.settings.LocaleController
import java.text.SimpleDateFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

internal fun noteDateSections(
    timestamps: List<Long>,
    zone: ZoneId,
    label: (LocalDate) -> String,
): List<Pair<String, Int>> {
    val firstIndexByEpochDay = LinkedHashMap<Long, Int>()
    timestamps.forEachIndexed { index, timestamp ->
        val epochDay = Instant.ofEpochMilli(timestamp).atZone(zone).toLocalDate().toEpochDay()
        if (epochDay !in firstIndexByEpochDay) {
            firstIndexByEpochDay[epochDay] = index
        }
    }
    return firstIndexByEpochDay.map { (epochDay, index) ->
        label(LocalDate.ofEpochDay(epochDay)) to index
    }
}

internal fun noteDateTimePattern(locale: Locale, is24Hour: Boolean): String {
    val datePattern = DateFormat.getBestDateTimePattern(locale, "ddMMyyyy")
    val timePattern = DateFormat.getBestDateTimePattern(locale, if (is24Hour) "Hm" else "hm")
    return "$datePattern $timePattern"
}

@Composable
internal fun rememberNoteDateTimeFormatter(): SimpleDateFormat {
    val context = LocalContext.current
    val locale = LocaleController.effectiveLocale(context)
    val is24Hour = DateFormat.is24HourFormat(context)
    return remember(locale, is24Hour) {
        SimpleDateFormat(noteDateTimePattern(locale, is24Hour), locale)
    }
}

@Composable
internal fun rememberNoteSectionDateFormatter(): DateTimeFormatter {
    val locale = LocaleController.effectiveLocale(LocalContext.current)
    return remember(locale) {
        DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale)
    }
}
