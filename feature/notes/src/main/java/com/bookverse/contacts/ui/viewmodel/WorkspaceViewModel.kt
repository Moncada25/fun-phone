package com.bookverse.contacts.ui.viewmodel

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import com.bookverse.contacts.data.notes.Note
import com.bookverse.contacts.data.notes.NotesRepository
import com.bookverse.contacts.data.notes.ReminderData
import com.bookverse.contacts.data.notes.WorkspaceBlock
import com.bookverse.contacts.data.notes.WorkspaceBlockType
import com.bookverse.contacts.data.notes.WorkspaceBlockUi
import com.bookverse.contacts.data.notes.hasReminder
import com.bookverse.contacts.data.notes.insertAfter
import com.bookverse.contacts.data.notes.moveBlock
import com.bookverse.contacts.data.notes.nextOccurrence
import com.bookverse.contacts.data.notes.normalized
import com.bookverse.contacts.data.notes.removeBlock
import com.bookverse.contacts.data.notes.restoreBlock
import com.bookverse.contacts.data.notes.toEntities
import com.bookverse.contacts.data.notes.toUi
import com.bookverse.contacts.integration.RoomNotesRepository
import com.bookverse.contacts.service.NotificationService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

@Immutable
sealed interface WorkspaceUiState {
    data object Loading : WorkspaceUiState

    @Immutable
    data class Content(
        val note: Note?,
        val blocks: List<WorkspaceBlockUi>,
        val reminder: ReminderData?,
        val focusedKey: Long?,
        val folderId: Long?,
        val hasChanges: Boolean,
        val canRestoreRemoved: Boolean,
    ) : WorkspaceUiState
}

class WorkspaceViewModel(
    app: Application,
    private val repository: NotesRepository,
    private val savedState: SavedStateHandle,
) : AndroidViewModel(app) {
    private val _uiState = MutableStateFlow<WorkspaceUiState>(WorkspaceUiState.Loading)
    val uiState: StateFlow<WorkspaceUiState> = _uiState.asStateFlow()

    private var sessionActive = false
    private var sessionNoteId = 0L
    private var closing = false
    private var originalNote: Note? = null
    private var originalBlocks: List<WorkspaceBlock> = emptyList()
    private var originalReminder: ReminderData? = null
    private var originalFolderId: Long? = null
    private var sessionImages: Set<String> = emptySet()
    private var sessionAudio: Set<String> = emptySet()
    private var removedSnapshot: RemovedBlock? = null
    private var sessionGeneration = 0
    private var keySeed = savedState.get<Long>(KEY_SEED) ?: -1L

    init {
        viewModelScope.launch {
            runCatching { repository.pruneOrphanWorkspaceAudio() }
        }
    }

    private val newKey: () -> Long = {
        val key = keySeed
        keySeed -= 1
        savedState[KEY_SEED] = keySeed
        key
    }

    fun open(noteId: Long?, folderId: Long?) {
        val id = noteId?.takeIf { it > 0 } ?: 0L
        if (sessionActive && sessionNoteId == id) return
        val abandoned = abandonedSession()
        sessionActive = true
        sessionNoteId = id
        closing = false
        removedSnapshot = null
        sessionImages = emptySet()
        sessionAudio = emptySet()
        _uiState.value = WorkspaceUiState.Loading
        val generation = ++sessionGeneration
        viewModelScope.launch {
            abandoned?.let { saveSession(it) }
            val note = if (id > 0) repository.findById(id) else null
            val blocksOnDisk = if (note != null) repository.getWorkspaceBlocks(id) else emptyList()
            val reminderOnDisk = if (note?.isReminder == true) repository.getReminderDataForNote(id) else null
            if (generation != sessionGeneration || !sessionActive) return@launch
            originalNote = note
            originalBlocks = blocksOnDisk
            originalReminder = reminderOnDisk
            originalFolderId = note?.folderId ?: folderId
            val draft = savedState.get<HashMap<String, String>>(KEY_DRAFT)
                ?.takeIf { note?.isLocked != true && savedState.get<Long>(KEY_DRAFT_NOTE) == id }
                ?.let(::decodeWorkspaceDraft)
            if (draft != null) {
                publish(draft.blocks.normalized(newKey), draft.reminder, draft.folderId, null)
            } else {
                val blocks = originalBlocks.toUi(newKey)
                publish(blocks, originalReminder, originalFolderId, blocks.lastOrNull()?.key.takeIf { note == null })
            }
        }
    }

    private fun abandonedSession(): PendingSession? {
        val state = content()?.takeIf { sessionActive && !closing && it.hasChanges } ?: return null
        return PendingSession(state, originalNote, originalBlocks, sessionImages, sessionAudio)
    }

    private fun content(): WorkspaceUiState.Content? = _uiState.value as? WorkspaceUiState.Content

    private fun comparable(reminder: ReminderData?) = reminder?.copy(id = 0, noteId = 0)

    private fun publish(
        blocks: List<WorkspaceBlockUi>,
        reminder: ReminderData?,
        folderId: Long?,
        focusedKey: Long?,
    ) {
        val effectiveReminder = reminder.takeIf { blocks.hasReminder() }
        val hasChanges = blocks.toEntities(0) != originalBlocks.map { it.copy(id = 0, noteId = 0) } ||
            comparable(effectiveReminder) != comparable(originalReminder) ||
            folderId != originalFolderId
        _uiState.value = WorkspaceUiState.Content(
            note = originalNote,
            blocks = blocks,
            reminder = effectiveReminder,
            focusedKey = focusedKey,
            folderId = folderId,
            hasChanges = hasChanges,
            canRestoreRemoved = removedSnapshot != null,
        )
        persistDraft(blocks, effectiveReminder, folderId)
    }

    private fun persistDraft(blocks: List<WorkspaceBlockUi>, reminder: ReminderData?, folderId: Long?) {
        if (originalNote?.isLocked == true) return
        val fields = encodeWorkspaceDraft(blocks, reminder, folderId)
        if (fields.values.sumOf { it.length } > MAX_DRAFT_CHARS) {
            savedState.remove<HashMap<String, String>>(KEY_DRAFT)
            return
        }
        savedState[KEY_DRAFT] = HashMap(fields)
        savedState[KEY_DRAFT_NOTE] = sessionNoteId
    }

    private fun clearDraft() {
        savedState.remove<HashMap<String, String>>(KEY_DRAFT)
        savedState.remove<Long>(KEY_DRAFT_NOTE)
    }

    private inline fun mutate(
        focusedKey: (WorkspaceUiState.Content) -> Long? = { it.focusedKey },
        transform: (List<WorkspaceBlockUi>) -> List<WorkspaceBlockUi>,
    ) {
        val state = content() ?: return
        val blocks = transform(state.blocks)
        publish(blocks, state.reminder, state.folderId, focusedKey(state))
    }

    fun restoreDraft(fields: Map<String, String>) {
        val draft = decodeWorkspaceDraft(fields) ?: return
        if (content() == null) return
        publish(draft.blocks.normalized(newKey), draft.reminder, draft.folderId, null)
    }

    fun onFocus(key: Long?) {
        val state = content() ?: return
        if (state.focusedKey != key) _uiState.value = state.copy(focusedKey = key)
    }

    fun updateText(key: Long, html: String) = mutate { blocks ->
        if (blocks.none { it.key == key && it.text != html }) return
        blocks.map { if (it.key == key) it.copy(text = html) else it }
    }

    fun updateTodo(key: Long, text: String) = updateText(key, text)

    fun toggleTodo(key: Long) = mutate { blocks ->
        blocks.map {
            if (it.key == key && it.type == WorkspaceBlockType.TODO) it.copy(isChecked = !it.isChecked) else it
        }
    }

    fun insert(
        type: WorkspaceBlockType,
        afterKey: Long? = content()?.focusedKey,
        fileName: String = "",
        durationMs: Long = 0,
    ): Long? {
        val state = content() ?: return null
        if (type == WorkspaceBlockType.REMINDER && state.blocks.hasReminder()) return null
        val block = WorkspaceBlockUi(key = newKey(), type = type, fileName = fileName, durationMs = durationMs)
        if (type == WorkspaceBlockType.AUDIO) sessionAudio = sessionAudio + fileName
        val focusTarget = block.key.takeIf { type == WorkspaceBlockType.TODO || type == WorkspaceBlockType.TEXT }
        publish(
            state.blocks.insertAfter(afterKey, block, newKey),
            state.reminder,
            state.folderId,
            focusTarget ?: state.focusedKey,
        )
        return block.key
    }

    fun insertTextAt(index: Int): Long? {
        val state = content() ?: return null
        if (index !in 0..state.blocks.size) return null
        val block = WorkspaceBlockUi(key = newKey(), type = WorkspaceBlockType.TEXT)
        val blocks = state.blocks.toMutableList().apply { add(index, block) }.normalized(newKey)
        val focusKey = blocks.getOrNull(index)?.takeIf { it.type == WorkspaceBlockType.TEXT }?.key
            ?: blocks.getOrNull(index - 1)?.key
        publish(blocks, state.reminder, state.folderId, focusKey)
        return focusKey
    }

    fun convertTodoToText(key: Long) {
        val state = content() ?: return
        val index = state.blocks.indexOfFirst { it.key == key && it.type == WorkspaceBlockType.TODO }
        if (index < 0) return
        val converted = state.blocks.toMutableList().apply {
            this[index] = this[index].copy(type = WorkspaceBlockType.TEXT, text = "", isChecked = false)
        }.normalized(newKey)
        val focusKey = converted.getOrNull(index)?.takeIf { it.type == WorkspaceBlockType.TEXT }?.key
            ?: converted.getOrNull(index - 1)?.key
        publish(converted, state.reminder, state.folderId, focusKey)
    }

    fun addImages(uris: List<Uri>) {
        if (uris.isEmpty()) return
        val anchor = content()?.focusedKey
        val generation = sessionGeneration
        viewModelScope.launch {
            val fileNames = repository.importNoteImages(uris)
            if (generation != sessionGeneration || !sessionActive || closing) {
                repository.discardUnsavedNoteImages(fileNames)
                return@launch
            }
            sessionImages = sessionImages + fileNames
            var afterKey = anchor
            fileNames.forEach { fileName ->
                afterKey = insert(WorkspaceBlockType.IMAGE, afterKey = afterKey, fileName = fileName) ?: afterKey
            }
        }
    }

    fun remove(key: Long) {
        val state = content() ?: return
        val target = state.blocks.firstOrNull { it.key == key } ?: return
        removedSnapshot = RemovedBlock(
            block = target,
            index = state.blocks.indexOf(target),
            reminder = state.reminder.takeIf { target.type == WorkspaceBlockType.REMINDER },
        )
        val reminder = state.reminder.takeUnless { target.type == WorkspaceBlockType.REMINDER }
        val blocks = state.blocks.removeBlock(key, newKey)
        publish(blocks, reminder, state.folderId, state.focusedKey.takeIf { it != key })
    }

    fun restoreLastRemoved() {
        val state = content() ?: return
        val removed = removedSnapshot ?: return
        removedSnapshot = null
        publish(
            state.blocks.restoreBlock(removed.block, removed.index, newKey),
            removed.reminder ?: state.reminder,
            state.folderId,
            state.focusedKey,
        )
    }

    fun move(fromIndex: Int, toIndex: Int) = mutate { it.moveBlock(fromIndex, toIndex, newKey) }

    fun setFolder(folderId: Long?) {
        val state = content() ?: return
        publish(state.blocks, state.reminder, folderId, state.focusedKey)
    }

    fun setReminder(reminder: ReminderData?) {
        val state = content() ?: return
        if (reminder == null) {
            val blocks = state.blocks.filterNot { it.type == WorkspaceBlockType.REMINDER }.normalized(newKey)
            publish(blocks, null, state.folderId, state.focusedKey)
            return
        }
        val blocks = if (state.blocks.hasReminder()) {
            state.blocks
        } else {
            state.blocks.insertAfter(
                state.focusedKey,
                WorkspaceBlockUi(key = newKey(), type = WorkspaceBlockType.REMINDER),
                newKey,
            )
        }
        publish(blocks, reminder, state.folderId, state.focusedKey)
    }

    fun close(onClosed: (savedNoteId: Long?) -> Unit) {
        if (closing) return
        val state = content()
        if (state == null) {
            endSession()
            onClosed(null)
            return
        }
        closing = true
        val session = PendingSession(state, originalNote, originalBlocks, sessionImages, sessionAudio)
        viewModelScope.launch {
            val savedId = saveSession(session)
            endSession()
            onClosed(savedId)
        }
    }

    private suspend fun saveSession(session: PendingSession): Long? {
        val state = session.state
        val current = session.original?.let { repository.findById(it.id) }
        val plan = if (state.hasChanges && (session.original == null || current != null)) {
            buildWorkspaceSavePlan(
                original = current,
                originalBlocks = session.originalBlocks,
                blocks = state.blocks,
                reminder = state.reminder,
                folderId = state.folderId,
                now = System.currentTimeMillis(),
            )
        } else {
            null
        }
        val savedId = if (plan != null) persist(plan) else null
        val keptImages = plan?.imageFileNames.orEmpty().toSet()
        val keptAudio = plan?.blocks.orEmpty()
            .filter { it.type == WorkspaceBlockType.AUDIO }
            .map { it.fileName }
            .toSet()
        repository.discardUnsavedNoteImages((session.images - keptImages).toList())
        repository.deleteWorkspaceAudio((session.audio - keptAudio).toList())
        return savedId
    }

    fun discard(onClosed: () -> Unit) {
        if (closing) return
        closing = true
        viewModelScope.launch {
            repository.discardUnsavedNoteImages(sessionImages.toList())
            repository.deleteWorkspaceAudio(sessionAudio.toList())
            endSession()
            onClosed()
        }
    }

    private suspend fun persist(plan: WorkspaceSavePlan): Long {
        val noteId = repository.saveWorkspace(plan.note, plan.blocks, plan.reminder)
        repository.saveNoteImages(noteId, plan.imageFileNames)
        repository.deleteWorkspaceAudio(plan.audioFilesToDelete)
        val context: Context = getApplication()
        val savedNote = plan.note.copy(id = noteId)
        val reminder = plan.reminder?.copy(noteId = noteId)
        if (reminder != null && reminder.nextOccurrence(System.currentTimeMillis()) != null) {
            NotificationService.scheduleNotification(context, savedNote, reminder)
        } else {
            NotificationService.cancelNotification(context, noteId)
        }
        return noteId
    }

    private fun endSession() {
        sessionActive = false
        sessionGeneration++
        closing = false
        removedSnapshot = null
        sessionImages = emptySet()
        sessionAudio = emptySet()
        clearDraft()
        _uiState.value = WorkspaceUiState.Loading
    }

    private class PendingSession(
        val state: WorkspaceUiState.Content,
        val original: Note?,
        val originalBlocks: List<WorkspaceBlock>,
        val images: Set<String>,
        val audio: Set<String>,
    )

    private data class RemovedBlock(
        val block: WorkspaceBlockUi,
        val index: Int,
        val reminder: ReminderData?,
    )

    companion object {
        private const val KEY_DRAFT = "workspace_draft"
        private const val KEY_DRAFT_NOTE = "workspace_draft_note"
        private const val KEY_SEED = "workspace_key_seed"
        private const val MAX_DRAFT_CHARS = 200_000

        fun provideFactory(context: Context): ViewModelProvider.Factory {
            val application = context.applicationContext as Application
            return object : ViewModelProvider.Factory {
                override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T {
                    @Suppress("UNCHECKED_CAST")
                    return WorkspaceViewModel(
                        app = application,
                        repository = RoomNotesRepository(application),
                        savedState = extras.createSavedStateHandle(),
                    ) as T
                }
            }
        }
    }
}
