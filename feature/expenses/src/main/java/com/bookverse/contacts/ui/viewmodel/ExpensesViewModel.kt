package com.bookverse.contacts.ui.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bookverse.contacts.data.expenses.CategorySaveResult
import com.bookverse.contacts.data.expenses.ExpenseBudget
import com.bookverse.contacts.data.expenses.ExpenseCategory
import com.bookverse.contacts.data.expenses.ExpenseCsvHeaders
import com.bookverse.contacts.data.expenses.ExpenseCsvImportSummary
import com.bookverse.contacts.data.expenses.ExpenseExportSummary
import com.bookverse.contacts.data.expenses.ExpenseImportSummary
import com.bookverse.contacts.data.expenses.ExpenseTransaction
import com.bookverse.contacts.data.expenses.ExpenseType
import com.bookverse.contacts.data.expenses.ExpensesStore
import com.bookverse.contacts.domain.expenses.ExpenseTransactionFilter
import com.bookverse.contacts.domain.expenses.ManageExpenseBudgetsUseCase
import com.bookverse.contacts.domain.expenses.ManageExpenseCategoriesUseCase
import com.bookverse.contacts.domain.expenses.ManageExpenseTransactionsUseCase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import com.bookverse.contacts.domain.expenses.BudgetAlert
import com.bookverse.contacts.domain.expenses.BudgetAlertSink
import com.bookverse.contacts.domain.expenses.BudgetStatus
import com.bookverse.contacts.domain.expenses.buildBudgetStatuses
import com.bookverse.contacts.domain.expenses.transactionsForMonth
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth

data class ExpenseLaunchRequest(val requestedAtMillis: Long, val sharedText: String? = null) {
    companion object {
        const val VALIDITY_MILLIS = 2 * 60 * 1000L
    }
}

class ExpensesViewModel(
    private val store: ExpensesStore,
    private val budgetAlertSink: BudgetAlertSink = BudgetAlertSink.None,
) : ViewModel() {
    private val transactionsUseCase = ManageExpenseTransactionsUseCase(store)
    private val categoriesUseCase = ManageExpenseCategoriesUseCase(store)
    private val budgetsUseCase = ManageExpenseBudgetsUseCase(store)

    private val _selectedMonth = MutableStateFlow(YearMonth.now())
    val selectedMonth: StateFlow<YearMonth> = _selectedMonth.asStateFlow()
    private var followsCurrentMonth = true

    val categories: StateFlow<List<ExpenseCategory>> =
        categoriesUseCase.categories.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            emptyList()
        )

    val transactions: StateFlow<List<ExpenseTransaction>> =
        transactionsUseCase.transactions.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            emptyList()
        )

    val budgets: StateFlow<List<Pair<ExpenseBudget, ExpenseCategory?>>> =
        budgetsUseCase.budgets.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            emptyList()
        )

    private val _transactionFilter = MutableStateFlow(ExpenseTransactionFilter())
    val transactionFilter: StateFlow<ExpenseTransactionFilter> = _transactionFilter.asStateFlow()

    private val _launchRequest = MutableStateFlow<ExpenseLaunchRequest?>(null)
    val launchRequest: StateFlow<ExpenseLaunchRequest?> = _launchRequest.asStateFlow()

    private val _budgetAlerts = MutableStateFlow<List<BudgetAlert>>(emptyList())
    val budgetAlerts: StateFlow<List<BudgetAlert>> = _budgetAlerts.asStateFlow()

    private val _pendingCsvExport = MutableStateFlow<Uri?>(null)
    val pendingCsvExport: StateFlow<Uri?> = _pendingCsvExport.asStateFlow()

    private val _csvExportResult = MutableStateFlow<Result<ExpenseExportSummary>?>(null)
    val csvExportResult: StateFlow<Result<ExpenseExportSummary>?> = _csvExportResult.asStateFlow()

    init {
        viewModelScope.launch {
            try {
                categoriesUseCase.ensureDefaults()
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                return@launch
            }
        }
    }

    fun requestNewTransaction(nowMillis: Long, sharedText: String? = null) {
        _launchRequest.value = ExpenseLaunchRequest(requestedAtMillis = nowMillis, sharedText = sharedText)
    }

    fun consumeLaunchRequest(nowMillis: Long): ExpenseLaunchRequest? {
        val request = _launchRequest.value ?: return null
        _launchRequest.value = null
        return request.takeIf { nowMillis - it.requestedAtMillis in 0..ExpenseLaunchRequest.VALIDITY_MILLIS }
    }

    fun onScreenEntered(currentMonth: YearMonth = YearMonth.now()) {
        if (followsCurrentMonth) _selectedMonth.value = currentMonth
    }

    fun incrementMonth(offset: Long) {
        followsCurrentMonth = false
        _selectedMonth.value = _selectedMonth.value.plusMonths(offset)
    }

    fun selectMonth(month: YearMonth) {
        followsCurrentMonth = false
        _selectedMonth.value = month
    }

    fun decrementMonth(offset: Long) {
        followsCurrentMonth = false
        _selectedMonth.value = _selectedMonth.value.minusMonths(offset)
    }

    fun saveTransaction(
        id: Long = 0,
        type: ExpenseType,
        amount: Double,
        category: ExpenseCategory?,
        date: LocalDate,
        note: String?,
        isFixed: Boolean
    ) {
        viewModelScope.launch {
            val transaction = ExpenseTransaction(
                id = id,
                type = type,
                amount = amount,
                categoryId = category?.id,
                categoryName = category?.name ?: "",
                categoryColor = category?.colorHex ?: "#607D8B",
                date = date,
                note = note,
                isFixed = isFixed
            )
            withBudgetAlerts { transactionsUseCase.save(transaction) }
        }
    }

    fun consumeBudgetAlerts() {
        _budgetAlerts.value = emptyList()
    }

    private suspend fun <T> withBudgetAlerts(change: suspend () -> T): T {
        val month = YearMonth.now()
        val before = budgetStatuses(month)
        val result = change()
        val alerts = try {
            budgetAlertSink.deliver(month, before, budgetStatuses(month))
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            emptyList()
        }
        if (alerts.isNotEmpty()) _budgetAlerts.value = alerts
        return result
    }

    private suspend fun budgetStatuses(month: YearMonth): List<BudgetStatus> = buildBudgetStatuses(
        transactionsForMonth(store.transactions.first(), month),
        store.budgetsWithCategories.first(),
    )

    fun deleteTransaction(id: Long) {
        viewModelScope.launch {
            transactionsUseCase.delete(id)
        }
    }

    fun saveCategory(
        id: Long = 0,
        name: String,
        colorHex: String,
        isDefault: Boolean = false,
        type: ExpenseType = ExpenseType.EXPENSE,
        nameResKey: String? = null,
        onResult: (CategorySaveResult) -> Unit = {},
    ) {
        viewModelScope.launch {
            val category = ExpenseCategory(
                id = id,
                name = name,
                colorHex = colorHex,
                isDefault = isDefault,
                type = type,
                nameResKey = nameResKey
            )
            val result = try {
                categoriesUseCase.save(category)
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                CategorySaveResult.Failed
            }
            onResult(result)
        }
    }

    fun deleteCategory(id: Long, onResult: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            val success = categoriesUseCase.delete(id)
            onResult(success)
        }
    }

    fun saveBudget(
        id: Long = 0,
        categoryId: Long,
        limit: Double
    ) {
        viewModelScope.launch {
            val budget = ExpenseBudget(
                id = id,
                categoryId = categoryId,
                limit = limit
            )
            budgetsUseCase.save(budget)
        }
    }

    fun deleteBudget(id: Long) {
        viewModelScope.launch { budgetsUseCase.delete(id) }
    }

    fun exportFixedTransactions(uri: Uri): kotlinx.coroutines.Deferred<Result<ExpenseExportSummary>> {
        return viewModelScope.async {
            runCatching {
                store.exportFixedTransactions(
                    transactions = transactions.value,
                    uri = uri,
                )
            }
        }
    }

    fun importFixedTransactions(uri: Uri): kotlinx.coroutines.Deferred<Result<ExpenseImportSummary>> {
        return viewModelScope.async {
            runCatching { store.importFixedTransactions(uri) }
        }
    }

    fun importTransactionsCsv(uri: Uri): kotlinx.coroutines.Deferred<Result<ExpenseCsvImportSummary>> {
        return viewModelScope.async {
            try {
                Result.success(withBudgetAlerts { transactionsUseCase.importCsv(uri) })
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                Result.failure(error)
            }
        }
    }

    fun setTransactionFilter(filter: ExpenseTransactionFilter) {
        _transactionFilter.value = filter
    }

    fun clearTransactionFilter() {
        _transactionFilter.value = ExpenseTransactionFilter()
    }

    fun queueCsvExport(uri: Uri) {
        _pendingCsvExport.value = uri
    }

    fun runPendingCsvExport(headers: ExpenseCsvHeaders, currencyCode: String) {
        val uri = _pendingCsvExport.value ?: return
        _pendingCsvExport.value = null
        viewModelScope.launch {
            _csvExportResult.value = try {
                Result.success(transactionsUseCase.exportCsv(uri, headers, currencyCode))
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                Result.failure(error)
            }
        }
    }

    fun consumeCsvExportResult() {
        _csvExportResult.value = null
    }
}
