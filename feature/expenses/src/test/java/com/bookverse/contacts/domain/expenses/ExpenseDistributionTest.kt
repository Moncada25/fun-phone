package com.bookverse.contacts.domain.expenses

import com.bookverse.contacts.data.expenses.ExpenseTransaction
import com.bookverse.contacts.data.expenses.ExpenseType
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExpenseDistributionTest {
    @Test
    fun distributionIncludesIncomeAndExpenseShares() {
        val shares = buildCategoryDistribution(
            listOf(
                transaction(
                    id = 1L,
                    type = ExpenseType.INCOME,
                    amount = 100.0,
                    categoryId = 10L,
                    categoryName = "Bonus"
                ),
                transaction(
                    id = 2L,
                    type = ExpenseType.EXPENSE,
                    amount = 25.0,
                    categoryId = 20L,
                    categoryName = "Food"
                )
            )
        )

        assertEquals(2, shares.size)
        assertTrue(shares.any { it.type == ExpenseType.INCOME && it.name == "Bonus" })
        assertTrue(shares.any { it.type == ExpenseType.EXPENSE && it.name == "Food" })
        assertEquals(0.8f, shares.first { it.type == ExpenseType.INCOME }.percentage, 0.001f)
        assertEquals(0.2f, shares.first { it.type == ExpenseType.EXPENSE }.percentage, 0.001f)
    }

    @Test
    fun categoryCountsGroupTransactionsAndPutTheLargestFirst() {
        val counts = buildCategoryCounts(
            listOf(
                transaction(1L, ExpenseType.EXPENSE, 10.0, 20L, "Food"),
                transaction(2L, ExpenseType.INCOME, 900.0, 10L, "Salary"),
                transaction(3L, ExpenseType.EXPENSE, 15.0, 20L, "Food"),
                transaction(4L, ExpenseType.EXPENSE, 40.0, 30L, "Car"),
            )
        )

        assertEquals(listOf("Food" to 2, "Car" to 1, "Salary" to 1), counts.map { it.name to it.count })
        assertEquals(ExpenseType.INCOME, counts.last().type)
    }

    @Test
    fun categoryCountsKeepIncomeAndExpenseApartWithoutACategoryId() {
        val counts = buildCategoryCounts(
            listOf(
                transaction(1L, ExpenseType.EXPENSE, 10.0, null, "Other"),
                transaction(2L, ExpenseType.INCOME, 20.0, null, "Other"),
                transaction(3L, ExpenseType.EXPENSE, 30.0, null, "Other"),
            )
        )

        assertEquals(
            mapOf(ExpenseType.EXPENSE to 2, ExpenseType.INCOME to 1),
            counts.associate { it.type to it.count },
        )
    }

    private fun transaction(
        id: Long,
        type: ExpenseType,
        amount: Double,
        categoryId: Long?,
        categoryName: String
    ) = ExpenseTransaction(
        id = id,
        type = type,
        amount = amount,
        categoryId = categoryId,
        categoryName = categoryName,
        categoryColor = "#FF7043",
        date = LocalDate.of(2026, 9, 12),
        note = null
    )
}
