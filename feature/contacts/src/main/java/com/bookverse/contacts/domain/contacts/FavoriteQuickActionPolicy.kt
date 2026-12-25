package com.bookverse.contacts.domain.contacts

enum class FavoriteQuickAction { CALL, MESSAGE, WHATSAPP, REMOVE }

object FavoriteQuickActionPolicy {
    fun actionsFor(phoneNumbers: List<String>): List<FavoriteQuickAction> =
        if (phoneNumbers.any { it.isNotBlank() }) {
            FavoriteQuickAction.entries
        } else {
            listOf(FavoriteQuickAction.REMOVE)
        }

    fun restoredOrder(currentOrder: List<String>, previousOrder: List<String>, restoredId: String): List<String> {
        if (restoredId in currentOrder || restoredId !in previousOrder) return currentOrder
        val previousNeighbor = previousOrder
            .subList(0, previousOrder.indexOf(restoredId))
            .lastOrNull { it in currentOrder }
        val index = previousNeighbor?.let { currentOrder.indexOf(it) + 1 } ?: 0
        return currentOrder.toMutableList().apply { add(index, restoredId) }
    }
}
