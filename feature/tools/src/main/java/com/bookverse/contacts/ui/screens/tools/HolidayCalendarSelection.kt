package com.bookverse.contacts.ui.screens.tools

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.bookverse.contacts.domain.holidays.CalendarSource
import com.bookverse.contacts.ui.components.AppActionRow
import com.bookverse.contacts.ui.components.AppButton
import com.bookverse.contacts.ui.components.AppButtonVariant
import com.bookverse.contacts.ui.components.ButtonSheetScaffold
import com.bookverse.contacts.feature.tools.R
import com.bookverse.contacts.core.ui.R as CoreUiR

@Composable
internal fun CalendarPermissionDialog(
    onDismiss: () -> Unit,
    onContinue: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.holidays_calendar_permission_title)) },
        text = { Text(stringResource(R.string.holidays_calendar_permission_message)) },
        confirmButton = {
            AppButton(
                text = stringResource(CoreUiR.string.action_continue),
                onClick = onContinue,
            )
        },
        dismissButton = {
            AppButton(
                text = stringResource(R.string.action_not_now),
                onClick = onDismiss,
                variant = AppButtonVariant.Text,
            )
        },
    )
}

@Composable
internal fun CalendarSelectorSheet(
    calendars: List<CalendarSource>,
    selectedIds: Set<Long>,
    isLoading: Boolean,
    accentColor: Color,
    onApply: (Set<Long>) -> Unit,
    onDismiss: () -> Unit,
) {
    val uniqueCalendars = remember(calendars) {
        calendars.distinctBy {
            it.visibleIdentity()
        }
    }
    val canonicalSelectedIds = remember(calendars, uniqueCalendars, selectedIds) {
        selectedIds.mapNotNull { selectedId ->
            calendars.firstOrNull { it.id == selectedId }?.let { selectedCalendar ->
                uniqueCalendars.firstOrNull {
                    it.visibleIdentity() == selectedCalendar.visibleIdentity()
                }?.id
            }
        }.toSet()
    }
    var temporarySelection by remember(uniqueCalendars, canonicalSelectedIds) {
        mutableStateOf(canonicalSelectedIds)
    }
    val groupedCalendars = remember(uniqueCalendars) {
        uniqueCalendars.groupBy { it.accountName.ifBlank { it.accountType } }
    }

    ButtonSheetScaffold(
        title = stringResource(R.string.holidays_select_calendars),
        onDismiss = onDismiss,
    ) {
        when {
            isLoading -> Row(
                modifier = Modifier.padding(vertical = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    color = accentColor,
                    strokeWidth = 2.dp,
                )
                Text(stringResource(R.string.holidays_loading_calendars))
            }

            uniqueCalendars.isEmpty() -> Text(
                text = stringResource(R.string.holidays_no_calendars),
                modifier = Modifier.padding(vertical = 24.dp),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            else -> LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                groupedCalendars.forEach { (account, accountCalendars) ->
                    item(key = "account_$account") {
                        Text(
                            text = account.ifBlank { stringResource(CoreUiR.string.local_account) },
                            modifier = Modifier.padding(start = 4.dp, top = 12.dp, bottom = 4.dp),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    items(accountCalendars, key = CalendarSource::id) { calendar ->
                        CalendarChoiceRow(
                            name = calendar.name,
                            checked = calendar.id in temporarySelection,
                            onToggle = { temporarySelection = temporarySelection.toggle(calendar.id) },
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
        AppActionRow {
            AppButton(
                text = stringResource(CoreUiR.string.cancel),
                onClick = onDismiss,
                modifier = Modifier.weight(1f),
                variant = AppButtonVariant.Text,
            )
            AppButton(
                text = stringResource(CoreUiR.string.apply),
                onClick = {
                    onApply(temporarySelection)
                    onDismiss()
                },
                modifier = Modifier.weight(1f),
                enabled = !isLoading,
            )
        }
    }
}

@Composable
private fun CalendarChoiceRow(
    name: String,
    checked: Boolean,
    onToggle: () -> Unit,
) {
    val containerColor = if (checked) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surface
    }
    val contentColor = if (checked) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(
                value = checked,
                role = Role.Checkbox,
                onValueChange = { onToggle() },
            ),
        shape = RoundedCornerShape(16.dp),
        color = containerColor,
        contentColor = contentColor,
    ) {
        Row(
            modifier = Modifier
                .heightIn(min = 52.dp)
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(
                checked = checked,
                onCheckedChange = null,
                modifier = Modifier.padding(horizontal = 8.dp),
            )
            Text(
                text = name,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = if (checked) FontWeight.SemiBold else FontWeight.Medium,
            )
        }
    }
}

private fun Set<Long>.toggle(id: Long): Set<Long> = if (id in this) this - id else this + id

private fun CalendarSource.visibleIdentity(): Triple<String, String, String> =
    Triple(name.trim(), accountName.trim(), accountType.trim())
