package com.bookverse.contacts.domain.expenses

import com.bookverse.contacts.data.expenses.ExpenseCategory
import com.bookverse.contacts.data.expenses.ExpenseCsv
import com.bookverse.contacts.data.expenses.ExpenseCsvRow
import com.bookverse.contacts.data.expenses.ExpenseTransaction
import com.bookverse.contacts.data.expenses.ExpenseType
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExpenseCategoryNamePolicyTest {
    private val food = ExpenseCategory(id = 1, name = "Food", colorHex = "#111111", type = ExpenseType.EXPENSE)
    private val salary = ExpenseCategory(id = 2, name = "Salary", colorHex = "#222222", type = ExpenseType.INCOME)
    private val existing = listOf(food, salary)

    @Test
    fun newCategoryWithATakenNameIsADuplicateIgnoringCaseAndSpacing() {
        assertTrue(ExpenseCategoryNamePolicy.isDuplicate("Food", 0, existing))
        assertTrue(ExpenseCategoryNamePolicy.isDuplicate("  fOOD ", 0, existing))
        assertTrue(ExpenseCategoryNamePolicy.isDuplicate("salary", 0, existing))
        assertFalse(ExpenseCategoryNamePolicy.isDuplicate("Foods", 0, existing))
        assertFalse(ExpenseCategoryNamePolicy.isDuplicate("Food", 0, emptyList()))
    }

    @Test
    fun duplicateCheckIgnoresTheTypeBecauseNamesAreUniqueAcrossTypes() {
        val incoming = ExpenseCategory(name = "food", colorHex = "#333333", type = ExpenseType.INCOME)
        assertEquals(food, ExpenseCategoryNamePolicy.findByName(incoming.name, existing, incoming.id))
    }

    @Test
    fun editingACategoryKeepsItsOwnNameButCannotTakeAnotherOne() {
        assertFalse(ExpenseCategoryNamePolicy.isDuplicate("Food", food.id, existing))
        assertFalse(ExpenseCategoryNamePolicy.isDuplicate("food ", food.id, existing))
        assertTrue(ExpenseCategoryNamePolicy.isDuplicate("Salary", food.id, existing))
        assertFalse(ExpenseCategoryNamePolicy.isDuplicate("Groceries", food.id, existing))
    }

    @Test
    fun importReusesTheCategoryOfTheSameTypeFirst() {
        val incomeFood = ExpenseCategory(id = 3, name = "food", colorHex = "#333333", type = ExpenseType.INCOME)
        val categories = existing + incomeFood
        assertEquals(food, ExpenseCategoryNamePolicy.resolveForImport("FOOD", ExpenseType.EXPENSE, categories))
        assertEquals(incomeFood, ExpenseCategoryNamePolicy.resolveForImport("Food", ExpenseType.INCOME, categories))
    }

    @Test
    fun importReusesASameNamedCategoryOfTheOtherTypeInsteadOfReplacingIt() {
        assertEquals(food, ExpenseCategoryNamePolicy.resolveForImport(" food", ExpenseType.INCOME, existing))
        assertEquals(salary, ExpenseCategoryNamePolicy.resolveForImport("SALARY", ExpenseType.EXPENSE, existing))
        assertNull(ExpenseCategoryNamePolicy.resolveForImport("Travel", ExpenseType.EXPENSE, existing))
    }

    @Test
    fun importedRowStaysADuplicateOfTheTransactionStoredUnderTheReusedCategory() {
        val row = ExpenseCsvRow(
            date = LocalDate.of(2026, 1, 15),
            type = ExpenseType.INCOME,
            amount = 12.5,
            category = "food",
            note = "refund",
            isFixed = false,
        )
        val category = requireNotNull(ExpenseCategoryNamePolicy.resolveForImport(row.category, row.type, existing))
        val stored = ExpenseTransaction(
            type = row.type,
            amount = row.amount,
            categoryId = category.id,
            categoryName = category.name,
            categoryColor = category.colorHex,
            date = row.date,
            note = row.note,
            isFixed = row.isFixed,
        )
        assertEquals(food.id, stored.categoryId)
        assertEquals(ExpenseType.INCOME, stored.type)
        assertEquals(ExpenseCsv.duplicateKey(row), ExpenseCsv.duplicateKey(stored))
    }
}
