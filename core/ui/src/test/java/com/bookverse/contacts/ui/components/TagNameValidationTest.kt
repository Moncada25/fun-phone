package com.bookverse.contacts.ui.components

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TagNameValidationTest {
    private val existing = listOf("Work", "Family ")

    @Test
    fun matchesIgnoringCaseAndSurroundingSpaces() {
        assertTrue(isTagNameTaken(" work ", currentName = null, existingNames = existing))
        assertTrue(isTagNameTaken("FAMILY", currentName = null, existingNames = existing))
    }

    @Test
    fun keepingTheSameNameWhileEditingIsAllowed() {
        assertFalse(isTagNameTaken("work", currentName = "Work", existingNames = existing))
    }

    @Test
    fun newAndBlankNamesAreNotTaken() {
        assertFalse(isTagNameTaken("Gym", currentName = null, existingNames = existing))
        assertFalse(isTagNameTaken("  ", currentName = null, existingNames = existing))
    }
}
