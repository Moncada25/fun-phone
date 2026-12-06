package com.bookverse.contacts.ui.screens.notes.workspace

import android.Manifest
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bookverse.contacts.core.ui.R as CoreUiR
import com.bookverse.contacts.data.notes.Note
import com.bookverse.contacts.data.notes.WorkspaceBlockType
import com.bookverse.contacts.data.notes.WorkspaceBlockUi
import com.bookverse.contacts.data.notes.hasReminder
import com.bookverse.contacts.feature.notes.R
import com.bookverse.contacts.integration.NotesViewModelFactory
import com.bookverse.contacts.ui.components.AppScreenScaffold
import com.bookverse.contacts.ui.components.AppSnackbarHost
import com.bookverse.contacts.ui.components.OptionsDialog
import com.bookverse.contacts.ui.components.OptionsDialogItem
import com.bookverse.contacts.ui.components.SecondaryTopBar
import com.bookverse.contacts.ui.screens.settings.SettingsSelectionSheet
import com.bookverse.contacts.ui.components.SnackbarType
import com.bookverse.contacts.ui.components.rememberAppBarScrollBehavior
import com.bookverse.contacts.ui.components.rememberAppSnackbarState
import com.bookverse.contacts.ui.screens.notes.FolderSelectionOption
import com.bookverse.contacts.ui.screens.notes.LocalNoteImagePicker
import com.bookverse.contacts.ui.screens.notes.NoteImageViewer
import com.bookverse.contacts.ui.screens.notes.rememberNoteImagePicker
import com.bookverse.contacts.ui.utils.rememberHapticFeedback
import com.bookverse.contacts.utils.PermissionUtils
import com.bookverse.contacts.utils.WorkspaceAudioStore
import com.bookverse.contacts.ui.viewmodel.AppSettingsViewModel
import com.bookverse.contacts.ui.viewmodel.NotesViewModel
import com.bookverse.contacts.ui.viewmodel.WorkspaceUiState
import com.bookverse.contacts.ui.viewmodel.WorkspaceViewModel
import com.bookverse.contacts.ui.viewmodel.encodeWorkspaceDraft
import com.mohamedrejeb.richeditor.model.RichTextState
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

private val HEADING_SIZES: List<TextUnit> = listOf(36.sp, 33.sp, 30.sp)

private fun RichTextState.headingLevel(): Int? {
    val size = currentSpanStyle.fontSize
    val index = HEADING_SIZES.indexOf(size)
    return if (index >= 0) index + 1 else null
}

private fun RichTextState.toggleHeading(level: Int) {
    val current = headingLevel()
    if (current != null) {
        toggleSpanStyle(SpanStyle(fontSize = HEADING_SIZES[current - 1], fontWeight = FontWeight.Bold))
    }
    if (current != level) {
        toggleSpanStyle(SpanStyle(fontSize = HEADING_SIZES[level - 1], fontWeight = FontWeight.Bold))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkspaceScreen(
    note: Note?,
    onClose: (saved: Boolean) -> Unit,
    modifier: Modifier = Modifier,
    appSettingsViewModel: AppSettingsViewModel = viewModel(),
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val viewModel: WorkspaceViewModel = viewModel(
        factory = remember(context) { WorkspaceViewModel.provideFactory(context) },
    )
    val notesViewModel: NotesViewModel = viewModel(factory = NotesViewModelFactory(context))
    val noteFolders by notesViewModel.noteFolders.collectAsStateWithLifecycle()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = rememberAppSnackbarState()
    val hapticToggle = rememberHapticFeedback()
    val editors = remember { mutableStateMapOf<Long, RichTextState>() }
    val listState = rememberLazyListState()
    val scrollBehavior = rememberAppBarScrollBehavior(expandable = false)
    val hapticLift = rememberHapticFeedback()

    var barMode by rememberSaveable { mutableStateOf(WorkspaceBarMode.ACTIONS) }
    var showAddSheet by rememberSaveable { mutableStateOf(false) }
    var showMoreOptions by remember { mutableStateOf(false) }
    var showFolderDialog by remember { mutableStateOf(false) }
    var optionsForKey by remember { mutableStateOf<Long?>(null) }
    var viewerFileName by rememberSaveable { mutableStateOf<String?>(null) }
    var showReminderSheet by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(note?.id) {
        viewModel.open(note?.id, note?.folderId)
    }

    val reorder = rememberWorkspaceReorderState(
        listState = listState,
        indexOffset = 1,
        onLift = hapticLift,
        onMove = viewModel::move,
    )

    val keepRecording: (String, Long) -> Unit = { fileName, durationMs ->
        if (viewModel.insert(WorkspaceBlockType.AUDIO, fileName = fileName, durationMs = durationMs) == null) {
            WorkspaceAudioStore.fileFor(context, fileName)?.delete()
        }
    }
    val audio = rememberWorkspaceAudioController(onRecordingInterrupted = keepRecording)
    val recordingElapsedMs by audio.recordingElapsedMs.collectAsStateWithLifecycle()
    val loadedAudio by audio.loadedFileName.collectAsStateWithLifecycle()
    val playingAudio by audio.playingFileName.collectAsStateWithLifecycle()
    val playbackPositionMs by audio.playbackPositionMs.collectAsStateWithLifecycle()
    val startRecording: () -> Unit = {
        if (audio.startRecording()) {
            barMode = WorkspaceBarMode.RECORDING
        } else {
            snackbar.show(resources.getString(R.string.recording_error_start), SnackbarType.Error)
        }
    }
    val microphoneLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            startRecording()
        } else {
            snackbar.show(resources.getString(CoreUiR.string.microphone_permission_message), SnackbarType.Error)
        }
    }
    val requestRecording: () -> Unit = {
        if (PermissionUtils.hasPermission(context, Manifest.permission.RECORD_AUDIO)) {
            startRecording()
        } else {
            microphoneLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }
    val finishRecording: () -> Unit = {
        val recorded = audio.stopRecording()
        barMode = WorkspaceBarMode.ACTIONS
        if (recorded == null) {
            snackbar.show(resources.getString(R.string.recording_error_stop), SnackbarType.Error)
        } else {
            viewModel.insert(WorkspaceBlockType.AUDIO, fileName = recorded.first, durationMs = recorded.second)
        }
    }
    LaunchedEffect(recordingElapsedMs == null) {
        if (recordingElapsedMs == null && barMode == WorkspaceBarMode.RECORDING) {
            barMode = WorkspaceBarMode.ACTIONS
        }
    }

    val content = uiState as? WorkspaceUiState.Content
    val protectedDraft = if (note?.isLocked == true && content != null) {
        com.bookverse.contacts.ui.auth.encryptedDraft("workspace-draft-${note.id}", appSettingsViewModel)
    } else {
        null
    }
    com.bookverse.contacts.ui.auth.BindProtectedDraft(
        draft = protectedDraft,
        snapshot = {
            (uiState as? WorkspaceUiState.Content)
                ?.let { encodeWorkspaceDraft(it.blocks, it.reminder, it.folderId) }
                .orEmpty()
        },
        restore = viewModel::restoreDraft,
    )

    val closeSaving: () -> Unit = {
        audio.stopRecording()?.let { (fileName, durationMs) -> keepRecording(fileName, durationMs) }
        audio.release()
        protectedDraft?.clear()
        viewModel.close { savedId -> onClose(savedId != null) }
    }
    val closeDiscarding: () -> Unit = {
        audio.release()
        protectedDraft?.clear()
        viewModel.discard { onClose(false) }
    }
    BackHandler { closeSaving() }

    val imagePicker = LocalNoteImagePicker.current ?: rememberNoteImagePicker()
    val imageRequestKey = rememberSaveable(note?.id) { "workspace-images-${note?.id ?: 0}" }
    LaunchedEffect(imagePicker.pendingRequestKey, imagePicker.pendingUris, content != null) {
        val uris = imagePicker.pendingUris
        if (uris.isEmpty() || content == null) return@LaunchedEffect
        if (imagePicker.pendingRequestKey == imageRequestKey) viewModel.addImages(uris)
        imagePicker.consume()
    }

    val focusedEditor = content?.focusedKey?.let { key ->
        editors[key].takeIf { content.blocks.any { it.key == key && it.type == WorkspaceBlockType.TEXT } }
    }
    val formatState = WorkspaceFormatState(
        enabled = focusedEditor != null,
        bold = focusedEditor?.currentSpanStyle?.fontWeight == FontWeight.Bold && focusedEditor.headingLevel() == null,
        italic = focusedEditor?.currentSpanStyle?.fontStyle == FontStyle.Italic,
        underline = focusedEditor?.currentSpanStyle?.textDecoration == TextDecoration.Underline,
        headingLevel = focusedEditor?.headingLevel(),
        list = focusedEditor?.isUnorderedList == true,
    )

    val removeBlock: (Long) -> Unit = { key ->
        viewModel.remove(key)
        snackbar.show(
            message = resources.getString(R.string.workspace_block_removed),
            type = SnackbarType.Info,
            actionLabel = resources.getString(R.string.workspace_undo),
            withDismissAction = false,
            onAction = { viewModel.restoreLastRemoved() },
        )
    }

    AppScreenScaffold(
        modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            SecondaryTopBar(
                title = stringResource(if (note == null) R.string.workspace_new_title else R.string.workspace),
                onBackClick = closeSaving,
                actions = {
                    IconAction(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = stringResource(CoreUiR.string.more_options),
                        onClick = { showMoreOptions = true },
                        feedback = true,
                    )
                },
                scrollBehavior = scrollBehavior,
            )
        },
        snackbarHost = { AppSnackbarHost(snackbar.hostState, Modifier.padding(bottom = 72.dp)) },
        contentOverlay = { padding ->
            if (content != null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .navigationBarsPadding()
                        .imePadding()
                        .padding(bottom = 12.dp),
                    contentAlignment = Alignment.BottomCenter,
                ) {
                    WorkspaceFloatingBar(
                        mode = barMode,
                        format = formatState,
                        onFormatToggle = {
                            barMode = if (barMode == WorkspaceBarMode.FORMAT) {
                                WorkspaceBarMode.ACTIONS
                            } else {
                                WorkspaceBarMode.FORMAT
                            }
                        },
                        onBold = { focusedEditor?.toggleSpanStyle(SpanStyle(fontWeight = FontWeight.Bold)) },
                        onItalic = { focusedEditor?.toggleSpanStyle(SpanStyle(fontStyle = FontStyle.Italic)) },
                        onUnderline = {
                            focusedEditor?.toggleSpanStyle(SpanStyle(textDecoration = TextDecoration.Underline))
                        },
                        onHeading = { level -> focusedEditor?.toggleHeading(level) },
                        onList = { focusedEditor?.toggleUnorderedList() },
                        onAddTodo = { viewModel.insert(WorkspaceBlockType.TODO) },
                        onRecord = requestRecording,
                        onAdd = { showAddSheet = true },
                        recordingContent = {
                            WorkspaceRecordingControls(
                                elapsedMs = recordingElapsedMs ?: 0L,
                                onDiscard = {
                                    audio.cancelRecording()
                                    barMode = WorkspaceBarMode.ACTIONS
                                },
                                onFinish = finishRecording,
                            )
                        },
                    )
                }
            }
        },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(padding)
                .imePadding(),
        ) {
            if (content == null) {
                CircularProgressIndicator(Modifier.align(Alignment.Center))
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 160.dp),
                ) {
                    item(key = "meta", contentType = "meta") {
                        WorkspaceMetaRow(
                            timestamp = content.note?.timestamp,
                            folderName = noteFolders.firstOrNull { it.id == content.folderId }?.name,
                        )
                    }
                    itemsIndexed(
                        items = content.blocks,
                        key = { _, block -> block.key },
                        contentType = { _, block -> block.type },
                    ) { index, block ->
                        val blockActions = listOf(
                            CustomAccessibilityAction(stringResource(R.string.workspace_move_up)) {
                                viewModel.move(index, index - 1)
                                true
                            },
                            CustomAccessibilityAction(stringResource(R.string.workspace_move_down)) {
                                viewModel.move(index, index + 1)
                                true
                            },
                            CustomAccessibilityAction(stringResource(R.string.workspace_remove_block)) {
                                removeBlock(block.key)
                                true
                            },
                        )
                        val dragHandle = Modifier.workspaceDragHandle(reorder, block.key)
                        Box(
                            modifier = Modifier
                                .then(if (reorder.liftedKey == block.key) Modifier else Modifier.animateItem())
                                .workspaceReorderableItem(reorder, block.key)
                                .then(if (block.isEmbedded()) dragHandle else Modifier)
                                .fillMaxWidth()
                                .padding(vertical = if (block.type == WorkspaceBlockType.TEXT || block.type == WorkspaceBlockType.TODO) 0.dp else 6.dp),
                        ) {
                            when (block.type) {
                                WorkspaceBlockType.TEXT -> WorkspaceTextBlock(
                                    block = block,
                                    editor = editors.getOrPut(block.key) { RichTextState() },
                                    focused = content.focusedKey == block.key,
                                    placeholder = stringResource(R.string.workspace_text_hint)
                                        .takeIf { content.blocks.size == 1 },
                                    onHtmlChange = { viewModel.updateText(block.key, it) },
                                    onFocus = { viewModel.onFocus(block.key) },
                                )
                                WorkspaceBlockType.TODO -> WorkspaceTodoBlock(
                                    block = block,
                                    focused = content.focusedKey == block.key,
                                    onTextChange = { viewModel.updateTodo(block.key, it) },
                                    onToggle = {
                                        hapticToggle()
                                        viewModel.toggleTodo(block.key)
                                    },
                                    onFocus = { viewModel.onFocus(block.key) },
                                    onSubmit = { viewModel.insert(WorkspaceBlockType.TODO, afterKey = block.key) },
                                    onRemoveEmpty = { viewModel.convertTodoToText(block.key) },
                                    checkboxModifier = dragHandle,
                                    modifier = Modifier.semantics { customActions = blockActions },
                                )
                                WorkspaceBlockType.IMAGE -> WorkspaceImageBlock(
                                    block = block,
                                    onOpen = { viewerFileName = block.fileName },
                                    onOptions = { optionsForKey = block.key },
                                    modifier = Modifier.semantics { customActions = blockActions },
                                )
                                WorkspaceBlockType.AUDIO -> WorkspaceAudioBlock(
                                    block = block,
                                    loaded = loadedAudio == block.fileName,
                                    playing = playingAudio == block.fileName,
                                    positionMs = playbackPositionMs,
                                    onTogglePlayback = {
                                        if (!audio.togglePlayback(block.fileName)) {
                                            snackbar.show(
                                                resources.getString(R.string.recording_error_play),
                                                SnackbarType.Error,
                                            )
                                        }
                                    },
                                    onSeek = { audio.seekTo(block.fileName, it) },
                                    onOptions = { optionsForKey = block.key },
                                    modifier = Modifier.semantics { customActions = blockActions },
                                )
                                WorkspaceBlockType.REMINDER -> content.reminder?.let { reminder ->
                                    WorkspaceReminderBlock(
                                        reminder = reminder,
                                        onEdit = { showReminderSheet = true },
                                        onOptions = { optionsForKey = block.key },
                                        modifier = Modifier.semantics { customActions = blockActions },
                                    )
                                }
                            }
                        }
                        val next = content.blocks.getOrNull(index + 1)
                        if (block.isEmbedded() && next?.isEmbedded() == true) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(20.dp)
                                    .clearAndSetSemantics {}
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                    ) { viewModel.insertTextAt(index + 1) },
                            )
                        }
                    }
                }
            }
        }
    }

    LaunchedEffect(content?.blocks?.map { it.key }) {
        val keys = content?.blocks?.map { it.key }?.toSet() ?: return@LaunchedEffect
        audio.stopIfMissing(content.blocks.mapTo(mutableSetOf()) { it.fileName })
        editors.keys.filter { it !in keys }.forEach { editors.remove(it) }
    }

    viewerFileName?.let { fileName ->
        NoteImageViewer(fileName = fileName, onDismiss = { viewerFileName = null })
    }

    if (showAddSheet && content != null) {
        WorkspaceAddSheet(
            reminderEnabled = !content.blocks.hasReminder(),
            onSelect = { option ->
                showAddSheet = false
                when (option) {
                    WorkspaceAddOption.PHOTOS -> imagePicker.launch(imageRequestKey)
                    WorkspaceAddOption.TODO -> viewModel.insert(WorkspaceBlockType.TODO)
                    WorkspaceAddOption.AUDIO -> requestRecording()
                    WorkspaceAddOption.REMINDER -> showReminderSheet = true
                }
            },
            onDismiss = { showAddSheet = false },
        )
    }

    if (showReminderSheet && content != null) {
        WorkspaceReminderSheet(
            initial = content.reminder,
            onSave = { draft ->
                showReminderSheet = false
                viewModel.setReminder(
                    draft.toReminderData(
                        noteId = content.note?.id ?: 0,
                        now = System.currentTimeMillis(),
                        existing = content.reminder,
                    ),
                )
            },
            onRemove = if (content.reminder != null) {
                {
                    showReminderSheet = false
                    viewModel.setReminder(null)
                }
            } else {
                null
            },
            onDismiss = { showReminderSheet = false },
        )
    }

    val optionsBlockIndex = content?.blocks?.indexOfFirst { it.key == optionsForKey } ?: -1
    if (content != null && optionsBlockIndex >= 0) {
        val key = content.blocks[optionsBlockIndex].key
        OptionsDialog(
            title = stringResource(R.string.workspace_block_options),
            options = listOf(
                OptionsDialogItem(
                    label = stringResource(R.string.workspace_move_up),
                    icon = Icons.Default.ArrowUpward,
                    enabled = optionsBlockIndex > 0,
                    onClick = { viewModel.move(optionsBlockIndex, optionsBlockIndex - 1) },
                ),
                OptionsDialogItem(
                    label = stringResource(R.string.workspace_move_down),
                    icon = Icons.Default.ArrowDownward,
                    enabled = optionsBlockIndex < content.blocks.lastIndex,
                    onClick = { viewModel.move(optionsBlockIndex, optionsBlockIndex + 1) },
                ),
                OptionsDialogItem(
                    label = stringResource(R.string.workspace_insert_text_below),
                    icon = Icons.Default.TextFields,
                    onClick = { viewModel.insertTextAt(optionsBlockIndex + 1) },
                ),
                OptionsDialogItem(
                    label = stringResource(R.string.workspace_remove_block),
                    icon = Icons.Default.Delete,
                    destructive = true,
                    onClick = { removeBlock(key) },
                ),
            ),
            onDismiss = { optionsForKey = null },
        )
    }

    if (showFolderDialog && noteFolders.isNotEmpty() && content != null) {
        val folderOptions = listOf(FolderSelectionOption(null, stringResource(R.string.note_move_to_folder_none))) +
            noteFolders.map { FolderSelectionOption(it.id, it.name) }
        SettingsSelectionSheet(
            onDismiss = { showFolderDialog = false },
            title = stringResource(R.string.note_folder_picker_title),
            options = folderOptions,
            selectedOption = folderOptions.firstOrNull { it.id == content.folderId } ?: folderOptions.first(),
            onSelected = { option -> viewModel.setFolder(option.id) },
            optionKey = { it.id ?: -1L },
            optionLabel = { it.label },
        )
    }

    if (showMoreOptions) {
        OptionsDialog(
            title = stringResource(CoreUiR.string.more_options),
            options = listOfNotNull(
                OptionsDialogItem(
                    label = stringResource(R.string.note_folder_action_description),
                    icon = Icons.Default.Folder,
                    onClick = { showFolderDialog = true },
                ).takeIf { noteFolders.isNotEmpty() },
                OptionsDialogItem(
                    label = stringResource(R.string.note_close_without_saving),
                    icon = Icons.Default.Close,
                    onClick = closeDiscarding,
                ),
            ),
            onDismiss = { showMoreOptions = false },
        )
    }
}

private fun WorkspaceBlockUi.isEmbedded(): Boolean =
    type == WorkspaceBlockType.IMAGE || type == WorkspaceBlockType.AUDIO || type == WorkspaceBlockType.REMINDER

@Composable
private fun WorkspaceMetaRow(timestamp: Long?, folderName: String?) {
    val formatter = remember { DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT) }
    val parts = listOfNotNull(
        timestamp?.takeIf { it > 0 }?.let {
            formatter.format(Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()))
        },
        folderName,
    )
    if (parts.isEmpty()) return
    Text(
        text = parts.joinToString("  |  "),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(bottom = 12.dp),
    )
}
