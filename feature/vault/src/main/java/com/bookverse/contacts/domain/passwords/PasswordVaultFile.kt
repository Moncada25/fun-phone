package com.bookverse.contacts.domain.passwords

import com.bookverse.contacts.domain.backup.BackupArchive
import com.bookverse.contacts.domain.backup.BackupFormatException
import com.bookverse.contacts.domain.passwords.imports.PasswordFileText
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.io.OutputStream

class PasswordVaultFileEmptyException : java.io.IOException("No passwords in backup")

object PasswordVaultFile {
    const val ENTRY = "passwords.json"
    const val FILE_EXTENSION = "funphonevault"
    const val MIME_TYPE = BackupArchive.MIME_TYPE
    private const val MAX_JSON_BYTES = 64L * 1024 * 1024

    sealed interface Content {
        data class PlainText(val text: String) : Content
        data object Encrypted : Content
    }

    fun write(
        output: OutputStream,
        passphrase: CharArray,
        json: String,
        iterations: Int = BackupArchive.DEFAULT_ITERATIONS,
    ) {
        BackupArchive.write(output, passphrase, iterations) { zip ->
            BackupArchive.putEntry(zip, ENTRY, json.toByteArray(Charsets.UTF_8))
        }
    }

    fun inspect(input: InputStream): Content {
        val buffered = input as? BufferedInputStream ?: BufferedInputStream(input)
        buffered.mark(BackupArchive.MAGIC_SIZE)
        val prefix = readUpTo(buffered, BackupArchive.MAGIC_SIZE)
        if (BackupArchive.hasMagic(prefix)) return Content.Encrypted
        buffered.reset()
        return Content.PlainText(PasswordFileText.decode(readLimited(buffered)))
    }

    fun readJson(input: InputStream, passphrase: CharArray): String {
        var json: String? = null
        BackupArchive.read(input, passphrase) { name, content ->
            if (name == ENTRY && json == null) json = readLimited(content).toString(Charsets.UTF_8)
        }
        return json ?: throw PasswordVaultFileEmptyException()
    }

    private fun readUpTo(input: InputStream, count: Int): ByteArray {
        val buffer = ByteArray(count)
        var read = 0
        while (read < count) {
            val n = input.read(buffer, read, count - read)
            if (n < 0) break
            read += n
        }
        return buffer.copyOf(read)
    }

    private fun readLimited(input: InputStream): ByteArray {
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(8 * 1024)
        while (true) {
            val n = input.read(buffer)
            if (n < 0) break
            if (output.size() + n > MAX_JSON_BYTES) throw BackupFormatException("Backup too large")
            output.write(buffer, 0, n)
        }
        return output.toByteArray()
    }
}
