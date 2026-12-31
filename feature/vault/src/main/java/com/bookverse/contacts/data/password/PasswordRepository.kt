package com.bookverse.contacts.data.password

import android.content.Context
import com.bookverse.contacts.security.VaultKeyUnavailableException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.security.GeneralSecurityException
import java.text.Normalizer
import kotlin.time.Duration.Companion.milliseconds

data class PasswordCredential(
    val id: Long = 0,
    val name: String,
    val username: String,
    val password: String,
    val note: String?,
    val updatedAt: Long,
    val createdAt: Long,
    val folderId: Long? = null,
    val isDeleted: Boolean = false,
    val url: String? = null,
    val totp: String? = null,
)

class PasswordRepository(
    private val dao: PasswordDao,
    private val cipher: VaultCipher,
) : PasswordStore {
    constructor(dao: PasswordDao, context: Context) : this(dao, KeystoreVaultCipher(context))

    private class DecodedRows(
        val credentials: List<PasswordCredential>,
        val unreadable: List<PasswordEntity>,
        val keyUnavailable: Boolean,
    ) {
        val health: VaultHealth get() = VaultHealth(unreadable.size, keyUnavailable)
    }

    private val searchQuery = MutableStateFlow("")
    private val activeHealth = MutableStateFlow(VaultHealth())
    private val deletedHealth = MutableStateFlow(VaultHealth())

    private fun normalize(s: String?): String {
        if (s == null) return ""
        val n = Normalizer.normalize(s.lowercase(), Normalizer.Form.NFD)
        return n.replace("\\p{InCombiningDiacriticalMarks}+".toRegex(), "")
    }

    private fun text(blob: ByteArray?): String? = cipher.decrypt(blob)?.toString(Charsets.UTF_8)

    private fun decryptEntity(e: PasswordEntity): PasswordCredential? {
        val username = text(e.usernameEnc) ?: return null
        val password = text(e.passwordEnc) ?: return null
        return PasswordCredential(
            id = e.id,
            name = e.name.orEmpty(),
            username = username,
            password = password,
            note = text(e.notesEnc),
            updatedAt = e.updatedAt,
            createdAt = e.createdAt,
            folderId = e.folderId,
            isDeleted = e.isDeleted,
            url = text(e.urlEnc),
            totp = text(e.totpEnc),
        )
    }

    private fun decode(rows: List<PasswordEntity>): DecodedRows {
        if (!cipher.isKeyAvailable()) return DecodedRows(emptyList(), rows, true)
        val readable = ArrayList<PasswordCredential>(rows.size)
        val unreadable = mutableListOf<PasswordEntity>()
        for (row in rows) {
            val credential = try {
                decryptEntity(row)
            } catch (_: VaultKeyUnavailableException) {
                return DecodedRows(emptyList(), rows, true)
            } catch (_: GeneralSecurityException) {
                null
            } catch (_: RuntimeException) {
                null
            }
            if (credential == null) unreadable += row else readable += credential
        }
        return DecodedRows(readable, unreadable, false)
    }

    private val decrypted: Flow<List<PasswordCredential>> =
        dao.observeAll().map { list ->
            decode(list).also { activeHealth.value = it.health }.credentials
        }.flowOn(Dispatchers.IO)

    override val allCredentials: Flow<List<PasswordCredential>> get() = decrypted

    override val deletedCredentials: Flow<List<PasswordCredential>> =
        dao.observeDeleted().map { list ->
            decode(list).also { deletedHealth.value = it.health }.credentials
        }.flowOn(Dispatchers.IO)

    override val health: Flow<VaultHealth> =
        combine(activeHealth, deletedHealth) { active, deleted ->
            VaultHealth(
                unreadableCount = active.unreadableCount + deleted.unreadableCount,
                keyUnavailable = active.keyUnavailable || deleted.keyUnavailable,
            )
        }

    override val folders: Flow<List<PasswordFolder>> = dao.observeFolders()

    @OptIn(FlowPreview::class)
    override val credentials: Flow<List<PasswordCredential>> =
        combine(decrypted, searchQuery.debounce(150.milliseconds)) { list, q ->
            val normQ = normalize(q)
            if (normQ.isEmpty()) list else list.filter { c ->
                val fields = listOfNotNull(c.name, c.username, c.note, c.url)
                fields.any { normalize(it).contains(normQ) }
            }
        }

    override suspend fun get(id: Long): PasswordCredential? = withContext(Dispatchers.IO) {
        dao.getById(id)?.let { decode(listOf(it)).credentials.firstOrNull() }
    }

    override suspend fun getAllForBackup(): List<PasswordCredential> = withContext(Dispatchers.IO) {
        val decoded = decode(dao.getAllSync())
        if (decoded.keyUnavailable) throw VaultKeyUnavailableException()
        decoded.credentials
    }

    override suspend fun getFoldersForBackup(): List<PasswordFolder> = withContext(Dispatchers.IO) {
        dao.getFoldersSync()
    }

    override fun setSearch(query: String) {
        searchQuery.value = query
    }

    override suspend fun upsert(credential: PasswordCredential) {
        val now = System.currentTimeMillis()
        write(credential, createdAt = if (credential.id == 0L) now else credential.createdAt, updatedAt = now)
    }

    override suspend fun importCredential(credential: PasswordCredential) {
        importCredentials(listOf(credential))
    }

    override suspend fun importCredentials(credentials: List<PasswordCredential>) = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        dao.insertAll(
            credentials.map { credential ->
                val createdAt = credential.createdAt.takeIf { it > 0L } ?: now
                encrypted(
                    credential = credential.copy(id = 0),
                    createdAt = createdAt,
                    updatedAt = credential.updatedAt.takeIf { it > 0L } ?: createdAt,
                )
            },
        )
    }

    private suspend fun write(credential: PasswordCredential, createdAt: Long, updatedAt: Long) {
        withContext(Dispatchers.IO) {
            val entity = encrypted(credential, createdAt, updatedAt)
            if (credential.id == 0L) {
                dao.insert(entity)
            } else {
                dao.update(entity)
            }
        }
    }

    private fun encrypted(credential: PasswordCredential, createdAt: Long, updatedAt: Long) = PasswordEntity(
        id = credential.id,
        name = credential.name,
        usernameEnc = cipher.encrypt(credential.username.toByteArray()),
        passwordEnc = cipher.encrypt(credential.password.toByteArray()),
        notesEnc = cipher.encrypt(credential.note?.toByteArray()),
        updatedAt = updatedAt,
        createdAt = createdAt,
        folderId = credential.folderId,
        isDeleted = credential.isDeleted,
        urlEnc = cipher.encrypt(
            credential.url?.takeIf { it.isNotBlank() }?.toByteArray(),
        ),
        totpEnc = cipher.encrypt(
            credential.totp?.takeIf { it.isNotBlank() }?.toByteArray(),
        ),
    )

    override suspend fun markAsDeleted(id: Long) = withContext(Dispatchers.IO) {
        dao.markAsDeleted(id)
    }

    override suspend fun restore(id: Long) = withContext(Dispatchers.IO) {
        dao.restore(id)
    }

    override suspend fun permanentlyDelete(id: Long) {
        withContext(Dispatchers.IO) {
            dao.getById(id)?.let { dao.delete(it) }
        }
    }

    override suspend fun insertFolder(folder: PasswordFolder): Long = withContext(Dispatchers.IO) {
        dao.insertFolder(folder)
    }

    override suspend fun updateFolder(folder: PasswordFolder) = withContext(Dispatchers.IO) {
        dao.updateFolder(folder)
    }

    override suspend fun deleteFolder(folder: PasswordFolder) = withContext(Dispatchers.IO) {
        dao.deleteFolder(folder)
    }

    override suspend fun clearFolderAssignments(folderId: Long) = withContext(Dispatchers.IO) {
        dao.clearFolderAssignments(folderId)
    }

    override suspend fun moveToFolder(id: Long, folderId: Long?) = withContext(Dispatchers.IO) {
        dao.moveToFolder(id, folderId)
    }

    override suspend fun removeUnreadable(): Int = withContext(Dispatchers.IO) {
        val keyUnavailable = !cipher.isKeyAvailable()
        val active = decode(dao.getAllSync())
        val deleted = decode(dao.observeDeleted().first())
        val unreadable = active.unreadable + deleted.unreadable
        if (keyUnavailable || active.keyUnavailable || deleted.keyUnavailable) cipher.resetKey()
        unreadable.forEach { dao.delete(it) }
        activeHealth.value = VaultHealth()
        deletedHealth.value = VaultHealth()
        unreadable.size
    }
}
