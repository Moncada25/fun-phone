package com.bookverse.contacts.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.bookverse.contacts.settings.LocaleController
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

fun localizedDateTimeFormatter(locale: Locale): DateTimeFormatter =
    DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT).withLocale(locale)

fun DateTimeFormatter.formatEpochMillis(
    epochMillis: Long,
    zone: ZoneId = ZoneId.systemDefault(),
): String = format(Instant.ofEpochMilli(epochMillis).atZone(zone))

@Composable
fun rememberLocalizedDateTimeFormatter(): DateTimeFormatter {
    val locale = LocaleController.effectiveLocale(LocalContext.current)
    return remember(locale) { localizedDateTimeFormatter(locale) }
}

fun timestampFooterLines(
    createdLabel: String,
    createdText: String,
    updatedLabel: String,
    updatedText: String,
): List<String> = buildList {
    add("$createdLabel: $createdText")
    if (updatedText != createdText) add("$updatedLabel: $updatedText")
}
