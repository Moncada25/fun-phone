package com.bookverse.contacts.ui.screens.settings

import android.Manifest
import android.app.Application
import android.content.ActivityNotFoundException
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bookverse.contacts.data.backup.autoBackupProblemRes
import com.bookverse.contacts.domain.backup.AutoBackupFrequency
import com.bookverse.contacts.domain.backup.AutoBackupPolicy
import com.bookverse.contacts.feature.settings.R
import com.bookverse.contacts.ui.auth.PasswordAuthState
import com.bookverse.contacts.ui.components.AppButton
import com.bookverse.contacts.ui.components.AppButtonVariant
import com.bookverse.contacts.ui.components.AppCard
import com.bookverse.contacts.ui.components.AppCardVariant
import com.bookverse.contacts.ui.components.AppFilterChip
import com.bookverse.contacts.ui.components.GroupedCard
import com.bookverse.contacts.ui.components.ListRow
import com.bookverse.contacts.ui.components.ListRowChevron
import com.bookverse.contacts.ui.components.MessageDialog
import com.bookverse.contacts.ui.components.PassphraseDialog
import com.bookverse.contacts.ui.components.SwitchListRow
import com.bookverse.contacts.ui.components.formatEpochMillis
import com.bookverse.contacts.ui.components.rememberLocalizedDateTimeFormatter
import com.bookverse.contacts.ui.viewmodel.AppSettingsViewModel
import com.bookverse.contacts.ui.viewmodel.backup.AutoBackupUiState
import com.bookverse.contacts.ui.viewmodel.backup.AutoBackupViewModel
import com.bookverse.contacts.utils.PermissionUtils

internal class AutoBackupActions(
    val onEnabledChange: (Boolean) -> Unit = {},
    val onChooseFolder: () -> Unit = {},
    val onFrequencyChange: (AutoBackupFrequency) -> Unit = {},
    val onCopiesChange: (Int) -> Unit = {},
    val onIncludeVaultChange: (Boolean) -> Unit = {},
    val onChangePassphrase: () -> Unit = {},
    val onBackUpNow: () -> Unit = {},
)

@Composable
internal fun rememberAutoBackupViewModel(): AutoBackupViewModel = viewModel(
    factory = AutoBackupViewModel.provideFactory(LocalContext.current.applicationContext as Application),
)

@Composable
internal fun AutoBackupHost(
    visible: Boolean,
    onDismiss: () -> Unit,
    viewModel: AutoBackupViewModel,
    appSettingsViewModel: AppSettingsViewModel,
    passwordAuthState: PasswordAuthState,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val vaultEnabled by appSettingsViewModel.passwordManagerEnabled.collectAsStateWithLifecycle()
    val vaultAuthMethod by appSettingsViewModel.passwordAuthMethod.collectAsStateWithLifecycle()
    var askingPassphrase by remember { mutableStateOf(false) }
    var notice by rememberSaveable { mutableStateOf<Int?>(null) }
    var turningOn by rememberSaveable { mutableStateOf(false) }

    val folderPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        val cancelledSetup = uri == null && turningOn
        turningOn = false
        if (cancelledSetup) viewModel.turnOff()
        if (uri != null) {
            viewModel.useFolder(uri) { usable ->
                if (!usable) notice = R.string.auto_backup_folder_unusable
            }
        }
    }

    fun chooseFolder() {
        try {
            folderPicker.launch(null)
        } catch (_: ActivityNotFoundException) {
            turningOn = false
            notice = R.string.auto_backup_folder_unusable
        }
    }

    fun withVaultAccess(needed: Boolean, action: () -> Unit) {
        if (needed && vaultAuthMethod != null) {
            passwordAuthState.handleProtectedAction(true, vaultAuthMethod, action)
        } else {
            action()
        }
    }

    if (visible) {
        AutoBackupSheet(
            state = state,
            vaultEnabled = vaultEnabled,
            actions = AutoBackupActions(
                onEnabledChange = { enabled ->
                    if (enabled) {
                        turningOn = true
                        askingPassphrase = true
                    } else {
                        viewModel.turnOff()
                    }
                },
                onChooseFolder = ::chooseFolder,
                onFrequencyChange = viewModel::setFrequency,
                onCopiesChange = viewModel::setCopiesToKeep,
                onIncludeVaultChange = { include ->
                    withVaultAccess(needed = include) { viewModel.setIncludeVault(include) }
                },
                onChangePassphrase = {
                    withVaultAccess(needed = state.settings.includeVault) { askingPassphrase = true }
                },
                onBackUpNow = viewModel::backUpNow,
            ),
            onDismiss = onDismiss,
        )
    }

    if (askingPassphrase) {
        PassphraseDialog(
            title = stringResource(R.string.full_backup_passphrase_new_title),
            message = stringResource(R.string.auto_backup_passphrase_message),
            confirm = true,
            onDismiss = {
                askingPassphrase = false
                turningOn = false
            },
            onSubmit = { passphrase ->
                askingPassphrase = false
                viewModel.savePassphrase(passphrase) { saved ->
                    when {
                        !saved -> {
                            turningOn = false
                            notice = R.string.auto_backup_passphrase_not_saved
                        }
                        turningOn -> chooseFolder()
                        else -> notice = R.string.auto_backup_passphrase_changed
                    }
                }
            },
        )
    }

    notice?.let { messageRes ->
        MessageDialog(
            title = stringResource(messageRes),
            onButtonClick = { notice = null },
            onDismiss = { notice = null },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AutoBackupSheet(
    state: AutoBackupUiState,
    vaultEnabled: Boolean,
    actions: AutoBackupActions,
    onDismiss: () -> Unit,
) {
    val settings = state.settings
    SettingsSheetScaffold(
        title = stringResource(R.string.auto_backup_title),
        subtitle = stringResource(R.string.auto_backup_sheet_subtitle),
        onDismiss = onDismiss,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            GroupedCard(
                items = listOf<@Composable () -> Unit>(
                    {
                        SwitchListRow(
                            title = stringResource(R.string.auto_backup_enable_title),
                            supportingText = stringResource(R.string.auto_backup_enable_description),
                            checked = settings.enabled,
                            onCheckedChange = actions.onEnabledChange,
                            modifier = Modifier.testTag(AUTO_BACKUP_SWITCH_TAG),
                        )
                    },
                ),
            )
            if (settings.enabled) {
                AutoBackupStatusCard(state = state, onBackUpNow = actions.onBackUpNow)
                SettingsSheetSectionTitle(text = stringResource(R.string.auto_backup_frequency_title))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AutoBackupFrequency.entries.forEach { frequency ->
                        AppFilterChip(
                            selected = frequency == settings.frequency,
                            onClick = { actions.onFrequencyChange(frequency) },
                            label = stringResource(autoBackupFrequencyRes(frequency)),
                        )
                    }
                }
                SettingsSheetSectionTitle(
                    text = stringResource(R.string.auto_backup_copies_title),
                    description = stringResource(R.string.auto_backup_copies_description),
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AutoBackupPolicy.COPY_OPTIONS.forEach { copies ->
                        AppFilterChip(
                            selected = copies == settings.copiesToKeep,
                            onClick = { actions.onCopiesChange(copies) },
                            label = pluralStringResource(R.plurals.auto_backup_copies, copies, copies),
                        )
                    }
                }
                GroupedCard(
                    dividerInset = 16.dp,
                    items = listOf<@Composable () -> Unit>(
                        {
                            ListRow(
                                title = stringResource(R.string.auto_backup_folder_title),
                                supportingText = state.folderName
                                    ?: stringResource(R.string.auto_backup_folder_missing),
                                trailing = { ListRowChevron() },
                                onClick = actions.onChooseFolder,
                            )
                        },
                        {
                            SwitchListRow(
                                title = stringResource(R.string.auto_backup_vault_title),
                                supportingText = stringResource(
                                    if (vaultEnabled) {
                                        R.string.auto_backup_vault_description
                                    } else {
                                        R.string.full_backup_without_vault
                                    },
                                ),
                                checked = settings.includeVault && vaultEnabled,
                                onCheckedChange = actions.onIncludeVaultChange,
                                enabled = vaultEnabled,
                                modifier = Modifier.testTag(AUTO_BACKUP_VAULT_TAG),
                            )
                        },
                        {
                            ListRow(
                                title = stringResource(R.string.auto_backup_change_passphrase),
                                supportingText = stringResource(R.string.auto_backup_change_passphrase_description),
                                supportingMaxLines = 3,
                                trailing = { ListRowChevron() },
                                onClick = actions.onChangePassphrase,
                            )
                        },
                    ),
                )
            }
        }
    }
}

@Composable
private fun AutoBackupStatusCard(state: AutoBackupUiState, onBackUpNow: () -> Unit) {
    val formatter = rememberLocalizedDateTimeFormatter()
    val settings = state.settings
    val problem = autoBackupProblemRes(settings.lastResult)
    AppCard(variant = AppCardVariant.Tonal) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = when {
                    state.running -> stringResource(R.string.full_backup_working)
                    problem != null -> stringResource(problem)
                    settings.lastSuccessAt != null -> stringResource(R.string.auto_backup_last_success_title)
                    else -> stringResource(R.string.auto_backup_none_yet)
                },
                style = MaterialTheme.typography.titleSmall,
                color = if (problem != null && !state.running) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
            )
            settings.lastSuccessAt?.let {
                Text(
                    text = stringResource(R.string.auto_backup_last_success, formatter.formatEpochMillis(it)),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            settings.lastRunAt?.takeIf { problem != null }?.let {
                Text(
                    text = stringResource(R.string.auto_backup_last_attempt, formatter.formatEpochMillis(it)),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (!PermissionUtils.hasPermission(LocalContext.current, Manifest.permission.READ_CONTACTS)) {
                Text(
                    text = stringResource(R.string.full_backup_contacts_skipped),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            AppButton(
                text = stringResource(R.string.auto_backup_run_now),
                onClick = onBackUpNow,
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                variant = AppButtonVariant.Secondary,
                loading = state.running,
            )
        }
    }
}

internal fun autoBackupFrequencyRes(frequency: AutoBackupFrequency): Int = when (frequency) {
    AutoBackupFrequency.DAILY -> R.string.auto_backup_daily
    AutoBackupFrequency.WEEKLY -> R.string.auto_backup_weekly
    AutoBackupFrequency.MONTHLY -> R.string.auto_backup_monthly
}

@Composable
internal fun autoBackupValue(state: AutoBackupUiState): String = stringResource(
    when {
        !state.settings.enabled -> R.string.auto_backup_off
        autoBackupProblemRes(state.settings.lastResult) != null -> R.string.auto_backup_needs_attention
        else -> autoBackupFrequencyRes(state.settings.frequency)
    },
)

internal const val AUTO_BACKUP_SWITCH_TAG = "auto_backup_switch"
internal const val AUTO_BACKUP_VAULT_TAG = "auto_backup_vault"
