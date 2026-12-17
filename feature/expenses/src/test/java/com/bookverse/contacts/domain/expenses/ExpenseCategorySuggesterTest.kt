package com.bookverse.contacts.domain.expenses

import com.bookverse.contacts.data.expenses.ExpenseCategory
import com.bookverse.contacts.data.expenses.ExpenseTransaction
import com.bookverse.contacts.data.expenses.ExpenseType
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExpenseCategorySuggesterTest {
    private val food = ExpenseCategory(id = 1, name = "Food", colorHex = "#111111", type = ExpenseType.EXPENSE)
    private val transport = ExpenseCategory(id = 2, name = "Transport", colorHex = "#222222", type = ExpenseType.EXPENSE)
    private val salary = ExpenseCategory(id = 3, name = "Salary", colorHex = "#333333", type = ExpenseType.INCOME)
    private val categories = listOf(food, transport, salary)
    private var nextId = 1L

    private fun transaction(
        note: String?,
        category: ExpenseCategory?,
        day: Int = 1,
        amount: Double = 10.0,
        type: ExpenseType = category?.type ?: ExpenseType.EXPENSE,
        categoryId: Long? = category?.id,
    ) = ExpenseTransaction(
        id = nextId++,
        type = type,
        amount = amount,
        categoryId = categoryId,
        categoryName = category?.name.orEmpty(),
        categoryColor = category?.colorHex ?: "#000000",
        date = LocalDate.of(2026, 12, day),
        note = note,
        createdAt = nextId,
    )

    private fun suggest(note: String, history: List<ExpenseTransaction>, type: ExpenseType = ExpenseType.EXPENSE) =
        ExpenseCategorySuggester.suggest(note, type, history, categories)

    @Test
    fun suggestsTheCategoryUsedForTheSameNote() {
        val history = listOf(transaction("Uber", transport), transaction("Almuerzo", food))

        assertEquals(transport, suggest("uber", history))
        assertEquals(food, suggest("almuerzo", history))
    }

    @Test
    fun ignoresCaseAccentsAndPunctuation() {
        val history = listOf(transaction("Café, con María", food))

        assertEquals(food, suggest("CAFE maria", history))
    }

    @Test
    fun aSharedWordIsEnough() {
        val history = listOf(transaction("Uber al aeropuerto", transport))

        assertEquals(transport, suggest("uber oficina", history))
    }

    @Test
    fun shortWordsAndNumbersDoNotMatch() {
        val history = listOf(transaction("de la 15", food))

        assertNull(suggest("pan de la 15", history))
    }

    @Test
    fun theMostUsedCategoryWins() {
        val history = listOf(
            transaction("uber", food, day = 9),
            transaction("uber", transport, day = 1),
            transaction("uber", transport, day = 2),
        )

        assertEquals(transport, suggest("uber", history))
    }

    @Test
    fun aTieGoesToTheMostRecentCategory() {
        val history = listOf(transaction("mercado", food, day = 3), transaction("mercado", transport, day = 5))

        assertEquals(transport, suggest("mercado", history))
    }

    @Test
    fun onlyLooksAtTheSameTypeAndAtCategoriesThatStillExist() {
        val deleted = ExpenseCategory(id = 99, name = "Old", colorHex = "#999999", type = ExpenseType.EXPENSE)
        val history = listOf(
            transaction("bono", salary),
            transaction("bono", deleted),
            transaction("bono", null),
        )

        assertNull(suggest("bono", history))
        assertEquals(salary, suggest("bono", history, ExpenseType.INCOME))
    }

    @Test
    fun nothingToSuggestWithoutNoteOrHistory() {
        assertNull(suggest("uber", emptyList()))
        assertNull(suggest("  ", listOf(transaction("uber", transport))))
        assertNull(suggest("uber", listOf(transaction(null, transport), transaction(" ", transport))))
    }

    @Test
    fun frequentNotesAreRepeatedNotesOrderedByUseThenRecency() {
        val history = listOf(
            transaction("Uber", transport, day = 1, amount = 8.0),
            transaction("uber", transport, day = 4, amount = 9.0),
            transaction("Almuerzo", food, day = 2),
            transaction("almuerzo", food, day = 3),
            transaction("ALMUERZO", food, day = 6, amount = 25.0),
            transaction("Café", food, day = 7),
            transaction("Café", food, day = 8, amount = 4.0),
            transaction("Cine", food, day = 9),
            transaction("Sueldo", salary, day = 1),
            transaction("Sueldo", salary, day = 2),
        )

        val notes = ExpenseCategorySuggester.frequentNotes(ExpenseType.EXPENSE, history, categories)

        assertEquals(
            listOf(
                ExpenseNoteSuggestion("ALMUERZO", food.id, 25.0),
                ExpenseNoteSuggestion("Café", food.id, 4.0),
                ExpenseNoteSuggestion("uber", transport.id, 9.0),
            ),
            notes,
        )
    }

    @Test
    fun frequentNotesRespectTheLimitAndSkipDeletedCategories() {
        val deleted = ExpenseCategory(id = 99, name = "Old", colorHex = "#999999", type = ExpenseType.EXPENSE)
        val history = listOf("a1", "b2", "c3").flatMap { note ->
            listOf(transaction(note, food), transaction(note, food))
        } + listOf(transaction("viejo", deleted), transaction("viejo", deleted))

        val notes = ExpenseCategorySuggester.frequentNotes(ExpenseType.EXPENSE, history, categories, limit = 2)

        assertEquals(2, notes.size)
        assertTrue(notes.none { it.note == "viejo" })
    }
}
