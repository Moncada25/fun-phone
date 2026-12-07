package com.bookverse.contacts.ui.components

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import com.bookverse.contacts.core.ui.R
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimePickerDialog(
    selectedDate: Long,
    onTimeSelected: (Long) -> Unit,
    onDismiss: () -> Unit,
    title: String = stringResource(R.string.select_time)
) {
    val accentColor = MaterialTheme.colorScheme.primary
    val backgroundColor = MaterialTheme.colorScheme.surface
    val textColor = MaterialTheme.colorScheme.onSurface

    val currentCalendar = Calendar.getInstance().apply { timeInMillis = selectedDate }
    val timePickerState = rememberTimePickerState(
        initialHour = currentCalendar.get(Calendar.HOUR_OF_DAY),
        initialMinute = currentCalendar.get(Calendar.MINUTE),
        is24Hour = false
    )

    AppDialogSurface(
        onDismissRequest = onDismiss,
        title = title,
        scrollable = false,
        actions = {
            AppButton(
                text = stringResource(R.string.cancel),
                onClick = onDismiss,
                modifier = Modifier.weight(1f),
                variant = AppButtonVariant.Text,
            )
            AppButton(
                text = stringResource(R.string.confirm),
                onClick = {
                    val calendar = Calendar.getInstance().apply {
                        timeInMillis = selectedDate
                        set(Calendar.HOUR_OF_DAY, timePickerState.hour)
                        set(Calendar.MINUTE, timePickerState.minute)
                        set(Calendar.SECOND, 0)
                        set(Calendar.MILLISECOND, 0)
                    }
                    onTimeSelected(calendar.timeInMillis)
                    onDismiss()
                },
                modifier = Modifier.weight(1f),
            )
        },
    ) {
        TimePicker(
            state = timePickerState,
            modifier = Modifier.align(Alignment.CenterHorizontally),
            colors = TimePickerDefaults.colors(
                clockDialColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                selectorColor = accentColor,
                containerColor = backgroundColor,
                periodSelectorBorderColor = accentColor,
                clockDialSelectedContentColor = MaterialTheme.colorScheme.onPrimary,
                clockDialUnselectedContentColor = textColor,
                periodSelectorSelectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                periodSelectorUnselectedContainerColor = Color.Transparent,
                periodSelectorSelectedContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                periodSelectorUnselectedContentColor = textColor,
                timeSelectorSelectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                timeSelectorUnselectedContainerColor = Color.Transparent,
                timeSelectorSelectedContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                timeSelectorUnselectedContentColor = textColor
            )
        )
    }
}
