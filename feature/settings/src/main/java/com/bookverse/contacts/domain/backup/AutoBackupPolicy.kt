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
    CONTACTS_MISSING,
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
    val lastCopyAt: Long?
        get() = if (lastResult == AutoBackupResult.CONTACTS_MISSING) lastRunAt else lastSuccessAt

    val hasProblem: Boolean get() = lastResult != null && lastResult != AutoBackupResult.SUCCESS
}

data class StoredBackup(val id: String, val name: String)

object AutoBackupPolicy {
    const val DEFAULT_COPIES = 5
    val COPY_OPTIONS = listOf(3, 5, 10)

    private const val PREFIX = "funphone-auto-"
    private const val WITHOUT_CONTACTS = "-no-contacts"
    private const val MILLIS_PER_DAY = 24L * 60L * 60L * 1_000L
    private val stamp = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss", Locale.ROOT)

    fun copiesOrDefault(value: Int?): Int = value?.takeIf(COPY_OPTIONS::contains) ?: DEFAULT_COPIES

    fun isDue(now: Long, lastCopyAt: Long?, frequency: AutoBackupFrequency): Boolean {
        val elapsed = now - (lastCopyAt ?: return true)
        val period = frequency.days * MILLIS_PER_DAY
        return elapsed < 0 || elapsed >= period - period / 4
    }

    fun resultFor(includesContacts: Boolean): AutoBackupResult =
        if (includesContacts) AutoBackupResult.SUCCESS else AutoBackupResult.CONTACTS_MISSING

    fun shouldNotify(previous: AutoBackupResult?, current: AutoBackupResult): Boolean =
        current != AutoBackupResult.CONTACTS_MISSING || previous != AutoBackupResult.CONTACTS_MISSING

    fun fileName(installationTag: String, createdAt: LocalDateTime, includesContacts: Boolean = true): String =
        "$PREFIX$installationTag-${stamp.format(createdAt)}${ending(includesContacts)}"

    fun obsolete(
        files: List<StoredBackup>,
        installationTag: String,
        copiesToKeep: Int,
        includesContacts: Boolean = true,
    ): List<StoredBackup> {
        val sameKind = Regex(
            Regex.escape("$PREFIX$installationTag-") + "\\d{8}-\\d{6}" + Regex.escape(ending(includesContacts)),
        )
        return files.filter { sameKind.matches(it.name) }
            .sortedByDescending(StoredBackup::name)
            .drop(copiesToKeep.coerceAtLeast(1))
    }

    private fun ending(includesContacts: Boolean): String =
        (if (includesContacts) "" else WITHOUT_CONTACTS) + ".${BackupArchive.FILE_EXTENSION}"
}
