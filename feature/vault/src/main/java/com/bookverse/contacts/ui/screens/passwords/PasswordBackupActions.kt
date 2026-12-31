package com.bookverse.contacts.ui.screens.passwords

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bookverse.contacts.domain.backup.BackupFormatException
import com.bookverse.contacts.domain.backup.BackupPassphraseException
import com.bookverse.contacts.domain.passwords.PasswordImportResult
import com.bookverse.contacts.domain.passwords.PasswordVaultFile
import com.bookverse.contacts.domain.passwords.PasswordVaultFileEmptyException
import com.bookverse.contacts.domain.passwords.imports.PasswordFileException
import com.bookverse.contacts.domain.passwords.imports.PasswordFileProblem
import com.bookverse.contacts.domain.passwords.imports.PasswordImportPreview
import com.bookverse.contacts.feature.vault.R
import com.bookverse.contacts.ui.components.SnackbarType
import com.bookverse.contacts.ui.feedback.UiMessage
import com.bookverse.contacts.ui.feedback.UiMessageChannel
import com.bookverse.contacts.ui.viewmodel.AppSettingsViewModel
import com.bookverse.contacts.ui.viewmodel.PasswordsViewModel
import com.bookverse.contacts.utils.PasswordJsonUtils
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.launch
import java.time.LocalDate

data class PasswordBackupActions(
    val importBackup: () -> Unit,
    val exportBackup: () -> Unit,
    val exportEncrypted: () -> Unit = {},
    val exportNeedsPassphrase: Boolean = false,
    val submitExportPassphrase: (CharArray) -> Unit = { it.fill('\u0000') },
    val cancelExport: () -> Unit = {},
    val importNeedsPassphrase: Boolean = false,
    val submitImportPassphrase: (CharArray) -> Unit = { it.fill('\u0000') },
    val cancelImport: () -> Unit = {},
    val importPreview: PasswordImportPreview? = null,
    val confirmImport: () -> Unit = {},
    val importProblem: PasswordFileProblem? = null,
    val importDone: PasswordImportResult? = null,
    val dismissImportNotice: () -> Unit = {},
    val messages: Flow<UiMessage> = emptyFlow(),
)

private enum class TransferMode { IMPORT, EXPORT_PLAIN }

/** Register above the auth boundary: the document picker backgrounds and locks the vault. */
@Composable
fun rememberPasswordBackupActions(
    active: Boolean,
    settings: AppSettingsViewModel,
    passwords: PasswordsViewModel,
): PasswordBackupActions {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val unlocked by settings.protectedSessionUnlocked.collectAsStateWithLifecycle(minActiveState = Lifecycle.State.CREATED)
    val enabled by settings.passwordManagerEnabled.collectAsStateWithLifecycle(minActiveState = Lifecycle.State.CREATED)
    var pendingUri by rememberSaveable { mutableStateOf<String?>(null) }
    var mode by rememberSaveable { mutableStateOf(TransferMode.IMPORT) }
    var encryptedImportUri by rememberSaveable { mutableStateOf<String?>(null) }
    var encryptedExportUri by rememberSaveable { mutableStateOf<String?>(null) }
    var previewUri by rememberSaveable { mutableStateOf<String?>(null) }
    val importPreview by passwords.importPreview.collectAsStateWithLifecycle()
    var importProblem by remember { mutableStateOf<PasswordFileProblem?>(null) }
    var importDone by remember { mutableStateOf<PasswordImportResult?>(null) }
    var transferJob by remember { mutableStateOf<Job?>(null) }
    val messageChannel = remember { UiMessageChannel() }
    val messages = messageChannel.messages

    fun notify(message: UiMessage) {
        messageChannel.send(message)
    }

    fun notifyError(@StringRes messageRes: Int) {
        notify(UiMessage(messageRes = messageRes, type = SnackbarType.Error))
    }

    suspend fun showPreview(uri: Uri, text: String, encryptedFile: Boolean) {
        val file = PasswordJsonUtils.readPasswordFile(context, text)
        previewUri = uri.toString()
        passwords.previewImport(file, encryptedFile)
    }

    fun discardPreview() {
        previewUri = null
        passwords.cancelImport()
    }

    fun discardEncryptedExport() {
        encryptedExportUri?.let { deleteDocument(context, Uri.parse(it)) }
        encryptedExportUri = null
    }

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        mode = TransferMode.IMPORT
        pendingUri = uri?.toString()
    }
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        mode = TransferMode.EXPORT_PLAIN
        pendingUri = uri?.toString()
    }
    val encryptedExportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument(PasswordVaultFile.MIME_TYPE),
    ) { uri ->
        encryptedExportUri = uri?.toString()
    }
    LaunchedEffect(pendingUri, unlocked, enabled, active) {
        if (!active || !unlocked || !enabled) {
            transferJob?.cancel()
            if (!active || !enabled) {
                pendingUri = null
                encryptedImportUri = null
                discardPreview()
                discardEncryptedExport()
            }
            return@LaunchedEffect
        }
        if (pendingUri == null && previewUri != null && passwords.importPreview.value == null) {
            mode = TransferMode.IMPORT
            pendingUri = previewUri
            previewUri = null
        }
        val uri = pendingUri?.let(Uri::parse) ?: return@LaunchedEffect
        if (!settings.protectedSessionUnlocked.value) return@LaunchedEffect
        val currentMode = mode
        pendingUri = null
        passwords.unlock()
        transferJob = scope.launch {
            try {
                when (currentMode) {
                    TransferMode.IMPORT -> when (val content = PasswordJsonUtils.inspectBackup(context, uri)) {
                        PasswordVaultFile.Content.Encrypted -> encryptedImportUri = uri.toString()
                        is PasswordVaultFile.Content.PlainText -> showPreview(uri, content.text, encryptedFile = false)
                    }
                    TransferMode.EXPORT_PLAIN -> {
                        val saved = PasswordJsonUtils.exportPasswords(
                            context,
                            passwords.getAllForBackup(),
                            passwords.getFoldersForBackup(),
                            uri,
                        )
                        notify(exportResultMessage(saved))
                    }
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: PasswordFileException) {
                importProblem = error.problem
            } catch (_: Exception) {
                val isImport = currentMode == TransferMode.IMPORT
                notifyError(if (isImport) R.string.passwords_json_import_error else R.string.passwords_json_saved_error)
            }
        }
    }
    return PasswordBackupActions(
        importBackup = { importLauncher.launch(arrayOf("*/*")) },
        exportBackup = { exportLauncher.launch("passwords_backup.json") },
        exportEncrypted = {
            encryptedExportLauncher.launch("passwords-${LocalDate.now()}.${PasswordVaultFile.FILE_EXTENSION}")
        },
        exportNeedsPassphrase = encryptedExportUri != null && active && unlocked && enabled,
        submitExportPassphrase = { passphrase ->
            val uri = encryptedExportUri?.let(Uri::parse)
            encryptedExportUri = null
            if (uri == null) {
                passphrase.fill('\u0000')
            } else {
                passwords.unlock()
                transferJob = scope.launch {
                    var saved = false
                    try {
                        saved = PasswordJsonUtils.exportEncryptedPasswords(
                            context,
                            passwords.getAllForBackup(),
                            passwords.getFoldersForBackup(),
                            uri,
                            passphrase,
                        )
                        notify(exportResultMessage(saved))
                    } catch (error: CancellationException) {
                        throw error
                    } catch (_: Exception) {
                        notifyError(R.string.passwords_json_saved_error)
                    } finally {
                        passphrase.fill('\u0000')
                        if (!saved) deleteDocument(context, uri)
                    }
                }
            }
        },
        cancelExport = { discardEncryptedExport() },
        importNeedsPassphrase = encryptedImportUri != null && active && unlocked && enabled,
        submitImportPassphrase = { passphrase ->
            val uri = encryptedImportUri?.let(Uri::parse)
            encryptedImportUri = null
            if (uri == null) {
                passphrase.fill('\u0000')
            } else {
                passwords.unlock()
                transferJob = scope.launch {
                    try {
                        val json = PasswordJsonUtils.readEncryptedBackup(context, uri, passphrase)
                        showPreview(uri, json, encryptedFile = true)
                    } catch (error: CancellationException) {
                        throw error
                    } catch (error: Exception) {
                        val message = when (error) {
                            is BackupPassphraseException -> R.string.passwords_import_wrong_passphrase
                            is PasswordVaultFileEmptyException -> R.string.passwords_import_no_passwords
                            is BackupFormatException -> R.string.passwords_import_no_passwords
                            else -> R.string.passwords_json_import_error
                        }
                        notifyError(message)
                    } finally {
                        passphrase.fill('\u0000')
                    }
                }
            }
        },
        cancelImport = {
            encryptedImportUri = null
            discardPreview()
        },
        importPreview = importPreview.takeIf { active && unlocked && enabled },
        confirmImport = {
            val remindsToDeleteFile = importPreview?.remindsToDeleteFile == true
            previewUri = null
            transferJob = scope.launch {
                try {
                    val result = passwords.confirmImport()
                    if (result != null && remindsToDeleteFile) {
                        importDone = result
                    } else if (result != null) {
                        notify(importResultMessage(result))
                    }
                } catch (error: CancellationException) {
                    throw error
                } catch (_: Exception) {
                    notifyError(R.string.passwords_json_import_error)
                }
            }
        },
        importProblem = importProblem,
        importDone = importDone,
        dismissImportNotice = {
            importProblem = null
            importDone = null
        },
        messages = messages,
    )
}

private fun importResultMessage(result: PasswordImportResult): UiMessage = if (result.skipped > 0) {
    UiMessage(
        R.string.passwords_json_import_summary,
        args = listOf(result.imported, result.skipped),
        type = SnackbarType.Success,
    )
} else {
    UiMessage.plural(
        R.plurals.passwords_json_import_success,
        quantity = result.imported,
        type = SnackbarType.Success,
    )
}

private fun exportResultMessage(saved: Boolean): UiMessage = if (saved) {
    UiMessage(R.string.passwords_json_saved_success, type = SnackbarType.Success)
} else {
    UiMessage(R.string.passwords_json_saved_error, type = SnackbarType.Error)
}

private fun deleteDocument(context: Context, uri: Uri) {
    runCatching { DocumentsContract.deleteDocument(context.contentResolver, uri) }
}
