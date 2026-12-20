package com.bookverse.contacts.ui.screens.notes

import android.Manifest
import android.content.pm.PackageManager
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bookverse.contacts.core.ui.R as CoreUiR
import com.bookverse.contacts.data.notes.Note
import com.bookverse.contacts.data.notes.RecordingData
import com.bookverse.contacts.diagnostics.DiagnosticEvent
import com.bookverse.contacts.diagnostics.DiagnosticLog
import com.bookverse.contacts.feature.notes.R
import com.bookverse.contacts.integration.NotesViewModelFactory
import com.bookverse.contacts.settings.LocaleController
import com.bookverse.contacts.speech.SpeechLanguageCatalog
import com.bookverse.contacts.speech.TranscriptionError
import com.bookverse.contacts.speech.TranscriptionProfile
import com.bookverse.contacts.speech.TranscriptionSession
import com.bookverse.contacts.ui.components.AppScreenScaffold as Scaffold
import com.bookverse.contacts.ui.components.AppSnackbarHost
import com.bookverse.contacts.ui.components.ConfirmDialog
import com.bookverse.contacts.ui.components.MessageDialog
import com.bookverse.contacts.ui.components.NoteTitle
import com.bookverse.contacts.ui.components.SecondaryTopBar
import com.bookverse.contacts.ui.components.rememberAppSnackbarState
import com.bookverse.contacts.ui.screens.notes.workspace.formatAudioTime
import com.bookverse.contacts.ui.screens.settings.SettingsSelectionSheet
import com.bookverse.contacts.ui.theme.AppChrome
import com.bookverse.contacts.ui.viewmodel.AppSettingsViewModel
import com.bookverse.contacts.ui.viewmodel.NotesViewModel
import com.bookverse.contacts.utils.ClipboardUtils
import com.bookverse.contacts.utils.isUnsavedRecordingClip
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Mic
import java.io.File
import java.io.IOException
import kotlin.time.Duration.Companion.milliseconds

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecordingScreen(
    note: Note?,
    recordingData: RecordingData?,
    onSave: (Note, RecordingData?) -> Unit,
    onCancel: () -> Unit,
    appSettingsViewModel: AppSettingsViewModel = viewModel()
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val backgroundColor = MaterialTheme.colorScheme.background
    val textColor = MaterialTheme.colorScheme.onBackground
    val accentColor = MaterialTheme.colorScheme.primary
    val notesViewModel: NotesViewModel = viewModel(
        factory = NotesViewModelFactory(context)
    )
    val noteFolders by notesViewModel.noteFolders.collectAsStateWithLifecycle()
    var selectedFolderId by rememberSaveable(note?.id) { mutableStateOf(note?.folderId) }
    var showFolderDialog by remember { mutableStateOf(false) }

    var title by remember { mutableStateOf(note?.title ?: "") }
    val originalTitle = remember { note?.title ?: "" }
    val originalRecordingData = remember { recordingData }
    val focusRequester = remember { FocusRequester() }

    var isRecording by remember { mutableStateOf(false) }
    var isPlaying by remember { mutableStateOf(false) }
    var isPaused by remember { mutableStateOf(false) }
    var recordingDuration by remember { mutableLongStateOf(recordingData?.duration ?: 0L) }
    var currentRecordingData by remember { mutableStateOf(recordingData) }

    var mediaRecorder by remember { mutableStateOf<MediaRecorder?>(null) }
    var mediaPlayer by remember { mutableStateOf<MediaPlayer?>(null) }
    var audioFile by remember { mutableStateOf<File?>(null) }

    var showValidationDialog by remember { mutableStateOf(false) }
    var validationMessage by remember { mutableStateOf("") }
    var showPermissionDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showDiscardDialog by remember { mutableStateOf(false) }

    val canTranscribe = remember { TranscriptionSession.canTranscribeFiles(context) }
    var transcriptionSession by remember { mutableStateOf<TranscriptionSession?>(null) }
    var isTranscribing by remember { mutableStateOf(false) }
    var partialTranscription by remember { mutableStateOf("") }
    var transcriptionProgress by remember { mutableFloatStateOf(0f) }
    var showLanguageSheet by remember { mutableStateOf(false) }
    var transcriptionLanguageCode by rememberSaveable {
        mutableStateOf(SpeechLanguageCatalog.languageFor(LocaleController.effectiveLocale(context)).code)
    }
    val transcriptionLanguage = SpeechLanguageCatalog.languages.firstOrNull { it.code == transcriptionLanguageCode }
        ?: SpeechLanguageCatalog.languages.first()

    val recordingTimer = remember { mutableLongStateOf(0L) }
    var currentDuration by remember { mutableLongStateOf(0L) }

    val protectedDraft = if (note?.isLocked == true) com.bookverse.contacts.ui.auth.encryptedDraft("recording-draft-${note.id}", appSettingsViewModel) else null
    val recordingSnapshot: () -> Map<String, String> = {
        val recording = currentRecordingData
        mapOf("title" to title, "path" to recording?.filePath.orEmpty(), "id" to recording?.id.toString(), "noteId" to recording?.noteId.toString(), "duration" to recordingDuration.toString(), "createdAt" to recording?.createdAt.toString(), "transcription" to recording?.transcription.orEmpty(), "transcribed" to recording?.isTranscribed.toString())
    }
    val snackbar = rememberAppSnackbarState()
    com.bookverse.contacts.ui.auth.BindProtectedDraft(
        draft = protectedDraft,
        snackbar = snackbar,
        snapshot = recordingSnapshot,
        restore = { fields ->
            title = fields["title"].orEmpty()
            recordingDuration = fields["duration"]?.toLongOrNull() ?: 0L
            currentRecordingData = fields["path"]?.takeIf { it.isNotBlank() }?.let { path ->
                RecordingData(
                    id = fields["id"]?.toLongOrNull() ?: 0,
                    noteId = fields["noteId"]?.toLongOrNull() ?: note?.id ?: 0,
                    filePath = path,
                    duration = recordingDuration,
                    createdAt = fields["createdAt"]?.toLongOrNull() ?: System.currentTimeMillis(),
                    transcription = fields["transcription"].orEmpty(),
                    isTranscribed = fields["transcribed"].toBoolean(),
                )
            }
            audioFile = currentRecordingData?.let { File(it.filePath) }
        },
    )

    LaunchedEffect(isRecording) {
        if (isRecording) {
            while (isRecording) {
                currentDuration = System.currentTimeMillis() - recordingTimer.longValue
                kotlinx.coroutines.delay(100.milliseconds)
            }
        }
    }

    fun hasChanges(): Boolean {
        if (note == null) return title.trim().isNotEmpty() || currentRecordingData != null
        if (title.trim() != originalTitle) return true
        if (currentRecordingData?.filePath != originalRecordingData?.filePath) return true
        if (currentRecordingData?.transcription != originalRecordingData?.transcription) return true
        return false
    }

    fun hasAudioPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun createAudioFile(): File {
        val recordingsDir = File(context.filesDir, "recordings")
        if (!recordingsDir.exists()) {
            recordingsDir.mkdirs()
        }
        return File(recordingsDir, "recording_${System.currentTimeMillis()}.m4a")
    }

    fun cancelTranscription() {
        transcriptionSession?.cancel()
        transcriptionSession = null
        isTranscribing = false
        partialTranscription = ""
    }

    fun startTranscription() {
        val recording = currentRecordingData ?: return
        if (!hasAudioPermission()) {
            showPermissionDialog = true
            return
        }
        cancelTranscription()
        val filePath = recording.filePath
        var collected = ""
        var failed = false
        transcriptionProgress = 0f
        isTranscribing = true
        val session = TranscriptionSession(
            context = context,
            profile = TranscriptionProfile.FILE,
            languageCode = transcriptionLanguage.code,
            audioFilePath = filePath,
            onResult = { segment ->
                collected = listOf(collected, segment.trim()).filter(String::isNotBlank).joinToString(" ")
                currentRecordingData?.takeIf { it.filePath == filePath }?.let { current ->
                    currentRecordingData = current.copy(transcription = collected, isTranscribed = true)
                }
            },
            onPartial = { partialTranscription = it },
            onProgress = { transcriptionProgress = it },
            onEnd = {
                transcriptionSession = null
                isTranscribing = false
                partialTranscription = ""
                if (!failed && collected.isBlank()) {
                    validationMessage = resources.getString(R.string.recording_transcription_empty)
                    showValidationDialog = true
                }
            },
            onError = { error ->
                failed = true
                if (error == TranscriptionError.PERMISSION) {
                    showPermissionDialog = true
                } else {
                    validationMessage = resources.getString(
                        when (error) {
                            TranscriptionError.UNREADABLE_AUDIO -> R.string.recording_transcription_unreadable
                            TranscriptionError.UNSUPPORTED -> R.string.recording_transcription_unsupported
                            else -> R.string.recording_transcription_unavailable
                        },
                    )
                    showValidationDialog = true
                }
            },
        )
        currentRecordingData = recording.copy(transcription = "", isTranscribed = false)
        transcriptionSession = session
        session.start()
    }

    fun stopPlayingLogic() {
        mediaPlayer?.apply {
            if (isPlaying) {
                stop()
            }
            release()
        }
        mediaPlayer = null
        isPlaying = false
        isPaused = false
    }

    fun startRecordingLogic(): Boolean {
        return try {
            stopPlayingLogic()
            cancelTranscription()

            audioFile = createAudioFile()
            mediaRecorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioEncodingBitRate(128000)
                setAudioSamplingRate(44100)
                setOutputFile(audioFile!!.absolutePath)
                prepare()
                start()
            }

            isRecording = true
            recordingTimer.longValue = System.currentTimeMillis()

            true
        } catch (_: IOException) {
            DiagnosticLog.error(DiagnosticEvent.RECORDING_START_FAILED)
            false
        }
    }

    fun stopRecordingLogic(): Boolean {
        return try {
            mediaRecorder?.apply {
                stop()
                release()
            }
            mediaRecorder = null
            isRecording = false

            recordingDuration = System.currentTimeMillis() - recordingTimer.longValue

            audioFile?.let { file ->
                val replacedPath = currentRecordingData?.filePath
                if (
                    replacedPath != file.absolutePath &&
                    isUnsavedRecordingClip(replacedPath, originalRecordingData?.filePath)
                ) {
                    replacedPath?.let { File(it).delete() }
                }
                currentRecordingData = RecordingData(
                    id = currentRecordingData?.id ?: 0,
                    noteId = note?.id ?: 0,
                    filePath = file.absolutePath,
                    duration = recordingDuration,
                    transcription = "",
                    isTranscribed = false
                )
            }
            true
        } catch (_: Exception) {
            DiagnosticLog.error(DiagnosticEvent.RECORDING_STOP_FAILED)
            false
        }
    }

    fun startPlayingLogic() {
        val filePath = currentRecordingData?.filePath ?: return

        try {
            mediaPlayer = MediaPlayer().apply {
                setDataSource(filePath)
                prepare()
                setOnCompletionListener {
                    isPlaying = false
                    isPaused = false
                }
                start()
            }
            isPlaying = true
            isPaused = false
        } catch (_: IOException) {
            DiagnosticLog.error(DiagnosticEvent.RECORDING_PLAYBACK_FAILED)
            validationMessage = resources.getString(R.string.recording_error_play)
            showValidationDialog = true
        }
    }

    fun deleteRecordingLogic() {
        stopPlayingLogic()
        cancelTranscription()
        currentRecordingData?.filePath?.let { filePath ->
            if (isUnsavedRecordingClip(filePath, originalRecordingData?.filePath)) {
                File(filePath).delete()
            }
        }
        currentRecordingData = null
        audioFile = null
        recordingDuration = 0L
    }

    fun abandonFailedRecording() {
        mediaRecorder?.release()
        mediaRecorder = null
        isRecording = false
        val keptPath = currentRecordingData?.filePath
        audioFile?.let { file ->
            if (
                file.absolutePath != keptPath &&
                isUnsavedRecordingClip(file.absolutePath, originalRecordingData?.filePath)
            ) {
                file.delete()
            }
        }
        audioFile = keptPath?.let { File(it) }
    }

    fun discardAndExit() {
        deleteRecordingLogic()
        protectedDraft?.clear()
        onCancel()
    }

    fun handleSaveLogic() {
        if (title.trim().isEmpty()) {
            validationMessage = resources.getString(R.string.recording_empty_title)
            showValidationDialog = true
            return
        }

        if (currentRecordingData == null) {
            validationMessage = resources.getString(R.string.recording_empty_audio)
            showValidationDialog = true
            return
        }

        val now = System.currentTimeMillis()
        val updatedNote = note?.copy(
            title = title.trim(),
            content = "",
            timestamp = now,
            createdAt = note.createdAt.takeIf { it > 0L } ?: now,
            updatedAt = now,
            isRecording = true,
            folderId = selectedFolderId
        ) ?: Note(
            title = title.trim(),
            content = "",
            isRecording = true,
            folderId = selectedFolderId,
            createdAt = now,
            updatedAt = now
        )

        cancelTranscription()
        protectedDraft?.clear()
        onSave(updatedNote, currentRecordingData)
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            if (!startRecordingLogic()) {
                validationMessage = resources.getString(R.string.recording_error_start)
                showValidationDialog = true
            }
        } else {
            showPermissionDialog = true
        }
    }

    LaunchedEffect(recordingData) {
        if (protectedDraft == null && recordingData?.filePath?.isNotEmpty() == true) {
            audioFile = File(recordingData.filePath)
            currentRecordingData = recordingData
            recordingDuration = recordingData.duration
        }

        focusRequester.requestFocus()
    }

    DisposableEffect(Unit) {
        onDispose {
            if (isRecording) stopRecordingLogic()
            transcriptionSession?.cancel()
            protectedDraft?.sealFinalSnapshot(recordingSnapshot())
            mediaRecorder?.release()
            mediaPlayer?.release()
        }
    }

    fun handleBack() {
        if (isRecording && !stopRecordingLogic()) {
            abandonFailedRecording()
        }
        when (
            resolveRecordingBackAction(
                hasChanges = hasChanges(),
                hasTitle = title.trim().isNotEmpty(),
                hasClip = currentRecordingData != null,
            )
        ) {
            RecordingBackAction.EXIT -> onCancel()
            RecordingBackAction.SAVE -> handleSaveLogic()
            RecordingBackAction.CONFIRM_DISCARD -> showDiscardDialog = true
        }
    }

    BackHandler {
        handleBack()
    }

    Scaffold(
        snackbarHost = { AppSnackbarHost(snackbar.hostState) },
        topBar = {
            SecondaryTopBar(
                title = if (recordingData != null) stringResource(R.string.edit_recording)
                else stringResource(R.string.create_recording),
                onBackClick = { handleBack() },
                actions = {
                    if (noteFolders.isNotEmpty() && note == null) {
                        IconAction(
                            imageVector = Icons.Default.Folder,
                            contentDescription = stringResource(R.string.note_folder_action_description),
                            onClick = { showFolderDialog = true }
                        )
                    }
                    IconAction(
                        imageVector = Icons.Default.Check,
                        contentDescription = stringResource(CoreUiR.string.save),
                        onClick = { handleSaveLogic() }
                    )
                },
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(backgroundColor)
                .padding(padding)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.Center
            ) {
                NoteTitle(
                    value = title,
                    onValueChange = { title = it },
                    modifier = Modifier
                        .padding(horizontal = 20.dp)
                        .focusRequester(focusRequester),
                )
            }

            ElevatedCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(AppChrome.groupCorner),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(20.dp),
                ) {
                    val displayDuration = if (isRecording) currentDuration else currentRecordingData?.duration ?: 0L
                    Text(
                        text = formatAudioTime(displayDuration),
                        style = MaterialTheme.typography.displayMedium.copy(fontFeatureSettings = "tnum"),
                        color = if (currentRecordingData != null || isRecording) {
                            textColor
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                    if (isRecording || currentRecordingData == null) {
                        Text(
                            text = stringResource(
                                if (isRecording) R.string.recording_in_progress else R.string.recording_tap_to_start,
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (isRecording) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            textAlign = TextAlign.Center,
                            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(24.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val hasClip = currentRecordingData != null && !isRecording
                        if (hasClip) {
                            FilledTonalIconButton(
                                onClick = { showDeleteDialog = true },
                                modifier = Modifier.size(56.dp),
                                colors = IconButtonDefaults.filledTonalIconButtonColors(
                                    containerColor = MaterialTheme.colorScheme.errorContainer,
                                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                                ),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = stringResource(R.string.cd_delete_recording),
                                )
                            }
                        }
                        FilledIconButton(
                            onClick = {
                                if (isRecording) {
                                    if (!stopRecordingLogic()) {
                                        validationMessage = resources.getString(R.string.recording_error_stop)
                                        showValidationDialog = true
                                    }
                                } else if (hasAudioPermission()) {
                                    if (!startRecordingLogic()) {
                                        validationMessage = resources.getString(R.string.recording_error_start)
                                        showValidationDialog = true
                                    }
                                } else {
                                    permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            },
                            modifier = Modifier.size(80.dp),
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = if (isRecording) {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    MaterialTheme.colorScheme.primary
                                },
                                contentColor = if (isRecording) {
                                    MaterialTheme.colorScheme.onError
                                } else {
                                    MaterialTheme.colorScheme.onPrimary
                                },
                            ),
                        ) {
                            Icon(
                                imageVector = if (isRecording) Icons.Default.Stop else Lucide.Mic,
                                contentDescription = stringResource(
                                    if (isRecording) R.string.cd_stop_recording else R.string.cd_record,
                                ),
                                modifier = Modifier.size(36.dp),
                            )
                        }
                        if (hasClip) {
                            FilledTonalIconButton(
                                onClick = {
                                    when {
                                        isPlaying -> mediaPlayer?.pause()
                                            .also { isPaused = true; isPlaying = false }

                                        isPaused -> mediaPlayer?.start()
                                            .also { isPaused = false; isPlaying = true }

                                        else -> startPlayingLogic()
                                    }
                                },
                                modifier = Modifier.size(56.dp),
                                colors = IconButtonDefaults.filledTonalIconButtonColors(
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                ),
                            ) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                    contentDescription = stringResource(
                                        if (isPlaying) R.string.cd_pause_recording else R.string.cd_play_recording,
                                    ),
                                )
                            }
                        }
                    }
                }
            }

            val recording = currentRecordingData
            if (recording != null && !isRecording && (canTranscribe || recording.transcription.isNotBlank())) {
                RecordingTranscriptionCard(
                    transcription = recording.transcription,
                    partial = partialTranscription,
                    isTranscribing = isTranscribing,
                    progress = transcriptionProgress,
                    languageName = transcriptionLanguage.displayName,
                    canTranscribe = canTranscribe,
                    onSelectLanguage = { showLanguageSheet = true },
                    onTranscribe = { startTranscription() },
                    onStop = { transcriptionSession?.stop() },
                    onCopy = { ClipboardUtils.copyToClipboard(context = context, text = recording.transcription) },
                    modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
                )
            }
        }
    }

    if (showLanguageSheet) {
        SettingsSelectionSheet(
            onDismiss = { showLanguageSheet = false },
            title = stringResource(R.string.recording_transcription_language),
            options = SpeechLanguageCatalog.languages,
            selectedOption = transcriptionLanguage,
            onSelected = { transcriptionLanguageCode = it.code },
            optionKey = { it.code },
            optionLabel = { it.displayName },
        )
    }

    if (showFolderDialog && noteFolders.isNotEmpty()) {
        val folderOptions = listOf(
            FolderSelectionOption(null, stringResource(R.string.note_move_to_folder_none))
        ) + noteFolders.map { FolderSelectionOption(it.id, it.name) }
        val selectedOption =
            folderOptions.firstOrNull { it.id == selectedFolderId } ?: folderOptions.first()
        SettingsSelectionSheet(
            onDismiss = { showFolderDialog = false },
            title = stringResource(R.string.note_folder_picker_title),
            options = folderOptions,
            selectedOption = selectedOption,
            onSelected = { option ->
                selectedFolderId = option.id
                showFolderDialog = false
            },
            optionKey = { it.id ?: -1L },
            optionLabel = { it.label },
        )
    }

    if (showDeleteDialog) {
        ConfirmDialog(
            onDismiss = { showDeleteDialog = false },
            onConfirm = { deleteRecordingLogic() },
            title = stringResource(R.string.recording_delete_confirm_title),
            message = stringResource(R.string.recording_delete_confirm_message),
        )
    }

    if (showDiscardDialog) {
        ConfirmDialog(
            onDismiss = { showDiscardDialog = false },
            onConfirm = { discardAndExit() },
            title = stringResource(CoreUiR.string.form_discard_title),
            message = stringResource(CoreUiR.string.form_discard_message),
            confirmButtonLabel = stringResource(CoreUiR.string.form_discard_action),
            dismissLabel = stringResource(CoreUiR.string.form_keep_editing),
        )
    }

    if (showValidationDialog) {
        MessageDialog(
            title = stringResource(CoreUiR.string.error_title),
            message = validationMessage,
            buttonText = stringResource(CoreUiR.string.understood),
            onButtonClick = { showValidationDialog = false },
            onDismiss = { showValidationDialog = false },
        )
    }

    if (showPermissionDialog) {
        MessageDialog(
            title = stringResource(CoreUiR.string.permission_required),
            message = stringResource(CoreUiR.string.microphone_permission_message),
            buttonText = stringResource(CoreUiR.string.understood),
            onButtonClick = { showPermissionDialog = false },
            onDismiss = { showPermissionDialog = false },
        )
    }
}

internal enum class RecordingBackAction {
    EXIT,
    SAVE,
    CONFIRM_DISCARD,
}

internal fun resolveRecordingBackAction(
    hasChanges: Boolean,
    hasTitle: Boolean,
    hasClip: Boolean,
): RecordingBackAction = when {
    !hasChanges -> RecordingBackAction.EXIT
    hasTitle && hasClip -> RecordingBackAction.SAVE
    else -> RecordingBackAction.CONFIRM_DISCARD
}
