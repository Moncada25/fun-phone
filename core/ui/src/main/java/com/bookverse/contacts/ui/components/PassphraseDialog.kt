package com.bookverse.contacts.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import com.bookverse.contacts.core.ui.R
import com.bookverse.contacts.domain.backup.BackupArchive

@Composable
fun PassphraseDialog(
    title: String,
    message: String,
    confirm: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (CharArray) -> Unit,
) {
    var passphrase by remember { mutableStateOf("") }
    var repeated by remember { mutableStateOf("") }
    val longEnough = passphrase.length >= BackupArchive.MIN_PASSPHRASE_LENGTH
    val matches = !confirm || passphrase == repeated
    AppDialogSurface(
        onDismissRequest = onDismiss,
        title = title,
        subtitle = message,
        properties = AppDialogDefaults.properties(secure = true),
        actions = {
            AppButton(
                text = stringResource(R.string.cancel),
                onClick = onDismiss,
                modifier = Modifier.weight(1f),
                variant = AppButtonVariant.Text,
            )
            AppButton(
                text = stringResource(R.string.action_continue),
                onClick = { onSubmit(passphrase.toCharArray()) },
                modifier = Modifier.weight(1f),
                enabled = longEnough && matches,
            )
        },
    ) {
        TextField(
            value = passphrase,
            onValueChange = { passphrase = it },
            modifier = Modifier.fillMaxWidth(),
            label = stringResource(R.string.full_backup_passphrase_label),
            supportingText = pluralStringResource(
                R.plurals.full_backup_passphrase_min,
                BackupArchive.MIN_PASSPHRASE_LENGTH,
                BackupArchive.MIN_PASSPHRASE_LENGTH,
            ),
            keyboardType = KeyboardType.Password,
            imeAction = if (confirm) ImeAction.Next else ImeAction.Done,
            autoCorrectEnabled = false,
            visualTransformation = PasswordVisualTransformation(),
        )
        if (confirm) {
            TextField(
                value = repeated,
                onValueChange = { repeated = it },
                modifier = Modifier.fillMaxWidth(),
                label = stringResource(R.string.full_backup_passphrase_repeat),
                isError = repeated.isNotEmpty() && !matches,
                keyboardType = KeyboardType.Password,
                autoCorrectEnabled = false,
                visualTransformation = PasswordVisualTransformation(),
            )
        }
    }
}
