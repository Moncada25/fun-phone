package com.bookverse.contacts.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bookverse.contacts.data.password.PASSWORD_FOLDER_FILTER_ALL
import com.bookverse.contacts.data.password.PasswordCredential
import com.bookverse.contacts.data.password.PasswordFolder
import com.bookverse.contacts.data.password.PasswordStore
import com.bookverse.contacts.data.password.VaultHealth
import com.bookverse.contacts.domain.passwords.PasswordImportResult
import com.bookverse.contacts.domain.passwords.PasswordReusePolicy
import com.bookverse.contacts.domain.passwords.imports.ImportCandidate
import com.bookverse.contacts.domain.passwords.imports.ParsedPasswordFile
import com.bookverse.contacts.domain.passwords.imports.PasswordImportPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class PasswordOp { CREATED, UPDATED, FAILED, UNREADABLE_REMOVED }

class PasswordsViewModel(
    private val store: PasswordStore,
) : ViewModel() {
    private var lastOpenedFolderInternal: Long = PASSWORD_FOLDER_FILTER_ALL

    val lastOpenedFolderId: Long
        get() = lastOpenedFolderInternal

    fun setLastOpenedFolder(folderId: Long) {
        lastOpenedFolderInternal = folderId
    }

    private val _credentials = MutableStateFlow<List<PasswordCredential>>(emptyList())
    val credentials = _credentials.asStateFlow()
    private val _deletedCredentials = MutableStateFlow<List<PasswordCredential>>(emptyList())
    val deletedCredentials = _deletedCredentials.asStateFlow()
    private val _folders = MutableStateFlow<List<PasswordFolder>>(emptyList())
    val folders = _folders.asStateFlow()
    private val _reusedPasswordIds = MutableStateFlow<Set<Long>>(emptySet())
    val reusedPasswordIds = _reusedPasswordIds.asStateFlow()
    private var unfilteredCredentials: List<PasswordCredential> = emptyList()
    private var sessionJob: Job? = null
    private var isUnlocked = false
    private val _loadFailed = MutableStateFlow(false)
    val loadFailed = _loadFailed.asStateFlow()
    private val _vaultHealth = MutableStateFlow(VaultHealth())
    val vaultHealth = _vaultHealth.asStateFlow()

    private val _importPreview = MutableStateFlow<PasswordImportPreview?>(null)
    val importPreview = _importPreview.asStateFlow()

    fun unlock() {
        if (sessionJob?.isActive == true) return
        isUnlocked = true
        _loadFailed.value = false
        sessionJob = viewModelScope.launch {
            try {
                coroutineScope {
                    launch { store.credentials.collect { _credentials.value = it } }
                    launch { store.deletedCredentials.collect { _deletedCredentials.value = it } }
                    launch { store.folders.collect { _folders.value = it } }
                    launch { store.health.collect { _vaultHealth.value = it } }
                    launch {
                        store.allCredentials.collect { all ->
                            unfilteredCredentials = all
                            _reusedPasswordIds.value = PasswordReusePolicy.reusedIds(all)
                        }
                    }
                }
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                _credentials.value = emptyList()
                _deletedCredentials.value = emptyList()
                _folders.value = emptyList()
                clearReuseState()
                _vaultHealth.value = VaultHealth()
                _loadFailed.value = true
            }
        }
    }

    fun retryLoad() {
        if (!isUnlocked) return
        sessionJob?.cancel()
        sessionJob = null
        unlock()
    }

    fun lock() {
        isUnlocked = false
        _loadFailed.value = false
        sessionJob?.cancel()
        sessionJob = null
        _credentials.value = emptyList()
        _deletedCredentials.value = emptyList()
        _folders.value = emptyList()
        _vaultHealth.value = VaultHealth()
        clearReuseState()
        _search.value = ""
        store.setSearch("")
        _operation.value = null
        _importPreview.value = null
    }

    private fun clearReuseState() {
        unfilteredCredentials = emptyList()
        _reusedPasswordIds.value = emptySet()
    }

    fun isPasswordReused(password: String, ownId: Long?): Boolean =
        isUnlocked && PasswordReusePolicy.isReused(password, ownId, unfilteredCredentials)

    private val _search = MutableStateFlow("")
    val search: StateFlow<String> = _search.asStateFlow()
    private val _operation = MutableStateFlow<PasswordOp?>(null)
    val operation: StateFlow<PasswordOp?> = _operation.asStateFlow()

    fun setSearch(q: String) {
        _search.value = q
        store.setSearch(q)
    }

    private fun launchWrite(block: suspend () -> Unit): Job = viewModelScope.launch {
        if (!isUnlocked) return@launch
        try {
            block()
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            _operation.value = PasswordOp.FAILED
        }
    }

    fun upsert(cred: PasswordCredential) {
        launchWrite {
            val isCreate = cred.id == 0L
            store.upsert(cred)
            _operation.value = if (isCreate) PasswordOp.CREATED else PasswordOp.UPDATED
        }
    }

    fun clearOperation() {
        _operation.value = null
    }

    fun delete(id: Long) {
        launchWrite { store.markAsDeleted(id) }
    }

    fun restore(id: Long) {
        launchWrite { store.restore(id) }
    }

    fun permanentlyDelete(id: Long) {
        launchWrite { store.permanentlyDelete(id) }
    }

    fun removeUnreadableEntries() {
        launchWrite {
            store.removeUnreadable()
            _operation.value = PasswordOp.UNREADABLE_REMOVED
        }
    }

    fun saveFolder(folder: PasswordFolder) = launchWrite {
        val prepared = if (folder.id == 0L) {
            folder.copy(createdAt = folder.createdAt.takeIf { it != 0L } ?: System.currentTimeMillis())
        } else {
            folder
        }
        if (prepared.id == 0L) store.insertFolder(prepared) else store.updateFolder(prepared)
    }

    fun deleteFolder(folder: PasswordFolder) = launchWrite {
        store.deleteFolder(folder)
        store.clearFolderAssignments(folder.id)
    }

    fun moveToFolder(id: Long, folderId: Long?) = launchWrite {
        store.moveToFolder(id, folderId)
    }

    suspend fun get(id: Long) = if (isUnlocked) store.get(id) else null

    suspend fun getAllForBackup(): List<PasswordCredential> {
        check(isUnlocked)
        return store.getAllForBackup()
    }

    suspend fun getFoldersForBackup(): List<PasswordFolder> {
        check(isUnlocked)
        return store.getFoldersForBackup()
    }

    suspend fun previewImport(file: ParsedPasswordFile, encryptedFile: Boolean) {
        val stored = getAllForBackup()
        val preview = withContext(Dispatchers.Default) { PasswordImportPreview.of(file, stored, encryptedFile) }
        if (isUnlocked) _importPreview.value = preview
    }

    fun cancelImport() {
        _importPreview.value = null
    }

    suspend fun confirmImport(): PasswordImportResult? {
        check(isUnlocked)
        val preview = _importPreview.value ?: return null
        _importPreview.value = null
        val folderIds = store.getFoldersForBackup()
            .associate { folderKey(it.name) to it.id }
            .toMutableMap()
        val named = preview.candidates.mapNotNull(ImportCandidate::folderName).map { PasswordFolder(name = it) }
        for (folder in preview.folders + named) {
            val key = folderKey(folder.name)
            if (key !in folderIds) folderIds[key] = store.insertFolder(folder.copy(id = 0))
        }
        store.importCredentials(
            preview.candidates.map { candidate ->
                candidate.credential.copy(folderId = candidate.folderName?.let { folderIds[folderKey(it)] })
            },
        )
        return PasswordImportResult(imported = preview.candidates.size, skipped = preview.existing.size)
    }

    private fun folderKey(name: String): String = name.trim().lowercase()
}
