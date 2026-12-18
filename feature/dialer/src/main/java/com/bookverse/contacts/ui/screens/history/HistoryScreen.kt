package com.bookverse.contacts.ui.screens.history

import com.bookverse.contacts.utils.ContactDisplay
import com.bookverse.contacts.ui.theme.LocalAppChromeStyle
import com.bookverse.contacts.feature.dialer.R
import com.bookverse.contacts.utils.PhoneActionLauncher
import com.bookverse.contacts.ui.theme.SecondaryTextAlpha
import android.Manifest
import android.content.pm.PackageManager
import android.text.format.DateFormat
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CallMade
import androidx.compose.material.icons.automirrored.filled.CallMissed
import androidx.compose.material.icons.automirrored.filled.CallMissedOutgoing
import androidx.compose.material.icons.automirrored.filled.CallReceived
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeviceUnknown
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.HideSource
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Whatsapp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import com.bookverse.contacts.core.ui.R as CoreUiR
import com.bookverse.contacts.ui.components.AppScreenScaffold as Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.bookverse.contacts.data.model.Contact
import com.bookverse.contacts.data.model.RecentType
import com.bookverse.contacts.data.model.historyKey
import com.bookverse.contacts.ui.components.AppSnackbarHost
import com.bookverse.contacts.ui.components.ButtonSheetScaffold
import com.bookverse.contacts.ui.components.ConfirmDialog
import com.bookverse.contacts.ui.components.FastScroller
import com.bookverse.contacts.ui.components.HistoryItem
import com.bookverse.contacts.ui.components.MainTopBar
import com.bookverse.contacts.ui.components.OptionsDialog
import com.bookverse.contacts.ui.components.PermissionBanner
import com.bookverse.contacts.ui.components.SelectionTopBar
import com.bookverse.contacts.ui.components.SnackbarType
import com.bookverse.contacts.ui.components.TopBarSearchField
import com.bookverse.contacts.ui.components.rememberAppSnackbarState
import com.bookverse.contacts.ui.feedback.UiMessageEffect
import com.bookverse.contacts.ui.theme.AccentBarStyle
import com.bookverse.contacts.settings.LocaleController
import com.bookverse.contacts.utils.SecondaryScreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import com.bookverse.contacts.ui.components.EmptyState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    callHistory: CallHistoryDirectory,
    onOpenSecondary: (SecondaryScreen) -> Unit,
    phoneActions: PhoneActionLauncher,
    onDialerPhoneNumberChange: (String) -> Unit,
    onContactClick: ((Contact) -> Unit)? = null,
    isLimitedMode: Boolean = false,
    listState: LazyListState
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val colorScheme = MaterialTheme.colorScheme
    val backgroundColor = colorScheme.background
    val textColor = colorScheme.onBackground
    val secondaryTextColor = textColor.copy(alpha = SecondaryTextAlpha)
    val localOperations by callHistory.localOperations.collectAsStateWithLifecycle()
    val callLogs by callHistory.callLogs.collectAsStateWithLifecycle()
    val hasMoreCallLogs by callHistory.hasMoreCallLogs.collectAsStateWithLifecycle()
    val isLoadingMoreCallLogs by callHistory.isLoadingMoreCallLogs.collectAsStateWithLifecycle()
    val blockedNumbers by callHistory.blockedNumbers.collectAsStateWithLifecycle()
    val contacts by callHistory.contacts.collectAsStateWithLifecycle()
    val selectedOperations by callHistory.selectedRecentOperations.collectAsStateWithLifecycle()
    val accentColor = MaterialTheme.colorScheme.primary
    val accentBarStyle = LocalAppChromeStyle.current
    val locale = LocaleController.effectiveLocale(context)
    val zone = remember { ZoneId.systemDefault() }
    val dayHeaderFormatter = remember(locale) {
        DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, "yMMMEd"), locale)
    }
    val sectionDateFormatter = remember(locale) {
        DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale)
    }
    val callLogPermissions =
        arrayOf(Manifest.permission.READ_CALL_LOG, Manifest.permission.WRITE_CALL_LOG)

    var hasCallLogPermissions by remember {
        mutableStateOf(callLogPermissions.all { permission ->
            ContextCompat.checkSelfPermission(
                context,
                permission
            ) == PackageManager.PERMISSION_GRANTED
        })
    }

    val permissionLauncher =
        rememberLauncherForActivityResult(contract = ActivityResultContracts.RequestMultiplePermissions()) { permissions ->
            hasCallLogPermissions = permissions.all { it.value }
            if (hasCallLogPermissions) {
                callHistory.fetchAllRecentOperations()
            }
        }

    LaunchedEffect(hasCallLogPermissions) {
        if (!hasCallLogPermissions && !isLimitedMode) {
            permissionLauncher.launch(callLogPermissions)
        }
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        if (hasCallLogPermissions) callHistory.fetchAllRecentOperations()
    }

    LaunchedEffect(listState, hasMoreCallLogs, isLoadingMoreCallLogs, hasCallLogPermissions) {
        if (!hasCallLogPermissions) return@LaunchedEffect
        snapshotFlow {
            val layoutInfo = listState.layoutInfo
            val totalItems = layoutInfo.totalItemsCount
            val lastVisible = layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1
            totalItems to lastVisible
        }
            .distinctUntilChanged()
            .collect { (totalItems, lastVisible) ->
                val shouldLoadMore = totalItems > 0 && lastVisible >= totalItems - 3
                if (shouldLoadMore && hasMoreCallLogs && !isLoadingMoreCallLogs) {
                    callHistory.loadMoreRecentOperations()
                }
            }
    }

    val filterOptions = listOf(
        Triple(
            RecentType.CALL_RECEIVED,
            Icons.AutoMirrored.Filled.CallReceived,
            stringResource(CoreUiR.string.recent_type_call_received)
        ),
        Triple(
            RecentType.CALL_SENT,
            Icons.AutoMirrored.Filled.CallMade,
            stringResource(CoreUiR.string.recent_type_call_sent)
        ),
        Triple(
            RecentType.CALL_MISSED,
            Icons.AutoMirrored.Filled.CallMissed,
            stringResource(CoreUiR.string.recent_type_call_missed)
        ),
        Triple(
            RecentType.CALL_REJECTED,
            Icons.AutoMirrored.Filled.CallMissedOutgoing,
            stringResource(CoreUiR.string.recent_type_call_rejected)
        ),
        Triple(
            RecentType.CALL_BLOCKED,
            Icons.Filled.HideSource,
            stringResource(CoreUiR.string.recent_type_call_blocked)
        ),
        Triple(
            RecentType.WHATSAPP_OPEN,
            Icons.Default.Whatsapp,
            stringResource(CoreUiR.string.recent_type_whatsapp)
        ),
        Triple(
            RecentType.CALL_UNKNOWN,
            Icons.Default.DeviceUnknown,
            stringResource(CoreUiR.string.recent_type_call_unknown)
        )
    )
    var selectedFilter by rememberSaveable { mutableStateOf<RecentType?>(null) }
    var showFilters by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var isSearchActive by rememberSaveable { mutableStateOf(false) }
    val scrollBehavior = com.bookverse.contacts.ui.components.rememberAppBarScrollBehavior { !isSearchActive && selectedOperations.isEmpty() }
    val showTitle by remember(accentBarStyle) { derivedStateOf { accentBarStyle == AccentBarStyle.MODERN || scrollBehavior.state.collapsedFraction < 0.995f } }

    val focusManager = LocalFocusManager.current
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(isSearchActive) {
        if (isSearchActive) {
            focusRequester.requestFocus()
        }
    }

    val loadedProjection by produceState<HistoryProjection?>(
        null,
        localOperations,
        callLogs,
        selectedFilter,
        searchQuery,
        zone,
    ) {
        value = withContext(Dispatchers.Default) {
            buildHistoryProjection(
                localOperations = localOperations,
                callLogs = callLogs,
                selectedFilter = selectedFilter,
                searchQuery = searchQuery,
                epochDayOf = { timestamp -> historyEpochDay(timestamp, zone) },
            )
        }
    }
    val isProjectionReady = loadedProjection != null
    val historyProjection = loadedProjection ?: EmptyHistoryProjection
    val allRecents = historyProjection.allRecents
    val filteredRecents = historyProjection.filteredRecents
    val groupedOperations = historyProjection.groupedOperations

    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showDeleteContactRecentsConfirm by remember { mutableStateOf(false) }
    var deleteResultCount by remember { mutableStateOf<Int?>(null) }
    var pendingDeleteCount by remember { mutableIntStateOf(0) }
    var contactToDeleteRecents by remember { mutableStateOf<Contact?>(null) }
    var recentContact by remember { mutableStateOf<Contact?>(null) }
    var showPhoneSelectionDialog by remember { mutableStateOf(false) }
    var phoneAction by remember { mutableStateOf<(String) -> Unit>({}) }

    var showBottomSheet by remember { mutableStateOf(false) }
    var selectedContactId by remember { mutableStateOf("") }
    var selectedPhoneNumber by remember { mutableStateOf("") }
    var selectedEpochDay by remember { mutableStateOf<Long?>(null) }

    val snackbar = rememberAppSnackbarState()
    val optimisticBlockStates = remember { mutableStateMapOf<String, Boolean>() }

    LaunchedEffect(Unit) {
        callHistory.snackbarEvents.collect { event ->
            snackbar.show(
                message = event.message,
                type = event.kind,
                actionLabel = event.actionLabel
            )
        }
    }
    UiMessageEffect(callHistory.messages, snackbar)

    LaunchedEffect(contacts, blockedNumbers) {
        val actualStates = mutableMapOf<String, Boolean>()
        contacts.forEach { actualStates[it.id] = it.isBlocked }
        blockedNumbers.forEach { info ->
            val raw = info.normalizedNumber ?: info.displayNumber
            val norm = normalizeRecentPhoneNumber(raw)
            val digits = recentDigitsOnly(norm) ?: recentDigitsOnly(raw)
            val keys = buildSet {
                info.contact?.id?.takeIf { it.isNotBlank() }?.let { add(it) }
                norm?.let { add(it) }
                digits?.let { add(it) }
                if (digits != null) {
                    if (digits.length > 10) add(digits.takeLast(10))
                    if (digits.length > 7) add(digits.takeLast(7))
                }
            }
            keys.forEach { key -> actualStates[key] = true }
        }

        val keysSnapshot = optimisticBlockStates.keys.toList()
        keysSnapshot.forEach { key ->
            val optimisticValue = optimisticBlockStates[key]
            val actual = actualStates[key] ?: false
            if (optimisticValue == actual) {
                optimisticBlockStates.remove(key)
            } else {
                optimisticBlockStates[key] = actual
            }
        }
    }

    val contactOperations =
        remember(allRecents, selectedContactId, selectedPhoneNumber, selectedEpochDay, zone) {
            if (selectedContactId.isNotEmpty()) {
                allRecents.filter {
                    it.contact.id == selectedContactId && historyEpochDay(it.date, zone) == selectedEpochDay
                }.sortedByDescending { it.date }
            } else if (selectedPhoneNumber.isNotEmpty()) {
                allRecents.filter {
                    it.contact.id.isEmpty() &&
                        it.contact.phones.firstOrNull()?.number == selectedPhoneNumber &&
                        historyEpochDay(it.date, zone) == selectedEpochDay
                }.sortedByDescending { it.date }
            } else emptyList()
        }

    if (showDeleteConfirm) {
        ConfirmDialog(
            onDismiss = { showDeleteConfirm = false },
            onConfirm = {
                pendingDeleteCount = selectedOperations.size
                showDeleteConfirm = false
                callHistory.deleteSelectedRecentOperations()
            },
            title = stringResource(R.string.delete_recents_title),
            message = stringResource(R.string.delete_recents_message),
        )
    }

    if (showDeleteContactRecentsConfirm && contactToDeleteRecents != null) {
        val unknown = stringResource(CoreUiR.string.unknown)
        var title: String
        var message: String

        if (unknown != contactToDeleteRecents!!.name) {
            title = stringResource(
                R.string.delete_contact_recents_title,
                ContactDisplay.getFirstName(contactToDeleteRecents!!.name)
            )
            message = stringResource(
                R.string.delete_contact_recents_message,
                ContactDisplay.getFirstName(contactToDeleteRecents!!.name)
            )
        } else {
            title = stringResource(R.string.delete_unknown_recents_title)
            message = stringResource(R.string.delete_unknown_recents_message)
        }

        ConfirmDialog(
            onDismiss = { showDeleteContactRecentsConfirm = false; contactToDeleteRecents = null },
            onConfirm = {
                if (contactOperations.isNotEmpty()) {
                    callHistory.deleteRecentOperations(contactOperations)
                }
                showDeleteContactRecentsConfirm = false
                showBottomSheet = false
                contactToDeleteRecents = null
                pendingDeleteCount = contactOperations.size
            },
            title = title,
            message = message,
        )
    }

    if (pendingDeleteCount > 0 && deleteResultCount == null) {
        deleteResultCount = pendingDeleteCount
    }

    LaunchedEffect(deleteResultCount) {
        val count = deleteResultCount
        if (count != null) {
            snackbar.show(
                message = resources.getString(R.string.delete_recents_success),
                type = SnackbarType.Success
            )
            deleteResultCount = null
            pendingDeleteCount = 0
        }
    }

    BackHandler(enabled = isSearchActive) {
        isSearchActive = false
        searchQuery = ""
        focusManager.clearFocus(force = true)
    }

    BackHandler(enabled = selectedOperations.isNotEmpty()) {
        callHistory.clearRecentOperationSelection()
    }

    var showTypeCountsSheet by remember { mutableStateOf(false) }

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Column {
                val pinnedHeaderContent = isLimitedMode || (allRecents.isNotEmpty() && showFilters)
                if (selectedOperations.isNotEmpty()) {
                    val allSelected =
                        selectedOperations.size == allRecents.size && allRecents.isNotEmpty()
                    SelectionTopBar(
                        selectedCount = selectedOperations.size,
                        allSelected = allSelected,
                        onClearSelection = { callHistory.clearRecentOperationSelection() },
                        onToggleSelectAll = {
                            if (allSelected) {
                                callHistory.clearRecentOperationSelection()
                            } else {
                                callHistory.selectAllRecentOperations(allRecents)
                            }
                        },
                        onDelete = { showDeleteConfirm = true },
                        scrollBehavior = scrollBehavior,
                        solidWhenCollapsed = pinnedHeaderContent,
                        showTitle = showTitle,
                    )
                } else {
                    MainTopBar(
                        title = stringResource(R.string.recents_title),
                        count = if (selectedFilter != null || searchQuery.isNotBlank()) filteredRecents.size else allRecents.size,
                        scrollBehavior = scrollBehavior,
                        searchAction = if (allRecents.isNotEmpty()) com.bookverse.contacts.ui.components.AppBarSearchAction(
                            stringResource(R.string.search_history), { isSearchActive = true },
                        ) else null,
                        titleContent = if (isSearchActive) {
                            {
                                TopBarSearchField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    placeholder = stringResource(R.string.search_history),
                                    focusRequester = focusRequester,
                                    onClose = {
                                        searchQuery = ""
                                        focusManager.clearFocus(force = true)
                                        isSearchActive = false
                                    },
                                    leadingContentDescription = stringResource(R.string.search_history),
                                    clearContentDescription = stringResource(CoreUiR.string.clear),
                                )
                            }
                        } else {
                            null
                        },
                        actions = {
                            if (allRecents.isNotEmpty()) {
                                IconAction(
                                    imageVector = if (showFilters) Icons.Default.Cancel else Icons.Default.FilterList,
                                    contentDescription = stringResource(R.string.filter_history),
                                    onClick = {
                                        showFilters = !showFilters
                                        if (!showFilters) {
                                            selectedFilter = null
                                        }
                                    }
                                )
                            }
                        },
                        onCountClick = { showTypeCountsSheet = true },
                        solidWhenCollapsed = pinnedHeaderContent,
                    )
                }
                if (isLimitedMode && !(accentBarStyle == AccentBarStyle.MODERN && isSearchActive)) {
                    PermissionBanner(
                        onReviewPhoneStatus = { onOpenSecondary(SecondaryScreen.PHONE_STATUS) },
                        onChooseTools = { onOpenSecondary(SecondaryScreen.TOOLS_ORDER) },
                    )
                }
                AnimatedVisibility(
                    visible = allRecents.isNotEmpty() && showFilters,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    Column(Modifier.background(backgroundColor)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            filterOptions.forEach { (type, icon, label) ->
                                val isSelected = selectedFilter == type
                                IconToggleButton(
                                    checked = isSelected,
                                    onCheckedChange = { checked -> selectedFilter = if (checked) type else null },
                                    modifier = Modifier
                                        .background(
                                            if (isSelected) colorScheme.primaryContainer else Color.Transparent,
                                            shape = RoundedCornerShape(20.dp)
                                        )
                                        .size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = label,
                                        tint = if (isSelected) colorScheme.onPrimaryContainer else textColor,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                        }
                        HorizontalDivider(
                            color = secondaryTextColor.copy(alpha = 0.2f),
                            thickness = 1.dp
                        )
                    }
                }
            }
        },
        snackbarHost = { AppSnackbarHost(snackbar.hostState) }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = paddingValues.calculateBottomPadding())
        ) {
            if (!isProjectionReady) {
                Spacer(modifier = Modifier.fillMaxSize())
            } else if (allRecents.isEmpty() && !isLimitedMode) {
                EmptyState(
                    title = stringResource(R.string.history_empty_title),
                    modifier = Modifier.padding(top = paddingValues.calculateTopPadding()),
                    icon = Icons.Default.History,
                    description = stringResource(R.string.history_empty_description),
                )
            } else if (
                filteredRecents.isEmpty() &&
                (selectedFilter != null || searchQuery.isNotBlank())
            ) {
                HistoryNoResults(
                    isSearch = searchQuery.isNotBlank(),
                    modifier = Modifier.padding(top = paddingValues.calculateTopPadding()),
                )
            } else {
                val dateSections = remember(groupedOperations, sectionDateFormatter) {
                    var index = 0
                    groupedOperations.map { (epochDay, operations) ->
                        val section = LocalDate.ofEpochDay(epochDay).format(sectionDateFormatter) to index
                        index += 2 + operations.size
                        section
                    }
                }
                val todayEpochDay = LocalDate.now(zone).toEpochDay()
                val todayLabel = stringResource(CoreUiR.string.today)
                val yesterdayLabel = stringResource(CoreUiR.string.yesterday)
                LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        state = listState,
                        contentPadding = PaddingValues(top = paddingValues.calculateTopPadding(), bottom = com.bookverse.contacts.ui.components.LocalMainContentBottomPadding.current),
                    ) {
                    groupedOperations.forEach { (epochDay, operations) ->
                        val dayLabel = ContactDisplay.capitalizeFirstLetter(
                            historyDayLabel(
                                epochDay = epochDay,
                                todayEpochDay = todayEpochDay,
                                todayLabel = todayLabel,
                                yesterdayLabel = yesterdayLabel,
                                formatter = dayHeaderFormatter,
                            ),
                        )
                        item { Spacer(modifier = Modifier.height(12.dp)) }
                        item {
                            Text(
                                text = dayLabel,
                                color = secondaryTextColor,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 28.dp, end = 28.dp, bottom = 8.dp)
                                    .semantics { heading() },
                            )
                        }
                        itemsIndexed(operations, key = { _, op -> op.historyKey }) { index, op ->
                            val isSelected = selectedOperations.contains(op.historyKey)
                            val isFirst = index == 0
                            val isLast = index == operations.lastIndex
                            val shape = RoundedCornerShape(
                                topStart = if (isFirst) 24.dp else 0.dp,
                                topEnd = if (isFirst) 24.dp else 0.dp,
                                bottomStart = if (isLast) 24.dp else 0.dp,
                                bottomEnd = if (isLast) 24.dp else 0.dp
                            )
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp),
                                shape = shape,
                                color = MaterialTheme.colorScheme.surface
                            ) {
                                Column {
                                    if (!isFirst) {
                                        HorizontalDivider(
                                            modifier = Modifier.padding(start = 76.dp, end = 16.dp),
                                            thickness = 0.5.dp,
                                            color = MaterialTheme.colorScheme.outlineVariant,
                                        )
                                    }
                                    RecentOperationItem(
                                        operation = op,
                                        textColor = textColor,
                                        isSelected = isSelected,
                                        accentColor = accentColor,
                                        onOperationClick = {
                                            if (selectedOperations.isNotEmpty()) {
                                                callHistory.toggleRecentOperationSelection(op)
                                            } else {
                                                selectedContactId = op.contact.id
                                                selectedPhoneNumber =
                                                    op.contact.phones.firstOrNull()?.number ?: ""
                                                selectedEpochDay = epochDay
                                                showBottomSheet = true
                                            }
                                        },
                                        onLongPress = {
                                            callHistory.toggleRecentOperationSelection(op)
                                        },
                                        callHistory = callHistory,
                                        secondaryTextColor = secondaryTextColor,
                                        phoneActions = phoneActions,
                                    )
                                }
                            }
                        }
                    }
                    if (isLoadingMoreCallLogs || hasMoreCallLogs) {
                        item("history_load_more_indicator") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 16.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isLoadingMoreCallLogs) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(20.dp),
                                            color = accentColor,
                                            strokeWidth = 2.dp
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Text(
                                            text = stringResource(R.string.history_loading_more),
                                            color = secondaryTextColor,
                                            fontSize = 12.sp
                                        )
                                    }
                                } else if (hasMoreCallLogs && !isLimitedMode) {
                                    Text(
                                        text = stringResource(R.string.history_load_more_hint),
                                        color = secondaryTextColor,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }
                    }
                }
                if (groupedOperations.size >= 10) {
                    FastScroller(
                        listState = listState,
                        sections = dateSections,
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .padding(end = 8.dp),
                        accentColor = accentColor,
                        isDate = true
                    )
                }

            }
        }
    }
    if (showBottomSheet) {
        val contact = contactOperations.firstOrNull()?.contact
        val primaryNumber = contact?.phones?.firstOrNull()?.number
        ButtonSheetScaffold(
            title = contact?.name.orEmpty(),
            subtitle = primaryNumber?.takeIf { it != contact?.name },
            onDismiss = { showBottomSheet = false },
        ) {
            if (contact != null) {
                val normalizedNumbers =
                    contact.phones.mapNotNull {
                        normalizeRecentPhoneNumber(it.number)
                    }.toSet()
                val blockKey = contact.id.takeIf { it.isNotBlank() }
                    ?: normalizedNumbers.firstOrNull()?.let {
                        recentDigitsOnly(it) ?: it
                    }
                val overrideState = blockKey?.let { optimisticBlockStates[it] }
                val contactFromState = if (contact.id.isNotBlank()) {
                    contacts.find { it.id == contact.id }
                } else {
                    null
                }
                val contactBlockedFromData =
                    (contactFromState?.isBlocked ?: contact.isBlocked) ||
                        (normalizedNumbers.isNotEmpty() && blockedNumbers.any { info ->
                            val candidate = info.normalizedNumber ?: info.displayNumber
                            normalizedNumbers.any { num ->
                                recentNumbersMatch(
                                    num,
                                    candidate,
                                )
                            }
                        })
                val contactIsBlocked = overrideState ?: contactBlockedFromData

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (onContactClick != null && contact.id.isNotEmpty()) {
                        HistoryDetailAction(
                            icon = Icons.Default.Person,
                            label = stringResource(R.string.history_open_contact),
                            onClick = {
                                onContactClick(contact)
                                showBottomSheet = false
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    HistoryDetailAction(
                        icon = Icons.Default.Whatsapp,
                        label = stringResource(CoreUiR.string.whatsapp_action),
                        onClick = {
                            if (!contact.phones.getOrNull(1)?.number.isNullOrBlank()) {
                                phoneAction = { phoneNumber ->
                                    callHistory.addRecentOperation(
                                        contact = contact,
                                        type = RecentType.WHATSAPP_OPEN,
                                        target = phoneNumber,
                                    )
                                    phoneActions.openWhatsApp(context, phoneNumber)
                                }
                                recentContact = contact
                                showPhoneSelectionDialog = true
                            } else {
                                callHistory.addRecentOperation(
                                    contact = contact,
                                    type = RecentType.WHATSAPP_OPEN,
                                    target = contact.phones.first().number,
                                )
                                phoneActions.openWhatsApp(
                                    context,
                                    contact.phones.first().number,
                                )
                            }
                        },
                        modifier = Modifier.weight(1f),
                    )
                    HistoryDetailAction(
                        icon = Icons.Default.Block,
                        label = if (contactIsBlocked) {
                            stringResource(CoreUiR.string.contact_unblock_action)
                        } else {
                            stringResource(CoreUiR.string.contact_block_action)
                        },
                        onClick = {
                            if (contactIsBlocked) {
                                blockKey?.let { optimisticBlockStates[it] = false }
                                if (contact.id.isNotBlank()) {
                                    callHistory.unblockContact(contact)
                                } else {
                                    val normalized =
                                        normalizeRecentPhoneNumber(primaryNumber)
                                    if (normalized != null) {
                                        callHistory.unblockNumber(normalized)
                                    } else {
                                        snackbar.show(
                                            message = resources.getString(CoreUiR.string.contact_block_no_numbers),
                                            type = SnackbarType.Warning,
                                        )
                                    }
                                }
                            } else {
                                blockKey?.let { optimisticBlockStates[it] = true }
                                callHistory.blockContact(contact)
                            }
                            showBottomSheet = false
                        },
                        modifier = Modifier.weight(1f),
                        destructive = !contactIsBlocked,
                    )
                    HistoryDetailAction(
                        icon = Icons.Default.Delete,
                        label = stringResource(CoreUiR.string.delete),
                        onClick = {
                            contactToDeleteRecents = contact
                            showDeleteContactRecentsConfirm = true
                        },
                        modifier = Modifier.weight(1f),
                        destructive = true,
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
            }
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false),
            ) {
                items(contactOperations, key = { it.historyKey }) { op ->
                    HistoryItem(
                        operation = op,
                        textColor = textColor,
                        secondaryTextColor = secondaryTextColor,
                        onEditBeforeDial = {
                            onDialerPhoneNumberChange(it)
                            onOpenSecondary(SecondaryScreen.DIALER)
                            showBottomSheet = false
                        },
                    )
                }
            }
        }
    }
    if (showPhoneSelectionDialog) {
        val phoneOptions = listOf(
            "#1: ${recentContact!!.phones.getOrNull(0)?.number ?: ""}",
            "#2: ${recentContact!!.phones.getOrNull(1)?.number ?: ""}"
        )
        OptionsDialog(
            title = stringResource(CoreUiR.string.select_phone_number),
            options = phoneOptions,
            onOptionSelected = { index: Int ->
                when (index) {
                    0 -> phoneAction(recentContact!!.phones.getOrNull(0)?.number ?: "")
                    1 -> phoneAction(recentContact!!.phones.getOrNull(1)?.number ?: "")
                }
                showPhoneSelectionDialog = false
            },
            onDismiss = { showPhoneSelectionDialog = false },
        )
    }
    if (showTypeCountsSheet) {
        val recentsToCount = if (selectedFilter != null) filteredRecents else allRecents
        val typeCounts = filterOptions.map { (type, icon, label) ->
            HistoryTypeCount(
                icon = icon,
                label = label,
                count = recentsToCount.count { it.type == type },
            )
        }
        HistoryTypeCountsSheet(
            typeCounts = typeCounts,
            accentColor = accentColor,
            onDismiss = { showTypeCountsSheet = false },
        )
    }
}

@Composable
private fun HistoryDetailAction(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    destructive: Boolean = false,
) {
    val contentColor = if (destructive) {
        MaterialTheme.colorScheme.error
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    Surface(
        onClick = onClick,
        modifier = modifier
            .fillMaxHeight()
            .heightIn(min = 72.dp),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        contentColor = contentColor,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 6.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(24.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
