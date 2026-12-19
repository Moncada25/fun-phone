package com.bookverse.contacts.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class ShareCacheFilesTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val now = 100_000_000L

    private fun file(parent: File, name: String, modified: Long): File =
        File(parent, name).apply { writeText("{}"); setLastModified(modified) }

    @Test
    fun newFilesLiveInsideTheSharedDirectoryOnly() {
        val created = ShareCacheFiles.newFile(folder.root, "../../contacts.json")

        assertEquals(File(folder.root, ShareCacheFiles.DIRECTORY_NAME), created.parentFile)
        assertEquals("contacts.json", created.name)
    }

    @Test
    fun purgesAbandonedRestoreStagingAndLeavesOtherCacheEntries() {
        val staging = File(folder.root, "restore_123e4567-e89b-12d3-a456-426614174000").apply { mkdirs() }
        file(staging, "notes.zip", now)
        val notesImport = file(folder.root, "notes_import4821.tmp", now)
        val unrelatedDirectory = File(folder.root, "restore_notes").apply { mkdirs() }
        val unrelatedFile = file(folder.root, "image_cache.tmp", now)

        assertEquals(2, ShareCacheFiles.purgeAbandonedStaging(folder.root))
        assertFalse(staging.exists())
        assertFalse(notesImport.exists())
        assertTrue(unrelatedDirectory.exists())
        assertTrue(unrelatedFile.exists())
    }

    @Test
    fun purgesEverySharedFileOlderThanTheGrace() {
        val shared = ShareCacheFiles.directory(folder.root)
        val stale = file(shared, "contacts_a.json", now - ShareCacheFiles.GRACE_MILLIS)
        val fresh = file(shared, "password_b.json", now - 1_000)

        assertEquals(1, ShareCacheFiles.purgeStale(folder.root, now))
        assertFalse(stale.exists())
        assertTrue(fresh.exists())
    }

    @Test
    fun purgesLegacyRootShareFilesButKeepsUnrelatedCacheFiles() {
        val uuid = "123e4567-e89b-12d3-a456-426614174000"
        val legacyContacts = file(folder.root, "contacts_$uuid.json", 0)
        val legacyNote = file(folder.root, "${uuid}_note.html", 0)
        val cameraCapture = file(folder.root, "contact_photo_1_123.jpg", 0)
        val importTemp = file(folder.root, "notes_import123.tmp", 0)

        assertEquals(2, ShareCacheFiles.purgeStale(folder.root, now))
        assertFalse(legacyContacts.exists())
        assertFalse(legacyNote.exists())
        assertTrue(cameraCapture.exists())
        assertTrue(importTemp.exists())
    }

    @Test
    fun zeroGracePurgesFreshFilesAndMissingDirectoriesAreIgnored() {
        val fresh = file(ShareCacheFiles.directory(folder.root), "contacts_a.json", now)

        assertEquals(1, ShareCacheFiles.purgeStale(folder.root, now, graceMillis = 0))
        assertFalse(fresh.exists())
        assertEquals(0, ShareCacheFiles.purgeStale(File(folder.root, "missing"), now))
    }
}
