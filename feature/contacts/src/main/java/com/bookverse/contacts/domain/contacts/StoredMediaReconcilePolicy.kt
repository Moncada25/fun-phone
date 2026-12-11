package com.bookverse.contacts.domain.contacts

data class StoredMediaFile(
    val name: String,
    val lastModifiedMillis: Long,
)

object StoredMediaReconcilePolicy {
    const val ORPHAN_GRACE_MILLIS = 24L * 60L * 60L * 1000L
    const val STALE_TEMPORARY_MILLIS = 60L * 60L * 1000L

    fun filesToPurge(
        files: List<StoredMediaFile>,
        activeBaseNames: Set<String>,
        ownedPrefix: String,
        temporarySuffix: String,
        nowMillis: Long,
    ): List<String> {
        val staleTemporaryCutoff = nowMillis - STALE_TEMPORARY_MILLIS
        val orphanCutoff = nowMillis - ORPHAN_GRACE_MILLIS
        val canPurgeOrphans = activeBaseNames.isNotEmpty()
        return files.filter { file ->
            val hasKnownAge = file.lastModifiedMillis > 0L
            when {
                file.name.endsWith(temporarySuffix) ->
                    hasKnownAge && file.lastModifiedMillis < staleTemporaryCutoff

                !file.name.startsWith(ownedPrefix) -> false

                else ->
                    canPurgeOrphans &&
                        hasKnownAge &&
                        file.lastModifiedMillis < orphanCutoff &&
                        file.name.substringBeforeLast('.') !in activeBaseNames
            }
        }.map(StoredMediaFile::name)
    }
}
