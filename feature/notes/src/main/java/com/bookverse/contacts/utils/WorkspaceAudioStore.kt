package com.bookverse.contacts.utils

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

object WorkspaceAudioStore {
    const val DIRECTORY_NAME = "recordings"
    private const val PREFIX = "ws_"
    private const val ORPHAN_GRACE_MILLIS = 24L * 60L * 60L * 1000L
    private val fileNamePattern = Regex("ws_[A-Za-z0-9-]{1,64}\\.m4a")

    fun isValidFileName(fileName: String): Boolean = fileNamePattern.matches(fileName)

    fun newFileName(): String = "$PREFIX${UUID.randomUUID()}.m4a"

    fun directory(context: Context): File =
        File(context.filesDir, DIRECTORY_NAME).apply { mkdirs() }

    fun fileFor(context: Context, fileName: String): File? =
        if (isValidFileName(fileName)) File(directory(context), fileName) else null

    suspend fun delete(context: Context, fileNames: Collection<String>) =
        withContext(Dispatchers.IO) {
            fileNames.forEach { fileName -> fileFor(context, fileName)?.delete() }
        }

    suspend fun deleteOrphans(
        context: Context,
        referenced: Set<String>,
        now: Long = System.currentTimeMillis(),
    ) = withContext(Dispatchers.IO) {
        directory(context).listFiles().orEmpty().forEach { file ->
            if (isValidFileName(file.name) &&
                file.name !in referenced &&
                now - file.lastModified() > ORPHAN_GRACE_MILLIS
            ) {
                file.delete()
            }
        }
    }
}
