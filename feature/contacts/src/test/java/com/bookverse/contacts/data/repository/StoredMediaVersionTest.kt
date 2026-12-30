package com.bookverse.contacts.data.repository

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class StoredMediaVersionTest {
    @Test
    fun aReplacementInTheSameSecondIsNewerWhenTheSystemKeepsWholeSeconds() {
        val file = WholeSecondFile()
        StoredMediaVersion.stamp(file, previousMillis = 0L, nowMillis = 5_200L)
        val first = file.lastModified()

        StoredMediaVersion.stamp(file, previousMillis = first, nowMillis = 5_700L)

        assertEquals(5_000L, first)
        assertTrue(file.lastModified() > first)
    }

    @Test
    fun theCurrentTimeIsKeptWhenItIsNewer() {
        val file = WholeSecondFile()

        StoredMediaVersion.stamp(file, previousMillis = 5_000L, nowMillis = 9_300L)

        assertEquals(9_000L, file.lastModified())
    }

    private class WholeSecondFile : File("photo.jpg") {
        private var modifiedMillis = 0L

        override fun lastModified(): Long = modifiedMillis

        override fun setLastModified(time: Long): Boolean {
            modifiedMillis = time / 1_000L * 1_000L
            return true
        }
    }
}
