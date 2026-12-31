package com.bookverse.contacts.ui.screens.settings

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bookverse.contacts.data.backup.AppBackupManager
import com.bookverse.contacts.data.backup.AppBackupSummary
import com.bookverse.contacts.domain.backup.BackupArchive
import com.bookverse.contacts.domain.backup.BackupFormatException
import com.bookverse.contacts.domain.backup.BackupPassphraseException
import com.bookverse.contacts.feature.settings.R
import com.bookverse.contacts.ui.auth.PasswordAuthState
import com.bookverse.contacts.ui.components.AppButton
import com.bookverse.contacts.ui.components.AppButtonVariant
import com.bookverse.contacts.ui.components.ButtonSheetScaffold
import com.bookverse.contacts.ui.components.LoaderDialog
import com.bookverse.contacts.ui.components.MessageDialog
import com.bookverse.contacts.ui.components.PassphraseDialog
import com.bookverse.contacts.ui.viewmodel.AppSettingsViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.time.LocalDate

private enum class BackupStep { IDLE, EXPORT_PASSPHRASE, RESTORE_PASSPHRASE, WORKING }

@Composable
internal fun ProtectionBackupHost(
    visible: Boolean,
    onDismiss: () -> Unit,
    appSettingsViewModel: AppSettingsViewModel,
    passwordAuthState: PasswordAuthState,
    manager: AppBackupManager,
) {
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()
    val vaultEnabled by appSettingsViewModel.passwordManagerEnabled.collectAsStateWithLifecycle()
    val vaultAuthMethod by appSettingsViewModel.passwordAuthMethod.collectAsStateWithLifecycle()
    var step by remember { mutableStateOf(BackupStep.IDLE) }
    var pendingPassphrase by remember { mutableStateOf<CharArray?>(null) }
    var pendingRestoreUri by remember { mutableStateOf<Uri?>(null) }
    var failure by remember { mutableStateOf<String?>(null) }
    var resultSummary by remember { mutableStateOf<Pair<Boolean, AppBackupSummary>?>(null) }

    fun failureMessage(error: Exception, restoring: Boolean): String = resources.getString(
        when {
            error is BackupPassphraseException -> R.string.full_backup_wrong_passphrase
            error is BackupFormatException -> R.string.full_backup_not_a_backup
            restoring -> R.string.full_backup_restore_failed
            else -> R.string.full_backup_export_failed
        },
    )

    fun withVaultAccess(action: () -> Unit) {
        if (vaultAuthMethod != null) {
            passwordAuthState.handleProtectedAction(true, vaultAuthMethod, action)
        } else {
            action()
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument(BackupArchive.MIME_TYPE),
    ) { uri ->
        val passphrase = pendingPassphrase
        pendingPassphrase = null
        if (uri == null || passphrase == null) {
            passphrase?.fill('\u0000')
            step = BackupStep.IDLE
            return@rememberLauncherForActivityResult
        }
        step = BackupStep.WORKING
        scope.launch {
            try {
                resultSummary = false to manager.export(uri, passphrase, includeVault = vaultEnabled)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                failure = failureMessage(error, restoring = false)
            } finally {
                passphrase.fill('\u0000')
                step = BackupStep.IDLE
            }
        }
    }
    val restoreLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            pendingRestoreUri = uri
            withVaultAccess { step = BackupStep.RESTORE_PASSPHRASE }
        }
    }

    if (visible) {
        ButtonSheetScaffold(
            title = stringResource(R.string.full_backup_title),
            onDismiss = onDismiss,
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        stringResource(R.string.full_backup_description),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    AppButton(
                        text = stringResource(R.string.full_backup_create),
                        onClick = { withVaultAccess { step = BackupStep.EXPORT_PASSPHRASE } },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = step == BackupStep.IDLE,
                    )
                    AppButton(
                        text = stringResource(R.string.full_backup_restore),
                        onClick = { restoreLauncher.launch(arrayOf("*/*")) },
                        modifier = Modifier.fillMaxWidth(),
                        variant = AppButtonVariant.Secondary,
                        enabled = step == BackupStep.IDLE,
                    )
                }
            }
        }
    }

    when (step) {
        BackupStep.EXPORT_PASSPHRASE -> PassphraseDialog(
            title = stringResource(R.string.full_backup_passphrase_new_title),
            message = stringResource(R.string.full_backup_passphrase_new_message),
            confirm = true,
            onDismiss = { step = BackupStep.IDLE },
            onSubmit = { passphrase ->
                pendingPassphrase = passphrase
                step = BackupStep.WORKING
                exportLauncher.launch("funphone-${LocalDate.now()}.${BackupArchive.FILE_EXTENSION}")
            },
        )
        BackupStep.RESTORE_PASSPHRASE -> PassphraseDialog(
            title = stringResource(R.string.full_backup_passphrase_enter_title),
            message = stringResource(R.string.full_backup_restore_message),
            confirm = false,
            onDismiss = {
                pendingRestoreUri = null
                step = BackupStep.IDLE
            },
            onSubmit = { passphrase ->
                val uri = pendingRestoreUri
                pendingRestoreUri = null
                if (uri == null) {
                    step = BackupStep.IDLE
                    return@PassphraseDialog
                }
                step = BackupStep.WORKING
                scope.launch {
                    try {
                        resultSummary = true to manager.restore(uri, passphrase, restoreVault = vaultEnabled)
                    } catch (error: CancellationException) {
                        throw error
                    } catch (error: Exception) {
                        failure = failureMessage(error, restoring = true)
                    } finally {
                        passphrase.fill('\u0000')
                        step = BackupStep.IDLE
                    }
                }
            },
        )
        BackupStep.WORKING -> if (pendingPassphrase == null) {
            LoaderDialog(message = stringResource(R.string.full_backup_working))
        }
        BackupStep.IDLE -> Unit
    }

    failure?.let { message ->
        MessageDialog(
            title = message,
            onButtonClick = { failure = null },
            onDismiss = { failure = null },
        )
    }

    resultSummary?.let { (restored, summary) ->
        MessageDialog(
            title = stringResource(
                if (restored) R.string.full_backup_restore_done_title else R.string.full_backup_export_done_title,
            ),
            message = listOfNotNull(
                stringResource(
                    R.string.full_backup_summary,
                    summary.contacts,
                    summary.passwords,
                    summary.notes,
                    summary.reminders + summary.recordings,
                    summary.transactions,
                    summary.qrCodes,
                ),
                when {
                    summary.vaultSkipped -> stringResource(R.string.full_backup_vault_skipped)
                    !summary.includesVault && restored -> stringResource(R.string.full_backup_no_passwords)
                    !summary.includesVault -> stringResource(R.string.full_backup_without_vault)
                    else -> null
                },
                if (summary.contactsSkipped) stringResource(R.string.full_backup_contacts_skipped) else null,
            ).joinToString(separator = "\n\n"),
            onButtonClick = { resultSummary = null },
            onDismiss = { resultSummary = null },
        )
    }
}
