package com.bookverse.contacts.domain.expenses

import com.bookverse.contacts.data.expenses.ExpenseCsv
import com.bookverse.contacts.data.expenses.ExpenseCsvRow
import com.bookverse.contacts.data.expenses.ExpenseTransaction

data class ExpenseImportPlan(
    val toImport: List<ExpenseCsvRow>,
    val duplicates: Int,
)

object ExpenseImportPlanner {
    fun plan(rows: List<ExpenseCsvRow>, existing: List<ExpenseTransaction>): ExpenseImportPlan {
        val remaining = existing.groupingBy(ExpenseCsv::duplicateKey).eachCount().toMutableMap()
        val toImport = mutableListOf<ExpenseCsvRow>()
        var duplicates = 0
        rows.forEach { row ->
            val key = ExpenseCsv.duplicateKey(row)
            val left = remaining[key] ?: 0
            if (left > 0) {
                remaining[key] = left - 1
                duplicates++
            } else {
                toImport += row
            }
        }
        return ExpenseImportPlan(toImport, duplicates)
    }
}
