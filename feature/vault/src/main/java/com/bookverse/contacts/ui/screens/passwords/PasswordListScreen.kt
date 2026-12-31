package com.bookverse.contacts.ui.screens.passwords

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.CopyAll
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Password
import androidx.compose.material.icons.filled.RestorePage
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bookverse.contacts.data.model.PasswordsViewMode
import com.bookverse.contacts.data.password.sortCredentials
import com.bookverse.contacts.core.ui.R as CoreUiR
import com.bookverse.contacts.data.password.PASSWORD_FOLDER_FILTER_ALL
import com.bookverse.contacts.data.password.PasswordCredential
import com.bookverse.contacts.data.password.PasswordFolder
import com.bookverse.contacts.data.password.VaultHealth
import com.bookverse.contacts.domain.passwords.CredentialMatchPolicy
import com.bookverse.contacts.domain.passwords.Totp
import com.bookverse.contacts.feature.vault.R
import com.bookverse.contacts.settings.ListDensity
import com.bookverse.contacts.settings.LocaleController
import com.bookverse.contacts.ui.components.AppButton
import com.bookverse.contacts.ui.components.AppButtonVariant
import com.bookverse.contacts.ui.components.AppScreenScaffold as Scaffold
import com.bookverse.contacts.ui.components.AppSnackbarHost
import com.bookverse.contacts.ui.components.AppSnackbarState
import com.bookverse.contacts.ui.components.ConfirmDialog
import com.bookverse.contacts.ui.components.EmptyState
import com.bookverse.contacts.ui.components.FloatingOptionItem
import com.bookverse.contacts.ui.components.FloatingOptions
import com.bookverse.contacts.ui.components.OptionsDialog
import com.bookverse.contacts.ui.components.OptionsDialogItem
import com.bookverse.contacts.ui.components.PassphraseDialog
import com.bookverse.contacts.ui.components.SecondaryTopBar
import com.bookverse.contacts.ui.components.SnackbarType
import com.bookverse.contacts.ui.components.TopBarSearchField
import com.bookverse.contacts.ui.components.floatingOptionsBlur
import com.bookverse.contacts.ui.components.folders.FolderEmptyState
import com.bookverse.contacts.ui.components.folders.FolderFilterRow
import com.bookverse.contacts.ui.components.folders.FolderUiModel
import com.bookverse.contacts.ui.components.formatEpochMillis
import com.bookverse.contacts.ui.components.rememberAppSnackbarState
import com.bookverse.contacts.ui.components.rememberFloatingOptionsState
import com.bookverse.contacts.ui.components.rememberLocalizedDateTimeFormatter
import com.bookverse.contacts.ui.components.timestampFooterLines
import com.bookverse.contacts.ui.components.withoutTop
import com.bookverse.contacts.ui.feedback.UiMessageEffect
import com.bookverse.contacts.ui.screens.settings.SettingsSelectionSheet
import com.bookverse.contacts.ui.theme.AppChrome
import com.bookverse.contacts.ui.utils.rememberHapticFeedback
import com.bookverse.contacts.ui.viewmodel.AppSettingsViewModel
import com.bookverse.contacts.ui.viewmodel.PasswordOp
import com.bookverse.contacts.ui.viewmodel.PasswordsViewModel
import com.bookverse.contacts.utils.ClipboardUtils
import com.bookverse.contacts.utils.PasswordJsonUtils
import com.bookverse.contacts.utils.shortDateLabel
import com.composables.icons.lucide.KeyRound
import com.composables.icons.lucide.Lucide
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PasswordListScreen(
    onBackClick: () -> Unit,
    onEdit: (PasswordCredential) -> Unit,
    onCreateNew: () -> Unit,
    onManageFolders: () -> Unit,
    onNavigateToRecycleBin: () -> Unit,
    passwordsViewModel: PasswordsViewModel,
    appSettingsViewModel: AppSettingsViewModel,
    backupActions: PasswordBackupActions,
) {
    val storedCredentials by passwordsViewModel.credentials.collectAsStateWithLifecycle()
    val loadFailed by passwordsViewModel.loadFailed.collectAsStateWithLifecycle()
    val vaultHealth by passwordsViewModel.vaultHealth.collectAsStateWithLifecycle()
    val folders by passwordsViewModel.folders.collectAsStateWithLifecycle()
    val reusedIds by passwordsViewModel.reusedPasswordIds.collectAsStateWithLifecycle()
    val accentColor = MaterialTheme.colorScheme.primary
    val accentBarStyle by appSettingsViewModel.accentBarStyle.collectAsStateWithLifecycle()
    val listDensity by appSettingsViewModel.listDensity.collectAsStateWithLifecycle()
    val folderOrder by appSettingsViewModel.passwordFoldersOrder.collectAsStateWithLifecycle()
    val viewMode by appSettingsViewModel.passwordsViewMode.collectAsStateWithLifecycle()
    val sortOrder by appSettingsViewModel.passwordsSortOrder.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val resources = LocalResources.current
    val backgroundColor = MaterialTheme.colorScheme.background
    val search by passwordsViewModel.search.collectAsStateWithLifecycle()
    val op by passwordsViewModel.operation.collectAsStateWithLifecycle()
    var searchActive by remember { mutableStateOf(false) }
    var showOptionsDialog by remember { mutableStateOf(false) }
    var credentialToMove by remember { mutableStateOf<PasswordCredential?>(null) }
    var quickAddFolder by remember { mutableStateOf<PasswordFolder?>(null) }
    var selectedFolderId by rememberSaveable {
        mutableLongStateOf(passwordsViewModel.lastOpenedFolderId)
    }
    val revealMap = remember { mutableStateMapOf<Long, Boolean>() }
    val expandedMap = remember { mutableStateMapOf<Long, Boolean>() }
    var showViewSortSheet by remember { mutableStateOf(false) }
    val sortLocale = LocaleController.effectiveLocale(context)
    val credentials = remember(storedCredentials, sortOrder, sortLocale) {
        sortCredentials(storedCredentials, sortOrder, sortLocale)
    }
    val isGrid = viewMode == PasswordsViewMode.GRID
    val snackHost = rememberAppSnackbarState()
    val focusRequester = remember { FocusRequester() }
    var showStrengthSheet by remember { mutableStateOf(false) }
    var showExportWarning by rememberSaveable { mutableStateOf(false) }
    var showExportChoice by rememberSaveable { mutableStateOf(false) }
    var showImportIntro by rememberSaveable { mutableStateOf(false) }
    val userCopiedStr = stringResource(R.string.user_copied)
    val passCopyStr = stringResource(R.string.password_copy_text)
    val totpCopiedStr = stringResource(R.string.password_totp_copied)
    val openWebsiteErrorStr = stringResource(R.string.password_open_website_error)
    val shareErrorStr = stringResource(R.string.passwords_json_saved_error)
    var showAutofillInfo by remember { mutableStateOf(false) }
    val passwordCreatedSuccess = stringResource(R.string.password_created_success)
    val passwordUpdatedSuccess = stringResource(R.string.password_updated_success)
    val vaultWriteFailed = stringResource(R.string.vault_write_failed)
    val unreadableRemoved = stringResource(R.string.vault_unreadable_removed)
    var showRemoveUnreadable by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(searchActive) { if (searchActive) focusRequester.requestFocus() }

    LaunchedEffect(op) {
        when (op) {
            PasswordOp.CREATED -> snackHost.show(passwordCreatedSuccess, SnackbarType.Success)
            PasswordOp.UPDATED -> snackHost.show(passwordUpdatedSuccess, SnackbarType.Success)
            PasswordOp.UNREADABLE_REMOVED -> snackHost.show(unreadableRemoved, SnackbarType.Success)
            PasswordOp.FAILED -> snackHost.show(vaultWriteFailed, SnackbarType.Error)
            null -> Unit
        }
        if (op != null) passwordsViewModel.clearOperation()
    }

    UiMessageEffect(backupActions.messages, snackHost)

    val scope = rememberCoroutineScope()
    val shareCredentialLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { PasswordJsonUtils.onShareFinished(context) }
    val floatingOptionsState = rememberFloatingOptionsState()
    val orderedFolders = remember(folders, folderOrder) {
        if (folderOrder.isEmpty()) folders else folders.sortedBy { folder ->
            folderOrder.indexOf(folder.id).takeIf { it >= 0 } ?: Int.MAX_VALUE
        }
    }
    val folderPageIds = remember(orderedFolders) {
        orderedFolders.map { it.id } + PASSWORD_FOLDER_FILTER_ALL
    }
    val initialPage = folderPageIds.indexOf(selectedFolderId).takeIf { it >= 0 }
        ?: folderPageIds.lastIndex
    val pagerState = rememberPagerState(initialPage = initialPage) { folderPageIds.size }
    val focusedFolderId by remember(folderPageIds) {
        derivedStateOf {
            val page = (pagerState.currentPage + pagerState.currentPageOffsetFraction + 0.5f)
                .toInt()
                .coerceIn(folderPageIds.indices)
            folderPageIds[page]
        }
    }
    val folderListStates = remember { mutableMapOf<Long, LazyListState>() }
    val folderGridStates = remember { mutableMapOf<Long, LazyGridState>() }
    val scrollRegistry = com.bookverse.contacts.ui.components.LocalAppBarStateRegistry.current
    val scrollRoute = com.bookverse.contacts.ui.components.LocalAppBarRoute.current
    val listState = remember(selectedFolderId) {
        folderListStates.getOrPut(selectedFolderId) { scrollRegistry?.listFor("$scrollRoute/folder/$selectedFolderId") ?: LazyListState() }
    }
    var pagerReady by remember { mutableStateOf(false) }
    LaunchedEffect(selectedFolderId) {
        passwordsViewModel.setLastOpenedFolder(selectedFolderId)
    }
    LaunchedEffect(folders, selectedFolderId) {
        if (selectedFolderId != PASSWORD_FOLDER_FILTER_ALL && folders.none { it.id == selectedFolderId }) {
            selectedFolderId = PASSWORD_FOLDER_FILTER_ALL
        }
    }
    LaunchedEffect(folderPageIds, selectedFolderId) {
        val target = folderPageIds.indexOf(selectedFolderId).takeIf { it >= 0 }
            ?: folderPageIds.lastIndex
        pagerReady = false
        if (pagerState.currentPage != target) pagerState.animateScrollToPage(target)
        pagerReady = true
    }
    LaunchedEffect(pagerState.currentPage, pagerState.isScrollInProgress, folderPageIds, pagerReady) {
        if (!pagerReady || pagerState.isScrollInProgress) return@LaunchedEffect
        folderPageIds.getOrNull(pagerState.currentPage)?.let { folderId ->
            if (folderId != selectedFolderId) selectedFolderId = folderId
        }
    }
    val scrollBehavior = com.bookverse.contacts.ui.components.rememberAppBarScrollBehavior { !searchActive }
    val blurRadius = floatingOptionsBlur(floatingOptionsState)
    val gridState = remember(selectedFolderId) {
        folderGridStates.getOrPut(selectedFolderId) { LazyGridState() }
    }
    val hideOnScroll by remember(listState, gridState, isGrid) {
        derivedStateOf {
            if (isGrid) {
                gridState.isScrollInProgress && gridState.firstVisibleItemScrollOffset > 0
            } else {
                listState.isScrollInProgress && listState.firstVisibleItemScrollOffset > 0
            }
        }
    }
    val fabOffset by animateDpAsState(
        targetValue = if (hideOnScroll) 88.dp else 0.dp,
        label = "fabOffset"
    )
    val shouldShowFab = !searchActive
    val currentCount = credentials.count { credential ->
        if (selectedFolderId == PASSWORD_FOLDER_FILTER_ALL) credential.folderId == null
        else credential.folderId == selectedFolderId
    }
    val currentCredentials = remember(credentials, selectedFolderId) {
        credentials.filter { credential ->
            if (selectedFolderId == PASSWORD_FOLDER_FILTER_ALL) credential.folderId == null
            else credential.folderId == selectedFolderId
        }
    }

    val focusManager = LocalFocusManager.current

    BackHandler(enabled = searchActive) {
        searchActive = false
        passwordsViewModel.setSearch("")
        focusManager.clearFocus(force = true)
    }

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            SecondaryTopBar(
                expandable = true,
                title = stringResource(CoreUiR.string.passwords_title),
                count = currentCount,
                onBackClick = onBackClick,
                onCountClick = { showStrengthSheet = true },
                searchAction = if (credentials.isNotEmpty()) com.bookverse.contacts.ui.components.AppBarSearchAction(
                    stringResource(CoreUiR.string.search_password), { searchActive = true },
                ) else null,
                actions = {
                    IconAction(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = stringResource(CoreUiR.string.more_options),
                        onClick = { showOptionsDialog = true },
                        feedback = true,
                    )
                },
                scrollBehavior = scrollBehavior,
                titleContent = if (searchActive) {
                    {
                        TopBarSearchField(
                            value = search,
                            onValueChange = { passwordsViewModel.setSearch(it) },
                            placeholder = stringResource(CoreUiR.string.search_password),
                            focusRequester = focusRequester,
                            onClose = {
                                passwordsViewModel.setSearch("")
                                focusManager.clearFocus(force = true)
                                searchActive = false
                            },
                            leadingContentDescription = stringResource(R.string.passwords_search_open),
                            clearContentDescription = stringResource(CoreUiR.string.clear),
                        )
                    }
                } else null
            )
        },
        topBarFooter = {
            Column(Modifier.fillMaxWidth().blur(blurRadius)) {
                if (loadFailed) {
                    Text(stringResource(CoreUiR.string.vault_load_failed), color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(16.dp))
                    AppButton(
                        text = stringResource(CoreUiR.string.social_preview_retry),
                        onClick = passwordsViewModel::unlock,
                        variant = AppButtonVariant.Text,
                    )
                }
                if (!loadFailed && vaultHealth.needsAttention) {
                    VaultUnreadableBanner(
                        health = vaultHealth,
                        onRemove = { showRemoveUnreadable = true },
                        onRetry = passwordsViewModel::retryLoad,
                    )
                }
                if (folders.isNotEmpty()) {
                    FolderFilterRow(
                        folders = orderedFolders.map { it.toUiModel() },
                        selectedFolderId = focusedFolderId,
                        unfiledId = PASSWORD_FOLDER_FILTER_ALL,
                        unfiledLabel = stringResource(R.string.password_folders_filter_all),
                        onFolderSelected = { selectedFolderId = it },
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    )
                }
            }
        },
        contentOverlay = { padding ->
            val floatingActions = listOf(
                FloatingOptionItem(
                    label = stringResource(R.string.passwords_import_action),
                    icon = Icons.Default.RestorePage
                ) {
                    showImportIntro = true
                },
                FloatingOptionItem(
                    label = stringResource(CoreUiR.string.action_export_short),
                    icon = Icons.Default.Backup
                ) {
                    showExportChoice = true
                },
                FloatingOptionItem(
                    label = stringResource(CoreUiR.string.action_create_short),
                    icon = Icons.Default.Add
                ) {
                    onCreateNew()
                }
            )
            FloatingOptions(
                buttonDescription = stringResource(R.string.password_new),
                state = floatingOptionsState,
                actions = floatingActions,
                accentColor = accentColor,
                accentBarStyle = accentBarStyle,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                isVisible = shouldShowFab,
                hideOffset = fabOffset,
                iconAdd = Lucide.KeyRound
            )
        },
        snackbarHost = { AppSnackbarHost(snackHost.hostState) }
    ) { pv ->
        val modern = accentBarStyle == com.bookverse.contacts.ui.theme.AccentBarStyle.MODERN
        val contentTopPadding = if (modern) pv.calculateTopPadding() else 0.dp
        Box(
            modifier = Modifier.fillMaxSize()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(if (modern) pv.withoutTop() else pv)
                    .blur(blurRadius)
            ) {
                if (!loadFailed) HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize(),
                    userScrollEnabled = folders.isNotEmpty(),
                ) { page ->
                    val pageFolderId = folderPageIds[page]
                    val pageCredentials = remember(credentials, pageFolderId) {
                        credentials.filter { credential ->
                            if (pageFolderId == PASSWORD_FOLDER_FILTER_ALL) credential.folderId == null
                            else credential.folderId == pageFolderId
                        }
                    }
                    val selectedFolder = folders.firstOrNull { it.id == pageFolderId }
                    val pageListState = remember(pageFolderId) {
                        folderListStates.getOrPut(pageFolderId) { scrollRegistry?.listFor("$scrollRoute/folder/$pageFolderId") ?: LazyListState() }
                    }
                    Box(Modifier.fillMaxSize().padding(top = if (pageCredentials.isEmpty()) contentTopPadding else 0.dp)) {
                    when {
                        credentials.isEmpty() && !searchActive -> PasswordGlobalEmptyState()
                        pageCredentials.isEmpty() && searchActive -> PasswordNoResultsState()
                        pageCredentials.isEmpty() && selectedFolder != null -> FolderEmptyState(
                            icon = Icons.Default.VpnKey,
                            title = stringResource(R.string.password_folder_empty_title, selectedFolder.name),
                            description = stringResource(R.string.password_folder_empty_description),
                            primaryActionLabel = stringResource(R.string.password_folder_empty_add_button),
                            onPrimaryAction = { quickAddFolder = selectedFolder },
                            primaryActionEnabled = credentials.any { it.folderId != selectedFolder.id },
                            secondaryActionLabel = stringResource(R.string.password_folder_empty_view_all),
                            onSecondaryAction = { selectedFolderId = PASSWORD_FOLDER_FILTER_ALL },
                            hint = if (credentials.none { it.folderId != selectedFolder.id }) {
                                stringResource(R.string.password_folder_empty_hint)
                            } else null,
                        )
                        else -> {
                            val cardContent: @Composable (PasswordCredential) -> Unit = { cred ->
                                val revealed = revealMap[cred.id] ?: false
                                val expanded = !isGrid && (expandedMap[cred.id] ?: false)
                                PasswordCard(
                                    credential = cred,
                                    expanded = expanded,
                                    onExpandedChange = { expandedMap[cred.id] = it },
                                    compact = isGrid,
                                    passwordsViewModel = passwordsViewModel,
                                    listDensity = listDensity,
                                    revealed = revealed,
                                    reused = cred.id in reusedIds,
                                    onCopyTotp = { code ->
                                        com.bookverse.contacts.security.SensitiveClipboard.copy(context, code)
                                        snackHost.show(totpCopiedStr, SnackbarType.Success)
                                    },
                                    onOpenWebsite = { website ->
                                        val result = com.bookverse.contacts.utils.ExternalUriLauncher.open(context, website)
                                        if (result != com.bookverse.contacts.utils.ExternalUriLauncher.Result.OPENED) {
                                            snackHost.show(openWebsiteErrorStr, SnackbarType.Error)
                                        }
                                    },
                                    onToggleReveal = { revealMap[cred.id] = !revealed },
                                    onCopyUser = {
                                        ClipboardUtils.copyToClipboard(context, cred.username, false)
                                        snackHost.show(userCopiedStr, SnackbarType.Success)
                                    },
                                    onCopyPass = {
                                        com.bookverse.contacts.security.SensitiveClipboard.copy(context, cred.password)
                                        snackHost.show(passCopyStr, SnackbarType.Success)
                                    },
                                    onShare = {
                                        scope.launch {
                                            if (!PasswordJsonUtils.sharePasswordCredential(context, cred, shareCredentialLauncher)) {
                                                snackHost.show(shareErrorStr, SnackbarType.Error)
                                            }
                                        }
                                    },
                                    onEdit = { credential ->
                                        passwordsViewModel.setSearch("")
                                        onEdit(credential)
                                    },
                                    onMoveToFolder = if (folders.isNotEmpty()) {
                                        { credentialToMove = cred }
                                    } else null,
                                    snackHost = snackHost,
                                )
                            }
                            val listPadding = PaddingValues(start = 16.dp, end = 16.dp, top = contentTopPadding + 8.dp)
                            if (isGrid) {
                                LazyVerticalGrid(
                                    columns = GridCells.Fixed(PASSWORD_GRID_COLUMNS),
                                    state = remember(pageFolderId) {
                                        folderGridStates.getOrPut(pageFolderId) { LazyGridState() }
                                    },
                                    modifier = Modifier.fillMaxSize().background(backgroundColor).testTag(PASSWORD_GRID_TAG),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    contentPadding = listPadding,
                                ) {
                                    items(pageCredentials, key = { it.id }) { cred -> cardContent(cred) }
                                }
                            } else {
                                LazyColumn(
                                    state = pageListState,
                                    modifier = Modifier.fillMaxSize().background(backgroundColor),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    contentPadding = listPadding,
                                ) {
                                    items(pageCredentials, key = { it.id }) { cred -> cardContent(cred) }
                                }
                            }
                        }
                    }
                    }
                }
            }

        }
    }

    if (showViewSortSheet) {
        PasswordsViewSortSheet(
            viewMode = viewMode,
            sortOrder = sortOrder,
            onViewModeChange = { appSettingsViewModel.setPasswordsViewMode(context, it) },
            onSortOrderChange = { appSettingsViewModel.setPasswordsSortOrder(context, it) },
            onDismiss = { showViewSortSheet = false },
        )
    }

    if (showStrengthSheet) {
        PasswordStrengthCountsSheet(
            passwords = currentCredentials.map { it.password },
            reusedCount = currentCredentials.count { it.id in reusedIds },
            accentColor = accentColor,
            onDismiss = { showStrengthSheet = false },
        )
    }

    if (showExportChoice) {
        OptionsDialog(
            title = stringResource(R.string.passwords_export_choice_title),
            options = listOf(
                OptionsDialogItem(
                    label = stringResource(R.string.passwords_export_encrypted),
                    icon = Icons.Default.Lock,
                    description = stringResource(R.string.passwords_export_encrypted_description),
                    onClick = {
                        showExportChoice = false
                        backupActions.exportEncrypted()
                    },
                ),
                OptionsDialogItem(
                    label = stringResource(R.string.passwords_export_plain),
                    icon = Icons.Default.Backup,
                    description = stringResource(R.string.passwords_export_plain_description),
                    onClick = {
                        showExportChoice = false
                        showExportWarning = true
                    },
                ),
            ),
            onDismiss = { showExportChoice = false },
        )
    }

    if (backupActions.exportNeedsPassphrase) {
        PassphraseDialog(
            title = stringResource(R.string.passwords_export_passphrase_title),
            message = stringResource(R.string.passwords_export_passphrase_message),
            confirm = true,
            onDismiss = backupActions.cancelExport,
            onSubmit = backupActions.submitExportPassphrase,
        )
    }

    if (backupActions.importNeedsPassphrase) {
        PassphraseDialog(
            title = stringResource(R.string.passwords_import_passphrase_title),
            message = stringResource(R.string.passwords_import_passphrase_message),
            confirm = false,
            onDismiss = backupActions.cancelImport,
            onSubmit = backupActions.submitImportPassphrase,
        )
    }

    if (showImportIntro) {
        ConfirmDialog(
            onDismiss = { showImportIntro = false },
            onConfirm = {
                showImportIntro = false
                backupActions.importBackup()
            },
            title = stringResource(R.string.passwords_import_intro_title),
            message = stringResource(R.string.passwords_import_intro_message),
            confirmButtonLabel = stringResource(R.string.passwords_import_choose_file),
            isDestructive = false,
        )
    }

    backupActions.importPreview?.let { preview ->
        PasswordImportPreviewSheet(
            preview = preview,
            onConfirm = backupActions.confirmImport,
            onDismiss = backupActions.cancelImport,
        )
    }

    backupActions.importProblem?.let { problem ->
        PasswordFileProblemDialog(problem = problem, onDismiss = backupActions.dismissImportNotice)
    }

    backupActions.importDone?.let { result ->
        PasswordImportDoneDialog(result = result, onDismiss = backupActions.dismissImportNotice)
    }

    if (showExportWarning) {
        ConfirmDialog(
            onDismiss = { showExportWarning = false },
            onConfirm = { backupActions.exportBackup() },
            title = stringResource(R.string.passwords_export_unencrypted_title),
            message = stringResource(R.string.passwords_export_unencrypted_message),
            confirmButtonLabel = stringResource(R.string.passwords_export_unencrypted_confirm),
            isDestructive = false,
        )
    }

    if (showRemoveUnreadable && vaultHealth.needsAttention) {
        ConfirmDialog(
            onDismiss = { showRemoveUnreadable = false },
            onConfirm = {
                showRemoveUnreadable = false
                passwordsViewModel.removeUnreadableEntries()
            },
            title = stringResource(R.string.vault_unreadable_remove_title),
            message = stringResource(
                if (vaultHealth.keyUnavailable) {
                    R.string.vault_key_reset_message
                } else {
                    R.string.vault_unreadable_remove_message
                },
            ),
            confirmButtonLabel = stringResource(R.string.vault_unreadable_remove_action),
        )
    }

    if (showOptionsDialog) {
        OptionsDialog(
            title = stringResource(CoreUiR.string.more_options),
            options = listOfNotNull(
                OptionsDialogItem(
                    label = stringResource(R.string.passwords_view_sort_title),
                    icon = Icons.Default.GridView,
                    onClick = {
                        showOptionsDialog = false
                        showViewSortSheet = true
                    },
                ),
                OptionsDialogItem(
                    label = stringResource(CoreUiR.string.note_folders_title),
                    icon = Icons.Default.Folder,
                    onClick = {
                        showOptionsDialog = false
                        passwordsViewModel.setSearch("")
                        onManageFolders()
                    },
                ),
                OptionsDialogItem(
                    label = stringResource(CoreUiR.string.recycle_bin_item),
                    icon = Icons.Default.Delete,
                    onClick = {
                        showOptionsDialog = false
                        passwordsViewModel.setSearch("")
                        onNavigateToRecycleBin()
                    },
                ),
                OptionsDialogItem(
                    label = stringResource(R.string.autofill_option_title),
                    icon = Icons.Default.Password,
                    onClick = {
                        showOptionsDialog = false
                        showAutofillInfo = true
                    },
                ),
            ),
            onDismiss = { showOptionsDialog = false },
        )
    }

    if (showAutofillInfo) {
        AutofillServiceDialog(onDismiss = { showAutofillInfo = false })
    }

    credentialToMove?.let { credential ->
        val options = listOf(PasswordFolderOption(null, stringResource(R.string.password_move_to_folder_none))) +
            folders.map { PasswordFolderOption(it.id, it.name) }
        SettingsSelectionSheet(
            onDismiss = { credentialToMove = null },
            title = stringResource(R.string.password_move_to_folder),
            options = options,
            selectedOption = options.firstOrNull { it.id == credential.folderId },
            onSelected = { option ->
                passwordsViewModel.moveToFolder(credential.id, option.id)
                snackHost.show(
                    if (option.id == null) resources.getString(R.string.password_move_to_folder_removed)
                    else resources.getString(R.string.password_move_to_folder_success, option.label),
                    SnackbarType.Success,
                )
                credentialToMove = null
            },
            optionKey = { it.id ?: -1L },
            optionLabel = { it.label },
        )
    }

    quickAddFolder?.let { folder ->
        val available = credentials.filter { it.folderId != folder.id }
        SettingsSelectionSheet(
            onDismiss = { quickAddFolder = null },
            title = stringResource(R.string.password_folder_empty_select_title, folder.name),
            options = available,
            selectedOption = null,
            onSelected = { credential ->
                passwordsViewModel.moveToFolder(credential.id, folder.id)
                snackHost.show(
                    resources.getString(R.string.password_move_to_folder_success, folder.name),
                    SnackbarType.Success,
                )
                quickAddFolder = null
            },
            optionKey = { it.id },
            optionLabel = { it.name },
        )
    }
}

private data class PasswordFolderOption(val id: Long?, val label: String)

private fun PasswordFolder.toUiModel() = FolderUiModel(id, name, description, colorHex, createdAt)

@Composable
private fun VaultUnreadableBanner(
    health: VaultHealth,
    onRemove: () -> Unit,
    onRetry: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .clip(MaterialTheme.shapes.large)
            .background(MaterialTheme.colorScheme.errorContainer)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = if (health.keyUnavailable) {
                stringResource(R.string.vault_key_unavailable_message)
            } else {
                pluralStringResource(
                    R.plurals.vault_unreadable_entries,
                    health.unreadableCount,
                    health.unreadableCount,
                )
            },
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onErrorContainer,
        )
        Text(
            text = stringResource(
                if (health.keyUnavailable) {
                    R.string.vault_key_unavailable_restore_hint
                } else {
                    R.string.vault_unreadable_restore_hint
                },
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onErrorContainer,
        )
        AppButton(
            text = stringResource(R.string.vault_unreadable_remove_action),
            onClick = onRemove,
            modifier = Modifier.fillMaxWidth(),
            variant = AppButtonVariant.Danger,
        )
        if (health.keyUnavailable) {
            AppButton(
                text = stringResource(CoreUiR.string.social_preview_retry),
                onClick = onRetry,
                modifier = Modifier.fillMaxWidth(),
                variant = AppButtonVariant.Secondary,
            )
        }
    }
}

@Composable
private fun PasswordGlobalEmptyState() {
    EmptyState(
        title = stringResource(R.string.passwords_empty),
        icon = Icons.Default.Lock,
        description = stringResource(R.string.passwords_empty_description),
    )
}

@Composable
private fun PasswordNoResultsState() {
    EmptyState(title = stringResource(R.string.password_no_results))
}

@Composable
private fun PasswordCard(
    credential: PasswordCredential,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    compact: Boolean,
    passwordsViewModel: PasswordsViewModel,
    listDensity: ListDensity = ListDensity.NORMAL,
    revealed: Boolean,
    reused: Boolean,
    onCopyTotp: (String) -> Unit,
    onOpenWebsite: (String) -> Unit,
    onToggleReveal: () -> Unit,
    onCopyUser: () -> Unit,
    onCopyPass: () -> Unit,
    onShare: () -> Unit,
    onEdit: (PasswordCredential) -> Unit,
    onMoveToFolder: (() -> Unit)?,
    snackHost: AppSnackbarState,
) {
    var showDeleteDialog by remember { mutableStateOf(false) }
    var copied by remember { mutableStateOf(false) }
    var showOptionsSheet by remember { mutableStateOf(false) }
    val performHaptic = rememberHapticFeedback(HapticFeedbackType.Confirm)
    val pass = credential.password
    val strength = remember(pass) { PasswordGenerator.strength(pass) }
    val (strengthColor, strengthLabelRes) = remember(strength) {
        passwordStrengthInfo(
            strength
        )
    }
    val accentColor = MaterialTheme.colorScheme.primary
    val strengthLabel = stringResource(strengthLabelRes)
    val totpConfig = remember(credential.totp) { Totp.parse(credential.totp) }
    val website = remember(credential.url) { CredentialMatchPolicy.webUrl(credential.url) }
    val reusedLabel = stringResource(R.string.password_reused_label)
    val locale = LocaleController.effectiveLocale(LocalContext.current)
    val dateTimeFormatter = rememberLocalizedDateTimeFormatter()
    val formattedCreated = remember(dateTimeFormatter, credential.createdAt) {
        dateTimeFormatter.formatEpochMillis(credential.createdAt)
    }
    val formattedUpdated = remember(dateTimeFormatter, credential.updatedAt) {
        dateTimeFormatter.formatEpochMillis(credential.updatedAt)
    }
    val listDateLabel = remember(credential.updatedAt, locale) {
        shortDateLabel(credential.updatedAt, System.currentTimeMillis(), locale)
    }
    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = {
                    if (compact) onEdit(credential) else onExpandedChange(!expanded)
                },
                onLongClick = {
                    performHaptic()
                    showOptionsSheet = true
                }
            ),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(AppChrome.groupCorner)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(listDensity.itemPadding),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val avatar: @Composable () -> Unit = {
                Box(
                    modifier = Modifier
                        .size(listDensity.avatarSize)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.VpnKey,
                        contentDescription = stringResource(
                            R.string.password_item_icon_description,
                            credential.name
                        ),
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            val titleBlock: @Composable (Modifier) -> Unit = { titleModifier ->
                Column(modifier = titleModifier) {
                    Text(
                        text = credential.name,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = listDateLabel,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                        Text(
                            text = strengthLabel,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = strengthColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (reused) {
                            Text(
                                text = reusedLabel,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.error,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
            val actions: @Composable () -> Unit = {
                IconButton(onClick = {
                    onCopyPass()
                    copied = true
                }, modifier = Modifier.size(AppChrome.touchTarget)) {
                    Icon(
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        imageVector = if (copied) Icons.Default.Check else Icons.Default.ContentCopy,
                        contentDescription = if (copied) {
                            stringResource(R.string.password_copied)
                        } else {
                            stringResource(R.string.password_copy_action)
                        },
                        modifier = Modifier.size(24.dp)
                    )
                    if (copied) {
                        LaunchedEffect(Unit) {
                            delay(1000.milliseconds)
                            copied = false
                        }
                    }
                }
                Box(contentAlignment = Alignment.TopEnd) {
                    IconButton(onClick = {
                        performHaptic()
                        showOptionsSheet = true
                    }, modifier = Modifier.size(AppChrome.touchTarget)) {
                        Icon(
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = stringResource(CoreUiR.string.more_options),
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }
            if (compact) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    avatar()
                    Spacer(modifier = Modifier.weight(1f))
                    actions()
                }
                titleBlock(Modifier.fillMaxWidth())
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    avatar()
                    Spacer(modifier = Modifier.size(14.dp))
                    titleBlock(Modifier.weight(1f))
                    actions()
                }
            }
            AnimatedVisibility(
                visible = expanded,
                enter = fadeIn(animationSpec = tween(250)),
                exit = fadeOut(animationSpec = tween(250))
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    val user = credential.username
                    val pass = credential.password
                    Text(
                        text = stringResource(
                            R.string.user_home,
                            if (revealed) user else maskPasswordValue(user)
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = stringResource(
                            R.string.password_home,
                            if (revealed) pass else maskPasswordValue(pass)
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!credential.note.isNullOrBlank()) {
                        Text(
                            text = stringResource(
                                R.string.note_home,
                                credential.note
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    val storedUrl = credential.url
                    if (!storedUrl.isNullOrBlank()) {
                        val linkedApp = storedUrl.startsWith(CredentialMatchPolicy.APP_SCHEME)
                        Text(
                            text = if (linkedApp) {
                                stringResource(
                                    R.string.password_linked_app_home,
                                    storedUrl.removePrefix(CredentialMatchPolicy.APP_SCHEME),
                                )
                            } else {
                                stringResource(R.string.password_website_home, storedUrl)
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (website != null) accentColor else Color.Unspecified,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = if (website != null) {
                                Modifier.clickable(
                                    onClickLabel = stringResource(R.string.password_open_website),
                                ) { onOpenWebsite(website) }
                            } else {
                                Modifier
                            },
                        )
                    }
                    if (totpConfig != null) {
                        TotpCodeRow(config = totpConfig, accentColor = accentColor, onCopy = onCopyTotp)
                    }
                }
            }
        }
    }

    if (showOptionsSheet) {
        val options = listOf(
            *if (compact) {
                emptyArray()
            } else {
                arrayOf(
                    OptionsDialogItem(
                        label = if (revealed) stringResource(R.string.toggle_hide)
                        else stringResource(R.string.toggle_reveal),
                        icon = if (revealed) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                        onClick = onToggleReveal,
                    ),
                )
            },
            OptionsDialogItem(
                label = stringResource(CoreUiR.string.share),
                icon = Icons.Default.Share,
                onClick = onShare,
            ),
            OptionsDialogItem(
                label = stringResource(CoreUiR.string.edit),
                icon = Icons.Default.EditNote,
                onClick = { onEdit(credential) },
            ),
            *if (onMoveToFolder != null) {
                arrayOf(
                    OptionsDialogItem(
                        label = stringResource(R.string.password_move_to_folder),
                        icon = Icons.Default.Folder,
                        onClick = onMoveToFolder,
                    ),
                )
            } else {
                emptyArray()
            },
            OptionsDialogItem(
                label = stringResource(R.string.user_copy_text),
                icon = Icons.Default.CopyAll,
                onClick = onCopyUser,
            ),
            *if (totpConfig != null) {
                arrayOf(
                    OptionsDialogItem(
                        label = stringResource(R.string.password_totp_copy),
                        icon = Icons.Default.Timer,
                        onClick = {
                            onCopyTotp(Totp.code(totpConfig, System.currentTimeMillis() / 1_000L))
                        },
                    ),
                )
            } else {
                emptyArray()
            },
            *if (website != null) {
                arrayOf(
                    OptionsDialogItem(
                        label = stringResource(R.string.password_open_website),
                        icon = Icons.Default.Language,
                        onClick = { onOpenWebsite(website) },
                    ),
                )
            } else {
                emptyArray()
            },
            OptionsDialogItem(
                label = stringResource(CoreUiR.string.delete),
                icon = Icons.Default.Delete,
                destructive = true,
                onClick = { showDeleteDialog = true },
            ),
        )
        OptionsDialog(
            title = stringResource(CoreUiR.string.more_options),
            options = options,
            onDismiss = { showOptionsSheet = false },
            footerLines = timestampFooterLines(
                createdLabel = stringResource(CoreUiR.string.created_label),
                createdText = formattedCreated,
                updatedLabel = stringResource(CoreUiR.string.updated_label),
                updatedText = formattedUpdated,
            ),
        )
    }

    if (showDeleteDialog) {
        val passwordDeletedMessage = stringResource(R.string.password_deleted, credential.name)
        ConfirmDialog(
            onConfirm = {
                passwordsViewModel.delete(credential.id)
                showDeleteDialog = false
                snackHost.show(
                    message = passwordDeletedMessage,
                    type = SnackbarType.Success
                )
            },
            onDismiss = { showDeleteDialog = false },
            title = stringResource(R.string.delete_password),
            message = stringResource(R.string.delete_password_confirm, credential.name),
        )
    }
}

private const val PASSWORD_GRID_COLUMNS = 2
internal const val PASSWORD_GRID_TAG = "password_grid"
