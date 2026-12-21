package com.bookverse.contacts.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.bookverse.contacts.core.ui.R
import com.bookverse.contacts.domain.call.CallNotePolicy

const val CALL_NOTE_FIELD_TAG = "call_note_field"

@Composable
fun CallNoteSheet(
    initialText: String?,
    subtitle: String?,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var text by rememberSaveable { mutableStateOf(initialText.orEmpty()) }
    ButtonSheetScaffold(
        title = stringResource(R.string.call_note_title),
        subtitle = subtitle,
        onDismiss = onDismiss,
    ) {
        TextField(
            value = text,
            onValueChange = { text = it.take(CallNotePolicy.MAX_LENGTH) },
            label = stringResource(R.string.call_note_hint),
            modifier = Modifier.fillMaxWidth().testTag(CALL_NOTE_FIELD_TAG),
            imeAction = ImeAction.Default,
            singleLine = false,
            minLines = 3,
            maxLines = 8,
        )
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
        ) {
            if (!initialText.isNullOrBlank()) {
                AppButton(
                    text = stringResource(R.string.delete),
                    onClick = { onSave("") },
                    variant = AppButtonVariant.Destructive,
                )
            }
            AppButton(
                text = stringResource(R.string.save),
                onClick = { onSave(text) },
                enabled = text.isNotBlank() || !initialText.isNullOrBlank(),
            )
        }
    }
}
