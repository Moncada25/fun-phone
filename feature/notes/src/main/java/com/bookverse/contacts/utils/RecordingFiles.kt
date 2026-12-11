package com.bookverse.contacts.utils

import android.content.Context
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal fun isUnsavedRecordingClip(clipPath: String?, savedPath: String?): Boolean =
    !clipPath.isNullOrEmpty() && clipPath != savedPath

internal fun supersededRecordingPath(previousPath: String?, savedPath: String?): String? =
    previousPath?.takeIf { it.isNotEmpty() && it != savedPath }

internal object RecordingFiles {
    private const val DIRECTORY_NAME = "recordings"

    suspend fun delete(context: Context, path: String) = withContext(Dispatchers.IO) {
        runCatching {
            val directory = File(context.filesDir, DIRECTORY_NAME).canonicalFile
            val file = File(path).canonicalFile
            if (file.parentFile == directory && file.isFile) {
                file.delete()
            }
        }
    }
}
