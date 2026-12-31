package com.bookverse.contacts.data.password

import com.bookverse.contacts.security.VaultKeyUnavailableException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import javax.crypto.AEADBadTagException

class PasswordRepositoryTest {
    private val cipher = FakeVaultCipher()
    private val dao = FakePasswordDao()
    private val repository = PasswordRepository(dao, cipher)

    @Test
    fun readableRowsLoadWithAHealthyVault() = runTest {
        repository.upsert(credential("Bank"))
        repository.upsert(credential("Mail"))

        assertEquals(listOf("Bank", "Mail"), repository.allCredentials.first().map { it.name })
        assertEquals(VaultHealth(), repository.health.first())
        assertEquals(2, repository.getAllForBackup().size)
    }

    @Test
    fun importedCredentialsKeepTheirTimestampsAndNewOnesAreStampedNow() = runTest {
        repository.importCredential(credential("Imported").copy(createdAt = 1_000, updatedAt = 2_000))
        repository.importCredential(credential("Undated").copy(createdAt = 0, updatedAt = 0))
        repository.upsert(credential("Typed"))

        val rows = dao.rows.value.associateBy { it.name }
        assertEquals(1_000L, rows.getValue("Imported").createdAt)
        assertEquals(2_000L, rows.getValue("Imported").updatedAt)
        assertTrue(rows.getValue("Undated").createdAt > 2_000L)
        assertEquals(rows.getValue("Undated").createdAt, rows.getValue("Undated").updatedAt)
        assertTrue(rows.getValue("Typed").createdAt > 2_000L)
    }

    @Test
    fun aCorruptRowIsCountedWithoutHidingTheReadableOnes() = runTest {
        repository.upsert(credential("Bank"))
        repository.upsert(credential("Mail"))
        dao.corrupt("Mail")
        dao.insert(PasswordEntity(name = "Empty", usernameEnc = null, passwordEnc = null, notesEnc = null))

        assertEquals(listOf("Bank"), repository.allCredentials.first().map { it.name })
        assertEquals(VaultHealth(unreadableCount = 2), repository.health.first())
        assertEquals(listOf("Bank"), repository.getAllForBackup().map { it.name })
        assertNull(repository.get(dao.idOf("Mail")))
    }

    @Test
    fun unreadableRowsInTheRecycleBinAreCounted() = runTest {
        repository.upsert(credential("Bank"))
        repository.upsert(credential("Old"))
        repository.markAsDeleted(dao.idOf("Old"))
        dao.corrupt("Old")

        assertEquals(emptyList<PasswordCredential>(), repository.deletedCredentials.first())
        assertEquals(1, repository.allCredentials.first().size)
        assertEquals(VaultHealth(unreadableCount = 1), repository.health.first())
    }

    @Test
    fun removingUnreadableRowsKeepsReadableOnesAndTheKey() = runTest {
        repository.upsert(credential("Bank"))
        repository.upsert(credential("Mail"))
        repository.upsert(credential("Old"))
        repository.markAsDeleted(dao.idOf("Old"))
        dao.corrupt("Mail")
        dao.corrupt("Old")

        assertEquals(2, repository.removeUnreadable())

        assertEquals(listOf("Bank"), dao.rows.value.map { it.name })
        assertEquals(0, cipher.resets)
        assertEquals(listOf("Bank"), repository.allCredentials.first().map { it.name })
        assertEquals(VaultHealth(), repository.health.first())
    }

    @Test
    fun anUnavailableKeyIsReportedInsteadOfFailingTheFlow() = runTest {
        repository.upsert(credential("Bank"))
        repository.upsert(credential("Mail"))
        cipher.keyAvailable = false

        assertEquals(emptyList<PasswordCredential>(), repository.allCredentials.first())
        assertEquals(VaultHealth(unreadableCount = 2, keyUnavailable = true), repository.health.first())
        assertNull(repository.get(dao.idOf("Bank")))
        assertTrue(runCatching { repository.getAllForBackup() }.exceptionOrNull() is VaultKeyUnavailableException)
        assertTrue(runCatching { repository.upsert(credential("New")) }.exceptionOrNull() is VaultKeyUnavailableException)
        assertEquals(2, dao.rows.value.size)
        assertEquals(0, cipher.resets)
    }

    @Test
    fun anUnavailableKeyWithAnEmptyVaultIsStillReported() = runTest {
        cipher.keyAvailable = false

        assertEquals(emptyList<PasswordCredential>(), repository.allCredentials.first())
        assertTrue(repository.health.first().keyUnavailable)
    }

    @Test
    fun removingUnreadableRowsResetsAnUnavailableKeySoTheVaultWorksAgain() = runTest {
        repository.upsert(credential("Bank"))
        repository.upsert(credential("Mail"))
        cipher.keyAvailable = false

        assertEquals(2, repository.removeUnreadable())

        assertEquals(1, cipher.resets)
        assertTrue(dao.rows.value.isEmpty())
        assertFalse(repository.health.first().needsAttention)
        repository.upsert(credential("New"))
        assertEquals(listOf("New"), repository.allCredentials.first().map { it.name })
    }

    private fun credential(name: String) = PasswordCredential(
        name = name,
        username = "user",
        password = "secret",
        note = null,
        updatedAt = 2,
        createdAt = 1,
    )

    private class FakeVaultCipher : VaultCipher {
        var keyAvailable = true
        var resets = 0
        private var generation: Byte = 1

        override fun isKeyAvailable(): Boolean = keyAvailable

        override fun encrypt(data: ByteArray?): ByteArray? {
            if (!keyAvailable) throw VaultKeyUnavailableException()
            return data?.let { byteArrayOf(generation) + it }
        }

        override fun decrypt(blob: ByteArray?): ByteArray? {
            if (!keyAvailable) throw VaultKeyUnavailableException()
            if (blob == null || blob.isEmpty()) return null
            if (blob[0] != generation) throw AEADBadTagException("synthetic")
            return blob.copyOfRange(1, blob.size)
        }

        override fun resetKey() {
            resets++
            generation++
            keyAvailable = true
        }
    }

    private class FakePasswordDao : PasswordDao {
        val rows = MutableStateFlow<List<PasswordEntity>>(emptyList())
        private var nextId = 1L

        fun idOf(name: String): Long = rows.value.first { it.name == name }.id

        fun corrupt(name: String) {
            rows.value = rows.value.map {
                if (it.name == name) it.copy(passwordEnc = byteArrayOf(99, 1, 2)) else it
            }
        }

        private fun sorted(deleted: Boolean) =
            rows.value.filter { it.isDeleted == deleted }.sortedBy { it.name.orEmpty().lowercase() }

        override fun observeAll(): Flow<List<PasswordEntity>> = rows.map { sorted(false) }

        override suspend fun getAllSync(): List<PasswordEntity> = sorted(false)

        override fun observeDeleted(): Flow<List<PasswordEntity>> = rows.map { sorted(true) }

        override suspend fun getById(id: Long): PasswordEntity? = rows.value.firstOrNull { it.id == id }

        override suspend fun insert(entity: PasswordEntity): Long {
            val stored = entity.copy(id = nextId++)
            rows.value = rows.value + stored
            return stored.id
        }

        override suspend fun insertAll(entities: List<PasswordEntity>) {
            entities.forEach { insert(it) }
        }

        override suspend fun update(entity: PasswordEntity) {
            rows.value = rows.value.map { if (it.id == entity.id) entity else it }
        }

        override suspend fun delete(entity: PasswordEntity) {
            rows.value = rows.value.filterNot { it.id == entity.id }
        }

        override fun search(q: String): Flow<List<PasswordEntity>> = observeAll()

        override suspend fun markAsDeleted(id: Long) {
            rows.value = rows.value.map { if (it.id == id) it.copy(isDeleted = true) else it }
        }

        override suspend fun restore(id: Long) {
            rows.value = rows.value.map { if (it.id == id) it.copy(isDeleted = false) else it }
        }

        override suspend fun moveToFolder(id: Long, folderId: Long?) {
            rows.value = rows.value.map { if (it.id == id) it.copy(folderId = folderId) else it }
        }

        override suspend fun clearFolderAssignments(folderId: Long) = Unit

        override fun observeFolders(): Flow<List<PasswordFolder>> = MutableStateFlow(emptyList())

        override suspend fun getFoldersSync(): List<PasswordFolder> = emptyList()

        override suspend fun insertFolder(folder: PasswordFolder): Long = 1L

        override suspend fun updateFolder(folder: PasswordFolder) = Unit

        override suspend fun deleteFolder(folder: PasswordFolder) = Unit
    }
}
