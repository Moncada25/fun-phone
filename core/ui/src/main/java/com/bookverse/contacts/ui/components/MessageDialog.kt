package com.bookverse.contacts.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.bookverse.contacts.core.ui.R

@Composable
fun MessageDialog(
    title: String,
    message: String = "",
    buttonText: String = stringResource(R.string.understood),
    onButtonClick: () -> Unit = {},
    secondaryButtonText: String? = null,
    onSecondaryButtonClick: () -> Unit = {},
    onDismiss: () -> Unit = {},
) {
    AppDialogSurface(
        onDismissRequest = onDismiss,
        title = title,
        properties = AppDialogDefaults.properties(dismissOnClickOutside = false),
        actions = {
            if (secondaryButtonText != null) {
                AppButton(
                    text = secondaryButtonText,
                    onClick = onSecondaryButtonClick,
                    modifier = Modifier.weight(1f),
                    variant = AppButtonVariant.Text,
                )
            }
            AppButton(
                text = buttonText,
                onClick = onButtonClick,
                modifier = Modifier.weight(1f),
            )
        },
    ) {
        if (message.isNotBlank()) {
            Text(
                text = message,
                modifier = Modifier.fillMaxWidth(),
                style = MaterialTheme.typography.bodyLarge,
            )
        }
    }
}
