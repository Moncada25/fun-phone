package com.bookverse.contacts.data.expenses

import android.content.Context
import android.database.sqlite.SQLiteConstraintException
import android.net.Uri
import androidx.annotation.StringRes
import com.bookverse.contacts.domain.expenses.ExpenseCategoryNamePolicy
import com.bookverse.contacts.feature.expenses.R
import com.bookverse.contacts.utils.FixedTransactionsBackupUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.IOException

class ExpensesRepository(
    private val dao: ExpenseDao,
    private val context: Context
) : ExpensesStore {
    private data class DefaultCategory(
        @param:StringRes val nameRes: Int,
        val color: String,
        val type: ExpenseType,
        val resKey: String
    )

    private val defaultCategories = listOf(
        DefaultCategory(R.string.expense_category_food, "#FF7043", ExpenseType.EXPENSE, "expense_category_food"),
        DefaultCategory(R.string.expense_category_transport, "#29B6F6", ExpenseType.EXPENSE, "expense_category_transport"),
        DefaultCategory(R.string.expense_category_entertainment, "#BA68C8", ExpenseType.EXPENSE, "expense_category_entertainment"),
        DefaultCategory(R.string.expense_category_home, "#8D6E63", ExpenseType.EXPENSE, "expense_category_home"),
        DefaultCategory(R.string.expense_category_shopping, "#66BB6A", ExpenseType.EXPENSE, "expense_category_shopping"),
        DefaultCategory(R.string.expense_category_health, "#EF5350", ExpenseType.EXPENSE, "expense_category_health"),
        DefaultCategory(R.string.expense_category_education, "#FFA726", ExpenseType.EXPENSE, "expense_category_education"),
        DefaultCategory(R.string.expense_category_travel, "#26C6DA", ExpenseType.EXPENSE, "expense_category_travel"),
        DefaultCategory(R.string.expense_category_salary, "#66BB6A", ExpenseType.INCOME, "expense_category_salary"),
        DefaultCategory(R.string.expense_category_bonus, "#29B6F6", ExpenseType.INCOME, "expense_category_bonus"),
        DefaultCategory(R.string.expense_category_freelance, "#AB47BC", ExpenseType.INCOME, "expense_category_freelance")
    )

    override val categories: Flow<List<ExpenseCategory>> =
        dao.observeCategories().map { list -> list.map { it.toDomain() } }
    override val transactions: Flow<List<ExpenseTransaction>> =
        dao.observeTransactions().map { list -> list.map { it.toDomain() } }
    override val budgetsWithCategories: Flow<List<Pair<ExpenseBudget, ExpenseCategory?>>> =
        dao.observeBudgetsWithCategory().map { list ->
            list.map { rel -> rel.budget.toDomain() to rel.toCategoryDomain() }
        }

    override suspend fun seedDefaultCategoriesIfNeeded() = withContext(Dispatchers.IO) {
        val existing = dao.getCategories()
        val existingByResKey = existing.filter { it.nameResKey != null }.associateBy { it.nameResKey }
        val takenNames = existing.map { ExpenseCategoryNamePolicy.key(it.name) }.toMutableSet()
        defaultCategories.forEach { preset ->
            val localizedName = context.getString(preset.nameRes).trim()
            val nameKey = ExpenseCategoryNamePolicy.key(localizedName)
            val match = existingByResKey[preset.resKey]
            try {
                when {
                    match != null -> {
                        val renames = match.name != localizedName
                        val keepsOwnKey = ExpenseCategoryNamePolicy.key(match.name) == nameKey
                        if (renames && (keepsOwnKey || nameKey !in takenNames)) {
                            dao.updateCategory(match.copy(name = localizedName))
                            takenNames += nameKey
                        }
                    }
                    nameKey !in takenNames -> {
                        dao.insertCategory(
                            ExpenseCategoryEntity(
                                name = localizedName,
                                colorHex = preset.color,
                                isDefault = true,
                                type = preset.type,
                                nameResKey = preset.resKey
                            )
                        )
                        takenNames += nameKey
                    }
                }
            } catch (_: SQLiteConstraintException) {
                takenNames += nameKey
            }
        }
    }

    override suspend fun upsertTransaction(transaction: ExpenseTransaction): Long =
        withContext(Dispatchers.IO) {
            val sanitized = transaction.copy(
                amount = transaction.amount.coerceAtLeast(0.0),
                date = transaction.date,
                createdAt = if (transaction.id == 0L) System.currentTimeMillis() else transaction.createdAt,
                updatedAt = System.currentTimeMillis()
            )
            val entity = sanitized.toEntity()
            if (sanitized.id == 0L) {
                dao.insertTransaction(entity)
            } else {
                dao.updateTransaction(entity)
                sanitized.id
            }
        }

    override suspend fun deleteTransaction(id: Long) {
        withContext(Dispatchers.IO) {
            dao.getTransactionById(id)?.let { dao.deleteTransaction(it) }
        }
    }

    override suspend fun upsertCategory(category: ExpenseCategory): Long =
        when (val result = saveCategory(category)) {
            is CategorySaveResult.Saved -> result.id
            CategorySaveResult.DuplicateName,
            CategorySaveResult.Failed -> throw IllegalStateException("Category name already exists")
        }

    override suspend fun saveCategory(category: ExpenseCategory): CategorySaveResult =
        withContext(Dispatchers.IO) {
            val name = category.name.trim()
            val existing = dao.getCategories().map { it.toDomain() }
            if (ExpenseCategoryNamePolicy.isDuplicate(name, category.id, existing)) {
                return@withContext CategorySaveResult.DuplicateName
            }
            val sanitized = category.copy(
                name = name,
                createdAt = if (category.id == 0L) System.currentTimeMillis() else category.createdAt
            )
            val entity = sanitized.toEntity()
            try {
                if (sanitized.id == 0L) {
                    CategorySaveResult.Saved(dao.insertCategory(entity))
                } else {
                    dao.updateCategory(entity)
                    dao.updateTransactionsCategoryMeta(entity.id, entity.name, entity.colorHex)
                    CategorySaveResult.Saved(sanitized.id)
                }
            } catch (_: SQLiteConstraintException) {
                CategorySaveResult.DuplicateName
            }
        }

    override suspend fun deleteCategory(categoryId: Long): Boolean = withContext(Dispatchers.IO) {
        val entity = dao.getCategoryById(categoryId) ?: return@withContext false
        if (dao.countTransactionsForCategory(categoryId) > 0) {
            return@withContext false
        }
        dao.deleteCategory(entity)
        dao.getBudgetForCategory(categoryId)?.let { dao.deleteBudget(it) }
        true
    }

    override suspend fun upsertBudget(budget: ExpenseBudget): Long = withContext(Dispatchers.IO) {
        val sanitized = budget.copy(
            limit = budget.limit.coerceAtLeast(0.0),
            createdAt = if (budget.id == 0L) System.currentTimeMillis() else budget.createdAt,
            updatedAt = System.currentTimeMillis()
        )
        val entity = sanitized.toEntity()
        if (sanitized.id == 0L) {
            dao.insertBudget(entity)
        } else {
            dao.updateBudget(entity)
            sanitized.id
        }
    }

    override suspend fun deleteBudget(budgetId: Long) {
        withContext(Dispatchers.IO) {
            dao.getBudgetById(budgetId)?.let { dao.deleteBudget(it) }
        }
    }

    override suspend fun getTransaction(id: Long): ExpenseTransaction? = withContext(Dispatchers.IO) {
        dao.getTransactionById(id)?.toDomain()
    }

    override suspend fun getCategory(categoryId: Long): ExpenseCategory? = withContext(Dispatchers.IO) {
        dao.getCategoryById(categoryId)?.toDomain()
    }

    override suspend fun exportFixedTransactions(
        transactions: List<ExpenseTransaction>,
        uri: Uri,
    ): ExpenseExportSummary {
        val summary = FixedTransactionsBackupUtils.exportFixedTransactions(
            context = context,
            transactions = transactions,
            uri = uri,
        )
        return ExpenseExportSummary(summary.count)
    }

    override suspend fun importFixedTransactions(uri: Uri): ExpenseImportSummary {
        val summary = FixedTransactionsBackupUtils.importFixedTransactions(
            context = context,
            store = this,
            uri = uri,
        )
        return ExpenseImportSummary(summary.count)
    }

    override suspend fun exportTransactionsCsv(
        uri: Uri,
        headers: ExpenseCsvHeaders,
        currencyCode: String,
    ): ExpenseExportSummary = withContext(Dispatchers.IO) {
        val transactions = dao.getTransactionsForExport()
        val resolver = context.contentResolver
        val stream = runCatching { resolver.openOutputStream(uri, "wt") }.getOrNull()
            ?: resolver.openOutputStream(uri, "w")
            ?: throw IOException("Unable to open output stream")
        val count = stream.bufferedWriter(Charsets.UTF_8).use { writer ->
            ExpenseCsv.write(
                out = writer,
                headers = headers,
                transactions = transactions.asSequence().map { it.toDomain() }.asIterable(),
                currencyCode = currencyCode,
            )
        }
        ExpenseExportSummary(count)
    }

    override suspend fun importTransactionsCsv(uri: Uri): ExpenseCsvImportSummary = withContext(Dispatchers.IO) {
        val text = context.contentResolver.openInputStream(uri)?.use { stream ->
            stream.readBytes().toString(Charsets.UTF_8)
        } ?: throw IOException("Unable to open input stream")
        val rows = ExpenseCsv.read(text)
        val categories = dao.getCategories().map { it.toDomain() }.toMutableList()
        val existing = dao.getTransactionsForExport()
            .groupingBy { ExpenseCsv.duplicateKey(it.toDomain()) }
            .eachCount()
            .toMutableMap()
        var imported = 0
        var duplicates = 0
        rows.forEach { row ->
            val key = ExpenseCsv.duplicateKey(row)
            val remaining = existing[key] ?: 0
            if (remaining > 0) {
                existing[key] = remaining - 1
                duplicates++
                return@forEach
            }
            val category = ExpenseCategoryNamePolicy.resolveForImport(row.category, row.type, categories)
                ?: createImportedCategory(row).also(categories::add)
            upsertTransaction(
                ExpenseTransaction(
                    type = row.type,
                    amount = row.amount,
                    categoryId = category.id,
                    categoryName = category.name,
                    categoryColor = category.colorHex,
                    date = row.date,
                    note = row.note,
                    isFixed = row.isFixed,
                )
            )
            imported++
        }
        ExpenseCsvImportSummary(imported = imported, duplicates = duplicates)
    }

    private suspend fun createImportedCategory(row: ExpenseCsvRow): ExpenseCategory {
        val created = ExpenseCategory(
            name = row.category.trim(),
            colorHex = IMPORTED_CATEGORY_COLOR,
            type = row.type,
        )
        return when (val result = saveCategory(created)) {
            is CategorySaveResult.Saved -> created.copy(id = result.id)
            CategorySaveResult.DuplicateName,
            CategorySaveResult.Failed -> ExpenseCategoryNamePolicy.resolveForImport(
                row.category,
                row.type,
                dao.getCategories().map { it.toDomain() },
            ) ?: throw IOException("Unable to resolve imported category")
        }
    }

    private companion object {
        const val IMPORTED_CATEGORY_COLOR = "#607D8B"
    }
}

private fun BudgetWithCategory.toCategoryDomain(): ExpenseCategory? {
    val id = categoryId ?: return null
    val name = categoryName ?: return null
    val color = categoryColor ?: return null
    val type = ExpenseType.fromName(categoryType)
    return ExpenseCategory(
        id = id,
        name = name,
        colorHex = color,
        isDefault = categoryIsDefault ?: false,
        createdAt = categoryCreatedAt ?: System.currentTimeMillis(),
        type = type,
        nameResKey = null
    )
}
