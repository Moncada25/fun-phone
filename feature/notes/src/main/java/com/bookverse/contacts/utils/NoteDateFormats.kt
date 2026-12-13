package com.bookverse.contacts.utils

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.bookverse.contacts.settings.LocaleController
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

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

@Composable
internal fun rememberNoteSectionDateFormatter(): DateTimeFormatter {
    val locale = LocaleController.effectiveLocale(LocalContext.current)
    return remember(locale) {
        DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale)
    }
}
