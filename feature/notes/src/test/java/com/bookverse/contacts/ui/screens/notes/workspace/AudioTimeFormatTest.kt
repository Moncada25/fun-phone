package com.bookverse.contacts.ui.screens.notes.workspace

import org.junit.Assert.assertEquals
import org.junit.Test

class AudioTimeFormatTest {
    @Test
    fun formatAudioTime_seconds() {
        assertEquals("00:02", formatAudioTime(2000))
    }

    @Test
    fun formatAudioTime_minutes() {
        assertEquals("12:05", formatAudioTime(725000))
    }

    @Test
    fun formatAudioTime_hours() {
        assertEquals("1:02:03", formatAudioTime(3723000))
    }

    @Test
    fun formatAudioTime_negative_isZero() {
        assertEquals("00:00", formatAudioTime(-50))
    }
}
