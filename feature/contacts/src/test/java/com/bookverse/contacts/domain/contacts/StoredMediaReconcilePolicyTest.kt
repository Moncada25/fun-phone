package com.bookverse.contacts.domain.contacts

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StoredMediaReconcilePolicyTest {
    private val now = 10L * StoredMediaReconcilePolicy.ORPHAN_GRACE_MILLIS
    private val oldOrphan = now - StoredMediaReconcilePolicy.ORPHAN_GRACE_MILLIS - 1L
    private val recent = now - 1_000L

    private fun purge(
        files: List<StoredMediaFile>,
        active: Set<String>,
    ): List<String> = StoredMediaReconcilePolicy.filesToPurge(
        files = files,
        activeBaseNames = active,
        ownedPrefix = "contact_",
        temporarySuffix = ".tmp",
        nowMillis = now,
    )

    @Test
    fun purgesOnlyOrphansOlderThanTheGracePeriod() {
        val result = purge(
            files = listOf(
                StoredMediaFile("contact_active.jpg", oldOrphan),
                StoredMediaFile("contact_old.jpg", oldOrphan),
                StoredMediaFile("contact_recent.png", recent),
            ),
            active = setOf("contact_active"),
        )

        assertEquals(listOf("contact_old.jpg"), result)
    }

    @Test
    fun keepsOrphanExactlyAtTheGraceBoundary() {
        val boundary = now - StoredMediaReconcilePolicy.ORPHAN_GRACE_MILLIS

        val result = purge(
            files = listOf(StoredMediaFile("contact_old.jpg", boundary)),
            active = setOf("contact_active"),
        )

        assertTrue(result.isEmpty())
    }

    @Test
    fun neverPurgesStoredMediaWhenTheActiveSetIsEmpty() {
        val result = purge(
            files = listOf(
                StoredMediaFile("contact_a.jpg", oldOrphan),
                StoredMediaFile("contact_b.png", oldOrphan),
            ),
            active = emptySet(),
        )

        assertTrue(result.isEmpty())
    }

    @Test
    fun purgesOnlyStaleTemporaryFilesEvenWithoutActiveKeys() {
        val stale = now - StoredMediaReconcilePolicy.STALE_TEMPORARY_MILLIS - 1L

        val result = purge(
            files = listOf(
                StoredMediaFile(".contact_a-1.tmp", stale),
                StoredMediaFile(".contact_a-2.tmp", recent),
            ),
            active = emptySet(),
        )

        assertEquals(listOf(".contact_a-1.tmp"), result)
    }

    @Test
    fun ignoresFilesItDoesNotOwnAndFilesWithUnknownAge() {
        val result = purge(
            files = listOf(
                StoredMediaFile("profile.jpg", oldOrphan),
                StoredMediaFile("contact_unknown.jpg", 0L),
                StoredMediaFile(".contact_unknown.tmp", 0L),
            ),
            active = setOf("contact_active"),
        )

        assertTrue(result.isEmpty())
    }
}
