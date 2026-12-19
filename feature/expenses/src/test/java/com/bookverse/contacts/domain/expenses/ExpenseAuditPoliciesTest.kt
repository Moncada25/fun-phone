package com.bookverse.contacts.domain.expenses

import com.bookverse.contacts.data.expenses.ExpenseCsv
import com.bookverse.contacts.data.expenses.ExpenseCsvRow
import com.bookverse.contacts.data.expenses.ExpenseTransaction
import com.bookverse.contacts.data.expenses.ExpenseType
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class ExpenseAuditPoliciesTest {
    private val presets = listOf(
        DefaultCategoryPreset("expense_category_food", "Food"),
        DefaultCategoryPreset("expense_category_home", "Home"),
    )

    private fun transaction(
        amount: Double,
        date: LocalDate = LocalDate.of(2026, 12, 5),
        isFixed: Boolean = false,
        category: String = "Food",
    ) = ExpenseTransaction(
        type = ExpenseType.EXPENSE,
        amount = amount,
        categoryId = 1,
        categoryName = category,
        categoryColor = "#fff",
        date = date,
        note = null,
        isFixed = isFixed,
    )

    @Test
    fun defaultsAreSeededOnlyIntoAnEmptyTable() {
        assertEquals(
            presets.map { DefaultCategorySeedAction.Insert(it) },
            DefaultCategorySeedPolicy.plan(emptyList(), presets),
        )
        assertEquals(
            emptyList<DefaultCategorySeedAction>(),
            DefaultCategorySeedPolicy.plan(listOf(SeededCategory(1, "Food", "expense_category_food")), presets),
        )
    }

    @Test
    fun aDefaultTheUserRenamedIsLeftAloneAndAnUntouchedOneFollowsTheLanguage() {
        val existing = listOf(
            SeededCategory(1, "Groceries", null),
            SeededCategory(2, "Hogar", "expense_category_home"),
        )

        assertEquals(
            listOf(DefaultCategorySeedAction.Rename(2, "Home")),
            DefaultCategorySeedPolicy.plan(existing, presets),
        )
    }

    @Test
    fun aLanguageRenameNeverCollidesWithACategoryOfTheSameName() {
        val existing = listOf(
            SeededCategory(1, "home", null),
            SeededCategory(2, "Hogar", "expense_category_home"),
        )

        assertEquals(emptyList<DefaultCategorySeedAction>(), DefaultCategorySeedPolicy.plan(existing, presets))
    }

    @Test
    fun importingTheSameRowsTwiceImportsNothingTheSecondTime() {
        val rows = listOf(
            ExpenseCsvRow(LocalDate.of(2026, 12, 1), ExpenseType.EXPENSE, 800.0, "Rent", null, true),
            ExpenseCsvRow(LocalDate.of(2026, 12, 1), ExpenseType.EXPENSE, 800.0, "Rent", null, true),
            ExpenseCsvRow(LocalDate.of(2026, 12, 1), ExpenseType.EXPENSE, 30.0, "Gym", null, true),
        )
        val first = ExpenseImportPlanner.plan(rows, emptyList())
        assertEquals(3, first.toImport.size)

        val stored = rows.map { transaction(it.amount, it.date, it.isFixed, it.category) }
        val second = ExpenseImportPlanner.plan(rows, stored)

        assertEquals(0, second.toImport.size)
        assertEquals(3, second.duplicates)
    }

    @Test
    fun bothBudgetViewsAgreeWhenFloatingPointSumsFallJustShortOfTheLimit() {
        val spent = listOf(0.01, 2.21).sum()

        assertEquals(BudgetState.EXCEEDED, budgetStateFor(spent, 2.22))
        assertEquals(BudgetState.WARNING, budgetStateFor(1.67, 2.22))
        assertEquals(BudgetState.OK, budgetStateFor(1.0, 2.22))
        assertEquals(BudgetState.EXCEEDED, budgetStateFor(0.0, 0.0))
    }

    @Test
    fun aRecurringItemCountsFromItsOwnMonthOnwards() {
        val rent = transaction(800.0, LocalDate.of(2026, 3, 10), isFixed = true, category = "Rent")
        val all = listOf(rent)

        assertEquals(0, transactionsForMonth(all, YearMonth.of(2026, 2)).size)
        assertEquals(1, transactionsForMonth(all, YearMonth.of(2026, 3)).size)
        assertEquals(1, transactionsForMonth(all, YearMonth.of(2027, 1)).size)
        assertEquals(8000.0, buildYearlySummary(all, 2026).totals.expenses, 0.001)
        assertEquals(0.0, buildYearlySummary(all, 2025).totals.expenses, 0.001)
    }

    @Test
    fun spreadsheetCsvWithSemicolonsAndDecimalCommasIsRead() {
        val csv = "Date;Type;Amount;Currency;Category;Note;Recurring\r\n" +
            "2026-12-05;EXPENSE;12,50;EUR;Comida;café;false\r\n" +
            "2026-12-06;INCOME;1000;EUR;\"Sueldo; extra\";;true\r\n"

        val rows = ExpenseCsv.read(csv)

        assertEquals(listOf(12.5, 1000.0), rows.map { it.amount })
        assertEquals(listOf("Comida", "Sueldo; extra"), rows.map { it.category })
        assertEquals(',', ExpenseCsv.detectDelimiter("2026-12-05,EXPENSE,\"1;2\",EUR,Food,,false"))
    }

    @Test
    fun spreadsheetAmountsKeepTheirMagnitudeWhateverTheSeparators() {
        val cases = mapOf(
            "1500" to "1500",
            "12.5" to "12.5",
            "12,5" to "12.5",
            "12,50" to "12.50",
            "1,500" to "1500",
            "1,234,567" to "1234567",
            "1.234.567" to "1234567",
            "1,234.56" to "1234.56",
            "1.234,56" to "1234.56",
            "1.234.567,8" to "1234567.8",
        )

        cases.forEach { (raw, expected) -> assertEquals(raw, expected, ExpenseCsv.normalizeDecimal(raw)) }
    }

    @Test
    fun ambiguousOrMalformedSpreadsheetAmountsAreRejected() {
        listOf("1,5000", "12,34,5", "1.2.3", "12,345.6,7", "1,23.4").forEach { raw ->
            assertEquals(raw, null, ExpenseCsv.normalizeDecimal(raw))
        }
    }

    @Test
    fun groupedUsAmountIsImportedAtFullValue() {
        val rows = ExpenseCsv.read("2026-12-01,EXPENSE,\"1,500\",USD,Rent,,false\r\n")

        assertEquals(1500.0, rows.single().amount, 0.0)
    }
}
