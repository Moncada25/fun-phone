package com.bookverse.contacts.domain.expenses

import com.bookverse.contacts.data.expenses.ExpenseCategory
import com.bookverse.contacts.data.expenses.ExpenseType

object ExpenseCategoryNamePolicy {
    fun key(name: String): String = name.trim().lowercase()

    fun findByName(
        name: String,
        existing: List<ExpenseCategory>,
        ownId: Long = 0,
    ): ExpenseCategory? {
        val nameKey = key(name)
        return existing.firstOrNull { (ownId == 0L || it.id != ownId) && key(it.name) == nameKey }
    }

    fun isDuplicate(name: String, ownId: Long, existing: List<ExpenseCategory>): Boolean =
        findByName(name, existing, ownId) != null

    fun resolveForImport(
        name: String,
        type: ExpenseType,
        existing: List<ExpenseCategory>,
    ): ExpenseCategory? {
        val nameKey = key(name)
        val sameName = existing.filter { key(it.name) == nameKey }
        return sameName.firstOrNull { it.type == type } ?: sameName.firstOrNull()
    }
}
