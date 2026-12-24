package com.bookverse.contacts.ui.components.folders

import org.junit.Assert.assertEquals
import org.junit.Test

class FolderOrderTest {
    @Test
    fun savedFoldersComeFirstAndNewOnesKeepTheirOrderAtTheEnd() {
        assertEquals(listOf(3L, 1L, 2L, 4L), listOf(1L, 2L, 3L, 4L).inSavedOrder(listOf(3L, 9L, 1L)) { it })
    }

    @Test
    fun withoutASavedOrderTheListStaysAsItIs() {
        assertEquals(listOf(2L, 1L), listOf(2L, 1L).inSavedOrder(emptyList()) { it })
    }
}
