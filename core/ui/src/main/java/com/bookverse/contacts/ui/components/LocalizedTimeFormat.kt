package com.bookverse.contacts.ui.components

import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.bookverse.contacts.settings.LocaleController
import java.text.SimpleDateFormat
import java.util.Locale

private const val TIME_SKELETON_24_HOUR = "Hm"
private const val TIME_SKELETON_12_HOUR = "hm"

fun localizedTimeFormat(locale: Locale, is24Hour: Boolean): SimpleDateFormat {
    val skeleton = if (is24Hour) TIME_SKELETON_24_HOUR else TIME_SKELETON_12_HOUR
    return SimpleDateFormat(DateFormat.getBestDateTimePattern(locale, skeleton), locale)
}

fun localizedDateFormat(locale: Locale, skeleton: String): SimpleDateFormat =
    SimpleDateFormat(DateFormat.getBestDateTimePattern(locale, skeleton), locale)

const val DATE_SKELETON_MONTH_DAY = "MMMMd"
const val DATE_SKELETON_WEEKDAY_DATE = "yMMMEd"
const val DATE_SKELETON_NUMERIC_DATE = "yMd"

@Composable
fun rememberLocalizedTimeFormat(): SimpleDateFormat {
    val context = LocalContext.current
    val locale = LocaleController.effectiveLocale(context)
    val is24Hour = DateFormat.is24HourFormat(context)
    return remember(locale, is24Hour) { localizedTimeFormat(locale, is24Hour) }
}
