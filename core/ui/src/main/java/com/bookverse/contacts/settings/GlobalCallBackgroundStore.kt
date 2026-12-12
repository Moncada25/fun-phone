package com.bookverse.contacts.settings

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.core.net.toUri
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class GlobalCallBackgroundStore(context: Context) {
    private val appContext = context.applicationContext
    private val directory = File(appContext.filesDir, DIRECTORY_NAME)
    private val file = File(directory, FILE_NAME)

    suspend fun resolve(): Uri? = withContext(Dispatchers.IO) {
        if (!file.isFile || !isDecodableImage(file)) return@withContext null
        file.toUri().buildUpon()
            .appendQueryParameter(VERSION_QUERY, "${file.lastModified()}-${file.length()}")
            .build()
    }

    suspend fun replace(sourceUri: Uri): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            directory.mkdirs()
            val temp = File(directory, "$FILE_NAME.tmp")
            val copied = appContext.contentResolver.openInputStream(sourceUri)?.use { input ->
                temp.outputStream().use { output -> copyBounded(input, output) }
            } ?: false
            if (!copied || !isDecodableImage(temp)) {
                temp.delete()
                return@runCatching false
            }
            Files.move(temp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING)
            true
        }.getOrDefault(false)
    }

    suspend fun remove() = withContext(Dispatchers.IO) {
        file.delete()
        Unit
    }

    private fun copyBounded(input: java.io.InputStream, output: java.io.OutputStream): Boolean {
        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
        var total = 0L
        while (true) {
            val read = input.read(buffer)
            if (read < 0) return true
            total += read
            if (total > MAX_SOURCE_BYTES) return false
            output.write(buffer, 0, read)
        }
    }

    private fun isDecodableImage(candidate: File): Boolean {
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(candidate.absolutePath, options)
        return options.outWidth > 0 && options.outHeight > 0
    }

    private companion object {
        const val DIRECTORY_NAME = "call_background"
        const val FILE_NAME = "global.img"
        const val VERSION_QUERY = "v"
        const val MAX_SOURCE_BYTES = 50L * 1024 * 1024
    }
}
