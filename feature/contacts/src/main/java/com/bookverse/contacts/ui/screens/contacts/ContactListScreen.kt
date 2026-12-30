package com.bookverse.contacts.ui.screens.contacts

import com.bookverse.contacts.ui.viewmodel.ContactImportViewModel
import com.bookverse.contacts.ui.components.ContactAccountPromptSheet
import com.bookverse.contacts.ui.components.rememberContactAccountPrompt
import com.bookverse.contacts.ui.components.ContactAvatarText
import com.bookverse.contacts.utils.ContactDisplay
import android.annotation.SuppressLint
import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContactEmergency
import androidx.compose.material.icons.filled.ContactMail
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Whatsapp
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import com.bookverse.contacts.feature.contacts.R
import com.bookverse.contacts.core.ui.R as CoreUiR
import com.bookverse.contacts.ui.components.AppScreenScaffold as Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bookverse.contacts.data.model.Contact
import com.bookverse.contacts.domain.contacts.ContactRecycleBinPolicy
import com.bookverse.contacts.domain.contacts.ContactSearchPolicy
import com.bookverse.contacts.domain.contacts.ContactSortOrder
import com.bookverse.contacts.domain.contacts.ContactSortPolicy
import com.bookverse.contacts.domain.contacts.sim.SimContactPolicy
import com.bookverse.contacts.ui.components.SimBadge
import androidx.compose.material.icons.filled.SimCard
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.bookverse.contacts.data.model.ContactAccount
import com.bookverse.contacts.data.model.ContactTag
import com.bookverse.contacts.ui.components.AppSnackbarHost
import com.bookverse.contacts.ui.components.ConfirmDialog
import com.bookverse.contacts.ui.components.CountBreakdownSheet
import com.bookverse.contacts.ui.components.CountInfoRow
import com.bookverse.contacts.ui.components.FastScroller
import com.bookverse.contacts.ui.components.LoaderDialog
import com.bookverse.contacts.ui.components.MainTopBar
import com.bookverse.contacts.ui.components.MessageDialog
import com.bookverse.contacts.ui.components.PermissionBanner
import com.bookverse.contacts.ui.components.SelectionTopBar
import com.bookverse.contacts.ui.components.SnackbarType
import com.bookverse.contacts.ui.components.TagFilterBar
import com.bookverse.contacts.ui.components.TopBarSearchField
import com.bookverse.contacts.ui.components.rememberAppSnackbarState
import com.bookverse.contacts.ui.feedback.UiMessageEffect
import com.bookverse.contacts.settings.ListDensity
import com.bookverse.contacts.settings.LocaleController
import com.bookverse.contacts.ui.viewmodel.AppSettingsViewModel
import com.bookverse.contacts.ui.theme.AccentBarStyle
import com.bookverse.contacts.ui.viewmodel.ContactTagViewModel
import com.bookverse.contacts.ui.viewmodel.ContactsViewModel
import com.bookverse.contacts.utils.avatarLabel
import com.composables.icons.lucide.ArrowDownAZ
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Settings
import androidx.core.graphics.toColorInt
import com.bookverse.contacts.ui.components.EmptyState
import com.bookverse.contacts.ui.components.StateAction

@SuppressLint("StringFormatInvalid")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContactListScreen(
    contactsViewModel: ContactsViewModel,
    contactTagViewModel: ContactTagViewModel,
    contactImportViewModel: ContactImportViewModel,
    onContactClick: (Contact) -> Unit,
    appSettingsViewModel: AppSettingsViewModel,
    listState: LazyListState = rememberLazyListState(),
    isLimitedMode: Boolean = false,
    onCreateContact: () -> Unit,
    onNavigateToSettings: () -> Unit = {},
    onReviewPhoneStatus: () -> Unit = {},
    onChooseTools: () -> Unit = {},
) {
    val accentColor = MaterialTheme.colorScheme.primary
    val accentBarStyle by appSettingsViewModel.accentBarStyle.collectAsStateWithLifecycle()
    val toolsOrder by appSettingsViewModel.toolsOrder.collectAsStateWithLifecycle()
    val colorScheme = MaterialTheme.colorScheme
    val backgroundColor = colorScheme.background
    val textColor = colorScheme.onBackground
    val resources = LocalResources.current
    val snackbar = rememberAppSnackbarState()

    val contacts by contactsViewModel.contacts.collectAsStateWithLifecycle()
    val selectedContacts by contactsViewModel.selectedContacts.collectAsStateWithLifecycle()
    val listDensity by appSettingsViewModel.listDensity.collectAsStateWithLifecycle()
    val isDeleting by contactsViewModel.isDeleting.collectAsStateWithLifecycle()
    val accounts by contactsViewModel.accounts.collectAsStateWithLifecycle()
    val isVCardImporting by contactsViewModel.isImporting.collectAsStateWithLifecycle()
    val isJsonImporting by contactImportViewModel.isImporting.collectAsStateWithLifecycle()
    val isImporting = isVCardImporting || isJsonImporting
    val importResult by contactImportViewModel.importResult.collectAsStateWithLifecycle()
    val simState by contactsViewModel.sim.state.collectAsStateWithLifecycle()
    val isDeletingFromSim by contactsViewModel.sim.deleting.collectAsStateWithLifecycle()
    val vCardResult by contactsViewModel.vCard.result.collectAsStateWithLifecycle()
    val sortOrder by appSettingsViewModel.contactSortOrder.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val sortLocale = LocaleController.effectiveLocale(context)
    var showSortSheet by remember { mutableStateOf(false) }

    val allTags by contactTagViewModel.allTags.collectAsStateWithLifecycle()
    val contactTagsMap by contactTagViewModel.contactTags.collectAsStateWithLifecycle()
    val selectedFilterTags by contactTagViewModel.selectedFilterTags.collectAsStateWithLifecycle()
    val filteredContactIds by contactTagViewModel.filteredContactIds.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        contactsViewModel.snackbarEvents.collect { event ->
            snackbar.show(
                message = event.message,
                type = event.kind,
                actionLabel = event.actionLabel
            )
        }
    }
    UiMessageEffect(contactsViewModel.messages, snackbar)
    UiMessageEffect(contactImportViewModel.messages, snackbar)
    LifecycleEventEffect(Lifecycle.Event.ON_START) { contactsViewModel.sim.refresh() }

    LaunchedEffect(contacts) {
        contactTagViewModel.reloadContactTags()
    }
    val defaultAccount by appSettingsViewModel.defaultContactAccount.collectAsStateWithLifecycle()
    val accountPrompt = rememberContactAccountPrompt(accounts, appSettingsViewModel)
    ContactAccountPromptSheet(accountPrompt, accounts, appSettingsViewModel)

    var showAccountsDialog by remember { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var isSearchActive by rememberSaveable { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current

    BackHandler(enabled = isSearchActive) {
        isSearchActive = false
        searchQuery = ""
        focusManager.clearFocus(force = true)
    }

    BackHandler(enabled = selectedContacts.isNotEmpty()) {
        contactsViewModel.clearContactSelection()
    }

    val restoreJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { uri ->
            if (uri != null) {
                contactsViewModel.vCard.importFile(uri, defaultAccount) {
                    contactImportViewModel.importContacts(uri, defaultAccount)
                }
            }
        }
    )

    val scrollBehavior = com.bookverse.contacts.ui.components.rememberAppBarScrollBehavior { !isSearchActive && selectedContacts.isEmpty() }
    val showTitle by remember(accentBarStyle) {
        derivedStateOf { accentBarStyle == AccentBarStyle.MODERN || scrollBehavior.state.collapsedFraction < 0.995f }
    }

    val filteredContacts = remember(contacts, searchQuery, filteredContactIds, sortOrder, sortLocale) {
        val matches = ContactSearchPolicy.filterAndSort(contacts, searchQuery, filteredContactIds)
        if (searchQuery.isBlank()) ContactSortPolicy.sort(matches, sortOrder, sortLocale) else matches
    }

    var showDeleteConfirm by remember { mutableStateOf(false) }
    var deleteResultCount by remember { mutableStateOf<Int?>(null) }
    var pendingDeleteCount by remember { mutableIntStateOf(0) }
    var prevIsDeleting by remember { mutableStateOf(false) }

    LaunchedEffect(isDeleting) {
        if (prevIsDeleting && !isDeleting && deleteResultCount == null) {
            deleteResultCount = selectedContacts.size
        }
        prevIsDeleting = isDeleting
    }

    if (showDeleteConfirm) {
        val selectedSimCount = selectedContacts.count(SimContactPolicy::isSimContactId)
        val selectedPhoneCount = selectedContacts.size - selectedSimCount
        ConfirmDialog(
            onDismiss = { showDeleteConfirm = false },
            onConfirm = {
                pendingDeleteCount = selectedPhoneCount
                showDeleteConfirm = false
                contactsViewModel.deleteSelectedContacts()
            },
            title = stringResource(R.string.delete_contacts_title),
            message = listOfNotNull(
                if (selectedPhoneCount > 0) {
                    pluralStringResource(
                        R.plurals.delete_contacts_to_bin_message,
                        selectedPhoneCount,
                        selectedPhoneCount,
                        ContactRecycleBinPolicy.RETENTION_DAYS,
                    )
                } else {
                    null
                },
                if (selectedSimCount > 0) {
                    pluralStringResource(R.plurals.sim_contacts_delete_message, selectedSimCount, selectedSimCount)
                } else {
                    null
                },
            ).joinToString("\n\n"),
        )
    }

    if (isDeleting || isDeletingFromSim) {
        LoaderDialog(
            message = stringResource(R.string.deleting_contacts),
        )
    }

    if (pendingDeleteCount > 0 && deleteResultCount == null && !isDeleting) {
        deleteResultCount = pendingDeleteCount
    }
    LaunchedEffect(deleteResultCount, isDeleting) {
        val count = deleteResultCount
        if (count != null && !isDeleting) {
            val message = resources.getQuantityString(R.plurals.delete_success, count, count)
            snackbar.show(message = message, type = SnackbarType.Success)
            deleteResultCount = null
            pendingDeleteCount = 0
        }
    }

    val localAccountLabel = stringResource(CoreUiR.string.local_account)
    val systemContactsLabel = stringResource(R.string.system_contacts)
    val accountLabels = remember(accounts, simState.accounts, localAccountLabel) {
        (accounts + simState.accounts).associate { account ->
            account.name to if (account.isLocal) localAccountLabel else account.displayName
        }
    }
    val groupedContacts = remember(filteredContacts, searchQuery, sortOrder, accountLabels, systemContactsLabel) {
        when {
            searchQuery.isNotEmpty() -> emptyList()
            sortOrder == ContactSortOrder.ACCOUNT ->
                ContactSortPolicy.accountSections(filteredContacts, accountLabels, systemContactsLabel)
            else -> ContactSortPolicy.sections(filteredContacts, sortOrder)
        }
    }

    val alphabetSections = remember(groupedContacts) {
        if (groupedContacts.isNotEmpty()) {
            val sections = mutableListOf<Pair<String, Int>>()
            var position = 0
            groupedContacts.forEach { group ->
                sections.add(group.label to position)
                position += group.contacts.size + 1
            }
            sections
        } else {
            emptyList()
        }
    }

    LaunchedEffect(isSearchActive) {
        if (isSearchActive && searchQuery.isEmpty()) {
            focusRequester.requestFocus()
        }
    }

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { AppSnackbarHost(snackbar.hostState) },
        topBar = {
            Column {
                val pinnedHeaderContent = allTags.isNotEmpty() || isLimitedMode
                if (selectedContacts.isNotEmpty()) {
                    val allSelected =
                        selectedContacts.size == filteredContacts.size && filteredContacts.isNotEmpty()
                    SelectionTopBar(
                        selectedCount = selectedContacts.size,
                        allSelected = allSelected,
                        onClearSelection = { contactsViewModel.clearContactSelection() },
                        onToggleSelectAll = {
                            if (allSelected) {
                                contactsViewModel.clearContactSelection()
                            } else {
                                contactsViewModel.selectAllContacts(filteredContacts)
                            }
                        },
                        onDelete = { showDeleteConfirm = true },
                        scrollBehavior = scrollBehavior,
                        solidWhenCollapsed = pinnedHeaderContent,
                        showTitle = showTitle,
                    )
                } else {
                    MainTopBar(
                        title = stringResource(R.string.contacts_title),
                        count = filteredContacts.size,
                        scrollBehavior = scrollBehavior,
                        searchAction = if (contacts.isNotEmpty()) com.bookverse.contacts.ui.components.AppBarSearchAction(
                            stringResource(R.string.search_contacts), { isSearchActive = true },
                        ) else null,
                        titleContent = if (isSearchActive) {
                            {
                                TopBarSearchField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    placeholder = stringResource(R.string.search_contacts),
                                    focusRequester = focusRequester,
                                    onClose = {
                                        searchQuery = ""
                                        focusManager.clearFocus(force = true)
                                        isSearchActive = false
                                    },
                                    leadingContentDescription = stringResource(R.string.search_contacts),
                                    clearContentDescription = stringResource(CoreUiR.string.clear),
                                )
                            }
                        } else null,
                        actions = {
                            if (contacts.isNotEmpty()) {
                                IconAction(
                                    imageVector = Lucide.ArrowDownAZ,
                                    contentDescription = stringResource(R.string.contact_sort_title),
                                    onClick = { showSortSheet = true },
                                )
                            }
                            if (toolsOrder.toolsMenuHidden) {
                                IconAction(
                                    imageVector = Lucide.Settings,
                                    contentDescription = stringResource(CoreUiR.string.settings),
                                    onClick = onNavigateToSettings
                                )
                            }
                        },
                        onCountClick = { showAccountsDialog = true },
                        solidWhenCollapsed = pinnedHeaderContent,
                    )
                }

                if (isLimitedMode && !(accentBarStyle == AccentBarStyle.MODERN && isSearchActive)) {
                    PermissionBanner(
                        onReviewPhoneStatus = onReviewPhoneStatus,
                        onChooseTools = onChooseTools,
                    )
                }

                if (allTags.isNotEmpty()) {
                    TagFilterBar(
                        tags = allTags,
                        selectedTagIds = selectedFilterTags,
                        onTagToggle = { contactTagViewModel.toggleFilterTag(it) },
                        onClearFilter = { contactTagViewModel.clearFilterTags() }
                    )
                }
            }
        }
    ) { paddingValues ->

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = paddingValues.calculateBottomPadding())
        ) {
            if (contacts.isEmpty() && !isLimitedMode) {
                EmptyState(
                    title = stringResource(CoreUiR.string.contacts_empty),
                    modifier = Modifier.padding(top = paddingValues.calculateTopPadding()),
                    icon = Icons.Default.PersonAdd,
                    description = stringResource(R.string.contacts_empty_description),
                    primaryAction = StateAction(
                        label = stringResource(R.string.create_contact_cta),
                        onClick = onCreateContact,
                    ),
                    secondaryAction = StateAction(
                        label = stringResource(CoreUiR.string.extras_restore_contacts),
                        onClick = {
                            accountPrompt.withAccount {
                                restoreJsonLauncher.launch(arrayOf("application/json", *VCARD_OPEN_MIME_TYPES))
                            }
                        },
                    ),
                )
            } else {
                if (filteredContacts.isEmpty() && !isLimitedMode) {
                    EmptyState(
                        title = stringResource(CoreUiR.string.no_contacts_found),
                        modifier = Modifier.padding(top = paddingValues.calculateTopPadding()),
                    )
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        state = listState,
                        contentPadding = PaddingValues(top = paddingValues.calculateTopPadding(), bottom = com.bookverse.contacts.ui.components.LocalMainContentBottomPadding.current),
                    ) {
                        if (groupedContacts.isNotEmpty()) {
                            groupedContacts.forEach { group ->
                                stickyHeader {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(backgroundColor)
                                            .padding(horizontal = 16.dp, vertical = 6.dp)
                                    ) {
                                        Text(
                                            text = group.label,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }

                                val hasMultiple = group.contacts.size > 1

                                itemsIndexed(
                                    group.contacts,
                                    key = { _, c -> c.id }) { index, contact ->
                                    val isSelected = selectedContacts.contains(contact.id)
                                    val isFirst = index == 0
                                    val isLast = index == group.contacts.lastIndex

                                    val shape = RoundedCornerShape(
                                        topStart = if (isFirst) 20.dp else 0.dp,
                                        topEnd = if (isFirst) 20.dp else 0.dp,
                                        bottomStart = if (isLast) 20.dp else 0.dp,
                                        bottomEnd = if (isLast) 20.dp else 0.dp
                                    )

                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(
                                                start = 16.dp,
                                                end = 16.dp,
                                                top = 0.dp,
                                                bottom = if (isLast || hasMultiple) 2.dp else 0.dp
                                            ),
                                        shape = shape,
                                        color = MaterialTheme.colorScheme.surface
                                    ) {
                                        ContactItem(
                                            contact = contact,
                                            onContactClick = {
                                                if (selectedContacts.isNotEmpty()) {
                                                    contactsViewModel.toggleContactSelection(contact.id)
                                                } else {
                                                    onContactClick(contact)
                                                }
                                            },
                                            onLongPress = {
                                                contactsViewModel.toggleContactSelection(
                                                    contact.id
                                                )
                                            },
                                            isSelected = isSelected,
                                            accentColor = accentColor,
                                            textColor = textColor,
                                            searchQuery = searchQuery,
                                            contactsViewModel = contactsViewModel,
                                            listDensity = listDensity,
                                            tags = contactTagsMap[contact.id] ?: emptyList(),
                                        )
                                    }
                                }
                            }
                        } else {
                            itemsIndexed(filteredContacts, key = { _, contact -> contact.id }) { index, contact ->
                                val isSelected = selectedContacts.contains(contact.id)
                                val isFirst = index == 0
                                val isLast = index == filteredContacts.lastIndex

                                val shape = RoundedCornerShape(
                                    topStart = if (isFirst) 20.dp else 0.dp,
                                    topEnd = if (isFirst) 20.dp else 0.dp,
                                    bottomStart = if (isLast) 20.dp else 0.dp,
                                    bottomEnd = if (isLast) 20.dp else 0.dp
                                )

                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(
                                            start = 16.dp,
                                            end = 16.dp,
                                            top = if (isFirst) 8.dp else 0.dp,
                                            bottom = 4.dp
                                        ),
                                    shape = shape,
                                    color = MaterialTheme.colorScheme.surface
                                ) {
                                    ContactItem(
                                        contact = contact,
                                        onContactClick = {
                                            if (selectedContacts.isNotEmpty()) {
                                                contactsViewModel.toggleContactSelection(contact.id)
                                            } else {
                                                onContactClick(contact)
                                            }
                                        },
                                        onLongPress = {
                                            contactsViewModel.toggleContactSelection(contact.id)
                                        },
                                        isSelected = isSelected,
                                        accentColor = accentColor,
                                        textColor = textColor,
                                        searchQuery = searchQuery,
                                        contactsViewModel = contactsViewModel,
                                        listDensity = if (searchQuery.isEmpty()) listDensity else ListDensity.NORMAL,
                                        tags = contactTagsMap[contact.id] ?: emptyList(),
                                    )
                                }
                            }
                        }
                    }

                    if (!isSearchActive && searchQuery.isEmpty() && alphabetSections.isNotEmpty() && contacts.size > 10) {
                        FastScroller(
                            listState = listState,
                            sections = alphabetSections,
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .padding(end = 8.dp),
                            accentColor = accentColor,
                            isDate = sortOrder == ContactSortOrder.ACCOUNT,
                        )
                    }
                }
            }
        }

        if (showAccountsDialog) {
            val accountContactCounts = accounts.associateWith { account ->
                filteredContacts.count { contact ->
                    contact.accounts?.any { it.name == account.name } == true
                }
            }

            val knownAccountIds = accounts.map { it.name }.toSet()
            val unknownContactsCount = filteredContacts.count { contact ->
                !SimContactPolicy.isSimContact(contact) &&
                    contact.accounts.orEmpty().none { it.name in knownAccountIds }
            }
            val shownSimContacts = ContactSearchPolicy.filterAndSort(simState.contacts, searchQuery, filteredContactIds)
            val accountsSheetTitle = stringResource(R.string.contacts_accounts_sheet_title)
            CountBreakdownSheet(
                title = accountsSheetTitle,
                rows = buildList {
                    accountContactCounts.forEach { (account, count) ->
                        add(
                            CountInfoRow(
                                icon = if (account.isLocal) {
                                    Icons.Default.PhoneAndroid
                                } else if (account.type == ContactAccount.WHATSAPP) {
                                    Icons.Default.Whatsapp
                                } else {
                                    Icons.Default.ContactMail
                                },
                                label = accountLabels[account.name] ?: account.displayName,
                                count = count,
                            ),
                        )
                    }
                    simState.accounts.forEach { account ->
                        add(
                            CountInfoRow(
                                icon = Icons.Default.SimCard,
                                label = account.displayName,
                                count = shownSimContacts.count { account in it.accounts.orEmpty() },
                            ),
                        )
                    }
                    add(
                        CountInfoRow(
                            icon = Icons.Default.ContactEmergency,
                            label = systemContactsLabel,
                            count = unknownContactsCount,
                        ),
                    )
                },
                accentColor = accentColor,
                onDismiss = { showAccountsDialog = false },
            )
        }

        if (showSortSheet) {
            ContactSortSheet(
                selected = sortOrder,
                onSelect = { order -> appSettingsViewModel.setContactSortOrder(context, order) },
                onDismiss = { showSortSheet = false },
            )
        }

        ContactVCardResultHost(
            result = vCardResult,
            isImporting = isImporting,
            onConsumed = contactsViewModel.vCard::clearResult,
            onMessage = { message, type -> snackbar.show(message, type) },
        )

        if (isImporting) {
            LoaderDialog(
                message = stringResource(CoreUiR.string.importing_contacts),
            )
        }

        if (importResult != null && !isImporting) {
            MessageDialog(
                title = stringResource(CoreUiR.string.import_success),
                message = pluralStringResource(
                    CoreUiR.plurals.imported_count,
                    importResult ?: 0,
                    importResult ?: 0,
                ),
                onDismiss = { contactImportViewModel.clearImportResult() },
                onButtonClick = { contactImportViewModel.clearImportResult() },
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ContactItem(
    contact: Contact,
    onContactClick: () -> Unit,
    onLongPress: () -> Unit,
    isSelected: Boolean,
    accentColor: Color,
    textColor: Color,
    searchQuery: String = "",
    contactsViewModel: ContactsViewModel,
    listDensity: ListDensity = ListDensity.NORMAL,
    tags: List<ContactTag> = emptyList(),
) {
    val isNumericSearch = searchQuery.isNotEmpty() && searchQuery.all { it.isDigit() }
    val displayName = rememberBirthdayDisplayName(contact)
    val photoUri = contact.photoUri
    val bitmap by produceState<Bitmap?>(initialValue = null, key1 = photoUri) {
        value = photoUri?.let { contactsViewModel.loadContactPhoto(it) }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onContactClick,
                onLongClick = onLongPress
            )
            .padding(horizontal = 16.dp, vertical = listDensity.itemPadding),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(listDensity.avatarSize)
                .clip(CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (isSelected) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                    .background(ContactDisplay.getRandomColor(contact.name))
                ) {
                    if (photoUri != null) {
                        val loadedBitmap = bitmap
                        if (loadedBitmap != null) {
                            Image(
                                bitmap = loadedBitmap.asImageBitmap(),
                                contentDescription = null,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            ContactAvatarText(
                                text = contact.avatarLabel(),
                                color = textColor,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.align(Alignment.Center)
                            )
                        }
                    } else {
                        ContactAvatarText(
                            text = contact.avatarLabel(),
                            color = textColor,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (searchQuery.isEmpty()) {
                Text(
                    text = displayName,
                    fontWeight = FontWeight.Normal,
                    color = textColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            } else if (isNumericSearch) {
                Text(
                    text = ContactDisplay.highlightText(
                        contact.phones.first().number,
                        searchQuery,
                        accentColor
                    ),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            } else {
                Text(
                    text = ContactDisplay.highlightText(displayName, searchQuery, accentColor),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            }

            if (SimContactPolicy.isSimContact(contact)) SimBadge()

            if (tags.isNotEmpty()) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    tags.take(3).forEach { tag ->
                        val tagColor = runCatching {
                            Color(tag.colorHex.toColorInt())
                        }.getOrElse { accentColor }
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .background(tagColor, CircleShape),
                        )
                    }
                }
            }
        }
    }
}
