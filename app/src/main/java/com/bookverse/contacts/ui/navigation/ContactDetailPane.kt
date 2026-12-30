package com.bookverse.contacts.ui.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bookverse.contacts.data.model.Contact
import com.bookverse.contacts.domain.contacts.ContactNamePolicy
import com.bookverse.contacts.ui.components.ContactDraft
import com.bookverse.contacts.ui.components.DetailPanePlaceholder
import com.bookverse.contacts.ui.components.LocalAppBarRoute
import com.bookverse.contacts.ui.screens.contacts.ContactDetailsScreen
import com.bookverse.contacts.ui.screens.history.CallHistoryStore
import com.bookverse.contacts.ui.viewmodel.AppSettingsViewModel
import com.bookverse.contacts.ui.viewmodel.BlockedNumbersViewModel
import com.bookverse.contacts.ui.viewmodel.ContactTagViewModel
import com.bookverse.contacts.ui.viewmodel.ContactsViewModel
import com.bookverse.contacts.utils.PhoneActions

internal const val CONTACT_DETAIL_PANE_ROUTE = "contact_detail_pane"

internal val TWO_PANE_TAB_PAGES = 1..2

internal fun phoneDraftOf(simContact: Contact): ContactDraft =
    ContactDraft(simContact.name.takeIf { ContactNamePolicy.hasRealName(simContact) }.orEmpty())

@Composable
internal fun ContactDetailPane(
    contact: Contact?,
    onClose: () -> Unit,
    onEditContact: (Contact) -> Unit,
    onCreateContactFrom: (ContactDraft, String) -> Unit,
    appSettingsViewModel: AppSettingsViewModel,
    contactsViewModel: ContactsViewModel,
    historyStore: CallHistoryStore,
    blockedNumbersViewModel: BlockedNumbersViewModel,
    contactTagViewModel: ContactTagViewModel,
) {
    if (contact == null) {
        DetailPanePlaceholder()
        return
    }
    val simState by contactsViewModel.sim.state.collectAsStateWithLifecycle()
    BackHandler(onBack = onClose)
    CompositionLocalProvider(LocalAppBarRoute provides CONTACT_DETAIL_PANE_ROUTE) {
        ContactDetailsScreen(
            phoneActions = PhoneActions,
            contact = contact,
            onBackClick = onClose,
            onEditContact = onEditContact,
            appSettingsViewModel = appSettingsViewModel,
            contactsViewModel = contactsViewModel,
            history = historyStore,
            blocking = blockedNumbersViewModel,
            contactTagViewModel = contactTagViewModel,
            onCopyToSim = simState.accounts.firstOrNull()?.let { account ->
                { name, number -> onCreateContactFrom(ContactDraft(name, account), number) }
            },
            onSaveToPhone = { onCreateContactFrom(phoneDraftOf(it), it.phones.firstOrNull()?.number.orEmpty()) },
        )
    }
}
