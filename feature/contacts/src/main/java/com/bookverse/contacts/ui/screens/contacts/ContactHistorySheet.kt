package com.bookverse.contacts.ui.screens.contacts

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.bookverse.contacts.core.ui.R as CoreUiR
import com.bookverse.contacts.data.model.RecentOperation
import com.bookverse.contacts.data.model.historyKey
import com.bookverse.contacts.domain.call.CallNotePolicy
import com.bookverse.contacts.feature.contacts.R
import com.bookverse.contacts.ui.components.AppActionRow
import com.bookverse.contacts.ui.components.AppButton
import com.bookverse.contacts.ui.components.AppButtonVariant
import com.bookverse.contacts.ui.components.ButtonSheetScaffold
import com.bookverse.contacts.ui.components.HistoryItem
import com.bookverse.contacts.ui.screens.history.CallHistoryUiState
import com.bookverse.contacts.utils.ContactDisplay

@Composable
internal fun ContactHistorySheet(
    contactName: String,
    operations: List<RecentOperation>,
    textColor: Color,
    secondaryTextColor: Color,
    historyState: CallHistoryUiState,
    onEditNote: (RecentOperation) -> Unit,
    onDismiss: () -> Unit,
    onDelete: () -> Unit,
) {
    ButtonSheetScaffold(
        title = pluralStringResource(
            R.plurals.full_history,
            operations.size,
            operations.size,
            ContactDisplay.getFirstName(contactName),
        ),
        onDismiss = onDismiss,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            items(operations, key = { it.historyKey }) { op ->
                HistoryItem(
                    operation = op,
                    textColor = textColor,
                    secondaryTextColor = secondaryTextColor,
                    note = historyState.noteFor(op),
                    onEditNote = { onEditNote(op) }.takeIf { CallNotePolicy.keyFor(op) != null },
                )
            }
        }
        Spacer(modifier = Modifier.height(20.dp))
        AppActionRow {
            AppButton(
                text = stringResource(CoreUiR.string.understood),
                onClick = onDismiss,
                modifier = Modifier.weight(1f),
                variant = AppButtonVariant.Text,
            )
            AppButton(
                text = stringResource(CoreUiR.string.delete),
                onClick = onDelete,
                modifier = Modifier.weight(1f),
                variant = AppButtonVariant.Destructive,
            )
        }
    }
}
