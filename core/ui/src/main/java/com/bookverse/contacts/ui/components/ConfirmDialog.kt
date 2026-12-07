package com.bookverse.contacts.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.bookverse.contacts.core.ui.R

@Composable
fun ConfirmDialog(
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
    title: String,
    message: String,
    confirmButtonLabel: String? = null,
    isDestructive: Boolean = true,
    subtitle: String? = null,
    dismissLabel: String? = null,
) {
    ButtonSheetScaffold(
        title = title,
        subtitle = subtitle,
        onDismiss = onDismiss,
    ) {
        if (message.isNotBlank()) {
            Text(
                text = message,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 20.dp),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        AppActionRow {
            AppButton(
                text = dismissLabel ?: stringResource(R.string.cancel),
                onClick = onDismiss,
                modifier = Modifier.weight(1f),
                variant = AppButtonVariant.Text,
            )
            AppButton(
                text = confirmButtonLabel ?: stringResource(R.string.delete),
                onClick = {
                    onConfirm()
                    onDismiss()
                },
                modifier = Modifier.weight(1f),
                variant = if (isDestructive) AppButtonVariant.Danger else AppButtonVariant.Primary,
                icon = if (isDestructive) Icons.Default.Delete else Icons.Default.Check,
            )
        }
    }
}
