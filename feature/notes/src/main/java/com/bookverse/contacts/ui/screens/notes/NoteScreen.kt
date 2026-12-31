package com.bookverse.contacts.ui.screens.notes

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import com.bookverse.contacts.feature.notes.R
import com.bookverse.contacts.core.ui.R as CoreUiR
import com.bookverse.contacts.ui.components.AppScreenScaffold as Scaffold
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.ui.graphics.SolidColor
import com.bookverse.contacts.ui.components.AppButton
import com.bookverse.contacts.ui.components.AppButtonVariant
import com.mohamedrejeb.richeditor.ui.BasicRichTextEditor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bookverse.contacts.data.notes.Note
import com.bookverse.contacts.domain.notes.NoteTitlePolicy
import com.bookverse.contacts.domain.notes.SharedNoteDraft
import com.bookverse.contacts.integration.NotesViewModelFactory
import com.bookverse.contacts.ui.components.AppSnackbarHost
import com.bookverse.contacts.ui.components.ColorPickerDialog
import com.bookverse.contacts.ui.components.FormSheet
import com.bookverse.contacts.ui.components.MessageDialog
import com.bookverse.contacts.ui.components.OptionsDialog
import com.bookverse.contacts.ui.components.OptionsDialogItem
import com.bookverse.contacts.ui.components.SecondaryTopBar
import com.bookverse.contacts.ui.screens.settings.SettingsSelectionSheet
import com.bookverse.contacts.ui.components.SnackbarType
import com.bookverse.contacts.ui.components.rememberAppSnackbarState
import com.bookverse.contacts.ui.components.TextField
import com.bookverse.contacts.ui.viewmodel.AppSettingsViewModel
import com.bookverse.contacts.ui.viewmodel.NotesViewModel
import com.composables.icons.lucide.Code
import com.composables.icons.lucide.Lucide
import com.mohamedrejeb.richeditor.model.rememberRichTextState
import com.mohamedrejeb.richeditor.ui.BasicRichText

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoteScreen(
    note: Note?,
    onSave: (Note) -> Unit,
    onCancel: () -> Unit,
    appSettingsViewModel: AppSettingsViewModel = viewModel(),
    draft: SharedNoteDraft? = null,
    onDraftLoaded: () -> Unit = {},
    editorHandle: NoteEditorHandle? = null,
) {
    val backgroundColor = MaterialTheme.colorScheme.background
    val textColor = MaterialTheme.colorScheme.onBackground
    val editorState = if (note?.isLocked == true) remember { com.mohamedrejeb.richeditor.model.RichTextState() } else rememberRichTextState()
    val protectedDraft = if (note?.isLocked == true) com.bookverse.contacts.ui.auth.encryptedDraft("note-draft-${note.id}", appSettingsViewModel) else null
    val draftFields = protectedDraft?.fields?.collectAsStateWithLifecycle()?.value
    var restoredDraft by remember { mutableStateOf(false) }
    var editorLoaded by rememberSaveable(note?.id) { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }
    val context = LocalContext.current
    val resources = LocalResources.current
    val notesViewModel: NotesViewModel = viewModel(
        factory = NotesViewModelFactory(context)
    )
    val noteFolders by notesViewModel.noteFolders.collectAsStateWithLifecycle()
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    val baselineHtmlState = remember { mutableStateOf<String?>(null) }
    var isEditing by rememberSaveable { mutableStateOf(note == null) }
    var selectedFolderId by rememberSaveable(note?.id) { mutableStateOf(note?.folderId) }
    var showFolderDialog by remember { mutableStateOf(false) }

    val isLink = editorState.isLink


    var showColorDialog by remember { mutableStateOf(false) }
    var selectedColor by remember { mutableStateOf(Color.Black) }
    var showLinkDialog by remember { mutableStateOf(false) }
    var linkUrl by remember { mutableStateOf("") }

    var showValidationDialog by remember { mutableStateOf(false) }
    var validationMessage by remember { mutableStateOf("") }
    var showMarkdownPreview by rememberSaveable { mutableStateOf(false) }
    var showMoreOptions by remember { mutableStateOf(false) }
    var showSaveDraftDialog by rememberSaveable { mutableStateOf(false) }
    val snackbar = rememberAppSnackbarState()
    if (protectedDraft != null) com.bookverse.contacts.ui.auth.ReportDraftFailure(protectedDraft, snackbar)
    val imagePicker = LocalNoteImagePicker.current ?: rememberNoteImagePicker()
    val imageRequestKey = rememberSaveable(note?.id) {
        "note-${note?.id ?: java.util.UUID.randomUUID()}"
    }
    var imageFileNames by rememberSaveable(note?.id) { mutableStateOf(listOf<String>()) }
    var savedImageFileNames by rememberSaveable(note?.id) { mutableStateOf(listOf<String>()) }
    var imagesLoaded by rememberSaveable(note?.id) { mutableStateOf(note == null) }
    var importingImages by remember { mutableStateOf(false) }
    var openedImage by rememberSaveable { mutableStateOf<String?>(null) }

    LaunchedEffect(note?.id, imagesLoaded) {
        val noteId = note?.id
        if (!imagesLoaded && noteId != null) {
            val stored = notesViewModel.getNoteImageFileNames(noteId)
            savedImageFileNames = stored
            imageFileNames = stored
            imagesLoaded = true
        }
    }

    LaunchedEffect(imagePicker.pendingRequestKey, imagePicker.pendingUris, imagesLoaded) {
        val uris = imagePicker.pendingUris
        if (uris.isEmpty() || !imagesLoaded) return@LaunchedEffect
        if (imagePicker.pendingRequestKey != imageRequestKey) {
            imagePicker.consume()
            return@LaunchedEffect
        }
        importingImages = true
        try {
            val imported = notesViewModel.importNoteImages(uris)
            imageFileNames = imageFileNames + imported
            imagePicker.consume()
            if (imported.size < uris.size) {
                snackbar.show(
                    message = resources.getString(R.string.note_image_import_error),
                    type = SnackbarType.Error,
                )
            }
        } finally {
            importingImages = false
        }
    }

    fun unsavedImageFileNames(): List<String> =
        imageFileNames.filter { it !in savedImageFileNames }

    fun removeImage(fileName: String) {
        imageFileNames = imageFileNames - fileName
        if (fileName !in savedImageFileNames) {
            notesViewModel.discardUnsavedNoteImages(listOf(fileName))
        }
    }

    fun cancelEditing() {
        notesViewModel.discardUnsavedNoteImages(unsavedImageFileNames())
        onCancel()
    }
    val markdownPreviewState = if (note?.isLocked == true) remember { com.mohamedrejeb.richeditor.model.RichTextState() } else rememberRichTextState()

    fun normalizeHtml(html: String): String = html.trim().replace(Regex("\\s+"), " ")

    fun hasChanges(): Boolean {
        val baseline = baselineHtmlState.value
        val currentPlain = editorState.toText().trim()
        val imagesChanged = imagesLoaded && imageFileNames != savedImageFileNames
        if (note == null) return currentPlain.isNotEmpty() || imagesChanged
        if (baseline == null) return false
        val current = normalizeHtml(editorState.toHtml())
        return current != baseline || imagesChanged
    }

    fun performSave() {
        val contentPlain = editorState.toText().trim()
        if (contentPlain.isEmpty()) {
            validationMessage = resources.getString(R.string.note_validation_empty_content_message)
            showValidationDialog = true
            return
        }
        val trimmedTitle = NoteTitlePolicy.titleFor(contentPlain, note?.title ?: draft?.subject)
        val now = System.currentTimeMillis()
        val updatedNote = note?.copy(
            title = trimmedTitle,
            content = editorState.toHtml(),
            timestamp = now,
            createdAt = note.createdAt.takeIf { it > 0L } ?: now,
            updatedAt = now,
            folderId = selectedFolderId
        ) ?: Note(
            title = trimmedTitle,
            content = editorState.toHtml(),
            isChecklist = false,
            folderId = selectedFolderId,
            createdAt = now,
            updatedAt = now
        )
        protectedDraft?.clear()
        if (imagesLoaded) {
            if (updatedNote.id == 0L) {
                notesViewModel.attachImagesToNextNewNote(imageFileNames)
            } else if (imageFileNames != savedImageFileNames) {
                notesViewModel.saveNoteImages(updatedNote.id, imageFileNames)
            }
        }
        onSave(updatedNote)
    }

    fun handleBack() {
        if (draft != null && hasChanges()) {
            showSaveDraftDialog = true
        } else if (hasChanges()) {
            performSave()
        } else {
            cancelEditing()
        }
    }

    fun toggleMarkdownPreview() {
        showMarkdownPreview = !showMarkdownPreview
        if (showMarkdownPreview) {
            markdownPreviewState.setMarkdown(editorState.toText())
        }
    }

    LaunchedEffect(note?.id, draftFields != null) {
        if (protectedDraft != null && draftFields == null) return@LaunchedEffect
        if (note == null && draft != null) {
            if (!editorLoaded) {
                editorState.setText(draft.body)
                editorLoaded = true
                if (draft.shortened) {
                    snackbar.show(resources.getString(R.string.note_shared_text_shortened), SnackbarType.Warning)
                }
                onDraftLoaded()
            }
            return@LaunchedEffect
        }
        val html = draftFields?.get("html") ?: note?.content.orEmpty()
        if (protectedDraft != null || !editorLoaded) editorState.setHtml(html)
        editorLoaded = true
        baselineHtmlState.value = normalizeHtml(note?.content.orEmpty())
        protectedDraft?.initialize(mapOf("html" to html))
        restoredDraft = true
    }
    LaunchedEffect(protectedDraft, restoredDraft) {
        if (protectedDraft != null && restoredDraft) {
            androidx.compose.runtime.snapshotFlow { editorState.toHtml() }.collect { html ->
                protectedDraft.update(mapOf("html" to html))
            }
        }
    }

    LaunchedEffect(isEditing) {
        if (isEditing) {
            showMarkdownPreview = false
            focusRequester.requestFocus()
            editorState.selection = TextRange(editorState.annotatedString.length)
            keyboardController?.show()
        } else {
            focusManager.clearFocus(force = true)
            keyboardController?.hide()
            showColorDialog = false
            showLinkDialog = false
        }
    }

    BackHandler {
        handleBack()
    }

    val saveOpenNote by rememberUpdatedState({ if (hasChanges()) performSave() })
    DisposableEffect(editorHandle) {
        val save = { saveOpenNote() }
        editorHandle?.attach(save)
        onDispose { editorHandle?.detach(save) }
    }

    val scrollBehavior = com.bookverse.contacts.ui.components.rememberAppBarScrollBehavior(expandable = false)

    Box(modifier = Modifier.fillMaxSize()) {
    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        snackbarHost = { AppSnackbarHost(snackbar.hostState) },
        topBar = {
            SecondaryTopBar(
                title = if (note != null) stringResource(R.string.edit_note) else stringResource(R.string.create_note),
                onBackClick = { handleBack() },
                actions = {
                    if (note != null && isEditing) {
                        IconAction(
                            imageVector = Icons.Default.Lock,
                            contentDescription = stringResource(R.string.lock),
                            onClick = { isEditing = false }
                        )
                    }
                    if (note != null && !isEditing) {
                        IconAction(
                            imageVector = Icons.Default.LockOpen,
                            contentDescription = stringResource(R.string.unlock),
                            onClick = { isEditing = true }
                        )
                    }
                    IconAction(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = stringResource(CoreUiR.string.more_options),
                        onClick = { showMoreOptions = true },
                        feedback = true
                    )
                },
                scrollBehavior = scrollBehavior
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(backgroundColor)
                .padding(padding)
        ) {
            if (showColorDialog && isEditing) {
                ColorPickerDialog(
                    initialColor = selectedColor,
                    onColorSelected = {
                        selectedColor = it; editorState.toggleSpanStyle(
                        SpanStyle(
                            color = it
                        )
                    ); showColorDialog = false
                    },
                    onDismiss = { showColorDialog = false },
                    appSettingsViewModel = appSettingsViewModel
                )
            }
            if (showLinkDialog && isEditing) {
                val initialLinkUrl = remember { linkUrl }
                FormSheet(
                    title = stringResource(R.string.dialog_link_title),
                    onDismiss = { showLinkDialog = false },
                    onConfirm = {
                        if (linkUrl.isNotBlank()) {
                            if (isLink) editorState.updateLink(url = linkUrl) else editorState.addLinkToSelection(
                                url = linkUrl
                            )
                        }
                        showLinkDialog = false
                    },
                    confirmLabel = stringResource(CoreUiR.string.apply),
                    hasUnsavedChanges = linkUrl != initialLinkUrl,
                ) {
                    TextField(
                        value = linkUrl,
                        onValueChange = { linkUrl = it },
                        label = stringResource(R.string.dialog_link_label),
                        modifier = Modifier.fillMaxWidth(),
                        keyboardType = KeyboardType.Uri,
                    )
                    if (isLink) {
                        AppButton(
                            text = stringResource(R.string.dialog_link_remove),
                            onClick = {
                                editorState.removeLink()
                                showLinkDialog = false
                            },
                            modifier = Modifier.fillMaxWidth(),
                            variant = AppButtonVariant.Destructive,
                        )
                    }
                }
            }
            if (showSaveDraftDialog) {
                MessageDialog(
                    title = stringResource(R.string.note_shared_save_title),
                    message = stringResource(R.string.note_shared_save_message),
                    buttonText = stringResource(CoreUiR.string.save),
                    onButtonClick = {
                        showSaveDraftDialog = false
                        performSave()
                    },
                    secondaryButtonText = stringResource(CoreUiR.string.form_discard_action),
                    onSecondaryButtonClick = {
                        showSaveDraftDialog = false
                        cancelEditing()
                    },
                    onDismiss = { showSaveDraftDialog = false },
                )
            }
            if (showValidationDialog) {
                MessageDialog(
                    title = stringResource(R.string.reminder_validation_error_title),
                    message = validationMessage,
                    buttonText = stringResource(CoreUiR.string.understood),
                    onButtonClick = { showValidationDialog = false },
                    onDismiss = { showValidationDialog = false },
                )
            }
            NoteImagesStrip(
                fileNames = imageFileNames,
                editable = isEditing,
                importing = importingImages,
                onOpen = { openedImage = it },
                onRemove = { removeImage(it) },
                modifier = Modifier.fillMaxWidth(),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp)
                    .imePadding()
                    .then(
                        if (!isEditing) {
                            Modifier.pointerInput(Unit) {
                                awaitEachGesture {
                                    awaitFirstDown(
                                        requireUnconsumed = false,
                                        pass = PointerEventPass.Initial
                                    )
                                    if (waitForUpOrCancellation(pass = PointerEventPass.Initial) == null) {
                                        return@awaitEachGesture
                                    }

                                    val secondDown = withTimeoutOrNull(viewConfiguration.doubleTapTimeoutMillis) {
                                        awaitFirstDown(
                                            requireUnconsumed = false,
                                            pass = PointerEventPass.Initial
                                        )
                                    } ?: return@awaitEachGesture

                                    secondDown.consume()
                                    val secondUp = waitForUpOrCancellation(pass = PointerEventPass.Initial)
                                    if (secondUp != null) {
                                        secondUp.consume()
                                        isEditing = true
                                    }
                                }
                            }
                        } else {
                            Modifier
                        }
                    )
            ) {
                val richTextStyle = TextStyle(
                    fontSize = 18.sp,
                    color = textColor,
                    fontFamily = MaterialTheme.typography.headlineLarge.fontFamily
                )
                if (isEditing) {
                    BasicRichTextEditor(
                        state = editorState,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = 8.dp, bottom = 76.dp)
                            .focusRequester(focusRequester),
                        textStyle = richTextStyle,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences,
                            autoCorrectEnabled = true,
                            keyboardType = KeyboardType.Text,
                            imeAction = ImeAction.Default
                        ),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        decorationBox = { innerTextField ->
                            Box(Modifier.fillMaxSize()) {
                                if (editorState.annotatedString.text.isEmpty()) {
                                    Text(
                                        text = stringResource(R.string.workspace_text_hint),
                                        style = richTextStyle,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                innerTextField()
                            }
                        },
                    )
                } else if (showMarkdownPreview) {
                    SelectionContainer {
                        BasicRichText(
                            state = markdownPreviewState,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(top = 8.dp)
                                .verticalScroll(rememberScrollState()),
                            style = richTextStyle
                        )
                    }
                } else {
                    SelectionContainer {
                        BasicRichText(
                            state = editorState,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(top = 8.dp)
                                .verticalScroll(rememberScrollState()),
                            style = richTextStyle
                        )
                    }
                }
            }
        }
    }

    if (isEditing) {
        NoteFormatBar(
            editorState = editorState,
            selectedColor = selectedColor,
            imageEnabled = imagesLoaded && !importingImages,
            onPickColor = { showColorDialog = true },
            onAddImage = { imagePicker.launch(imageRequestKey) },
            onEditLink = { showLinkDialog = true },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 12.dp),
        )
    }

    openedImage?.let { fileName ->
        NoteImageViewer(fileName = fileName, onDismiss = { openedImage = null })
    }
    }

    if (showFolderDialog && noteFolders.isNotEmpty()) {
        val folderOptions = listOf(FolderSelectionOption(null, stringResource(R.string.note_move_to_folder_none))) +
            noteFolders.map { FolderSelectionOption(it.id, it.name) }
        val selectedOption = folderOptions.firstOrNull { it.id == selectedFolderId } ?: folderOptions.first()
        SettingsSelectionSheet(
            onDismiss = { showFolderDialog = false },
            title = stringResource(R.string.note_folder_picker_title),
            options = folderOptions,
            selectedOption = selectedOption,
            onSelected = { option -> selectedFolderId = option.id },
            optionKey = { it.id ?: -1L },
            optionLabel = { it.label },
        )
    }

    if (showMoreOptions) {
        val options = listOfNotNull(
            if (noteFolders.isNotEmpty() && note == null) {
                OptionsDialogItem(
                    label = stringResource(R.string.note_folder_action_description),
                    icon = Icons.Default.Folder,
                    onClick = { showFolderDialog = true }
                )
            } else {
                null
            },
            if (note != null && !isEditing) {
                OptionsDialogItem(
                    label = stringResource(R.string.note_markdown_preview),
                    icon = Lucide.Code,
                    selected = showMarkdownPreview,
                    onClick = { toggleMarkdownPreview() }
                )
            } else {
                null
            },
            if (isEditing && imagesLoaded && !importingImages) {
                OptionsDialogItem(
                    label = stringResource(R.string.note_image_add),
                    icon = Icons.Filled.AddPhotoAlternate,
                    onClick = { imagePicker.launch(imageRequestKey) }
                )
            } else {
                null
            },
            if (isEditing) {
                OptionsDialogItem(
                    label = stringResource(CoreUiR.string.save),
                    icon = Icons.Default.Check,
                    onClick = { performSave() }
                )
            } else {
                null
            },
            if (isEditing) {
                OptionsDialogItem(
                    label = stringResource(R.string.note_close_without_saving),
                    icon = Icons.Default.Close,
                    onClick = { cancelEditing() }
                )
            } else {
                null
            }
        )
        OptionsDialog(
            title = stringResource(CoreUiR.string.more_options),
            options = options,
            onDismiss = { showMoreOptions = false },
        )
    }
}
