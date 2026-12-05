package com.bookverse.contacts.ui.screens.expenses

import com.bookverse.contacts.ui.components.IconSegmentedRow
import com.bookverse.contacts.ui.components.IconSegment
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Notes
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material3.HorizontalDivider
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.bookverse.contacts.data.expenses.ExpenseCategory
import com.bookverse.contacts.data.expenses.ExpenseTransaction
import com.bookverse.contacts.data.expenses.ExpenseType
import com.bookverse.contacts.domain.expenses.ExpenseCurrency
import com.bookverse.contacts.feature.expenses.R
import com.bookverse.contacts.ui.components.ConfirmDialog
import com.bookverse.contacts.ui.components.DatePickerDialog
import com.bookverse.contacts.ui.components.SelectBottomSheet
import com.bookverse.contacts.ui.components.TextField
import com.bookverse.contacts.ui.viewmodel.AppSettingsViewModel
import java.text.DecimalFormatSymbols
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import com.bookverse.contacts.core.ui.R as CoreUiR

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddTransactionScreen(
    transaction: ExpenseTransaction?,
    categories: List<ExpenseCategory>,
    accentColor: Color,
    currency: ExpenseCurrency,
    isFixedMode: Boolean = false,
    onSave: (ExpenseType, Double, ExpenseCategory, LocalDate, String?, Boolean) -> Unit,
    onDelete: (() -> Unit)?,
    onCancel: () -> Unit,
    appSettingsViewModel: AppSettingsViewModel
) {
    var type by remember(transaction) { mutableStateOf(transaction?.type ?: ExpenseType.EXPENSE) }
    val configuration = LocalConfiguration.current
    val locale = remember(configuration) {
        runCatching { configuration.locales[0] }.getOrElse { Locale.ENGLISH }
    }
    val decimalSymbols = remember(locale) { DecimalFormatSymbols(locale) }
    var amountRaw by remember(transaction, currency) {
        mutableStateOf(formatRawAmount(transaction?.amount, currency))
    }
    val amountVisualTransformation = remember(currency, decimalSymbols) {
        AmountVisualTransformation(
            groupingSeparator = decimalSymbols.groupingSeparator,
            decimalSeparator = decimalSymbols.decimalSeparator
        )
    }
    var selectedCategory by remember(transaction, categories) {
        mutableStateOf(
            categories.firstOrNull { it.id == transaction?.categoryId }
        )
    }
    var note by remember(transaction) { mutableStateOf(transaction?.note ?: "") }
    var date by remember(transaction) { mutableStateOf(transaction?.date ?: LocalDate.now()) }
    val sensitiveLock by appSettingsViewModel.sensitiveSectionsLockEnabled.collectAsStateWithLifecycle()
    val protectedDraft = if (sensitiveLock) com.bookverse.contacts.ui.auth.encryptedDraft("expense-draft-${transaction?.id}", appSettingsViewModel) else null
    com.bookverse.contacts.ui.auth.BindProtectedDraft(
        draft = protectedDraft,
        snapshot = { mapOf("type" to type.name, "amount" to amountRaw, "note" to note, "date" to date.toString(), "category" to selectedCategory?.id.toString()) },
        restore = { fields ->
            type = ExpenseType.entries.firstOrNull { it.name == fields["type"] } ?: type
            amountRaw = fields["amount"].orEmpty()
            note = fields["note"].orEmpty()
            date = runCatching { LocalDate.parse(fields["date"]) }.getOrDefault(date)
            selectedCategory = categories.firstOrNull { it.id == fields["category"]?.toLongOrNull() }
        },
    )
    var showCategoryDialog by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    val filteredCategories = remember(categories, type) {
        categories.filter { it.type == type }
    }
    LaunchedEffect(type, categories) {
        if (selectedCategory == null || selectedCategory?.type != type) {
            selectedCategory = filteredCategories.firstOrNull()
        }
    }
    val amountValue = remember(amountRaw, currency) { parseAmountInput(amountRaw, currency) }
    val canSave =
        amountValue != null && amountValue > 0 && selectedCategory != null && filteredCategories.isNotEmpty()
    val backgroundColor = MaterialTheme.colorScheme.background
    val dateFormatter = remember(locale) {
        DateTimeFormatter.ofPattern("MMM dd, yyyy", locale)
    }
    val formattedDate = remember(date, dateFormatter) {
        val raw = dateFormatter.format(date)
        raw.replaceFirstChar { if (it.isLowerCase()) it.titlecase(locale) else it.toString() }
    }
    val showDeleteButton = transaction != null && onDelete != null

    fun handleSave() {
        val amountDouble = amountValue ?: return
        val category = selectedCategory ?: return
        protectedDraft?.clear()
        onSave(type, amountDouble, category, date, note.takeIf { it.isNotBlank() }, isFixedMode)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundColor)
            .imePadding()
    ) {
        LazyColumn(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .widthIn(max = 760.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(top = 16.dp, bottom = 96.dp),
        ) {
            item(key = "transaction_header") {
                val title = if (transaction == null) {
                    stringResource(R.string.expense_add_transaction_title)
                } else {
                    stringResource(R.string.expense_edit_transaction_title)
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = FormHorizontalPadding, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = title,
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        if (isFixedMode) {
                            RecurringTransactionBadge(accentColor = accentColor)
                        }
                    }
                    if (isFixedMode) {
                        Text(
                            text = stringResource(R.string.expense_fixed_hint),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            item(key = "transaction_type") {
                val entries = ExpenseType.entries
                IconSegmentedRow(
                    segments = entries.map { IconSegment(stringResource(it.labelRes()), it.icon()) },
                    selectedIndex = entries.indexOf(type),
                    onSelected = { type = entries[it] },
                    modifier = Modifier.padding(horizontal = FormHorizontalPadding, vertical = 8.dp),
                )
            }

            item(key = "transaction_fields") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    ExpenseFormFieldRow(icon = Icons.Outlined.Payments) {
                        TextField(
                            value = amountRaw,
                            onValueChange = { input ->
                                amountRaw = sanitizeAmountInput(
                                    input = input,
                                    fractionDigits = currency.fractionDigits,
                                    groupingSeparator = decimalSymbols.groupingSeparator,
                                    decimalSeparator = decimalSymbols.decimalSeparator,
                                )
                            },
                            label = stringResource(R.string.expense_amount_label),
                            keyboardType = androidx.compose.ui.text.input.KeyboardType.Number,
                            imeAction = androidx.compose.ui.text.input.ImeAction.Next,
                            modifier = Modifier.fillMaxWidth(),
                            visualTransformation = amountVisualTransformation,
                        )
                    }

                    if (filteredCategories.isEmpty()) {
                        ExpenseFormDetailRow(
                            icon = Icons.Outlined.Category,
                            headline = stringResource(R.string.expense_category_label),
                            supporting = stringResource(R.string.expense_no_categories_for_type),
                        )
                    } else {
                        ExpenseFormDetailRow(
                            icon = Icons.Outlined.Category,
                            headline = stringResource(R.string.expense_category_label),
                            supporting = selectedCategory?.localizedName()
                                ?: stringResource(R.string.expense_category_placeholder),
                            onClick = { showCategoryDialog = true },
                        )
                    }

                    ExpenseFormDetailRow(
                        icon = Icons.Outlined.CalendarToday,
                        headline = stringResource(R.string.expense_date_label),
                        supporting = formattedDate,
                        onClick = { showDatePicker = true },
                    )

                    ExpenseFormFieldRow(icon = Icons.AutoMirrored.Outlined.Notes) {
                        TextField(
                            value = note,
                            onValueChange = { note = it },
                            label = stringResource(R.string.expense_note_label),
                            singleLine = false,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }

            if (showDeleteButton) {
                item(key = "transaction_delete") {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = FormHorizontalPadding, vertical = 12.dp),
                            color = MaterialTheme.colorScheme.outlineVariant,
                        )
                        ExpenseFormDetailRow(
                            icon = Icons.Outlined.Delete,
                            headline = stringResource(R.string.expense_delete_transaction),
                            headlineColor = MaterialTheme.colorScheme.error,
                            iconTint = MaterialTheme.colorScheme.error,
                            onClick = { showDeleteDialog = true },
                        )
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(backgroundColor)
        ) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .widthIn(max = 760.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedButton(
                    onClick = onCancel,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 52.dp),
                ) {
                    Text(text = stringResource(CoreUiR.string.cancel))
                }
                Button(
                    onClick = ::handleSave,
                    enabled = canSave,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 52.dp),
                ) {
                    Text(text = stringResource(CoreUiR.string.save))
                }
            }
        }
    }

    if (showCategoryDialog && filteredCategories.isNotEmpty()) {
        SelectBottomSheet(
            onDismiss = { showCategoryDialog = false },
            title = stringResource(R.string.expense_category_picker_title),
            options = filteredCategories,
            selectedOption = selectedCategory,
            onSelect = { selectedCategory = it },
            optionKey = { category -> category.id },
            optionLabel = { it.localizedName() },
        )
    }

    if (showDatePicker) {
        DatePickerDialog(
            selectedDate = date.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli(),
            onDateSelected = { millis ->
                date = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate()
            },
            onDismiss = { showDatePicker = false },
        )
    }

    if (showDeleteDialog && onDelete != null) {
        ConfirmDialog(
            onDismiss = { showDeleteDialog = false },
            onConfirm = {
                showDeleteDialog = false
                onDelete()
            },
            title = stringResource(R.string.expense_delete_transaction),
            message = stringResource(R.string.expense_delete_transaction_confirm),
        )
    }
}

private val FormHorizontalPadding = 24.dp
private val FormIconSize = 24.dp
private val FormIconGap = 20.dp

@Composable
private fun ExpenseFormFieldRow(
    icon: ImageVector,
    content: @Composable ColumnScope.() -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = FormHorizontalPadding, vertical = 4.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .padding(top = 24.dp)
                .size(FormIconSize),
        )
        Spacer(modifier = Modifier.width(FormIconGap))
        Column(
            modifier = Modifier.weight(1f),
            content = content,
        )
    }
}

@Composable
private fun ExpenseFormDetailRow(
    icon: ImageVector,
    headline: String,
    supporting: String? = null,
    headlineColor: Color = MaterialTheme.colorScheme.onSurface,
    iconTint: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    onClick: (() -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .heightIn(min = 56.dp)
            .padding(horizontal = FormHorizontalPadding, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(FormIconSize),
        )
        Spacer(modifier = Modifier.width(FormIconGap))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = headline,
                style = MaterialTheme.typography.bodyLarge,
                color = headlineColor,
            )
            if (supporting != null) {
                Text(
                    text = supporting,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

