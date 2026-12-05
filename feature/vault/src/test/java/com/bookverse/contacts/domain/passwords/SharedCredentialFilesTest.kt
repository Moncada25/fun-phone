package com.bookverse.contacts.domain.passwords

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class SharedCredentialFilesTest {
    @get:Rule
    val folder = TemporaryFolder()

    private fun file(name: String, modified: Long): File =
        File(folder.root, name).apply { writeText("{}"); setLastModified(modified) }

    @Test
    fun deletesOnlyStaleShareFiles() {
        val now = 100_000_000L
        val stale = file("password_a.json", now - SharedCredentialFiles.MAX_AGE_MILLIS)
        val fresh = file("password_b.json", now - 1_000)
        val unrelated = file("notes_c.json", 0)
        val other = file("password_d.txt", 0)

        assertEquals(1, SharedCredentialFiles.purgeStale(folder.root, now))
        assertFalse(stale.exists())
        assertTrue(fresh.exists())
        assertTrue(unrelated.exists())
        assertTrue(other.exists())
    }

    @Test
    fun missingDirectoryIsIgnored() {
        assertEquals(0, SharedCredentialFiles.purgeStale(File(folder.root, "missing"), 0))
    }
}
