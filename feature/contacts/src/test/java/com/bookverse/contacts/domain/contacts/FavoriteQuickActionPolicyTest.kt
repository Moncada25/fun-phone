package com.bookverse.contacts.domain.contacts

import org.junit.Assert.assertEquals
import org.junit.Test

class FavoriteQuickActionPolicyTest {
    @Test
    fun removingStaysLastAndFarFromCalling() {
        assertEquals(
            listOf(
                FavoriteQuickAction.CALL,
                FavoriteQuickAction.MESSAGE,
                FavoriteQuickAction.WHATSAPP,
                FavoriteQuickAction.REMOVE,
            ),
            FavoriteQuickActionPolicy.actionsFor(listOf("3001234567")),
        )
    }

    @Test
    fun contactsWithoutANumberOnlyOfferRemoving() {
        assertEquals(listOf(FavoriteQuickAction.REMOVE), FavoriteQuickActionPolicy.actionsFor(emptyList()))
        assertEquals(listOf(FavoriteQuickAction.REMOVE), FavoriteQuickActionPolicy.actionsFor(listOf(" ")))
    }

    @Test
    fun undoPutsTheFavoriteBackInItsPlace() {
        val previous = listOf("a", "b", "c", "d")

        assertEquals(previous, FavoriteQuickActionPolicy.restoredOrder(listOf("a", "c", "d"), previous, "b"))
        assertEquals(previous, FavoriteQuickActionPolicy.restoredOrder(listOf("b", "c", "d"), previous, "a"))
        assertEquals(previous, FavoriteQuickActionPolicy.restoredOrder(listOf("a", "b", "c"), previous, "d"))
    }

    @Test
    fun undoKeepsChangesMadeMeanwhile() {
        val previous = listOf("a", "b", "c", "d")

        assertEquals(
            listOf("d", "a", "c"),
            FavoriteQuickActionPolicy.restoredOrder(listOf("d", "a"), previous, "c"),
        )
    }

    @Test
    fun undoLeavesTheOrderAloneWhenThereIsNothingToRestore() {
        assertEquals(listOf("a", "b"), FavoriteQuickActionPolicy.restoredOrder(listOf("a", "b"), listOf("b", "a"), "b"))
        assertEquals(listOf("a"), FavoriteQuickActionPolicy.restoredOrder(listOf("a"), listOf("a"), "x"))
    }
}
