package com.bookverse.contacts.domain.passwords

import com.bookverse.contacts.domain.backup.BackupArchive
import com.bookverse.contacts.domain.backup.BackupPassphraseException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream

class PasswordVaultFileTest {
    private val iterations = 10_000
    private val passphrase = "correct horse battery".toCharArray()
    private val json = """{"type":"passwords","version":2,"credentials":[{"name":"Mail","username":"ana","password":"s3cr3t"}]}"""

    private fun encrypted(content: String = json): ByteArray =
        ByteArrayOutputStream().also { PasswordVaultFile.write(it, passphrase, content, iterations) }.toByteArray()

    @Test
    fun encryptedRoundTripKeepsJson() {
        val bytes = encrypted()
        assertEquals(json, PasswordVaultFile.readJson(ByteArrayInputStream(bytes), passphrase))
    }

    @Test
    fun encryptedFileDoesNotContainPlaintext() {
        val text = encrypted().toString(Charsets.ISO_8859_1)
        assertFalse(text.contains("s3cr3t"))
        assertFalse(text.contains("ana"))
    }

    @Test
    fun inspectDetectsEncryptedFile() {
        assertEquals(PasswordVaultFile.Content.Encrypted, PasswordVaultFile.inspect(ByteArrayInputStream(encrypted())))
    }

    @Test
    fun inspectReturnsLegacyJsonUnchanged() {
        val content = PasswordVaultFile.inspect(ByteArrayInputStream(json.toByteArray()))
        assertEquals(PasswordVaultFile.Content.PlainJson(json), content)
    }

    @Test
    fun inspectHandlesLegacyArrayAndShortFiles() {
        assertEquals(PasswordVaultFile.Content.PlainJson("[]"), PasswordVaultFile.inspect(ByteArrayInputStream("[]".toByteArray())))
        assertEquals(PasswordVaultFile.Content.PlainJson(""), PasswordVaultFile.inspect(ByteArrayInputStream(ByteArray(0))))
    }

    @Test
    fun wrongPassphraseIsRejected() {
        assertThrows(BackupPassphraseException::class.java) {
            PasswordVaultFile.readJson(ByteArrayInputStream(encrypted()), "wrong passphrase".toCharArray())
        }
    }

    @Test
    fun tamperedFileIsRejected() {
        val bytes = encrypted()
        bytes[bytes.size - 5] = (bytes[bytes.size - 5].toInt() xor 0x01).toByte()
        assertThrows(BackupPassphraseException::class.java) {
            PasswordVaultFile.readJson(ByteArrayInputStream(bytes), passphrase)
        }
    }

    @Test
    fun fullAppBackupWithPasswordsCanBeImported() {
        val output = ByteArrayOutputStream()
        BackupArchive.write(output, passphrase, iterations) { zip ->
            BackupArchive.putEntry(zip, "manifest.json", "{}".toByteArray())
            BackupArchive.putEntry(zip, PasswordVaultFile.ENTRY, json.toByteArray())
        }
        assertEquals(json, PasswordVaultFile.readJson(ByteArrayInputStream(output.toByteArray()), passphrase))
    }

    @Test
    fun backupWithoutPasswordsIsReported() {
        val output = ByteArrayOutputStream()
        BackupArchive.write(output, passphrase, iterations) { zip ->
            BackupArchive.putEntry(zip, "manifest.json", "{}".toByteArray())
        }
        assertThrows(PasswordVaultFileEmptyException::class.java) {
            PasswordVaultFile.readJson(ByteArrayInputStream(output.toByteArray()), passphrase)
        }
    }

    @Test
    fun magicDetectionRequiresFullPrefix() {
        assertTrue(BackupArchive.hasMagic("FPBACKUPxyz".toByteArray()))
        assertFalse(BackupArchive.hasMagic("FPBACK".toByteArray()))
        assertFalse(BackupArchive.hasMagic("{\"type\":1}".toByteArray()))
    }
}
