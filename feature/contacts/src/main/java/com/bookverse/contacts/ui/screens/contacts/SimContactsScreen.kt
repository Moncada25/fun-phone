package com.bookverse.contacts.ui.screens.contacts

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.SimCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bookverse.contacts.data.model.Contact
import com.bookverse.contacts.data.model.ContactAccount
import com.bookverse.contacts.domain.contacts.sim.SimCard
import com.bookverse.contacts.domain.contacts.sim.SimContact
import com.bookverse.contacts.domain.contacts.sim.SimContactImportPlanner
import com.bookverse.contacts.domain.contacts.sim.SimContactInputPolicy
import com.bookverse.contacts.domain.contacts.sim.SimWriteResult
import com.bookverse.contacts.domain.contacts.vcard.VCardImportSummary
import com.bookverse.contacts.feature.contacts.R
import com.bookverse.contacts.ui.components.AppButton
import com.bookverse.contacts.ui.components.AppButtonVariant
import com.bookverse.contacts.ui.components.AppFilterChip
import com.bookverse.contacts.ui.components.AppSnackbarHost
import com.bookverse.contacts.ui.components.ConfirmDialog
import com.bookverse.contacts.ui.components.ContactAccountPromptSheet
import com.bookverse.contacts.ui.components.ContactAvatarText
import com.bookverse.contacts.ui.components.EmptyState
import com.bookverse.contacts.ui.components.ErrorState
import com.bookverse.contacts.ui.components.FormSheet
import com.bookverse.contacts.ui.components.ListRow
import com.bookverse.contacts.ui.components.LoaderDialog
import com.bookverse.contacts.ui.components.LoadingState
import com.bookverse.contacts.ui.components.MessageDialog
import com.bookverse.contacts.ui.components.SecondaryTopBar
import com.bookverse.contacts.ui.components.SelectionTopBar
import com.bookverse.contacts.ui.components.StateAction
import com.bookverse.contacts.ui.components.TextField
import com.bookverse.contacts.ui.components.rememberAppBarScrollBehavior
import com.bookverse.contacts.ui.components.rememberAppSnackbarState
import com.bookverse.contacts.ui.components.rememberContactAccountPrompt
import com.bookverse.contacts.ui.components.rememberDestinationListState
import com.bookverse.contacts.ui.feedback.UiMessageEffect
import com.bookverse.contacts.ui.viewmodel.AppSettingsViewModel
import com.bookverse.contacts.ui.viewmodel.SimContactForm
import com.bookverse.contacts.ui.viewmodel.SimContactsStatus
import com.bookverse.contacts.ui.viewmodel.SimContactsUiState
import com.bookverse.contacts.ui.viewmodel.SimContactsViewModel
import com.bookverse.contacts.ui.viewmodel.SimContactsWork
import com.bookverse.contacts.utils.contactAvatarLabel
import com.bookverse.contacts.core.ui.R as CoreUiR
import com.bookverse.contacts.ui.components.AppScreenScaffold as Scaffold

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SimContactsScreen(
    simContactsViewModel: SimContactsViewModel,
    appSettingsViewModel: AppSettingsViewModel,
    phoneContacts: List<Contact>,
    accounts: List<ContactAccount>,
    onBackClick: () -> Unit,
    onContactsImported: () -> Unit,
) {
    val state by simContactsViewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = rememberAppSnackbarState()
    val scrollBehavior = rememberAppBarScrollBehavior { state.selectedIds.isEmpty() }
    val simAccountTypes by simContactsViewModel.simAccountTypes.collectAsStateWithLifecycle()
    val importAccounts = remember(accounts, simAccountTypes) {
        SimContactImportPlanner.importAccounts(accounts, simAccountTypes)
    }
    val accountPrompt = rememberContactAccountPrompt(importAccounts, appSettingsViewModel)
    var pendingDelete by remember { mutableStateOf<List<SimContact>>(emptyList()) }
    val selecting = state.selectedIds.isNotEmpty()
    val selectedContacts = state.contacts.filter { it.id in state.selectedIds }

    val leave = {
        simContactsViewModel.closeForm()
        simContactsViewModel.clearSelection()
        onBackClick()
    }
    val import = { contacts: List<SimContact> ->
        accountPrompt.withAccount { account ->
            simContactsViewModel.import(contacts, account, onContactsImported)
        }
    }

    LaunchedEffect(Unit) { simContactsViewModel.load() }
    LaunchedEffect(phoneContacts) { simContactsViewModel.onPhoneContactsChanged(phoneContacts) }
    UiMessageEffect(simContactsViewModel.messages, snackbar)
    ContactAccountPromptSheet(accountPrompt, importAccounts, appSettingsViewModel)

    BackHandler { if (selecting) simContactsViewModel.clearSelection() else leave() }

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            if (selecting) {
                val allSelected = selectedContacts.size == state.contacts.size
                SelectionTopBar(
                    selectedCount = selectedContacts.size,
                    allSelected = allSelected,
                    onClearSelection = simContactsViewModel::clearSelection,
                    onToggleSelectAll = {
                        if (allSelected) simContactsViewModel.clearSelection() else simContactsViewModel.selectAll()
                    },
                    onDelete = { pendingDelete = selectedContacts },
                    scrollBehavior = scrollBehavior,
                    actions = {
                        IconAction(
                            imageVector = Icons.Default.Download,
                            contentDescription = stringResource(R.string.sim_contacts_import_selected),
                            onClick = { import(selectedContacts) },
                        )
                    },
                )
            } else {
                SecondaryTopBar(
                    expandable = true,
                    title = stringResource(CoreUiR.string.sim_contacts_title),
                    count = state.contacts.size,
                    onBackClick = leave,
                    actions = {
                        if (state.status == SimContactsStatus.READY) {
                            IconAction(
                                imageVector = Icons.Default.Add,
                                contentDescription = stringResource(R.string.sim_contact_add),
                                onClick = { simContactsViewModel.openNewContact() },
                            )
                        }
                    },
                    scrollBehavior = scrollBehavior,
                )
            }
        },
        bottomBar = {
            val pending = state.pendingImport
            if (state.status == SimContactsStatus.READY && !selecting && pending.isNotEmpty()) {
                AppButton(
                    text = pluralStringResource(R.plurals.sim_contacts_import_action, pending.size, pending.size),
                    onClick = { import(pending) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(16.dp),
                    icon = Icons.Default.Download,
                )
            }
        },
        snackbarHost = { AppSnackbarHost(snackbar.hostState) },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(padding),
        ) {
            if (state.cards.size > 1) {
                SimCardPicker(
                    cards = state.cards,
                    selected = state.selectedCard,
                    enabled = state.work == null,
                    onSelect = simContactsViewModel::selectCard,
                )
            }
            SimContactsContent(
                state = state,
                onRetry = simContactsViewModel::load,
                onAdd = { simContactsViewModel.openNewContact() },
                onClick = { contact ->
                    if (selecting) {
                        simContactsViewModel.toggleSelection(contact)
                    } else {
                        simContactsViewModel.openContact(contact)
                    }
                },
                onLongClick = simContactsViewModel::toggleSelection,
            )
        }
    }

    val form = state.form
    val card = state.selectedCard
    if (form != null && card != null && state.cards.isNotEmpty() && state.status != SimContactsStatus.ERROR) {
        SimContactFormSheet(
            form = form,
            card = card,
            cards = state.cards,
            loading = state.status == SimContactsStatus.LOADING,
            saving = state.work == SimContactsWork.SAVING,
            onSelectCard = simContactsViewModel::selectCard,
            onEdit = simContactsViewModel::clearFormError,
            onSave = simContactsViewModel::save,
            onDelete = { contact ->
                simContactsViewModel.closeForm()
                pendingDelete = listOf(contact)
            },
            onDismiss = simContactsViewModel::closeForm,
        )
    }

    if (pendingDelete.isNotEmpty()) {
        ConfirmDialog(
            onDismiss = { pendingDelete = emptyList() },
            onConfirm = {
                simContactsViewModel.delete(pendingDelete)
                pendingDelete = emptyList()
            },
            title = stringResource(R.string.sim_contacts_delete_title),
            message = pluralStringResource(
                R.plurals.sim_contacts_delete_message,
                pendingDelete.size,
                pendingDelete.size,
            ),
        )
    }

    when (state.work) {
        SimContactsWork.IMPORTING -> LoaderDialog(message = stringResource(CoreUiR.string.importing_contacts))
        SimContactsWork.DELETING -> LoaderDialog(message = stringResource(R.string.deleting_contacts))
        SimContactsWork.SAVING, null -> Unit
    }

    state.importSummary?.takeIf { state.work == null }?.let { summary ->
        SimImportSummaryDialog(summary, simContactsViewModel::clearImportSummary)
    }
}

@Composable
private fun SimContactsContent(
    state: SimContactsUiState,
    onRetry: () -> Unit,
    onAdd: () -> Unit,
    onClick: (SimContact) -> Unit,
    onLongClick: (SimContact) -> Unit,
) {
    when {
        state.status == SimContactsStatus.LOADING -> LoadingState(
            message = stringResource(R.string.sim_contacts_loading),
        )

        state.status == SimContactsStatus.NO_SIM -> EmptyState(
            title = stringResource(R.string.sim_contacts_no_sim_title),
            icon = Icons.Default.SimCard,
            description = stringResource(R.string.sim_contacts_no_sim_description),
            primaryAction = StateAction(stringResource(CoreUiR.string.qr_scanner_retry), onRetry),
        )

        state.status == SimContactsStatus.ERROR -> ErrorState(
            title = stringResource(R.string.sim_contacts_error_title),
            message = stringResource(R.string.sim_contacts_error_description),
            retryAction = StateAction(stringResource(CoreUiR.string.qr_scanner_retry), onRetry),
        )

        state.contacts.isEmpty() -> EmptyState(
            title = stringResource(R.string.sim_contacts_empty_title),
            icon = Icons.Default.SimCard,
            description = stringResource(R.string.sim_contacts_empty_description),
            primaryAction = StateAction(stringResource(R.string.sim_contact_add), onAdd),
            secondaryAction = StateAction(stringResource(CoreUiR.string.qr_scanner_retry), onRetry),
        )

        else -> LazyColumn(
            state = rememberDestinationListState(),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(vertical = 8.dp),
        ) {
            state.selectedCard?.capacity?.let { capacity ->
                item(key = "usage") {
                    Text(
                        text = stringResource(R.string.sim_contacts_usage, state.contacts.size, capacity),
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            items(state.contacts, key = SimContact::id) { contact ->
                SimContactRow(
                    contact = contact,
                    isSelected = contact.id in state.selectedIds,
                    isStoredOnPhone = contact.id in state.storedOnPhone,
                    onClick = { onClick(contact) },
                    onLongClick = { onLongClick(contact) },
                )
            }
        }
    }
}

@Composable
private fun SimContactRow(
    contact: SimContact,
    isSelected: Boolean,
    isStoredOnPhone: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val label = contact.name.ifBlank { contact.number }
    val number = contact.number.takeIf { it.isNotBlank() && it != label }
    val stored = if (isStoredOnPhone) stringResource(R.string.sim_contact_on_phone) else null
    ListRow(
        title = label,
        modifier = Modifier.semantics { selected = isSelected },
        supportingText = listOfNotNull(number, stored).joinToString("\n").ifEmpty { null },
        leading = {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                if (isSelected) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                } else {
                    ContactAvatarText(
                        text = label.contactAvatarLabel(),
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Medium,
                        style = MaterialTheme.typography.titleSmall,
                    )
                }
            }
        },
        onClick = onClick,
        onLongClick = onLongClick,
    )
}

@Composable
private fun SimCardPicker(
    cards: List<SimCard>,
    selected: SimCard?,
    enabled: Boolean,
    onSelect: (SimCard) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp),
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = contentPadding,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(cards, key = SimCard::id) { card ->
            AppFilterChip(
                selected = card == selected,
                onClick = { onSelect(card) },
                label = simCardLabel(card),
                enabled = enabled,
            )
        }
    }
}

@Composable
private fun simCardLabel(card: SimCard): String {
    val slot = stringResource(CoreUiR.string.sim_slot_label, card.slotIndex + 1)
    return if (card.carrierName == null || card.carrierName == slot) slot else "$slot · ${card.carrierName}"
}

@Composable
private fun SimContactFormSheet(
    form: SimContactForm,
    card: SimCard,
    cards: List<SimCard>,
    loading: Boolean,
    saving: Boolean,
    onSelectCard: (SimCard) -> Unit,
    onEdit: () -> Unit,
    onSave: (String, String) -> Unit,
    onDelete: (SimContact) -> Unit,
    onDismiss: () -> Unit,
) {
    val formKey = form.original?.id
    var name by rememberSaveable(formKey) { mutableStateOf(form.initialName) }
    var number by rememberSaveable(formKey) { mutableStateOf(form.initialNumber) }
    val nameTooLong = form.error == SimWriteResult.NAME_TOO_LONG
    val nameUnsupported = form.error == SimWriteResult.NAME_UNSUPPORTED
    val numberError = form.error == SimWriteResult.INVALID_NUMBER || form.error == SimWriteResult.NUMBER_TOO_LONG

    FormSheet(
        title = stringResource(if (form.original == null) R.string.sim_contact_add else R.string.sim_contact_edit),
        subtitle = stringResource(R.string.sim_contact_form_hint),
        onDismiss = onDismiss,
        onConfirm = { onSave(name, number) },
        confirmEnabled = !loading && SimContactInputPolicy.normalizeNumber(number).any(Char::isDigit),
        confirmLoading = saving,
        hasUnsavedChanges = name != form.initialName || number != form.initialNumber,
    ) {
        if (form.original == null && cards.size > 1) {
            SimCardPicker(
                cards = cards,
                selected = card,
                enabled = !saving,
                onSelect = onSelectCard,
                contentPadding = PaddingValues(0.dp),
            )
        }
        TextField(
            value = name,
            onValueChange = {
                name = it
                onEdit()
            },
            label = stringResource(R.string.name_placeholder),
            modifier = Modifier.fillMaxWidth(),
            imeAction = ImeAction.Next,
            isError = nameTooLong || nameUnsupported,
            supportingText = if (nameUnsupported) {
                stringResource(R.string.sim_contact_name_unsupported)
            } else {
                card.nameMaxLength?.let { limit ->
                    stringResource(
                        if (nameTooLong) R.string.sim_contact_name_too_long else R.string.sim_contact_name_limit,
                        limit,
                    )
                }
            },
            enabled = !saving,
        )
        TextField(
            value = number,
            onValueChange = {
                number = it
                onEdit()
            },
            label = stringResource(R.string.phone_placeholder),
            modifier = Modifier.fillMaxWidth(),
            keyboardType = KeyboardType.Phone,
            isError = numberError,
            supportingText = when (form.error) {
                SimWriteResult.INVALID_NUMBER -> stringResource(R.string.sim_contact_number_invalid)
                SimWriteResult.NUMBER_TOO_LONG -> stringResource(R.string.sim_contact_number_too_long)
                else -> null
            },
            enabled = !saving,
        )
        val sheetError = when (form.error) {
            SimWriteResult.SIM_FULL -> R.string.sim_contact_sim_full
            SimWriteResult.FAILED -> R.string.sim_contact_save_failed
            else -> null
        }
        if (sheetError != null) {
            Text(
                text = stringResource(sheetError),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
            )
        }
        form.original?.let { original ->
            AppButton(
                text = stringResource(R.string.sim_contact_delete),
                onClick = { onDelete(original) },
                modifier = Modifier.fillMaxWidth(),
                variant = AppButtonVariant.Destructive,
                enabled = !saving,
            )
        }
    }
}

@Composable
private fun SimImportSummaryDialog(summary: VCardImportSummary, onDismiss: () -> Unit) {
    val lines = buildList {
        add(pluralStringResource(R.plurals.vcard_import_imported, summary.imported, summary.imported))
        if (summary.skippedDuplicates > 0) {
            add(
                pluralStringResource(
                    R.plurals.vcard_import_skipped,
                    summary.skippedDuplicates,
                    summary.skippedDuplicates,
                ),
            )
        }
        if (summary.failed > 0) {
            add(pluralStringResource(R.plurals.vcard_import_failed, summary.failed, summary.failed))
        }
    }
    MessageDialog(
        title = stringResource(R.string.sim_contacts_import_result_title),
        message = lines.joinToString("\n"),
        onDismiss = onDismiss,
        onButtonClick = onDismiss,
    )
}
