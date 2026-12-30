package com.bookverse.contacts.data.repository

import com.bookverse.contacts.domain.call.CallBackgroundPreset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class ContactBackgroundPresetFileTest {
    @get:Rule
    val folder = TemporaryFolder()

    @Test
    fun everyPresetRoundTrips() {
        CallBackgroundPreset.entries.forEach { preset ->
            val file = folder.newFile()

            ContactBackgroundPresetFile.write(file, preset)

            assertEquals(preset, ContactBackgroundPresetFile.read(file))
        }
    }

    @Test
    fun imagesAndUnknownValuesAreNotPresets() {
        val contents = listOf(
            byteArrayOf(),
            byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte()),
            ByteArray(4096) { 1 },
            "preset:GONE".toByteArray(),
            "image".toByteArray(),
        )

        contents.forEach { bytes ->
            val file = folder.newFile().apply { writeBytes(bytes) }

            assertNull(ContactBackgroundPresetFile.read(file))
        }
        assertNull(ContactBackgroundPresetFile.read(folder.root.resolve("missing")))
    }
}
