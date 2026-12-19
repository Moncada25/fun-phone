package com.bookverse.contacts.domain.expenses

import androidx.compose.runtime.Immutable
import com.bookverse.contacts.data.expenses.ExpenseCategory
import com.bookverse.contacts.data.expenses.ExpenseTransaction
import com.bookverse.contacts.data.expenses.ExpenseType
import java.text.Normalizer
import java.util.Locale

@Immutable
data class ExpenseNoteSuggestion(
    val note: String,
    val categoryId: Long,
    val amount: Double,
)

object ExpenseCategorySuggester {
    private const val MIN_WORD_LENGTH = 3
    private const val MIN_REPETITIONS = 2
    private const val DEFAULT_NOTE_LIMIT = 6

    private val combiningMarks = Regex("""\p{Mn}+""")
    private val wordSeparators = Regex("""[^\p{L}\p{N}]+""")
    private val recency = compareBy<ExpenseTransaction>({ it.date }, { it.createdAt })

    fun suggest(
        note: String,
        type: ExpenseType,
        transactions: List<ExpenseTransaction>,
        categories: List<ExpenseCategory>,
    ): ExpenseCategory? {
        val words = words(note)
        if (words.isEmpty()) return null
        val candidates = categories.filter { it.type == type }.associateBy { it.id }
        val scores = mutableMapOf<Long, Double>()
        val latest = mutableMapOf<Long, ExpenseTransaction>()
        history(type, transactions, candidates.keys).forEach { transaction ->
            val categoryId = transaction.categoryId ?: return@forEach
            val other = words(transaction.note.orEmpty())
            val shared = words.intersect(other).size
            if (shared == 0) return@forEach
            scores[categoryId] = (scores[categoryId] ?: 0.0) + shared.toDouble() / words.union(other).size
            val known = latest[categoryId]
            if (known == null || recency.compare(transaction, known) > 0) latest[categoryId] = transaction
        }
        val best = scores.entries.maxWithOrNull(
            compareBy<Map.Entry<Long, Double>> { it.value }
                .thenComparing({ latest.getValue(it.key) }, recency),
        ) ?: return null
        return candidates[best.key]
    }

    fun frequentNotes(
        type: ExpenseType,
        transactions: List<ExpenseTransaction>,
        categories: List<ExpenseCategory>,
        limit: Int = DEFAULT_NOTE_LIMIT,
    ): List<ExpenseNoteSuggestion> {
        val candidates = categories.filter { it.type == type }.map { it.id }.toSet()
        return history(type, transactions, candidates)
            .groupBy { normalize(it.note.orEmpty()) }
            .filterValues { it.size >= MIN_REPETITIONS }
            .values
            .sortedWith(
                compareByDescending<List<ExpenseTransaction>> { it.size }
                    .thenComparing({ it.maxWith(recency) }, recency.reversed()),
            )
            .take(limit)
            .map { group ->
                val last = group.maxWith(recency)
                ExpenseNoteSuggestion(
                    note = last.note.orEmpty().trim(),
                    categoryId = last.categoryId ?: 0L,
                    amount = last.amount,
                )
            }
    }

    private fun history(
        type: ExpenseType,
        transactions: List<ExpenseTransaction>,
        categoryIds: Set<Long>,
    ): List<ExpenseTransaction> = transactions.filter { transaction ->
        transaction.type == type &&
            transaction.categoryId in categoryIds &&
            !transaction.note.isNullOrBlank()
    }

    private fun words(text: String): Set<String> =
        normalize(text).split(' ').filter { word -> word.length >= MIN_WORD_LENGTH && word.any(Char::isLetter) }.toSet()

    private fun normalize(text: String): String =
        combiningMarks.replace(Normalizer.normalize(text.lowercase(Locale.ROOT), Normalizer.Form.NFD), "")
            .replace(wordSeparators, " ")
            .trim()
}
