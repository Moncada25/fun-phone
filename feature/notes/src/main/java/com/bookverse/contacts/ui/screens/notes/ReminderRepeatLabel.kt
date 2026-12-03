package com.bookverse.contacts.ui.screens.notes

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.bookverse.contacts.data.notes.ReminderData
import com.bookverse.contacts.data.notes.ReminderRepeat
import com.bookverse.contacts.data.notes.effectiveRepeat
import com.bookverse.contacts.data.notes.effectiveRepeatEvery
import com.bookverse.contacts.feature.notes.R

@Composable
internal fun reminderRepeatLabel(mode: ReminderRepeat, every: Int = 1): String = when {
    mode == ReminderRepeat.NONE -> stringResource(R.string.reminder_repeat_none)
    every > 1 -> pluralStringResource(
        when (mode) {
            ReminderRepeat.WEEKLY -> R.plurals.reminder_repeat_every_weeks
            ReminderRepeat.MONTHLY -> R.plurals.reminder_repeat_every_months
            else -> R.plurals.reminder_repeat_every_days
        },
        every,
        every,
    )
    else -> stringResource(
        when (mode) {
            ReminderRepeat.WEEKLY -> R.string.reminder_repeat_weekly
            ReminderRepeat.MONTHLY -> R.string.reminder_repeat_monthly
            else -> R.string.reminder_repeat_daily
        }
    )
}

@Composable
internal fun reminderRepeatLabel(reminder: ReminderData): String =
    reminderRepeatLabel(reminder.effectiveRepeat, reminder.effectiveRepeatEvery)

@Composable
internal fun reminderRepeatUnitLabel(mode: ReminderRepeat): String = stringResource(
    when (mode) {
        ReminderRepeat.WEEKLY -> R.string.reminder_repeat_unit_weeks
        ReminderRepeat.MONTHLY -> R.string.reminder_repeat_unit_months
        else -> R.string.reminder_repeat_unit_days
    }
)
