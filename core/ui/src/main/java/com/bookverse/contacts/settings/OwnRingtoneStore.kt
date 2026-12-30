package com.bookverse.contacts.settings

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.net.toUri
import com.bookverse.contacts.domain.call.PlaylistRingtone
import com.bookverse.contacts.domain.call.RingtonePlaylistPolicy
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class OwnRingtoneStore(context: Context) {
    private val appContext = context.applicationContext
    private val directory = File(appContext.filesDir, DIRECTORY_NAME)

    fun uri(ringtone: PlaylistRingtone.Own): Uri = File(directory, ringtone.id).toUri()

    suspend fun add(sourceUri: Uri, fallbackName: String): PlaylistRingtone.Own? = withContext(Dispatchers.IO) {
        val id = UUID.randomUUID().toString()
        val file = File(directory, id)
        val stored = runCatching {
            directory.mkdirs()
            val copied = appContext.contentResolver.openInputStream(sourceUri)?.use { input ->
                file.outputStream().use { output -> copyBounded(input, output) }
            } ?: false
            copied && isPlayableAudio(file)
        }.getOrDefault(false)
        if (!stored) {
            file.delete()
            return@withContext null
        }
        PlaylistRingtone.Own(id, displayName(sourceUri) ?: fallbackName)
    }

    suspend fun remove(ringtone: PlaylistRingtone.Own) = withContext(Dispatchers.IO) {
        File(directory, ringtone.id).delete()
        Unit
    }

    suspend fun removeAllExcept(kept: List<PlaylistRingtone.Own>) = withContext(Dispatchers.IO) {
        val keptIds = kept.map { it.id }.toSet()
        directory.listFiles().orEmpty().filter { it.name !in keptIds }.forEach { it.delete() }
    }

    private fun displayName(sourceUri: Uri): String? = runCatching {
        appContext.contentResolver
            .query(sourceUri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else null }
    }.getOrNull().let(RingtonePlaylistPolicy::nameFromFile)

    private fun isPlayableAudio(candidate: File): Boolean {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(candidate.absolutePath)
            val duration = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_AUDIO) != null &&
                duration != null &&
                duration > 0
        } finally {
            retriever.release()
        }
    }

    private fun copyBounded(input: InputStream, output: OutputStream): Boolean {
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

    companion object {
        const val MAX_SOURCE_MEGABYTES = 20
        private const val MAX_SOURCE_BYTES = MAX_SOURCE_MEGABYTES * 1024L * 1024L
        private const val DIRECTORY_NAME = "call_ringtones"
    }
}
