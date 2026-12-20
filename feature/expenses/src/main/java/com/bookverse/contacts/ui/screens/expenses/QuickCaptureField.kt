package com.bookverse.contacts.ui.screens.expenses

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.bookverse.contacts.feature.expenses.R
import com.bookverse.contacts.ui.components.TextField
import com.bookverse.contacts.ui.utils.rememberHapticClick
import com.composables.icons.lucide.ArrowRight
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Mic
import com.composables.icons.lucide.Square

const val QUICK_CAPTURE_FIELD_TAG = "expense_quick_capture_field"
const val QUICK_CAPTURE_APPLY_TAG = "expense_quick_capture_apply"
const val QUICK_CAPTURE_VOICE_TAG = "expense_quick_capture_voice"

@Composable
internal fun QuickCaptureField(
    value: String,
    onValueChange: (String) -> Unit,
    onApply: () -> Unit,
    amountMissing: Boolean,
    modifier: Modifier = Modifier,
    onVoice: (() -> Unit)? = null,
    listening: Boolean = false,
    partial: String = "",
) {
    TextField(
        value = if (listening && partial.isNotBlank()) partial else value,
        onValueChange = onValueChange,
        label = stringResource(R.string.expense_quick_capture_label),
        placeholder = stringResource(
            if (listening) R.string.expense_quick_capture_listening else R.string.expense_quick_capture_placeholder,
        ),
        supportingText = stringResource(
            if (amountMissing) {
                R.string.expense_quick_capture_no_amount
            } else {
                R.string.expense_quick_capture_hint
            },
        ),
        isError = amountMissing,
        imeAction = ImeAction.Done,
        capitalization = KeyboardCapitalization.Sentences,
        onDone = onApply,
        modifier = modifier.testTag(QUICK_CAPTURE_FIELD_TAG),
        trailingIcon = {
            Row {
                if (onVoice != null) {
                    IconButton(
                        onClick = rememberHapticClick(onVoice),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag(QUICK_CAPTURE_VOICE_TAG),
                    ) {
                        Icon(
                            imageVector = if (listening) Lucide.Square else Lucide.Mic,
                            contentDescription = stringResource(
                                if (listening) R.string.expense_quick_capture_voice_stop else R.string.expense_quick_capture_voice,
                            ),
                            tint = if (listening) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                IconButton(
                    onClick = rememberHapticClick(onApply),
                    enabled = value.isNotBlank() && !listening,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag(QUICK_CAPTURE_APPLY_TAG),
                ) {
                    Icon(
                        imageVector = Lucide.ArrowRight,
                        contentDescription = stringResource(R.string.expense_quick_capture_apply),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
    )
}
