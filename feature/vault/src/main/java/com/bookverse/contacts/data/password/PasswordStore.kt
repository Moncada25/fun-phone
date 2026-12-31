package com.bookverse.contacts.data.password

import androidx.compose.runtime.Immutable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

@Immutable
data class VaultHealth(
    val unreadableCount: Int = 0,
    val keyUnavailable: Boolean = false,
) {
    val needsAttention: Boolean get() = keyUnavailable || unreadableCount > 0
}

interface PasswordStore {
    val credentials: Flow<List<PasswordCredential>>
    val allCredentials: Flow<List<PasswordCredential>> get() = credentials
    val deletedCredentials: Flow<List<PasswordCredential>>
    val folders: Flow<List<PasswordFolder>>
    val health: Flow<VaultHealth> get() = flowOf(VaultHealth())

    fun setSearch(query: String)
    suspend fun get(id: Long): PasswordCredential?
    suspend fun getAllForBackup(): List<PasswordCredential>
    suspend fun getFoldersForBackup(): List<PasswordFolder>
    suspend fun upsert(credential: PasswordCredential)
    suspend fun importCredential(credential: PasswordCredential) = upsert(credential)
    suspend fun importCredentials(credentials: List<PasswordCredential>) = credentials.forEach { importCredential(it) }
    suspend fun markAsDeleted(id: Long)
    /** Keeps the pre-folders contract while routing deletion through the recycle bin. */
    suspend fun delete(id: Long) = markAsDeleted(id)
    suspend fun restore(id: Long)
    suspend fun permanentlyDelete(id: Long)
    suspend fun insertFolder(folder: PasswordFolder): Long
    suspend fun updateFolder(folder: PasswordFolder)
    suspend fun deleteFolder(folder: PasswordFolder)
    suspend fun clearFolderAssignments(folderId: Long)
    suspend fun moveToFolder(id: Long, folderId: Long?)
    suspend fun removeUnreadable(): Int = 0
}
