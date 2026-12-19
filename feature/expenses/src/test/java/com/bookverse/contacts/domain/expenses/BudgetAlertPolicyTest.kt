package com.bookverse.contacts.domain.expenses

import com.bookverse.contacts.data.expenses.ExpenseBudget
import com.bookverse.contacts.data.expenses.ExpenseCategory
import com.bookverse.contacts.data.expenses.ExpenseTransaction
import com.bookverse.contacts.data.expenses.ExpenseType
import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BudgetAlertPolicyTest {
    private val month = YearMonth.of(2026, 12)
    private val food = ExpenseCategory(id = 1, name = "Food", colorHex = "#111111", type = ExpenseType.EXPENSE)
    private val transport = ExpenseCategory(id = 2, name = "Transport", colorHex = "#222222", type = ExpenseType.EXPENSE)
    private val budgets = listOf(
        ExpenseBudget(id = 10, categoryId = food.id, limit = 100.0) to food,
        ExpenseBudget(id = 20, categoryId = transport.id, limit = 200.0) to transport,
    )

    private fun spend(category: ExpenseCategory, amount: Double, type: ExpenseType = ExpenseType.EXPENSE) =
        ExpenseTransaction(
            type = type,
            amount = amount,
            categoryId = category.id,
            categoryName = category.name,
            categoryColor = category.colorHex,
            date = LocalDate.of(2026, 12, 5),
            note = null,
        )

    private fun statuses(
        vararg transactions: ExpenseTransaction,
        with: List<Pair<ExpenseBudget, ExpenseCategory?>> = budgets,
    ) = buildBudgetStatuses(transactions.toList(), with)

    private fun alerts(before: List<BudgetStatus>, after: List<BudgetStatus>, sent: Set<String> = emptySet()) =
        BudgetAlertPolicy.newAlerts(month, before, after, sent)

    @Test
    fun crossingTheWarningThresholdAlertsOnce() {
        val before = statuses(spend(food, 50.0))
        val after = statuses(spend(food, 50.0), spend(food, 30.0))

        assertEquals(listOf(BudgetAlert(10, "Food", BudgetState.WARNING)), alerts(before, after))
        assertTrue(alerts(after, after).isEmpty())
    }

    @Test
    fun exceedingAlertsEvenStraightFromOk() {
        val after = statuses(spend(food, 120.0))

        assertEquals(listOf(BudgetAlert(10, "Food", BudgetState.EXCEEDED)), alerts(statuses(), after))
    }

    @Test
    fun goingFromWarningToExceededIsANewAlert() {
        val before = statuses(spend(food, 80.0))
        val after = statuses(spend(food, 80.0), spend(food, 30.0))
        val sent = setOf(BudgetAlertPolicy.key(month, 10, BudgetState.WARNING))

        assertEquals(listOf(BudgetAlert(10, "Food", BudgetState.EXCEEDED)), alerts(before, after, sent))
    }

    @Test
    fun anAlertAlreadySentThisMonthIsNotRepeatedAfterDroppingAndRisingAgain() {
        val sent = setOf(BudgetAlertPolicy.key(month, 10, BudgetState.WARNING))

        assertTrue(alerts(statuses(spend(food, 10.0)), statuses(spend(food, 80.0)), sent).isEmpty())
    }

    @Test
    fun onlyBudgetsThatRoseAlert() {
        val before = statuses(spend(transport, 190.0))
        val after = statuses(spend(transport, 190.0), spend(food, 76.0))

        assertEquals(listOf(BudgetAlert(10, "Food", BudgetState.WARNING)), alerts(before, after))
    }

    @Test
    fun loweringSpendingIncomeAndBudgetsWithoutLimitDoNotAlert() {
        val unlimited = listOf(ExpenseBudget(id = 30, categoryId = food.id, limit = 0.0) to food)

        assertTrue(alerts(statuses(spend(food, 120.0)), statuses(spend(food, 80.0))).isEmpty())
        assertTrue(alerts(statuses(), statuses(spend(food, 500.0, ExpenseType.INCOME))).isEmpty())
        assertTrue(alerts(emptyList(), statuses(spend(food, 5.0), with = unlimited)).isEmpty())
    }

    @Test
    fun aNewBudgetThatStartsOverItsLimitAlerts() {
        val after = statuses(spend(food, 150.0))

        assertEquals(listOf(BudgetAlert(10, "Food", BudgetState.EXCEEDED)), alerts(emptyList(), after))
    }

    @Test
    fun rememberingKeepsOnlyTheCurrentMonth() {
        val november = BudgetAlertPolicy.key(YearMonth.of(2026, 11), 10, BudgetState.EXCEEDED)
        val december = BudgetAlertPolicy.key(month, 20, BudgetState.WARNING)

        val remembered = BudgetAlertPolicy.remember(
            month,
            setOf(november, december),
            listOf(BudgetAlert(10, "Food", BudgetState.WARNING)),
        )

        assertEquals(setOf(december, BudgetAlertPolicy.key(month, 10, BudgetState.WARNING)), remembered)
    }
}
