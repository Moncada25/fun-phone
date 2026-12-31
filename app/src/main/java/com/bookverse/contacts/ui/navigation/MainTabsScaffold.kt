package com.bookverse.contacts.ui.navigation

import com.bookverse.contacts.ui.viewmodel.ContactImportViewModel
import com.bookverse.contacts.ui.viewmodel.BlockedNumbersViewModel
import com.bookverse.contacts.ui.screens.history.CallHistoryStore
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.bookverse.contacts.ui.layout.ListDetailLayout
import com.bookverse.contacts.ui.layout.WindowWidthClass
import com.bookverse.contacts.ui.layout.currentWindowWidthClass
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bookverse.contacts.data.model.Contact
import com.bookverse.contacts.ui.feedback.LocalUiMessagesActive
import com.bookverse.contacts.ui.screens.contacts.ContactListScreen
import com.bookverse.contacts.ui.screens.contacts.FavoritesScreen
import com.bookverse.contacts.ui.screens.history.HistoryScreen
import com.bookverse.contacts.ui.screens.tools.ToolsScreen
import com.bookverse.contacts.ui.viewmodel.AppSettingsViewModel
import com.bookverse.contacts.ui.viewmodel.ContactsViewModel
import com.bookverse.contacts.ui.viewmodel.NavigationViewModel
import com.bookverse.contacts.utils.PhoneActions
import com.bookverse.contacts.utils.SecondaryScreen

@Composable
fun MainTabsScaffold(
    isMainTab: Boolean,
    pagerState: PagerState,
    backgroundColor: Color,
    navigationViewModel: NavigationViewModel,
    mainTabs: List<NavigationItem>,
    favoritesGridState: LazyGridState,
    contactsListState: LazyListState,
    historyListState: LazyListState,
    extrasListState: LazyListState,
    contactsViewModel: ContactsViewModel,
    historyStore: CallHistoryStore,
    blockedNumbersViewModel: BlockedNumbersViewModel,
    contactImportViewModel: ContactImportViewModel,
    contactTagViewModel: com.bookverse.contacts.ui.viewmodel.ContactTagViewModel,
    appSettingsViewModel: AppSettingsViewModel,
    profileContact: Contact?,
    isLimitedMode: Boolean,
    hasContactsAccess: Boolean,
    onSelectContact: (Contact) -> Unit,
    onOpenFavoritesOrder: () -> Unit,
    onNavigateToProfile: () -> Unit,
    onCreateContact: () -> Unit,
    onDialerPhoneNumberChange: (String) -> Unit,
    onRemindToCallBack: (number: String, name: String) -> Unit,
    onBack: () -> Unit,
    onOpenToolsOptions: () -> Unit,
    floatingActionButton: @Composable () -> Unit = {},
    detailPane: (@Composable () -> Unit)? = null,
    widthClass: WindowWidthClass = currentWindowWidthClass(),
) {
    val tabStateHolder = androidx.compose.runtime.saveable.rememberSaveableStateHolder()
    val navigationLabelMode by appSettingsViewModel.navigationLabelMode.collectAsStateWithLifecycle()
    val dockIconAnimations by appSettingsViewModel.dockIconAnimations.collectAsStateWithLifecycle()
    val dockTapFeedback by appSettingsViewModel.dockTapFeedback.collectAsStateWithLifecycle()
    val indicatorProgress by remember {
        derivedStateOf {
            pagerState.currentPage + pagerState.currentPageOffsetFraction
        }
    }

    val showTwoPanes = widthClass.showsTwoPanes && detailPane != null
    val listWithDetail: @Composable (@Composable () -> Unit) -> Unit = { list ->
        ListDetailLayout(showDetail = showTwoPanes, detail = { detailPane?.invoke() }, list = list)
    }
    AdaptiveTabsFrame(
        widthClass = widthClass,
        showNavigation = isMainTab,
        backgroundColor = backgroundColor,
        rail = { header ->
            MainTabNavigationRail(
                tabs = mainTabs,
                indicatorProgress = indicatorProgress,
                backgroundColor = backgroundColor,
                onTabSelected = { navigationViewModel.navigateTo(it.route) },
                labelMode = navigationLabelMode,
                header = header,
            )
        },
        bottomBar = {
            MainTabNavigationBar(
                tabs = mainTabs,
                indicatorProgress = indicatorProgress,
                backgroundColor = backgroundColor,
                onTabSelected = { navigationViewModel.navigateTo(it.route) },
                labelMode = navigationLabelMode,
                iconAnimations = dockIconAnimations,
                tapFeedback = dockTapFeedback,
            )
        },
        floatingActionButton = floatingActionButton,
    ) { innerPadding ->
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
        ) { page ->
            tabStateHolder.SaveableStateProvider(mainTabs[page].route) {
                androidx.compose.runtime.CompositionLocalProvider(
                    com.bookverse.contacts.ui.components.LocalAppBarRoute provides mainTabs[page].route,
                    LocalUiMessagesActive provides (isMainTab && pagerState.currentPage == page),
                ) { when (page) {
                0 -> FavoritesScreen(
                    contactsViewModel = contactsViewModel,
                    history = historyStore,
                    onContactClick = { onSelectContact(it) },
                    phoneActions = PhoneActions,
                    onOpenFavoritesOrder = onOpenFavoritesOrder,
                    onNavigateToProfile = onNavigateToProfile,
                    appSettingsViewModel = appSettingsViewModel,
                    profileContact = profileContact,
                    gridState = favoritesGridState,
                    isLimitedMode = isLimitedMode && !hasContactsAccess,
                    onReviewPhoneStatus = { navigationViewModel.openSecondary(SecondaryScreen.PHONE_STATUS) },
                    onChooseTools = onOpenToolsOptions,
                )

                1 -> listWithDetail { ContactListScreen(
                    contactsViewModel = contactsViewModel,
                    contactTagViewModel = contactTagViewModel,
                    contactImportViewModel = contactImportViewModel,
                    onContactClick = { onSelectContact(it) },
                    appSettingsViewModel = appSettingsViewModel,
                    listState = contactsListState,
                    isLimitedMode = isLimitedMode && !hasContactsAccess,
                    onCreateContact = { onCreateContact() },
                    onNavigateToSettings = { navigationViewModel.openSecondary(SecondaryScreen.SETTINGS) },
                    onReviewPhoneStatus = { navigationViewModel.openSecondary(SecondaryScreen.PHONE_STATUS) },
                    onChooseTools = onOpenToolsOptions,
                ) }

                2 -> listWithDetail { HistoryScreen(
                    callHistory = contactsViewModel,
                    history = historyStore,
                    blocking = blockedNumbersViewModel,
                    onOpenSecondary = { navigationViewModel.openSecondary(it) },
                    onChooseTools = onOpenToolsOptions,
                    phoneActions = PhoneActions,
                    onDialerPhoneNumberChange = onDialerPhoneNumberChange,
                    onRemindToCallBack = onRemindToCallBack,
                    onContactClick = {
                        if (it.id == profileContact?.id) onNavigateToProfile() else onSelectContact(
                            it
                        )
                    },
                    isLimitedMode = isLimitedMode,
                    listState = historyListState
                ) }

                3 -> ToolsScreen(
                    onBackClick = onBack,
                    onNavigateToSettings = { navigationViewModel.openSecondary(SecondaryScreen.SETTINGS) },
                    onNavigateToGames = { navigationViewModel.openSecondary(SecondaryScreen.GAMES) },
                    onNavigateToNotes = { navigationViewModel.openSecondary(SecondaryScreen.NOTES) },
                    onNavigateToQRScanner = { navigationViewModel.openSecondary(SecondaryScreen.QR_SCANNER) },
                    onNavigateToQRGenerator = { navigationViewModel.openSecondary(SecondaryScreen.QR_GENERATOR) },
                    onNavigateToPublicHolidays = { navigationViewModel.openSecondary(SecondaryScreen.HOLIDAYS) },
                    onNavigateToMenstrualCalendar = {
                        navigationViewModel.openSecondary(
                            SecondaryScreen.MENSTRUAL_CALENDAR
                        )
                    },
                    onNavigateToVoiceRecognition = {
                        navigationViewModel.openSecondary(
                            SecondaryScreen.VOICE_RECOGNITION
                        )
                    },
                    appSettingsViewModel = appSettingsViewModel,
                    onNavigateToPaint = { navigationViewModel.openSecondary(SecondaryScreen.PAINT) },
                    onNavigateToPasswords = { navigationViewModel.openSecondary(SecondaryScreen.PASSWORD_LIST) },
                    onNavigateToExpenseManager = { navigationViewModel.openSecondary(SecondaryScreen.EXPENSES) },
                    onOpenOptions = onOpenToolsOptions,
                    onNavigateToPomodoro = { navigationViewModel.openSecondary(SecondaryScreen.POMODORO) },
                    listState = extrasListState
                )
            } } }
        }
    }
}
