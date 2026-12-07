package com.bookverse.contacts.ui.screens.passwords

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.RestoreFromTrash
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import com.bookverse.contacts.feature.vault.R
import com.bookverse.contacts.core.ui.R as CoreUiR
import com.bookverse.contacts.ui.components.AppScreenScaffold as Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bookverse.contacts.data.password.PasswordCredential
import com.bookverse.contacts.ui.components.AppCard
import com.bookverse.contacts.ui.components.AppSnackbarHost
import com.bookverse.contacts.ui.components.ConfirmDialog
import com.bookverse.contacts.ui.components.EmptyState
import com.bookverse.contacts.ui.components.ListRow
import com.bookverse.contacts.ui.components.SecondaryTopBar
import com.bookverse.contacts.ui.components.SnackbarType
import com.bookverse.contacts.ui.components.rememberAppSnackbarState
import com.bookverse.contacts.ui.viewmodel.PasswordsViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PasswordRecycleBinScreen(
    onBackClick: () -> Unit,
    passwordsViewModel: PasswordsViewModel,
) {
    val deletedCredentials by passwordsViewModel.deletedCredentials.collectAsStateWithLifecycle()
    val folders by passwordsViewModel.folders.collectAsStateWithLifecycle()
    val accentColor = MaterialTheme.colorScheme.primary
    val resources = LocalResources.current
    val snackbar = rememberAppSnackbarState()
    var credentialToRestore by remember { mutableStateOf<PasswordCredential?>(null) }
    var credentialToDelete by remember { mutableStateOf<PasswordCredential?>(null) }
    var showEmptyConfirmation by remember { mutableStateOf(false) }
    var showStrengthSheet by remember { mutableStateOf(false) }
    val scrollBehavior = com.bookverse.contacts.ui.components.rememberAppBarScrollBehavior()

    BackHandler { onBackClick() }
    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            SecondaryTopBar(
                expandable = true,
                title = stringResource(CoreUiR.string.recycle_bin_title),
                count = deletedCredentials.size,
                onBackClick = onBackClick,
                onCountClick = { showStrengthSheet = true },
                actions = {
                    if (deletedCredentials.isNotEmpty()) {
                        IconAction(
                            imageVector = Icons.Default.DeleteSweep,
                            contentDescription = stringResource(CoreUiR.string.empty_recycle_bin),
                            onClick = { showEmptyConfirmation = true },
                        )
                    }
                },
                scrollBehavior = scrollBehavior,
            )
        },
        snackbarHost = { AppSnackbarHost(snackbar.hostState) },
    ) { padding ->
        Box(
            modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(padding),
        ) {
            if (deletedCredentials.isEmpty()) {
                EmptyState(
                    title = stringResource(CoreUiR.string.recycle_bin_empty),
                    icon = Icons.Default.Delete,
                    description = stringResource(R.string.password_recycle_bin_empty_description),
                )
            } else {
                LazyColumn(
                state = com.bookverse.contacts.ui.components.rememberDestinationListState(),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(deletedCredentials, key = { it.id }) { credential ->
                        AppCard(contentPadding = PaddingValues(0.dp)) {
                            ListRow(
                                title = credential.name,
                                supportingText = folders.firstOrNull { it.id == credential.folderId }?.name,
                                leadingIcon = Icons.Default.VpnKey,
                                trailing = {
                                    Row {
                                        IconButton(onClick = { credentialToRestore = credential }) {
                                            Icon(Icons.Default.RestoreFromTrash, contentDescription = stringResource(CoreUiR.string.restore), tint = accentColor)
                                        }
                                        IconButton(onClick = { credentialToDelete = credential }) {
                                            Icon(Icons.Default.DeleteForever, contentDescription = stringResource(CoreUiR.string.delete_permanently), tint = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                },
                                titleMaxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }

    credentialToRestore?.let { credential ->
        ConfirmDialog(
            onDismiss = { credentialToRestore = null },
            onConfirm = {
                passwordsViewModel.restore(credential.id)
                credentialToRestore = null
                snackbar.show(resources.getString(R.string.password_restored, credential.name), SnackbarType.Success)
            },
            title = stringResource(CoreUiR.string.restore),
            message = stringResource(CoreUiR.string.restore_confirm, credential.name),
            confirmButtonLabel = stringResource(CoreUiR.string.restore),
            isDestructive = false,
        )
    }
    credentialToDelete?.let { credential ->
        ConfirmDialog(
            onDismiss = { credentialToDelete = null },
            onConfirm = {
                passwordsViewModel.permanentlyDelete(credential.id)
                credentialToDelete = null
                snackbar.show(resources.getString(R.string.password_permanently_deleted, credential.name), SnackbarType.Success)
            },
            title = stringResource(CoreUiR.string.delete_permanently),
            message = stringResource(CoreUiR.string.delete_permanently_confirm, credential.name),
        )
    }
    if (showEmptyConfirmation) {
        ConfirmDialog(
            onDismiss = { showEmptyConfirmation = false },
            onConfirm = {
                deletedCredentials.forEach { passwordsViewModel.permanentlyDelete(it.id) }
                showEmptyConfirmation = false
                snackbar.show(resources.getString(CoreUiR.string.recycle_bin_emptied), SnackbarType.Success)
            },
            title = stringResource(CoreUiR.string.empty_recycle_bin),
            message = stringResource(CoreUiR.string.empty_recycle_bin_confirm),
        )
    }

    if (showStrengthSheet) {
        PasswordStrengthCountsSheet(
            passwords = deletedCredentials.map { it.password },
            accentColor = accentColor,
            onDismiss = { showStrengthSheet = false },
        )
    }
}
