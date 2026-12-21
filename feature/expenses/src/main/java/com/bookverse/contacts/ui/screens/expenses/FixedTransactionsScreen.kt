package com.bookverse.contacts.ui.screens.expenses

import com.bookverse.contacts.ui.components.AppButton
import com.bookverse.contacts.ui.components.AppButtonDefaults
import com.bookverse.contacts.ui.components.AppButtonVariant
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.RestorePage
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import com.bookverse.contacts.data.expenses.ExpenseTransaction
import com.bookverse.contacts.data.expenses.ExpenseType
import com.bookverse.contacts.domain.expenses.ExpenseCurrency
import com.bookverse.contacts.domain.expenses.buildCategoryCounts
import com.bookverse.contacts.feature.expenses.R
import com.bookverse.contacts.ui.components.AppCard
import com.bookverse.contacts.ui.components.ConfirmDialog
import com.bookverse.contacts.ui.components.CountBreakdownSheet
import com.bookverse.contacts.ui.components.CountInfoRow
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Repeat
import com.composables.icons.lucide.TrendingDown
import com.composables.icons.lucide.TrendingUp
import com.bookverse.contacts.core.ui.R as CoreUiR

@Composable
fun FixedTransactionsScreen(
    transactions: List<ExpenseTransaction>,
    accentColor: Color,
    currency: ExpenseCurrency,
    onAddTransaction: () -> Unit,
    onEditTransaction: (ExpenseTransaction) -> Unit,
    onDeleteTransaction: (ExpenseTransaction) -> Unit,
    onExport: () -> Unit,
    onImport: () -> Unit,) {
    var transactionToDelete by remember { mutableStateOf<ExpenseTransaction?>(null) }
    var showCategoryCounts by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(bottom = 16.dp),
    ) {
        item(key = "header") {
            RecurringTransactionsHeader(
                count = transactions.size,
                onCountClick = { showCategoryCounts = true },
                onAddTransaction = onAddTransaction,
                onExport = onExport,
                onImport = onImport,
                modifier = Modifier.padding(bottom = 12.dp),
            )
        }
        if (transactions.isEmpty()) {
            item(key = "empty") {
                ExpenseEmptyState(message = stringResource(R.string.expense_fixed_empty))
            }
        } else {
            itemsIndexed(
                items = transactions,
                key = { _, transaction -> transaction.id },
            ) { index, transaction ->
                ExpenseTransactionCard(
                    transaction = transaction,
                    accentColor = accentColor,
                    currency = currency,
                    onEdit = onEditTransaction,
                    onDelete = { transactionToDelete = it },
                    modifier = Modifier.fillMaxWidth(),
                    shape = expenseGroupedRowShape(index, transactions.lastIndex),
                    showDivider = index < transactions.lastIndex,
                )
            }
        }
    }

    if (showCategoryCounts) {
        val categoryCounts = remember(transactions) { buildCategoryCounts(transactions) }
        CountBreakdownSheet(
            title = stringResource(R.string.expense_fixed_breakdown_title),
            rows = categoryCounts.map { category ->
                CountInfoRow(
                    icon = if (category.type == ExpenseType.INCOME) Lucide.TrendingUp else Lucide.TrendingDown,
                    label = category.name.ifBlank { stringResource(R.string.expense_category_generic) },
                    count = category.count,
                    iconTint = category.colorHex.toColor(accentColor),
                )
            },
            accentColor = accentColor,
            onDismiss = { showCategoryCounts = false },
        )
    }

    val deleteTarget = transactionToDelete
    if (deleteTarget != null) {
        ConfirmDialog(
            onDismiss = { transactionToDelete = null },
            onConfirm = {
                onDeleteTransaction(deleteTarget)
                transactionToDelete = null
            },
            title = stringResource(R.string.expense_delete_transaction),
            message = stringResource(R.string.expense_delete_transaction_confirm),
        )
    }
}

@Composable
private fun RecurringTransactionsHeader(
    count: Int,
    onCountClick: () -> Unit,
    onAddTransaction: () -> Unit,
    onExport: () -> Unit,
    onImport: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AppCard(modifier = modifier, contentPadding = PaddingValues(20.dp)) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            ExpenseCardHeader(
                icon = Lucide.Repeat,
                title = stringResource(R.string.expense_fixed_transactions_title),
                trailing = {
                    ExpenseCountBadge(
                        count = count,
                        onClick = onCountClick.takeIf { count > 0 },
                    )
                },
            )
            Text(
                text = stringResource(R.string.expense_fixed_description),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Column(verticalArrangement = Arrangement.spacedBy(AppButtonDefaults.ActionSpacing)) {
                AppButton(
                    text = stringResource(R.string.add),
                    onClick = onAddTransaction,
                    modifier = Modifier.fillMaxWidth(),
                )
                EqualWidthActions {
                    AppButton(
                        text = stringResource(CoreUiR.string.action_export_short),
                        onClick = onExport,
                        variant = AppButtonVariant.Secondary,
                        icon = Icons.Default.Backup,
                        enabled = count > 0,
                    )
                    AppButton(
                        text = stringResource(CoreUiR.string.restore),
                        onClick = onImport,
                        variant = AppButtonVariant.Secondary,
                        icon = Icons.Default.RestorePage,
                    )
                }
            }
        }
    }
}

@Composable
private fun EqualWidthActions(content: @Composable () -> Unit) {
    Layout(content = content, modifier = Modifier.fillMaxWidth()) { measurables, constraints ->
        val gap = AppButtonDefaults.ActionSpacing.roundToPx()
        val columnWidth = (constraints.maxWidth - gap * (measurables.size - 1)) / measurables.size
        val sideBySide = measurables.all { it.maxIntrinsicWidth(Constraints.Infinity) <= columnWidth }
        val itemWidth = if (sideBySide) columnWidth else constraints.maxWidth
        val placeables = measurables.map { it.measure(Constraints.fixedWidth(itemWidth)) }
        val height = if (sideBySide) {
            placeables.maxOf { it.height }
        } else {
            placeables.sumOf { it.height } + gap * (placeables.size - 1)
        }
        layout(constraints.maxWidth, height) {
            var offset = 0
            placeables.forEach { placeable ->
                if (sideBySide) {
                    placeable.placeRelative(offset, 0)
                    offset += placeable.width + gap
                } else {
                    placeable.placeRelative(0, offset)
                    offset += placeable.height + gap
                }
            }
        }
    }
}
