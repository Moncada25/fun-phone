package com.bookverse.contacts.domain.expenses

import androidx.compose.runtime.Immutable
import java.time.YearMonth

@Immutable
data class BudgetAlert(
    val budgetId: Long,
    val categoryName: String,
    val state: BudgetState,
)

fun interface BudgetAlertSink {
    suspend fun deliver(
        month: YearMonth,
        before: List<BudgetStatus>,
        after: List<BudgetStatus>,
    ): List<BudgetAlert>

    companion object {
        val None = BudgetAlertSink { _, _, _ -> emptyList() }
    }
}

object BudgetAlertPolicy {
    fun key(month: YearMonth, budgetId: Long, state: BudgetState): String = "$month:$budgetId:${state.name}"

    fun newAlerts(
        month: YearMonth,
        before: List<BudgetStatus>,
        after: List<BudgetStatus>,
        alreadySent: Set<String>,
    ): List<BudgetAlert> {
        val previous = before.associate { it.budget.id to it.state }
        return after.mapNotNull { status ->
            val was = previous[status.budget.id] ?: BudgetState.OK
            val raised = status.budget.limit > 0.0 && status.state.ordinal > was.ordinal
            if (!raised || key(month, status.budget.id, status.state) in alreadySent) return@mapNotNull null
            BudgetAlert(
                budgetId = status.budget.id,
                categoryName = status.category?.name.orEmpty(),
                state = status.state,
            )
        }
    }

    fun remember(month: YearMonth, alreadySent: Set<String>, alerts: List<BudgetAlert>): Set<String> =
        alreadySent.filter { it.startsWith("$month:") }.toSet() +
            alerts.map { key(month, it.budgetId, it.state) }
}
