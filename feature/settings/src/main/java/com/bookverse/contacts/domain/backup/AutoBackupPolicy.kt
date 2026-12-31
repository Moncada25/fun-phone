package com.bookverse.contacts.domain.backup

import androidx.compose.runtime.Immutable
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

enum class AutoBackupFrequency(val days: Long) {
    DAILY(1),
    WEEKLY(7),
    MONTHLY(30),
    ;

    companion object {
        fun fromName(name: String?): AutoBackupFrequency = entries.firstOrNull { it.name == name } ?: WEEKLY
    }
}

enum class AutoBackupResult {
    SUCCESS,
    FOLDER_UNAVAILABLE,
    PASSPHRASE_UNAVAILABLE,
    FAILED,
    ;

    companion object {
        fun fromName(name: String?): AutoBackupResult? = entries.firstOrNull { it.name == name }
    }
}

@Immutable
data class AutoBackupSettings(
    val enabled: Boolean = false,
    val frequency: AutoBackupFrequency = AutoBackupFrequency.WEEKLY,
    val copiesToKeep: Int = AutoBackupPolicy.DEFAULT_COPIES,
    val folderUri: String? = null,
    val includeVault: Boolean = false,
    val hasPassphrase: Boolean = false,
    val lastRunAt: Long? = null,
    val lastResult: AutoBackupResult? = null,
    val lastSuccessAt: Long? = null,
) {
    val hasProblem: Boolean get() = lastResult != null && lastResult != AutoBackupResult.SUCCESS
}

data class StoredBackup(val id: String, val name: String)

object AutoBackupPolicy {
    const val DEFAULT_COPIES = 5
    val COPY_OPTIONS = listOf(3, 5, 10)

    private const val PREFIX = "funphone-auto-"
    private const val MILLIS_PER_DAY = 24L * 60L * 60L * 1_000L
    private val stamp = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss", Locale.ROOT)

    fun copiesOrDefault(value: Int?): Int = value?.takeIf(COPY_OPTIONS::contains) ?: DEFAULT_COPIES

    fun isDue(now: Long, lastSuccessAt: Long?, frequency: AutoBackupFrequency): Boolean {
        val elapsed = now - (lastSuccessAt ?: return true)
        val period = frequency.days * MILLIS_PER_DAY
        return elapsed < 0 || elapsed >= period - period / 4
    }

    fun fileName(installationTag: String, createdAt: LocalDateTime): String =
        "$PREFIX$installationTag-${stamp.format(createdAt)}.${BackupArchive.FILE_EXTENSION}"

    fun obsolete(files: List<StoredBackup>, installationTag: String, copiesToKeep: Int): List<StoredBackup> {
        val own = Regex(
            Regex.escape("$PREFIX$installationTag-") + "\\d{8}-\\d{6}" +
                Regex.escape(".${BackupArchive.FILE_EXTENSION}"),
        )
        return files.filter { own.matches(it.name) }
            .sortedByDescending(StoredBackup::name)
            .drop(copiesToKeep.coerceAtLeast(1))
    }
}
