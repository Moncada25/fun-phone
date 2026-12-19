package com.bookverse.contacts.utils

import android.content.Context
import java.io.File
import java.util.concurrent.Executors
import java.util.concurrent.ScheduledExecutorService
import java.util.concurrent.TimeUnit

object ShareCacheFiles {
    const val DIRECTORY_NAME = "shared"
    const val GRACE_MILLIS = 2 * 60 * 1000L
    private const val SWEEP_MARGIN_MILLIS = 5_000L
    private val legacyRootPattern =
        Regex("(contacts_[0-9a-fA-F-]{36}\\.json|[0-9a-fA-F-]{36}_.+)")

    private val restoreStagingPattern = Regex("restore_[0-9a-fA-F-]{36}")
    private val notesImportPattern = Regex("notes_import.*\\.tmp")

    private val executor: ScheduledExecutorService by lazy {
        Executors.newSingleThreadScheduledExecutor { runnable ->
            Thread(runnable, "share-cache-purge").apply { isDaemon = true }
        }
    }

    fun directory(cacheDir: File): File = File(cacheDir, DIRECTORY_NAME).apply { mkdirs() }

    fun newFile(cacheDir: File, name: String): File = File(directory(cacheDir), File(name).name)

    fun isLegacyRootShareFile(name: String): Boolean = legacyRootPattern.matches(name)

    fun purgeStale(cacheDir: File, nowMillis: Long, graceMillis: Long = GRACE_MILLIS): Int {
        val shared = File(cacheDir, DIRECTORY_NAME).listFiles().orEmpty().filter { it.isFile }
        val legacy = cacheDir.listFiles().orEmpty().filter { it.isFile && isLegacyRootShareFile(it.name) }
        return (shared + legacy)
            .filter { nowMillis - it.lastModified() >= graceMillis }
            .count { runCatching { it.delete() }.getOrDefault(false) }
    }

    fun isAbandonedStaging(file: File): Boolean =
        (file.isDirectory && restoreStagingPattern.matches(file.name)) ||
            (file.isFile && notesImportPattern.matches(file.name))

    fun purgeAbandonedStaging(cacheDir: File): Int =
        cacheDir.listFiles().orEmpty()
            .filter(::isAbandonedStaging)
            .count { runCatching { it.deleteRecursively() }.getOrDefault(false) }

    fun schedulePurge(context: Context) {
        val cacheDir = context.applicationContext.cacheDir
        val sweep = Runnable { runCatching { purgeStale(cacheDir, System.currentTimeMillis()) } }
        runCatching {
            executor.execute(sweep)
            executor.schedule(sweep, GRACE_MILLIS + SWEEP_MARGIN_MILLIS, TimeUnit.MILLISECONDS)
        }
    }
}
