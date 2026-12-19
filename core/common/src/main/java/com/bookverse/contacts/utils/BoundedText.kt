package com.bookverse.contacts.utils

import java.io.ByteArrayOutputStream
import java.io.InputStream

object BoundedText {
    const val SETTINGS_FILE_LIMIT_BYTES = 1024 * 1024

    fun readUtf8(input: InputStream, limitBytes: Int): String? {
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
        while (true) {
            val read = input.read(buffer)
            if (read < 0) break
            if (output.size() + read > limitBytes) return null
            output.write(buffer, 0, read)
        }
        return output.toString(Charsets.UTF_8.name())
    }
}
