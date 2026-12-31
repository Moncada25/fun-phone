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
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bookverse.contacts.data.model.Contact
import com.bookverse.contacts.data.model.ContactAccount
import com.bookverse.contacts.domain.contacts.sim.SimCard
import com.bookverse.contacts.domain.contacts.sim.SimContact
import com.bookverse.contacts.domain.contacts.sim.SimContactImportPlanner
import com.bookverse.contacts.domain.contacts.vcard.VCardImportSummary
import com.bookverse.contacts.feature.contacts.R
import com.bookverse.contacts.ui.components.AppButton
import com.bookverse.contacts.ui.components.AppFilterChip
import com.bookverse.contacts.ui.components.ContactAccountPromptSheet
import com.bookverse.contacts.ui.components.ContactAvatarText
import com.bookverse.contacts.ui.components.EmptyState
import com.bookverse.contacts.ui.components.ErrorState
import com.bookverse.contacts.ui.components.ListRow
import com.bookverse.contacts.ui.components.LoaderDialog
import com.bookverse.contacts.ui.components.LoadingState
import com.bookverse.contacts.ui.components.MessageDialog
import com.bookverse.contacts.ui.components.SecondaryTopBar
import com.bookverse.contacts.ui.components.SelectionTopBar
import com.bookverse.contacts.ui.components.StateAction
import com.bookverse.contacts.ui.components.rememberAppBarScrollBehavior
import com.bookverse.contacts.ui.components.rememberContactAccountPrompt
import com.bookverse.contacts.ui.components.rememberDestinationListState
import com.bookverse.contacts.ui.viewmodel.AppSettingsViewModel
import com.bookverse.contacts.ui.viewmodel.SimContactsStatus
import com.bookverse.contacts.ui.viewmodel.SimContactsUiState
import com.bookverse.contacts.ui.viewmodel.SimContactsViewModel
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
    val scrollBehavior = rememberAppBarScrollBehavior { state.selectedIds.isEmpty() }
    val simAccountTypes by simContactsViewModel.simAccountTypes.collectAsStateWithLifecycle()
    val importAccounts = remember(accounts, simAccountTypes) {
        SimContactImportPlanner.importAccounts(accounts, simAccountTypes)
    }
    val accountPrompt = rememberContactAccountPrompt(importAccounts, appSettingsViewModel)
    val selecting = state.selectedIds.isNotEmpty()
    val selectedContacts = state.contacts.filter { it.id in state.selectedIds }

    val leave = {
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
                    enabled = !state.importing,
                    onSelect = simContactsViewModel::selectCard,
                )
            }
            SimContactsContent(
                state = state,
                onRetry = simContactsViewModel::load,
                onToggle = simContactsViewModel::toggleSelection,
            )
        }
    }

    if (state.importing) LoaderDialog(message = stringResource(CoreUiR.string.importing_contacts))

    state.importSummary?.takeUnless { state.importing }?.let { summary ->
        SimImportSummaryDialog(summary, simContactsViewModel::clearImportSummary)
    }
}

@Composable
private fun SimContactsContent(
    state: SimContactsUiState,
    onRetry: () -> Unit,
    onToggle: (SimContact) -> Unit,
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
            primaryAction = StateAction(stringResource(CoreUiR.string.qr_scanner_retry), onRetry),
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
                    onToggle = { onToggle(contact) },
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
    onToggle: () -> Unit,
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
        onClick = onToggle,
        onLongClick = onToggle,
    )
}

@Composable
private fun SimCardPicker(
    cards: List<SimCard>,
    selected: SimCard?,
    enabled: Boolean,
    onSelect: (SimCard) -> Unit,
) {
    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(cards, key = SimCard::id) { card ->
            AppFilterChip(
                selected = card == selected,
                onClick = { onSelect(card) },
                label = card.label,
                enabled = enabled,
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
