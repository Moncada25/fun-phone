package com.bookverse.contacts.ui.screens.notes

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.bookverse.contacts.data.notes.ChecklistItem
import com.bookverse.contacts.feature.notes.R
import com.bookverse.contacts.ui.components.AppActionRow
import com.bookverse.contacts.ui.components.AppButton
import com.bookverse.contacts.ui.components.AppButtonVariant
import com.bookverse.contacts.ui.components.ButtonSheetScaffold
import com.bookverse.contacts.ui.components.TextField

@Composable
internal fun ChecklistItemEditSheet(
    item: ChecklistItem,
    onTextChange: (String) -> Unit,
    onToggleChecked: () -> Unit,
    onCopy: () -> Unit,
    onDismiss: () -> Unit,
) {
    ButtonSheetScaffold(
        title = stringResource(R.string.edit_checklist_item),
        onDismiss = onDismiss,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState()),
        ) {
            TextField(
                value = item.text,
                onValueChange = onTextChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 144.dp, max = 280.dp),
                label = stringResource(R.string.checklist_item_content),
                imeAction = ImeAction.Default,
                singleLine = false,
                minLines = 5,
                maxLines = 10,
                textStyle = MaterialTheme.typography.bodyLarge,
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        AppActionRow {
            AppButton(
                text = stringResource(R.string.checklist_copy_item),
                onClick = onCopy,
                modifier = Modifier.weight(1f),
                variant = AppButtonVariant.Secondary,
                icon = Icons.Default.ContentCopy,
                enabled = item.text.isNotEmpty(),
            )
            AppButton(
                text = stringResource(
                    if (item.isChecked) {
                        R.string.checklist_mark_incomplete
                    } else {
                        R.string.checklist_mark_complete
                    },
                ),
                onClick = onToggleChecked,
                modifier = Modifier.weight(1f),
                icon = if (item.isChecked) {
                    Icons.Outlined.RadioButtonUnchecked
                } else {
                    Icons.Default.CheckCircle
                },
            )
        }
    }
}
