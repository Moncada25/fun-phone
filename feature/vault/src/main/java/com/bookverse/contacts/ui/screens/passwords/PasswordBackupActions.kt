package com.bookverse.contacts.ui.screens.passwords

import android.content.Context
import android.content.res.Resources
import android.net.Uri
import android.provider.DocumentsContract
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bookverse.contacts.domain.backup.BackupFormatException
import com.bookverse.contacts.domain.backup.BackupPassphraseException
import com.bookverse.contacts.domain.passwords.PasswordImportResult
import com.bookverse.contacts.domain.passwords.PasswordVaultFile
import com.bookverse.contacts.domain.passwords.PasswordVaultFileEmptyException
import com.bookverse.contacts.feature.vault.R
import com.bookverse.contacts.ui.viewmodel.AppSettingsViewModel
import com.bookverse.contacts.ui.viewmodel.PasswordsViewModel
import com.bookverse.contacts.utils.PasswordJsonUtils
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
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
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()
    val unlocked by settings.protectedSessionUnlocked.collectAsStateWithLifecycle(minActiveState = Lifecycle.State.CREATED)
    val enabled by settings.passwordManagerEnabled.collectAsStateWithLifecycle(minActiveState = Lifecycle.State.CREATED)
    var pendingUri by rememberSaveable { mutableStateOf<String?>(null) }
    var mode by rememberSaveable { mutableStateOf(TransferMode.IMPORT) }
    var encryptedImportUri by rememberSaveable { mutableStateOf<String?>(null) }
    var encryptedExportUri by rememberSaveable { mutableStateOf<String?>(null) }
    var transferJob by remember { mutableStateOf<Job?>(null) }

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
                discardEncryptedExport()
            }
            return@LaunchedEffect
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
                        is PasswordVaultFile.Content.PlainJson -> showImportResult(
                            context,
                            resources,
                            PasswordJsonUtils.importPasswordsJson(context, content.json, passwords),
                        )
                    }
                    TransferMode.EXPORT_PLAIN -> PasswordJsonUtils.exportPasswords(
                        context,
                        passwords.getAllForBackup(),
                        passwords.getFoldersForBackup(),
                        uri,
                    )
                }
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                val isImport = currentMode == TransferMode.IMPORT
                toast(context, resources.getString(if (isImport) R.string.passwords_json_import_error else R.string.passwords_json_saved_error))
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
                    } catch (error: CancellationException) {
                        throw error
                    } catch (_: Exception) {
                        toast(context, resources.getString(R.string.passwords_json_saved_error))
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
                        showImportResult(context, resources, PasswordJsonUtils.importPasswordsJson(context, json, passwords))
                    } catch (error: CancellationException) {
                        throw error
                    } catch (error: Exception) {
                        val message = when (error) {
                            is BackupPassphraseException -> R.string.passwords_import_wrong_passphrase
                            is PasswordVaultFileEmptyException -> R.string.passwords_import_no_passwords
                            is BackupFormatException -> R.string.passwords_import_no_passwords
                            else -> R.string.passwords_json_import_error
                        }
                        toast(context, resources.getString(message))
                    } finally {
                        passphrase.fill('\u0000')
                    }
                }
            }
        },
        cancelImport = { encryptedImportUri = null },
    )
}

private fun showImportResult(context: Context, resources: Resources, result: PasswordImportResult) {
    val message = when {
        result.skipped > 0 -> resources.getString(R.string.passwords_json_import_summary, result.imported, result.skipped)
        result.imported > 0 -> resources.getQuantityString(R.plurals.passwords_json_import_success, result.imported, result.imported)
        else -> null
    }
    message?.let { toast(context, it) }
}

private fun deleteDocument(context: Context, uri: Uri) {
    runCatching { DocumentsContract.deleteDocument(context.contentResolver, uri) }
}

private fun toast(context: Context, message: String) {
    Toast.makeText(context, message, Toast.LENGTH_LONG).show()
}
