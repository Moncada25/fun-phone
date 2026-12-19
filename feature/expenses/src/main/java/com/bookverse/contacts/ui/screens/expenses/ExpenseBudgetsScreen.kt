package com.bookverse.contacts.ui.screens.expenses

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.bookverse.contacts.data.expenses.ExpenseBudget
import com.bookverse.contacts.data.expenses.ExpenseCategory
import com.bookverse.contacts.data.expenses.ExpenseType
import com.bookverse.contacts.domain.expenses.BudgetStatus
import com.bookverse.contacts.domain.expenses.ExpenseCurrency
import com.bookverse.contacts.feature.expenses.R
import com.bookverse.contacts.ui.components.AppButton
import com.bookverse.contacts.ui.components.AppCard
import com.bookverse.contacts.ui.components.ConfirmDialog
import com.bookverse.contacts.ui.components.FormSheet
import com.bookverse.contacts.ui.screens.settings.SettingsSelectionSheet
import com.bookverse.contacts.ui.components.SelectionButton
import com.bookverse.contacts.ui.components.TextField
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.PiggyBank
import java.text.DecimalFormatSymbols
import java.util.Locale

@Composable
fun ExpenseBudgetsScreen(
    budgets: List<Pair<ExpenseBudget, ExpenseCategory?>>,
    statuses: List<BudgetStatus>,
    categories: List<ExpenseCategory>,
    currency: ExpenseCurrency,
    onSaveBudget: (ExpenseBudget) -> Unit,
    onDeleteBudget: (ExpenseBudget) -> Unit,
    modifier: Modifier = Modifier,
    alertsEnabled: Boolean = false,
    onAlertsEnabledChange: (Boolean) -> Unit = {},
) {
    var showDialog by rememberSaveable { mutableStateOf(false) }
    var editingBudgetId by rememberSaveable { mutableStateOf<Long?>(null) }
    val editingBudget = budgets.firstOrNull { it.first.id == editingBudgetId } ?: (null to null)
    var budgetToDelete by remember { mutableStateOf<ExpenseBudget?>(null) }
    val statusMap = remember(statuses) { statuses.associateBy { it.budget.id } }

    val expenseCategories =
        remember(categories) { categories.filter { it.type == ExpenseType.EXPENSE } }
    val usedCategoryIds = remember(budgets) { budgets.map { it.first.categoryId }.toSet() }
    val availableExpenseCategories = remember(expenseCategories, usedCategoryIds) {
        expenseCategories.filter { it.id !in usedCategoryIds }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        BudgetsHeader(
            count = budgets.size,
            canCreate = availableExpenseCategories.isNotEmpty(),
            description = when {
                expenseCategories.isEmpty() -> {
                    stringResourceSafe(R.string.expense_budget_no_categories)
                }
                availableExpenseCategories.isEmpty() -> {
                    stringResourceSafe(R.string.expense_budget_all_categories_used)
                }
                else -> stringResourceSafe(R.string.expense_budgets_description)
            },
            onCreate = {
                editingBudgetId = null
                showDialog = true
            },
        )
        BudgetAlertsRow(enabled = alertsEnabled, onEnabledChange = onAlertsEnabledChange)
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = PaddingValues(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(0.dp),
        ) {
            if (budgets.isEmpty()) {
                item {
                    ExpenseEmptyState(
                        message = stringResourceSafe(R.string.expense_budgets_empty)
                    )
                }
            } else {
                itemsIndexed(
                    items = budgets,
                    key = { _, (budget, _) -> budget.id },
                ) { index, (budget, category) ->
                    val status = statusMap[budget.id]
                    BudgetStatusCard(
                        status = status ?: BudgetStatus(
                            budget = budget,
                            category = category,
                            spent = 0.0,
                            progress = 0f,
                            state = com.bookverse.contacts.domain.expenses.BudgetState.OK
                        ),
                        currency = currency,
                        modifier = Modifier.fillMaxWidth(),
                        onEdit = {
                            editingBudgetId = budget.id
                            showDialog = true
                        },
                        onDelete = { budgetToDelete = budget },
                        shape = expenseGroupedRowShape(index, budgets.lastIndex),
                        showDivider = index < budgets.lastIndex,
                    )
                }
            }
        }
    }

    if (showDialog) {
        val expenseCategories = categories.filter { it.type == ExpenseType.EXPENSE }
        BudgetDialog(
            budget = editingBudget.first,
            selectedCategory = editingBudget.second,
            categories = expenseCategories,
            budgets = budgets.map { it.first },
            currency = currency,
            onDismiss = { showDialog = false },
            onSave = {
                onSaveBudget(it)
                showDialog = false
            },
        )
    }

    val deleteTarget = budgetToDelete
    if (deleteTarget != null) {
        ConfirmDialog(
            onDismiss = { budgetToDelete = null },
            onConfirm = {
                onDeleteBudget(deleteTarget)
                budgetToDelete = null
            },
            title = stringResourceSafe(R.string.expense_budget_delete_title),
            message = stringResourceSafe(R.string.expense_delete_budget_confirm),
        )
    }
}

@Composable
private fun BudgetsHeader(
    count: Int,
    canCreate: Boolean,
    description: String,
    onCreate: () -> Unit,
) {
    AppCard(contentPadding = PaddingValues(20.dp)) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            ExpenseCardHeader(
                icon = Lucide.PiggyBank,
                title = stringResourceSafe(R.string.expense_budgets_title),
                trailing = { ExpenseCountBadge(count = count) },
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            AppButton(
                text = stringResourceSafe(R.string.expense_budget_new),
                onClick = onCreate,
                enabled = canCreate,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun BudgetDialog(
    budget: ExpenseBudget?,
    selectedCategory: ExpenseCategory?,
    categories: List<ExpenseCategory>,
    budgets: List<ExpenseBudget>,
    currency: ExpenseCurrency,
    onDismiss: () -> Unit,
    onSave: (ExpenseBudget) -> Unit,
) {
    val configuration = LocalConfiguration.current
    val locale = remember(configuration) {
        runCatching { configuration.locales[0] }.getOrElse { Locale.ENGLISH }
    }
    val decimalSymbols = remember(locale) { DecimalFormatSymbols(locale) }
    val initialAmountText = remember(budget, currency) { formatRawAmount(budget?.limit, currency) }
    var amountText by remember(budget) { mutableStateOf(initialAmountText) }
    val amountVisualTransformation = remember(decimalSymbols) {
        AmountVisualTransformation(
            groupingSeparator = decimalSymbols.groupingSeparator,
            decimalSeparator = decimalSymbols.decimalSeparator
        )
    }
    val usedCategories = budgets
        .filter { it.id != budget?.id }
        .map { it.categoryId }
        .toSet()
    val initialCategory = remember(selectedCategory, categories) {
        selectedCategory ?: categories.firstOrNull { it.id !in usedCategories }
    }
    val initialCategoryId = initialCategory?.id
    var category by remember(selectedCategory, categories) { mutableStateOf(initialCategory) }
    var showCategoryPicker by remember { mutableStateOf(false) }
    val amountValue = remember(amountText, currency) { parseAmountInput(amountText, currency) }
    val canSave = amountValue != null && amountValue > 0 && category != null

    FormSheet(
        title = if (budget == null) {
            stringResourceSafe(R.string.expense_budget_new)
        } else {
            stringResourceSafe(R.string.expense_budget_edit)
        },
        onDismiss = onDismiss,
        onConfirm = {
            val selected = category ?: return@FormSheet
            onSave(
                ExpenseBudget(
                    id = budget?.id ?: 0,
                    categoryId = selected.id,
                    limit = amountValue ?: 0.0,
                    createdAt = budget?.createdAt ?: System.currentTimeMillis(),
                    updatedAt = System.currentTimeMillis(),
                ),
            )
        },
        confirmEnabled = canSave,
        hasUnsavedChanges = amountText != initialAmountText || category?.id != initialCategoryId,
    ) {
        SelectionButton(
            label = stringResourceSafe(R.string.expense_category_label),
            value = category?.localizedName()
                ?: stringResourceSafe(R.string.expense_category_placeholder),
            onClick = { showCategoryPicker = true },
            modifier = Modifier.fillMaxWidth(),
        )
        TextField(
            value = amountText,
            onValueChange = {
                amountText = sanitizeAmountInput(
                    input = it,
                    fractionDigits = currency.fractionDigits,
                    groupingSeparator = decimalSymbols.groupingSeparator,
                    decimalSeparator = decimalSymbols.decimalSeparator,
                )
            },
            label = stringResourceSafe(R.string.expense_budget_amount_label),
            keyboardType = KeyboardType.Number,
            modifier = Modifier.fillMaxWidth(),
            visualTransformation = amountVisualTransformation,
        )
    }

    if (showCategoryPicker) {
        val availableCategories = categories.filter { it.id !in usedCategories }
        SettingsSelectionSheet(
            onDismiss = { showCategoryPicker = false },
            title = stringResourceSafe(R.string.expense_category_picker_title),
            options = availableCategories,
            selectedOption = category,
            onSelected = { category = it },
            optionKey = { selectedCategory -> selectedCategory.id },
            optionLabel = { it.localizedName() },
        )
    }
}
