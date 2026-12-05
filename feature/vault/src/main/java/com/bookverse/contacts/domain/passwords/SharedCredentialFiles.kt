package com.bookverse.contacts.domain.passwords

import java.io.File

object SharedCredentialFiles {
    const val PREFIX = "password_"
    const val SUFFIX = ".json"
    const val MAX_AGE_MILLIS = 10 * 60 * 1000L

    fun isShareFile(name: String): Boolean = name.startsWith(PREFIX) && name.endsWith(SUFFIX)

    fun purgeStale(dir: File, nowMillis: Long, maxAgeMillis: Long = MAX_AGE_MILLIS): Int =
        dir.listFiles()
            .orEmpty()
            .filter { it.isFile && isShareFile(it.name) && nowMillis - it.lastModified() >= maxAgeMillis }
            .count { runCatching { it.delete() }.getOrDefault(false) }
}
