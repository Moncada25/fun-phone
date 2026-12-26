package com.bookverse.contacts.data.repository

import com.bookverse.contacts.domain.call.CallBackgroundChoice
import com.bookverse.contacts.domain.call.CallBackgroundPreset
import java.io.File
import java.io.FileOutputStream

internal object ContactBackgroundPresetFile {
    private const val MAX_BYTES = 64L

    fun write(file: File, preset: CallBackgroundPreset) {
        val stored = checkNotNull(CallBackgroundChoice.Preset(preset).toStoredValue())
        FileOutputStream(file).use { output ->
            output.write(stored.toByteArray(Charsets.UTF_8))
            output.flush()
            output.fd.sync()
        }
    }

    fun read(file: File): CallBackgroundPreset? {
        if (file.length() !in 1L..MAX_BYTES) return null
        val choice = CallBackgroundChoice.fromStoredValue(file.readText(Charsets.UTF_8))
        return (choice as? CallBackgroundChoice.Preset)?.preset
    }
}
