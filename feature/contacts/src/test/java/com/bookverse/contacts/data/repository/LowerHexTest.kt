package com.bookverse.contacts.data.repository

import org.junit.Assert.assertEquals
import org.junit.Test
import java.security.MessageDigest

class LowerHexTest {
    @Test
    fun matchesTheFormatBasedEncodingUsedForStoredPhotoNames() {
        val samples = listOf("", "0r1-2A3C4E", "lookup/with spaces/ñ", "x".repeat(500))
        samples.forEach { lookupKey ->
            val digest = MessageDigest.getInstance("SHA-256").digest(lookupKey.toByteArray(Charsets.UTF_8))
            assertEquals(digest.joinToString(separator = "") { "%02x".format(it) }, digest.toLowerHex())
        }
    }

    @Test
    fun encodesEveryByteValue() {
        val bytes = ByteArray(256) { it.toByte() }
        assertEquals(bytes.joinToString(separator = "") { "%02x".format(it) }, bytes.toLowerHex())
    }
}
