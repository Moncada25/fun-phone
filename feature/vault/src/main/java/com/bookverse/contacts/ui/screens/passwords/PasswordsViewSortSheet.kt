package com.bookverse.contacts.ui.screens.passwords

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.bookverse.contacts.data.model.PasswordsSortOrder
import com.bookverse.contacts.data.model.PasswordsViewMode
import com.bookverse.contacts.feature.vault.R
import com.bookverse.contacts.ui.components.ButtonSheetScaffold
import com.bookverse.contacts.ui.components.IconSegment
import com.bookverse.contacts.ui.components.IconSegmentedRow
import com.bookverse.contacts.ui.screens.settings.SettingsChoiceRow

@Composable
internal fun PasswordsViewSortSheet(
    viewMode: PasswordsViewMode,
    sortOrder: PasswordsSortOrder,
    onViewModeChange: (PasswordsViewMode) -> Unit,
    onSortOrderChange: (PasswordsSortOrder) -> Unit,
    onDismiss: () -> Unit,
) {
    ButtonSheetScaffold(
        title = stringResource(R.string.passwords_view_sort_title),
        onDismiss = onDismiss,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            PasswordsSheetSectionLabel(stringResource(R.string.passwords_view_section))
            IconSegmentedRow(
                segments = listOf(
                    IconSegment(stringResource(R.string.passwords_view_list), Icons.AutoMirrored.Filled.ViewList),
                    IconSegment(stringResource(R.string.passwords_view_grid), Icons.Default.GridView),
                ),
                selectedIndex = PasswordsViewMode.entries.indexOf(viewMode),
                onSelected = { index -> onViewModeChange(PasswordsViewMode.entries[index]) },
            )
            PasswordsSheetSectionLabel(
                text = stringResource(R.string.passwords_sort_section),
                modifier = Modifier.padding(top = 8.dp),
            )
            PasswordsSortOrder.entries.forEach { order ->
                SettingsChoiceRow(
                    label = stringResource(order.labelRes),
                    selected = order == sortOrder,
                    onClick = { onSortOrderChange(order) },
                )
            }
        }
    }
}

@Composable
private fun PasswordsSheetSectionLabel(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        modifier = modifier.semantics { heading() },
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

private val PasswordsSortOrder.labelRes: Int
    get() = when (this) {
        PasswordsSortOrder.MODIFIED -> R.string.passwords_sort_modified
        PasswordsSortOrder.CREATED -> R.string.passwords_sort_created
        PasswordsSortOrder.NAME -> R.string.passwords_sort_name
    }
