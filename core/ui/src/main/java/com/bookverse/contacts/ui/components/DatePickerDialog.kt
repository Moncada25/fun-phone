package com.bookverse.contacts.ui.components

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.bookverse.contacts.core.ui.R
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DatePickerDialog(
    selectedDate: Long,
    onDateSelected: (Long) -> Unit,
    onDismiss: () -> Unit,
    title: String = stringResource(R.string.select_date),
    maxSelectableDate: Long? = null,
) {
    val accentColor = MaterialTheme.colorScheme.primary
    val backgroundColor = MaterialTheme.colorScheme.surface
    val textColor = MaterialTheme.colorScheme.onSurface

    val selectableDates = remember(maxSelectableDate) {
        object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                return maxSelectableDate == null || utcTimeMillis <= maxSelectableDate
            }

            override fun isSelectableYear(year: Int): Boolean {
                return maxSelectableDate == null || year <= Calendar.getInstance().apply {
                    timeInMillis = maxSelectableDate
                }.get(Calendar.YEAR)
            }
        }
    }

    val datePickerState = rememberDatePickerState(
        initialSelectedDateMillis = selectedDate,
        selectableDates = selectableDates,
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
                    datePickerState.selectedDateMillis?.let { newDateMillis ->
                        val calendar = Calendar.getInstance().apply {
                            timeInMillis = selectedDate
                            val newCalendar = Calendar.getInstance().apply {
                                timeInMillis = newDateMillis
                                add(Calendar.HOUR_OF_DAY, 12)
                            }
                            set(Calendar.YEAR, newCalendar.get(Calendar.YEAR))
                            set(Calendar.MONTH, newCalendar.get(Calendar.MONTH))
                            set(
                                Calendar.DAY_OF_MONTH,
                                newCalendar.get(Calendar.DAY_OF_MONTH)
                            )
                        }
                        onDateSelected(calendar.timeInMillis)
                    }
                    onDismiss()
                },
                modifier = Modifier.weight(1f),
            )
        },
    ) {
        FullWidthDatePickerContent {
            DatePicker(
                title = null,
                state = datePickerState,
                colors = DatePickerDefaults.colors(
                    selectedDayContentColor = MaterialTheme.colorScheme.onPrimary,
                    todayDateBorderColor = accentColor,
                    todayContentColor = textColor,
                    selectedYearContainerColor = accentColor,
                    selectedDayContainerColor = accentColor,
                    containerColor = backgroundColor,
                    dateTextFieldColors = TextFieldDefaults.colors(
                        focusedIndicatorColor = accentColor,
                        unfocusedIndicatorColor = textColor,
                        focusedLabelColor = accentColor,
                        unfocusedLabelColor = textColor,
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent
                    )
                )
            )
        }
    }
}

@Composable
private fun FullWidthDatePickerContent(content: @Composable () -> Unit) {
    BoxWithConstraints(
        modifier = Modifier.layout { measurable, constraints ->
            val extra = AppDialogDefaults.ContentPadding.roundToPx()
            val width = constraints.maxWidth + extra * 2
            val placeable = measurable.measure(
                constraints.copy(minWidth = width, maxWidth = width),
            )
            layout(constraints.maxWidth, placeable.height) {
                placeable.place(-extra, 0)
            }
        },
    ) {
        val cellSize = ((maxWidth - DatePickerHorizontalPadding) / DAYS_IN_WEEK)
            .coerceAtMost(LocalMinimumInteractiveComponentSize.current)
        CompositionLocalProvider(
            LocalMinimumInteractiveComponentSize provides cellSize,
            content = content,
        )
    }
}

private val DatePickerHorizontalPadding = 24.dp
private const val DAYS_IN_WEEK = 7
