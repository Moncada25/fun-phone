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
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DatePickerDialog(
    selectedDate: Long,
    onDateSelected: (Long) -> Unit,
    onDismiss: () -> Unit,
    title: String = stringResource(R.string.select_date),
    maxSelectableDate: LocalDate? = null,
) {
    val accentColor = MaterialTheme.colorScheme.primary
    val backgroundColor = MaterialTheme.colorScheme.surface
    val textColor = MaterialTheme.colorScheme.onSurface

    val zone = remember { ZoneId.systemDefault() }
    val maxSelectableDay = remember(maxSelectableDate) {
        maxSelectableDate?.let(::localDateToPickerMillis)
    }
    val selectableDates = remember(maxSelectableDay) {
        object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                return maxSelectableDay == null || utcTimeMillis <= maxSelectableDay
            }

            override fun isSelectableYear(year: Int): Boolean {
                return maxSelectableDay == null || year <= pickerMillisToLocalDate(maxSelectableDay).year
            }
        }
    }

    val datePickerState = rememberDatePickerState(
        initialSelectedDateMillis = localMillisToPickerMillis(selectedDate, zone),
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
                    datePickerState.selectedDateMillis?.let { pickedMillis ->
                        onDateSelected(applyPickedDate(selectedDate, pickedMillis, zone))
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

internal fun pickerMillisToLocalDate(pickerMillis: Long): LocalDate =
    Instant.ofEpochMilli(pickerMillis).atZone(ZoneOffset.UTC).toLocalDate()

internal fun localMillisToPickerMillis(localMillis: Long, zone: ZoneId): Long =
    localDateToPickerMillis(Instant.ofEpochMilli(localMillis).atZone(zone).toLocalDate())

internal fun localDateToPickerMillis(date: LocalDate): Long =
    date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

internal fun applyPickedDate(originalLocalMillis: Long, pickerMillis: Long, zone: ZoneId): Long {
    val timeOfDay = Instant.ofEpochMilli(originalLocalMillis).atZone(zone).toLocalTime()
    return pickerMillisToLocalDate(pickerMillis).atTime(timeOfDay).atZone(zone).toInstant().toEpochMilli()
}
