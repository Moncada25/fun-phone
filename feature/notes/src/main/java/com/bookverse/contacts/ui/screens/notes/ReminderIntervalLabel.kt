package com.bookverse.contacts.ui.screens.notes

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.bookverse.contacts.feature.notes.R

internal data class ReminderIntervalParts(val amount: Int, val inMinutes: Boolean)

internal fun reminderIntervalParts(intervalSeconds: Int): ReminderIntervalParts =
    if (intervalSeconds >= 60 && intervalSeconds % 60 == 0) {
        ReminderIntervalParts(intervalSeconds / 60, inMinutes = true)
    } else {
        ReminderIntervalParts(intervalSeconds, inMinutes = false)
    }

@Composable
internal fun reminderIntervalLabel(intervalSeconds: Int): String {
    val parts = reminderIntervalParts(intervalSeconds)
    return stringResource(
        if (parts.inMinutes) R.string.reminder_interval_minutes else R.string.reminder_interval_seconds,
        parts.amount,
    )
}
