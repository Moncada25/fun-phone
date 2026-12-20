package com.bookverse.contacts.ui.screens.expenses

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bookverse.contacts.core.ui.R as CoreUiR
import com.bookverse.contacts.data.expenses.ExpenseCategory
import com.bookverse.contacts.data.expenses.ExpenseTransaction
import com.bookverse.contacts.data.expenses.ExpenseType
import com.bookverse.contacts.domain.expenses.ExpenseCaptureParser
import com.bookverse.contacts.domain.expenses.ExpenseCategorySuggester
import com.bookverse.contacts.domain.expenses.ExpenseCurrency
import com.bookverse.contacts.feature.expenses.R
import com.bookverse.contacts.ui.components.AppActionRow
import com.bookverse.contacts.ui.components.AppButton
import com.bookverse.contacts.ui.components.AppButtonVariant
import com.bookverse.contacts.ui.components.AppCard
import com.bookverse.contacts.ui.components.AppCardDefaults
import com.bookverse.contacts.ui.components.AppSnackbarState
import com.bookverse.contacts.ui.components.ConfirmDialog
import com.bookverse.contacts.ui.components.DatePickerDialog
import com.bookverse.contacts.ui.components.IconSegment
import com.bookverse.contacts.ui.components.IconSegmentedRow
import com.bookverse.contacts.ui.components.SelectionButton
import com.bookverse.contacts.ui.components.SnackbarType
import com.bookverse.contacts.ui.components.TextField
import com.bookverse.contacts.ui.screens.settings.SettingsSelectionSheet
import com.bookverse.contacts.ui.viewmodel.AppSettingsViewModel
import com.composables.icons.lucide.Coins
import com.composables.icons.lucide.Lucide
import java.text.DecimalFormatSymbols
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

const val AMOUNT_FIELD_TAG = "expense_amount_field"

private const val NO_CATEGORY_ID = -1L

private fun <T> draftStateSaver(
    persist: Boolean,
    save: (T) -> Any,
    restore: (Any) -> T,
): Saver<MutableState<T>, Any> = Saver(
    save = { state -> if (persist) save(state.value) else null },
    restore = { saved -> mutableStateOf(restore(saved)) },
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddTransactionScreen(
    transaction: ExpenseTransaction?,
    categories: List<ExpenseCategory>,
    currency: ExpenseCurrency,
    isFixedMode: Boolean = false,
    onSave: (ExpenseType, Double, ExpenseCategory, LocalDate, String?, Boolean) -> Unit,
    onDelete: (() -> Unit)?,
    onCancel: () -> Unit,
    appSettingsViewModel: AppSettingsViewModel,
    snackbar: AppSnackbarState,
    transactions: List<ExpenseTransaction> = emptyList(),
    sharedText: String? = null,
    onSharedTextConsumed: () -> Unit = {},
) {
    val sensitiveLock by appSettingsViewModel.sensitiveSectionsLockEnabled.collectAsStateWithLifecycle()
    val persistDraft = !sensitiveLock
    var type by rememberSaveable(
        transaction,
        saver = draftStateSaver<ExpenseType>(
            persist = persistDraft,
            save = { it.name },
            restore = { saved -> ExpenseType.entries.firstOrNull { it.name == saved } ?: ExpenseType.EXPENSE },
        ),
    ) { mutableStateOf(transaction?.type ?: ExpenseType.EXPENSE) }
    val configuration = LocalConfiguration.current
    val locale = remember(configuration) {
        runCatching { configuration.locales[0] }.getOrElse { Locale.ENGLISH }
    }
    val decimalSymbols = remember(locale) { DecimalFormatSymbols(locale) }
    var amountRaw by rememberSaveable(
        transaction,
        currency,
        saver = draftStateSaver<String>(persist = persistDraft, save = { it }, restore = { it as? String ?: "" }),
    ) {
        mutableStateOf(formatRawAmount(transaction?.amount, currency))
    }
    var selectedCategoryId by rememberSaveable(
        transaction,
        saver = draftStateSaver<Long?>(
            persist = persistDraft,
            save = { it ?: NO_CATEGORY_ID },
            restore = { saved -> (saved as? Long)?.takeIf { it != NO_CATEGORY_ID } },
        ),
    ) { mutableStateOf(transaction?.categoryId) }
    val selectedCategory = remember(categories, selectedCategoryId) {
        categories.firstOrNull { it.id == selectedCategoryId }
    }
    var note by rememberSaveable(
        transaction,
        saver = draftStateSaver<String>(persist = persistDraft, save = { it }, restore = { it as? String ?: "" }),
    ) { mutableStateOf(transaction?.note ?: "") }
    var date by rememberSaveable(
        transaction,
        saver = draftStateSaver<LocalDate>(
            persist = persistDraft,
            save = { it.toString() },
            restore = { saved -> runCatching { LocalDate.parse(saved as String) }.getOrElse { LocalDate.now() } },
        ),
    ) { mutableStateOf(transaction?.date ?: LocalDate.now()) }
    var categoryChosen by rememberSaveable(transaction) { mutableStateOf(transaction != null) }
    val protectedDraft = if (sensitiveLock) com.bookverse.contacts.ui.auth.encryptedDraft("expense-draft-${transaction?.id}", appSettingsViewModel) else null
    com.bookverse.contacts.ui.auth.BindProtectedDraft(
        draft = protectedDraft,
        snackbar = snackbar,
        snapshot = { mapOf("type" to type.name, "amount" to amountRaw, "note" to note, "date" to date.toString(), "category" to selectedCategoryId.toString()) },
        restore = { fields ->
            type = ExpenseType.entries.firstOrNull { it.name == fields["type"] } ?: type
            amountRaw = fields["amount"].orEmpty()
            note = fields["note"].orEmpty()
            date = runCatching { LocalDate.parse(fields["date"]) }.getOrDefault(date)
            selectedCategoryId = fields["category"]?.toLongOrNull()
            categoryChosen = selectedCategoryId != null
        },
    )
    val quickCaptureAvailable = transaction == null && !isFixedMode
    var quickCapture by rememberSaveable(
        transaction,
        saver = draftStateSaver<String>(persist = persistDraft, save = { it }, restore = { it as? String ?: "" }),
    ) { mutableStateOf("") }
    var quickCaptureAmountMissing by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current
    var showCategoryDialog by remember { mutableStateOf(false) }
    var showAmountCalculator by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    val filteredCategories = remember(categories, type) {
        categories.filter { it.type == type }
    }
    LaunchedEffect(type, categories) {
        if (categories.isEmpty()) return@LaunchedEffect
        if (selectedCategory == null || selectedCategory.type != type) {
            selectedCategoryId = filteredCategories.firstOrNull()?.id
        }
    }
    val suggestedCategoryId = remember(note, type, transactions, categories, quickCaptureAvailable) {
        if (quickCaptureAvailable) ExpenseCategorySuggester.suggest(note, type, transactions, categories)?.id else null
    }
    LaunchedEffect(suggestedCategoryId, categoryChosen) {
        if (!categoryChosen && suggestedCategoryId != null) selectedCategoryId = suggestedCategoryId
    }
    val frequentNotes = remember(type, transactions, categories, quickCaptureAvailable) {
        if (quickCaptureAvailable) {
            ExpenseCategorySuggester.frequentNotes(type, transactions, categories)
        } else {
            emptyList()
        }
    }
    val amountValue = remember(amountRaw, currency) { parseAmountInput(amountRaw, currency) }
    val canSave =
        amountValue != null && amountValue > 0 && selectedCategory != null && filteredCategories.isNotEmpty()
    val backgroundColor = MaterialTheme.colorScheme.background
    val dateFormatter = remember(locale) {
        DateTimeFormatter.ofPattern(android.text.format.DateFormat.getBestDateTimePattern(locale, "yMMMd"), locale)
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

    fun applyQuickCapture() {
        if (quickCapture.isBlank()) return
        val draft = ExpenseCaptureParser.parse(quickCapture, locale, LocalDate.now(), currency.fractionDigits)
        val capturedAmount = draft.amount
        if (capturedAmount == null) {
            quickCaptureAmountMissing = true
            return
        }
        draft.type?.let { type = it }
        amountRaw = formatRawAmount(capturedAmount, currency)
        draft.date?.let { date = it }
        draft.note?.let { note = it }
        quickCapture = ""
        quickCaptureAmountMissing = false
        focusManager.clearFocus()
    }

    LaunchedEffect(sharedText) {
        val text = sharedText ?: return@LaunchedEffect
        if (quickCaptureAvailable) {
            val draft = ExpenseCaptureParser.parseSharedText(text, locale, LocalDate.now(), currency.fractionDigits)
            draft.amount?.let { amountRaw = formatRawAmount(it, currency) }
            draft.date?.let { date = it }
            draft.note?.let { note = it }
        }
        onSharedTextConsumed()
    }

    val resources = LocalContext.current.resources
    val voiceCapture = rememberExpenseVoiceCapture(
        onResult = { spoken ->
            quickCapture = spoken
            quickCaptureAmountMissing = false
            applyQuickCapture()
        },
        onError = { error ->
            val message = when (error) {
                ExpenseVoiceCaptureError.PERMISSION -> CoreUiR.string.microphone_permission_message
                ExpenseVoiceCaptureError.UNAVAILABLE -> R.string.expense_quick_capture_voice_unavailable
            }
            snackbar.show(resources.getString(message), SnackbarType.Error)
        },
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundColor)
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(
                top = 24.dp,
                bottom = 24.dp
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item(key = "transaction_header") {
                val title = if (transaction == null) {
                    stringResource(R.string.expense_add_transaction_title)
                } else {
                    stringResource(R.string.expense_edit_transaction_title)
                }
                AppCard(contentPadding = PaddingValues(20.dp)) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        ExpenseCardHeader(
                            icon = Lucide.Coins,
                            title = title,
                            trailing = if (isFixedMode) {
                                { RecurringTransactionBadge() }
                            } else {
                                null
                            },
                        )
                        if (quickCaptureAvailable) {
                            QuickCaptureField(
                                value = quickCapture,
                                onValueChange = {
                                    quickCapture = it
                                    quickCaptureAmountMissing = false
                                },
                                onApply = { applyQuickCapture() },
                                amountMissing = quickCaptureAmountMissing,
                                modifier = Modifier.fillMaxWidth(),
                                onVoice = voiceCapture?.let { capture -> { capture.toggle() } },
                                listening = voiceCapture?.listening == true,
                                partial = voiceCapture?.partial.orEmpty(),
                            )
                        }
                        if (isFixedMode) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = AppCardDefaults.InnerShape,
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                contentColor = MaterialTheme.colorScheme.onSurface,
                            ) {
                                Text(
                                    text = stringResource(R.string.expense_fixed_hint),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(16.dp),
                                )
                            }
                        }
                    }
                }
            }

            item(key = "transaction_fields") {
                AppCard(contentPadding = PaddingValues(20.dp)) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        val entries = ExpenseType.entries
                        IconSegmentedRow(
                            segments = entries.map { IconSegment(stringResource(it.labelRes()), it.icon()) },
                            selectedIndex = entries.indexOf(type),
                            onSelected = { type = entries[it] },
                        )

                        if (filteredCategories.isEmpty()) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = AppCardDefaults.InnerShape,
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                contentColor = MaterialTheme.colorScheme.onSurface,
                            ) {
                                Text(
                                    text = stringResource(R.string.expense_no_categories_for_type),
                                    modifier = Modifier.padding(16.dp),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f),
                                )
                            }
                            SelectionButton(
                                label = stringResource(R.string.expense_date_label),
                                value = formattedDate,
                                onClick = { showDatePicker = true },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        } else {
                            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                                if (maxWidth < 600.dp) {
                                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                        SelectionButton(
                                            label = stringResource(R.string.expense_category_label),
                                            value = selectedCategory?.localizedName()
                                                ?: stringResource(R.string.expense_category_placeholder),
                                            onClick = { showCategoryDialog = true },
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                        SelectionButton(
                                            label = stringResource(R.string.expense_date_label),
                                            value = formattedDate,
                                            onClick = { showDatePicker = true },
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                    }
                                } else {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        SelectionButton(
                                            label = stringResource(R.string.expense_category_label),
                                            value = selectedCategory?.localizedName()
                                                ?: stringResource(R.string.expense_category_placeholder),
                                            onClick = { showCategoryDialog = true },
                                            modifier = Modifier.weight(1f),
                                        )
                                        SelectionButton(
                                            label = stringResource(R.string.expense_date_label),
                                            value = formattedDate,
                                            onClick = { showDatePicker = true },
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                }
                            }
                        }

                        SelectionButton(
                            label = stringResource(R.string.expense_amount_label),
                            value = formatAmountExpression(amountRaw, decimalSymbols).ifEmpty { null },
                            onClick = { showAmountCalculator = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag(AMOUNT_FIELD_TAG),
                        )

                        TextField(
                            value = note,
                            onValueChange = { note = it },
                            label = stringResource(R.string.expense_note_label),
                            singleLine = false,
                            modifier = Modifier.fillMaxWidth(),
                        )

                        if (note.isBlank() && frequentNotes.isNotEmpty()) {
                            FrequentNotesRow(
                                suggestions = frequentNotes,
                                onSelected = { suggestion ->
                                    note = suggestion.note
                                    selectedCategoryId = suggestion.categoryId
                                    categoryChosen = true
                                    if (amountRaw.isBlank()) amountRaw = formatRawAmount(suggestion.amount, currency)
                                },
                            )
                        }

                        AppActionRow {
                            AppButton(
                                text = stringResource(CoreUiR.string.cancel),
                                onClick = onCancel,
                                modifier = Modifier.weight(1f),
                                variant = AppButtonVariant.Text,
                            )
                            AppButton(
                                text = stringResource(CoreUiR.string.save),
                                onClick = { handleSave() },
                                enabled = canSave,
                                modifier = Modifier.weight(1f),
                            )
                        }

                        if (showDeleteButton) {
                            AppButton(
                                text = stringResource(R.string.expense_delete_transaction),
                                onClick = { showDeleteDialog = true },
                                modifier = Modifier.fillMaxWidth(),
                                variant = AppButtonVariant.Destructive,
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCategoryDialog && filteredCategories.isNotEmpty()) {
        SettingsSelectionSheet(
            onDismiss = { showCategoryDialog = false },
            title = stringResource(R.string.expense_category_picker_title),
            options = filteredCategories,
            selectedOption = selectedCategory,
            onSelected = {
                selectedCategoryId = it.id
                categoryChosen = true
            },
            optionKey = { category -> category.id },
            optionLabel = { it.localizedName() },
        )
    }

    if (showAmountCalculator) {
        AmountCalculatorSheet(
            initialAmount = amountRaw,
            fractionDigits = currency.fractionDigits,
            symbols = decimalSymbols,
            onDismiss = { showAmountCalculator = false },
            onConfirm = { result ->
                amountRaw = result
                showAmountCalculator = false
            },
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
