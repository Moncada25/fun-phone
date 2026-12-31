package com.bookverse.contacts.data.repository

import java.io.File

internal object StoredMediaVersion {
    private const val WHOLE_SECOND_MILLIS = 1_000L

    fun stamp(file: File, previousMillis: Long, nowMillis: Long = System.currentTimeMillis()) {
        file.setLastModified(maxOf(nowMillis, previousMillis + 1L))
        if (file.lastModified() <= previousMillis) file.setLastModified(previousMillis + WHOLE_SECOND_MILLIS)
    }
}
