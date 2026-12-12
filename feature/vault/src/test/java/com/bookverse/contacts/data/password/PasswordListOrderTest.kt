package com.bookverse.contacts.data.password

import com.bookverse.contacts.data.model.PasswordsSortOrder
import com.bookverse.contacts.data.model.PasswordsViewMode
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Locale

class PasswordListOrderTest {
    private fun credential(id: Long, name: String, updatedAt: Long, createdAt: Long) = PasswordCredential(
        id = id,
        name = name,
        username = "user",
        password = "secret",
        note = null,
        updatedAt = updatedAt,
        createdAt = createdAt,
    )

    private val bank = credential(1, "bank", updatedAt = 10, createdAt = 30)
    private val email = credential(2, "Émail", updatedAt = 30, createdAt = 10)
    private val cloud = credential(3, "Cloud", updatedAt = 20, createdAt = 20)
    private val all = listOf(email, cloud, bank)

    private fun ids(order: PasswordsSortOrder) = sortCredentials(all, order, Locale.ENGLISH).map { it.id }

    @Test
    fun nameIgnoresCaseAndAccents() {
        assertEquals(listOf(1L, 3L, 2L), ids(PasswordsSortOrder.NAME))
    }

    @Test
    fun modifiedShowsTheLatestChangeFirst() {
        assertEquals(listOf(2L, 3L, 1L), ids(PasswordsSortOrder.MODIFIED))
    }

    @Test
    fun createdShowsTheNewestFirst() {
        assertEquals(listOf(1L, 3L, 2L), ids(PasswordsSortOrder.CREATED))
    }

    @Test
    fun sameDateFallsBackToTheName() {
        val twins = listOf(credential(5, "Zeta", 50, 50), credential(4, "Alpha", 50, 50))
        assertEquals(listOf(4L, 5L), sortCredentials(twins, PasswordsSortOrder.MODIFIED, Locale.ENGLISH).map { it.id })
    }

    @Test
    fun unknownStoredValuesFallBackToTheDefaults() {
        assertEquals(PasswordsSortOrder.NAME, PasswordsSortOrder.fromName("OTHER"))
        assertEquals(PasswordsViewMode.LIST, PasswordsViewMode.fromName(null))
        assertEquals(PasswordsViewMode.GRID, PasswordsViewMode.fromName("GRID"))
    }
}
