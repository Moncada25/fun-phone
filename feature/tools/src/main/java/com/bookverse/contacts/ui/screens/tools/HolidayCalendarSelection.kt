package com.bookverse.contacts.ui.screens.tools

import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.bookverse.contacts.domain.holidays.CalendarSource
import com.bookverse.contacts.ui.components.AppActionRow
import com.bookverse.contacts.ui.components.AppButton
import com.bookverse.contacts.ui.components.AppCardDefaults
import com.bookverse.contacts.ui.components.PermissionRationaleSheet
import com.bookverse.contacts.ui.components.AppButtonVariant
import com.bookverse.contacts.ui.components.ButtonSheetScaffold
import com.bookverse.contacts.ui.components.EmptyState
import com.bookverse.contacts.ui.components.ListRow
import com.bookverse.contacts.ui.components.LoadingState
import com.bookverse.contacts.ui.components.SectionHeader
import com.bookverse.contacts.ui.components.StateViewSize
import com.bookverse.contacts.feature.tools.R
import com.bookverse.contacts.core.ui.R as CoreUiR

@Composable
internal fun CalendarPermissionDialog(
    onDismiss: () -> Unit,
    onContinue: () -> Unit,
) {
    PermissionRationaleSheet(
        title = stringResource(R.string.holidays_calendar_permission_title),
        message = stringResource(R.string.holidays_calendar_permission_message),
        icon = Icons.Default.CalendarMonth,
        grantLabel = stringResource(CoreUiR.string.action_continue),
        dismissLabel = stringResource(R.string.action_not_now),
        onGrant = onContinue,
        onDismiss = onDismiss,
    )
}

@Composable
internal fun CalendarSelectorSheet(
    calendars: List<CalendarSource>,
    selectedIds: Set<Long>,
    isLoading: Boolean,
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
            isLoading -> LoadingState(
                message = stringResource(R.string.holidays_loading_calendars),
                size = StateViewSize.Inline,
            )

            uniqueCalendars.isEmpty() -> EmptyState(
                title = stringResource(R.string.holidays_no_calendars),
                size = StateViewSize.Inline,
            )

            else -> LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                groupedCalendars.forEach { (account, accountCalendars) ->
                    item(key = "account_$account") {
                        SectionHeader(text = account.ifBlank { stringResource(CoreUiR.string.local_account) })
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
        modifier = Modifier.fillMaxWidth(),
        shape = AppCardDefaults.InnerShape,
        color = containerColor,
        contentColor = contentColor,
    ) {
        ListRow(
            title = name,
            modifier = Modifier.toggleable(
                value = checked,
                role = Role.Checkbox,
                onValueChange = { onToggle() },
            ),
            trailing = {
                Checkbox(
                    checked = checked,
                    onCheckedChange = null,
                )
            },
        )
    }
}

private fun Set<Long>.toggle(id: Long): Set<Long> = if (id in this) this - id else this + id

private fun CalendarSource.visibleIdentity(): Triple<String, String, String> =
    Triple(name.trim(), accountName.trim(), accountType.trim())
