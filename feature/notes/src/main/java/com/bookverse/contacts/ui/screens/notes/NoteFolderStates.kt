package com.bookverse.contacts.ui.screens.notes

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.NoteAdd
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.bookverse.contacts.data.notes.NOTE_FOLDER_FILTER_ALL
import com.bookverse.contacts.data.notes.NoteFolder
import com.bookverse.contacts.feature.notes.R
import com.bookverse.contacts.ui.components.folders.FolderFilterRow
import com.bookverse.contacts.ui.components.folders.FolderUiModel
import com.bookverse.contacts.ui.components.folders.FolderEmptyState as CoreFolderEmptyState

internal data class NoteFolderFilterState(
    val options: List<NoteFolder?>,
    val selectedIndex: Int,
)

internal fun buildNoteFolderFilterState(
    folders: List<NoteFolder>,
    selectedFolderId: Long,
): NoteFolderFilterState {
    val options = folders + null
    val selectedIndex = options.indexOfFirst { option ->
        (option == null && selectedFolderId == NOTE_FOLDER_FILTER_ALL) ||
            option?.id == selectedFolderId
    }.takeIf { it >= 0 } ?: 0
    return NoteFolderFilterState(
        options = options,
        selectedIndex = selectedIndex,
    )
}

@Composable
internal fun NoteFolderFilterRow(
    folders: List<NoteFolder>,
    selectedFolderId: Long,
    onFolderSelected: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    FolderFilterRow(
        folders = folders.map { folder ->
            FolderUiModel(folder.id, folder.name, folder.description, folder.colorHex, folder.createdAt)
        },
        selectedFolderId = selectedFolderId,
        unfiledId = NOTE_FOLDER_FILTER_ALL,
        unfiledLabel = stringResource(R.string.note_folders_filter_all),
        onFolderSelected = onFolderSelected,
        modifier = modifier,
    )
}

@Composable
internal fun FolderEmptyState(
    folder: NoteFolder?,
    availableNotesCount: Int,
    onAddNoteClick: () -> Unit,
    onViewAllClick: () -> Unit,
) {
    CoreFolderEmptyState(
        icon = Icons.AutoMirrored.Filled.NoteAdd,
        title = stringResource(R.string.note_folder_empty_title, folder?.name.orEmpty()),
        description = stringResource(R.string.note_folder_empty_description),
        primaryActionLabel = stringResource(R.string.note_folder_empty_add_button),
        onPrimaryAction = onAddNoteClick,
        primaryActionEnabled = availableNotesCount > 0,
        secondaryActionLabel = stringResource(R.string.note_folder_empty_view_all),
        onSecondaryAction = onViewAllClick,
        hint = if (availableNotesCount == 0) stringResource(R.string.note_folder_empty_hint) else null,
    )
}
