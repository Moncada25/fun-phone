package com.bookverse.contacts.ui.screens.passwords

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import com.bookverse.contacts.feature.vault.R
import com.bookverse.contacts.core.ui.R as CoreUiR
import com.bookverse.contacts.ui.components.AppScreenScaffold as Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bookverse.contacts.data.password.PasswordFolder
import com.bookverse.contacts.ui.components.AppCardDefaults
import com.bookverse.contacts.ui.components.AppSnackbarHost
import com.bookverse.contacts.ui.components.ConfirmDialog
import com.bookverse.contacts.ui.components.SecondaryTopBar
import com.bookverse.contacts.ui.components.SnackbarType
import com.bookverse.contacts.ui.components.folders.FOLDER_LIFT_SCALE_DELTA
import com.bookverse.contacts.ui.components.folders.FolderCard
import com.bookverse.contacts.ui.components.folders.FolderEmptyState
import com.bookverse.contacts.ui.components.folders.FolderFormDialog
import com.bookverse.contacts.ui.components.folders.FolderUiModel
import com.bookverse.contacts.ui.components.folders.rememberFolderReorder
import com.bookverse.contacts.ui.components.rememberAppSnackbarState
import com.bookverse.contacts.ui.components.reorderGestures
import com.bookverse.contacts.ui.components.reorderableItem
import com.bookverse.contacts.ui.viewmodel.AppSettingsViewModel
import com.bookverse.contacts.ui.viewmodel.PasswordsViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PasswordFoldersScreen(
    onBackClick: () -> Unit,
    passwordsViewModel: PasswordsViewModel,
    appSettingsViewModel: AppSettingsViewModel,
) {
    val folders by passwordsViewModel.folders.collectAsStateWithLifecycle()
    val credentials by passwordsViewModel.credentials.collectAsStateWithLifecycle()
    val accentColor = MaterialTheme.colorScheme.primary
    val folderOrder by appSettingsViewModel.passwordFoldersOrder.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val resources = LocalResources.current
    val snackbar = rememberAppSnackbarState()
    val listState = rememberLazyListState()
    val reorder = rememberFolderReorder(
        folders = folders,
        savedOrder = folderOrder,
        listState = listState,
        id = PasswordFolder::id,
        onOrderChanged = { order -> appSettingsViewModel.setPasswordFoldersOrder(context, order) },
    )
    var showForm by remember { mutableStateOf(false) }
    var editingFolder by remember { mutableStateOf<PasswordFolder?>(null) }
    var folderToDelete by remember { mutableStateOf<PasswordFolder?>(null) }

    BackHandler { onBackClick() }

    val scrollBehavior = com.bookverse.contacts.ui.components.rememberAppBarScrollBehavior()
    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            SecondaryTopBar(
                expandable = true,
                scrollBehavior = scrollBehavior,
                title = stringResource(CoreUiR.string.note_folders_title),
                onBackClick = onBackClick,
                actions = {
                    if (folders.isNotEmpty()) {
                        IconAction(
                            imageVector = Icons.Default.CreateNewFolder,
                            contentDescription = stringResource(CoreUiR.string.note_folders_create),
                            onClick = { editingFolder = null; showForm = true },
                        )
                    }
                },
            )
        },
        snackbarHost = { AppSnackbarHost(snackbar.hostState) },
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(padding),
        ) {
            if (folders.isEmpty()) {
                FolderEmptyState(
                    icon = Icons.Default.Folder,
                    title = stringResource(R.string.password_folders_empty_title),
                    description = stringResource(R.string.password_folders_empty_description),
                    primaryActionLabel = stringResource(CoreUiR.string.note_folders_create),
                    onPrimaryAction = { editingFolder = null; showForm = true },
                )
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .reorderGestures(reorder.state),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(reorder.items, key = { it.id.toString() }) { folder ->
                        FolderCard(
                            folder = folder.toUiModel(),
                            itemCountLabel = pluralStringResource(
                                R.plurals.password_folder_password_count,
                                credentials.count { it.folderId == folder.id },
                                credentials.count { it.folderId == folder.id },
                            ),
                            accentColor = accentColor,
                            editDescription = stringResource(CoreUiR.string.edit),
                            deleteDescription = stringResource(CoreUiR.string.delete),
                            onEdit = { editingFolder = folder; showForm = true },
                            onDelete = { folderToDelete = folder },
                            modifier = Modifier.reorderableItem(
                                itemScope = this,
                                state = reorder.state,
                                key = folder.id.toString(),
                                shape = AppCardDefaults.Shape,
                                liftScaleDelta = FOLDER_LIFT_SCALE_DELTA,
                            ),
                        )
                    }
                }
            }
        }
    }

    if (showForm) {
        val isEditing = editingFolder != null
        FolderFormDialog(
            folder = editingFolder?.toUiModel(),
            title = stringResource(if (isEditing) CoreUiR.string.note_folders_form_title_edit else CoreUiR.string.note_folders_form_title_add),
            nameLabel = stringResource(CoreUiR.string.note_folders_name_label),
            descriptionLabel = stringResource(CoreUiR.string.note_folders_description_label),
            colorLabel = stringResource(CoreUiR.string.note_folders_color_label),
            editLabel = stringResource(CoreUiR.string.edit),
            cancelLabel = stringResource(CoreUiR.string.cancel),
            saveLabel = stringResource(CoreUiR.string.save),
            accentColor = accentColor,
            appSettingsViewModel = appSettingsViewModel,
            onDismiss = { showForm = false; editingFolder = null },
            onSave = { draft ->
                passwordsViewModel.saveFolder(
                    PasswordFolder(draft.id, draft.name, draft.description, draft.colorHex, draft.createdAt),
                )
                snackbar.show(
                    resources.getString(
                        if (isEditing) R.string.password_folder_updated else R.string.password_folder_created,
                        draft.name,
                    ),
                    SnackbarType.Success,
                )
                showForm = false
                editingFolder = null
            },
        )
    }

    folderToDelete?.let { folder ->
        ConfirmDialog(
            onDismiss = { folderToDelete = null },
            onConfirm = {
                passwordsViewModel.deleteFolder(folder)
                snackbar.show(resources.getString(R.string.password_folder_deleted, folder.name), SnackbarType.Success)
                folderToDelete = null
            },
            title = stringResource(CoreUiR.string.note_folders_delete_title),
            message = stringResource(R.string.password_folders_delete_message, folder.name),
        )
    }
}

private fun PasswordFolder.toUiModel() = FolderUiModel(id, name, description, colorHex, createdAt)
