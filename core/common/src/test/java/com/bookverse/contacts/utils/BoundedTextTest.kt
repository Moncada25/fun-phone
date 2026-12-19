package com.bookverse.contacts.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BoundedTextTest {
    @Test
    fun textWithinTheLimitIsReadWhole() {
        assertEquals("ajustes ñ", BoundedText.readUtf8("ajustes ñ".byteInputStream(), limitBytes = 64))
        assertEquals("", BoundedText.readUtf8("".byteInputStream(), limitBytes = 0))
    }

    @Test
    fun aFileOverTheLimitIsRejectedInsteadOfLoaded() {
        assertNull(BoundedText.readUtf8(ByteArray(100_000).inputStream(), limitBytes = 99_999))
        assertEquals(100_000, BoundedText.readUtf8(ByteArray(100_000).inputStream(), limitBytes = 100_000)?.length)
    }
}
