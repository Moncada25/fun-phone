package com.bookverse.contacts.ui.screens.notes

import com.bookverse.contacts.utils.isUnsavedRecordingClip
import com.bookverse.contacts.utils.supersededRecordingPath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RecordingBackActionTest {
    @Test
    fun back_withoutChanges_exits() {
        assertEquals(
            RecordingBackAction.EXIT,
            resolveRecordingBackAction(hasChanges = false, hasTitle = true, hasClip = true),
        )
        assertEquals(
            RecordingBackAction.EXIT,
            resolveRecordingBackAction(hasChanges = false, hasTitle = false, hasClip = false),
        )
    }

    @Test
    fun back_withCompleteChanges_saves() {
        assertEquals(
            RecordingBackAction.SAVE,
            resolveRecordingBackAction(hasChanges = true, hasTitle = true, hasClip = true),
        )
    }

    @Test
    fun back_afterRemovingClip_asksBeforeDiscarding() {
        assertEquals(
            RecordingBackAction.CONFIRM_DISCARD,
            resolveRecordingBackAction(hasChanges = true, hasTitle = true, hasClip = false),
        )
    }

    @Test
    fun back_withoutTitle_asksBeforeDiscarding() {
        assertEquals(
            RecordingBackAction.CONFIRM_DISCARD,
            resolveRecordingBackAction(hasChanges = true, hasTitle = false, hasClip = true),
        )
    }

    @Test
    fun savedClip_isNeverTreatedAsUnsaved() {
        assertFalse(isUnsavedRecordingClip("/files/recordings/a.m4a", "/files/recordings/a.m4a"))
        assertFalse(isUnsavedRecordingClip(null, "/files/recordings/a.m4a"))
        assertFalse(isUnsavedRecordingClip("", null))
    }

    @Test
    fun freshClip_isUnsaved() {
        assertTrue(isUnsavedRecordingClip("/files/recordings/b.m4a", "/files/recordings/a.m4a"))
        assertTrue(isUnsavedRecordingClip("/files/recordings/b.m4a", null))
    }

    @Test
    fun supersededPath_onlyWhenSavedClipChanged() {
        assertEquals(
            "/files/recordings/a.m4a",
            supersededRecordingPath("/files/recordings/a.m4a", "/files/recordings/b.m4a"),
        )
        assertEquals(
            "/files/recordings/a.m4a",
            supersededRecordingPath("/files/recordings/a.m4a", null),
        )
        assertNull(supersededRecordingPath("/files/recordings/a.m4a", "/files/recordings/a.m4a"))
        assertNull(supersededRecordingPath(null, "/files/recordings/b.m4a"))
        assertNull(supersededRecordingPath("", "/files/recordings/b.m4a"))
    }
}
