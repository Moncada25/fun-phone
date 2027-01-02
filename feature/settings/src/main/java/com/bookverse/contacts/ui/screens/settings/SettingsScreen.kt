package com.bookverse.contacts.ui.screens.settings

import com.bookverse.contacts.domain.navigation.StartupDestinationPolicy
import com.bookverse.contacts.ui.viewmodel.BlockedNumbersViewModel
import com.bookverse.contacts.ui.viewmodel.ContactImportViewModel
import androidx.activity.result.PickVisualMediaRequest
import android.os.Build
import com.bookverse.contacts.data.backup.AppBackupManager
import com.bookverse.contacts.feature.settings.R
import com.bookverse.contacts.navigation.AppEntryPoints
import android.annotation.SuppressLint
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.StickyNote2
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import com.bookverse.contacts.core.ui.R as CoreUiR
import com.bookverse.contacts.feature.contacts.R as ContactsR
import com.bookverse.contacts.ui.components.AppScreenScaffold as Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bookverse.contacts.data.model.ContactAccount
import com.bookverse.contacts.ui.auth.PasswordAuthDialogs
import com.bookverse.contacts.ui.auth.rememberPasswordAuthState
import com.bookverse.contacts.ui.components.AppButton
import com.bookverse.contacts.ui.components.AppButtonVariant
import com.bookverse.contacts.ui.components.AppSnackbarHost
import com.bookverse.contacts.ui.components.AppCard
import com.bookverse.contacts.ui.components.GroupedCard
import com.bookverse.contacts.ui.components.ListRow
import com.bookverse.contacts.ui.components.LoaderDialog
import com.bookverse.contacts.ui.components.MessageDialog
import com.bookverse.contacts.ui.components.SecondaryTopBar
import com.bookverse.contacts.ui.components.SectionHeader
import com.bookverse.contacts.ui.components.SectionHeaderStyle
import com.bookverse.contacts.ui.components.SnackbarType
import com.bookverse.contacts.ui.components.TopBarSearchField
import com.bookverse.contacts.ui.components.rememberAppSnackbarState
import com.bookverse.contacts.ui.feedback.UiMessageEffect
import com.bookverse.contacts.ui.navigation.HomeShortcutDestination
import com.bookverse.contacts.ui.components.ColorPickerDialog
import com.bookverse.contacts.ui.theme.accentPalette
import com.bookverse.contacts.ui.viewmodel.AppSettingsViewModel
import com.bookverse.contacts.ui.viewmodel.ContactsViewModel
import com.bookverse.contacts.ui.viewmodel.NotesViewModel
import com.bookverse.contacts.ui.viewmodel.calls.CallSettingsViewModel
import com.bookverse.contacts.ui.viewmodel.launcher.LauncherIconEvent
import com.bookverse.contacts.ui.viewmodel.launcher.LauncherIconViewModel
import com.bookverse.contacts.ui.screens.contacts.ContactVCardResultHost
import com.bookverse.contacts.ui.screens.contacts.VCARD_MIME_TYPE
import com.bookverse.contacts.ui.screens.contacts.VCARD_OPEN_MIME_TYPES
import com.bookverse.contacts.utils.BoundedText
import com.bookverse.contacts.utils.JsonUtils
import com.bookverse.contacts.utils.PermissionUtils
import com.bookverse.contacts.widget.FavoritesWidgetProvider
import com.bookverse.contacts.widget.NotesWidgetReceiver
import com.bookverse.contacts.widget.RecentCallsWidgetReceiver
import com.bookverse.contacts.widget.ExpensesWidgetReceiver
import com.composables.icons.lucide.Gamepad
import com.composables.icons.lucide.KeySquare
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Mic
import com.composables.icons.lucide.PiggyBank
import com.composables.icons.lucide.QrCode
import com.composables.icons.lucide.ScanQrCode
import com.composables.icons.lucide.SearchX
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import com.bookverse.contacts.ui.components.StateViewSize
import com.bookverse.contacts.ui.components.EmptyState

@SuppressLint("ConfigurationScreenWidthHeight")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBackClick: () -> Unit,
    appSettingsViewModel: AppSettingsViewModel,
    appBackupManager: AppBackupManager,
    onFontChange: (() -> Unit)? = null,
    contactsViewModel: ContactsViewModel,
    blockedNumbersViewModel: BlockedNumbersViewModel,
    contactImportViewModel: ContactImportViewModel,
    notesViewModel: NotesViewModel,
    listState: LazyListState,
    onNavigateToPhoneStatus: () -> Unit = {},
    onNavigateToProfile: () -> Unit = {},
    onNavigateToAbout: () -> Unit = {},
    onNavigateToTagManager: () -> Unit = {},
    onNavigateToDuplicateContacts: () -> Unit = {},
    onNavigateToContactRecycleBin: () -> Unit = {},
    onNavigateToSimContacts: () -> Unit = {},
    onOpenToolsOptions: () -> Unit = {}
) {
    val backgroundColor = MaterialTheme.colorScheme.background
    val context = LocalContext.current
    val resources = LocalResources.current
    val snackbar = rememberAppSnackbarState()
    UiMessageEffect(contactsViewModel.messages, snackbar)
    UiMessageEffect(contactImportViewModel.messages, snackbar)
    LaunchedEffect(Unit) { blockedNumbersViewModel.events.collect { snackbar.show(message = it.message, type = it.kind) } }
    val fontType by appSettingsViewModel.fontType.collectAsStateWithLifecycle()
    val animationSpeed by appSettingsViewModel.animationSpeed.collectAsStateWithLifecycle()
    val transitionType by appSettingsViewModel.transitionType.collectAsStateWithLifecycle()
    val vibrationDuration by appSettingsViewModel.vibrationDuration.collectAsStateWithLifecycle()
    val vibrationPattern by appSettingsViewModel.vibrationPattern.collectAsStateWithLifecycle()
    val accentSeed = MaterialTheme.accentPalette.seed
    val themeMode by appSettingsViewModel.themeMode.collectAsStateWithLifecycle()
    val darkModeStyle by appSettingsViewModel.darkModeStyle.collectAsStateWithLifecycle()
    val accentBarStyle by appSettingsViewModel.accentBarStyle.collectAsStateWithLifecycle()
    val appLanguage by appSettingsViewModel.appLanguage.collectAsStateWithLifecycle()
    val startupScreen by appSettingsViewModel.startupScreen.collectAsStateWithLifecycle()
    val callAnswerStyle by appSettingsViewModel.callAnswerStyle.collectAsStateWithLifecycle()
    val incomingCallAppearance by appSettingsViewModel.incomingCallAppearance.collectAsStateWithLifecycle()
    val fontScale by appSettingsViewModel.fontScale.collectAsStateWithLifecycle()
    val listDensity by appSettingsViewModel.listDensity.collectAsStateWithLifecycle()
    val surpriseEffect by appSettingsViewModel.surpriseEffect.collectAsStateWithLifecycle()
    val glassEffects by appSettingsViewModel.glassEffects.collectAsStateWithLifecycle()
    val navigationLabelMode by appSettingsViewModel.navigationLabelMode.collectAsStateWithLifecycle()
    val dockIconAnimations by appSettingsViewModel.dockIconAnimations.collectAsStateWithLifecycle()
    val dockTapFeedback by appSettingsViewModel.dockTapFeedback.collectAsStateWithLifecycle()
    val dtmfTonesEnabled by appSettingsViewModel.dtmfTonesEnabled.collectAsStateWithLifecycle()
    val incomingCallDisplay by appSettingsViewModel.incomingCallDisplay.collectAsStateWithLifecycle()
    val answerWithVolumeUpEnabled by appSettingsViewModel.answerWithVolumeUpEnabled.collectAsStateWithLifecycle()
    val declineWithVolumeDownEnabled by appSettingsViewModel.declineWithVolumeDownEnabled.collectAsStateWithLifecycle()
    val speedDialContacts by appSettingsViewModel.speedDialContacts.collectAsStateWithLifecycle()
    val shortcutContainerColor = MaterialTheme.colorScheme.background
    val shortcutIconColor = MaterialTheme.colorScheme.onBackground
    var activeSheet by rememberSaveable { mutableStateOf<SettingsSheet?>(null) }
    val dismissSheet = { activeSheet = null }
    val coroutineScope = rememberCoroutineScope()
    val contacts by contactsViewModel.phoneContacts.collectAsStateWithLifecycle()
    val accounts by contactsViewModel.accounts.collectAsStateWithLifecycle()
    val isVCardImporting by contactsViewModel.isImporting.collectAsStateWithLifecycle()
    val isJsonImporting by contactImportViewModel.isImporting.collectAsStateWithLifecycle()
    val isImporting = isVCardImporting || isJsonImporting
    val importResult by contactImportViewModel.importResult.collectAsStateWithLifecycle()
    val blockedNumbers by blockedNumbersViewModel.blockedNumbers.collectAsStateWithLifecycle()
    val callSettingsViewModel: CallSettingsViewModel = viewModel(
        factory = CallSettingsViewModel.provideFactory(
            context.applicationContext as android.app.Application,
        ),
    )
    val callSettings by callSettingsViewModel.uiState.collectAsStateWithLifecycle()
    val launcherIconViewModel: LauncherIconViewModel = viewModel(
        factory = LauncherIconViewModel.provideFactory(
            context.applicationContext as android.app.Application,
        ),
    )
    val launcherIconState by launcherIconViewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(launcherIconViewModel) {
        launcherIconViewModel.events.collect { event ->
            when (event) {
                LauncherIconEvent.Scheduled -> snackbar.show(
                    message = resources.getString(R.string.launcher_icon_scheduled),
                    type = SnackbarType.Success,
                )
                LauncherIconEvent.Failed -> snackbar.show(
                    message = resources.getString(R.string.launcher_icon_change_failed),
                    type = SnackbarType.Error,
                )
            }
        }
    }
    val callBackgroundImageError = stringResource(R.string.call_background_image_error)
    val callBackgroundPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            callSettingsViewModel.setCallBackgroundImage(uri) { stored ->
                if (!stored) snackbar.show(message = callBackgroundImageError, type = SnackbarType.Error)
            }
        }
    }
    val requestCallScreeningRole = rememberCallScreeningRoleRequest(
        onResult = callSettingsViewModel::refreshDeviceState,
    )
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        callSettingsViewModel.refreshDeviceState()
    }
    val defaultAccount by appSettingsViewModel.defaultContactAccount.collectAsStateWithLifecycle()
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val shortcutOptions = listOf(
        ShortcutOption(
            destination = HomeShortcutDestination.NOTES,
            title = stringResource(CoreUiR.string.notes_title),
            description = stringResource(CoreUiR.string.notes_description),
            icon = Icons.AutoMirrored.Filled.StickyNote2
        ),
        ShortcutOption(
            destination = HomeShortcutDestination.PASSWORDS,
            title = stringResource(CoreUiR.string.passwords_item),
            description = stringResource(CoreUiR.string.password_manager_description),
            icon = Lucide.KeySquare
        ),
        ShortcutOption(
            destination = HomeShortcutDestination.GAMES,
            title = stringResource(CoreUiR.string.games_title),
            description = stringResource(CoreUiR.string.games_description),
            icon = Lucide.Gamepad
        ),
        ShortcutOption(
            destination = HomeShortcutDestination.EXPENSES,
            title = stringResource(CoreUiR.string.expense_manager_item_title),
            description = stringResource(CoreUiR.string.expense_manager_item_description),
            icon = Lucide.PiggyBank
        ),
        ShortcutOption(
            destination = HomeShortcutDestination.MENSTRUAL_CALENDAR,
            title = stringResource(CoreUiR.string.menstrual_calendar_item),
            description = stringResource(CoreUiR.string.menstrual_calendar_description),
            icon = Icons.Default.Favorite
        ),
        ShortcutOption(
            destination = HomeShortcutDestination.HOLIDAYS,
            title = stringResource(CoreUiR.string.holidays_item),
            description = stringResource(CoreUiR.string.holidays_description),
            icon = Icons.Default.CalendarMonth
        ),
        ShortcutOption(
            destination = HomeShortcutDestination.QR_SCANNER,
            title = stringResource(CoreUiR.string.read_qr),
            description = stringResource(CoreUiR.string.qr_scanner_description),
            icon = Lucide.ScanQrCode
        ),
        ShortcutOption(
            destination = HomeShortcutDestination.QR_GENERATOR,
            title = stringResource(CoreUiR.string.generate_qr),
            description = stringResource(CoreUiR.string.qr_generator_description),
            icon = Lucide.QrCode
        ),
        ShortcutOption(
            destination = HomeShortcutDestination.DIALER,
            title = stringResource(CoreUiR.string.dialer_shortcut_title),
            description = stringResource(R.string.dialer_shortcut_description),
            icon = Icons.Rounded.Phone
        ),
        ShortcutOption(
            destination = HomeShortcutDestination.PAINT,
            title = stringResource(CoreUiR.string.paint_title),
            description = stringResource(CoreUiR.string.paint_description),
            icon = Icons.Default.Palette
        ),
        ShortcutOption(
            destination = HomeShortcutDestination.VOICE_TOOLS,
            title = stringResource(CoreUiR.string.voice_utilities_item),
            description = stringResource(CoreUiR.string.voice_recognition_description),
            icon = Lucide.Mic
        ),
        ShortcutOption(
            destination = HomeShortcutDestination.POMODORO,
            title = stringResource(CoreUiR.string.pomodoro_title),
            description = stringResource(CoreUiR.string.pomodoro_description),
            icon = Icons.Default.Timer
        )
    )
    val saveJsonLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
            if (uri != null) {
                coroutineScope.launch {
                    val saved = JsonUtils.saveContactsAsJson(context, contacts, uri)
                    snackbar.show(
                        message = resources.getString(
                            if (saved) ContactsR.string.json_saved_success else ContactsR.string.json_saved_error,
                        ),
                        type = if (saved) SnackbarType.Success else SnackbarType.Error,
                    )
                }
            }
        }
    val shareJsonLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
            JsonUtils.onShareFinished(context)
        }
    val restoreJsonLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) {
                contactImportViewModel.importContacts(uri, defaultAccount)
            }
        }
    val vCardResult by contactsViewModel.vCard.result.collectAsStateWithLifecycle()
    val exportVCardLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(VCARD_MIME_TYPE)) { uri ->
            if (uri != null) contactsViewModel.vCard.exportFile(uri)
        }
    val importVCardLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) contactsViewModel.vCard.importFile(uri, defaultAccount)
        }

    val saveSettingsLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
            if (uri != null) {
                try {
                    val json = appSettingsViewModel.exportSettingsToJson()
                    val output = context.contentResolver.openOutputStream(uri, "wt")
                        ?: throw IllegalStateException("No output stream")
                    output.use { outputStream -> outputStream.write(json.toByteArray()) }
                    snackbar.show(
                        message = resources.getString(R.string.settings_exported_successfully),
                        type = SnackbarType.Success
                    )
                } catch (_: Exception) {
                    snackbar.show(
                        message = resources.getString(R.string.settings_export_error),
                        type = SnackbarType.Error
                    )
                }
            }
        }

    val restoreSettingsLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) {
                try {
                    val json = context.contentResolver.openInputStream(uri)?.use { inputStream ->
                        BoundedText.readUtf8(inputStream, BoundedText.SETTINGS_FILE_LIMIT_BYTES)
                            ?: throw IllegalArgumentException("Settings file too large")
                    }
                    if (json != null) {
                        val success = appSettingsViewModel.importSettingsFromJson(context, json)
                        if (success) {
                            snackbar.show(
                                message = resources.getString(R.string.settings_imported_successfully),
                                type = SnackbarType.Success
                            )
                        } else {
                            snackbar.show(
                                message = resources.getString(R.string.settings_import_error),
                                type = SnackbarType.Error
                            )
                        }
                    }
                } catch (_: Exception) {
                    snackbar.show(
                        message = resources.getString(R.string.settings_import_error),
                        type = SnackbarType.Error
                    )
                }
            }
        }

    fun requestShareJson() {
        coroutineScope.launch {
            JsonUtils.shareContactsAsJson(context, contacts, shareJsonLauncher)
        }
    }

    fun handleShortcutRequest(
        option: ShortcutOption,
        painter: Painter,
        backgroundColor: Color,
        iconColor: Color
    ) {
        if (!ShortcutManagerCompat.isRequestPinShortcutSupported(context)) {
            snackbar.show(
                message = resources.getString(R.string.home_shortcuts_not_supported),
                type = SnackbarType.Warning
            )
            return
        }
        val shortcutIntent = AppEntryPoints.mainActivityIntent(context).apply {
            action = Intent.ACTION_VIEW
            putExtra(HomeShortcutDestination.EXTRA_KEY, option.destination.id)
            flags =
                Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val shortcutBitmap = createShortcutBitmap(
            painter = painter,
            density = density,
            layoutDirection = layoutDirection,
            backgroundColor = backgroundColor,
            iconColor = iconColor
        )
        val shortcut = ShortcutInfoCompat.Builder(
            context,
            "home_shortcut_${option.destination.id}"
        )
            .setShortLabel(option.title)
            .setLongLabel(option.title)
            .setIcon(IconCompat.createWithBitmap(shortcutBitmap))
            .setIntent(shortcutIntent)
            .build()
        val success = ShortcutManagerCompat.requestPinShortcut(context, shortcut, null)
        snackbar.show(
            message = resources.getString(
                if (success) R.string.home_shortcuts_created else R.string.home_shortcuts_request_failed,
                option.title
            ),
            type = if (success) SnackbarType.Success else SnackbarType.Error
        )
        if (success) {
            dismissSheet()
        }
    }

    fun requestWidget(receiver: Class<*>) {
        val widgetManager = AppWidgetManager.getInstance(context)
        if (!widgetManager.isRequestPinAppWidgetSupported) {
            snackbar.show(
                message = resources.getString(R.string.widget_pin_not_supported),
                type = SnackbarType.Warning
            )
            return
        }
        val success = widgetManager.requestPinAppWidget(ComponentName(context, receiver), null, null)
        if (!success) {
            snackbar.show(
                message = resources.getString(R.string.widget_pin_not_supported),
                type = SnackbarType.Error
            )
        }
    }

    val passwordAuthState = rememberPasswordAuthState(appSettingsViewModel)
    var showProtectionBackup by remember { mutableStateOf(false) }
    ProtectionBackupHost(
        manager = appBackupManager,
        visible = showProtectionBackup,
        onDismiss = { showProtectionBackup = false },
        appSettingsViewModel = appSettingsViewModel,
        passwordAuthState = passwordAuthState,
    )
    var showAutoBackup by rememberSaveable { mutableStateOf(false) }
    val autoBackupViewModel = rememberAutoBackupViewModel()
    val autoBackupState by autoBackupViewModel.uiState.collectAsStateWithLifecycle()
    AutoBackupHost(
        visible = showAutoBackup,
        onDismiss = { showAutoBackup = false },
        viewModel = autoBackupViewModel,
        appSettingsViewModel = appSettingsViewModel,
        passwordAuthState = passwordAuthState,
    )
    val passwordAuthMethod by appSettingsViewModel.passwordAuthMethod.collectAsStateWithLifecycle()
    val passwordManagerEnabled by appSettingsViewModel.passwordManagerEnabled.collectAsStateWithLifecycle()
    val sensitiveSectionsLockEnabled by appSettingsViewModel.sensitiveSectionsLockEnabled.collectAsStateWithLifecycle()
    val appLockToggle = rememberAppLockToggle(
        onMessage = { message, type -> snackbar.show(message = message, type = type) },
    )
    val toolsOrder by appSettingsViewModel.toolsOrder.collectAsStateWithLifecycle()
    val effectiveStartupScreen = StartupDestinationPolicy.effectiveTab(startupScreen, toolsOrder)

    val hasContactsPermission = PermissionUtils.hasContactsPermission(context)

    var searchActive by remember { mutableStateOf(false) }
    val scrollBehavior = com.bookverse.contacts.ui.components.rememberAppBarScrollBehavior { !searchActive }
    var search by remember { mutableStateOf("") }
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current

    LaunchedEffect(searchActive) { if (searchActive) focusRequester.requestFocus() }

    fun requestSensitiveLockDisable() {
        if (!sensitiveSectionsLockEnabled) return
        if (passwordAuthMethod == null) {
            appSettingsViewModel.setSensitiveSectionsLock(context, false)
            return
        }
        passwordAuthState.handleProtectedAction(
            sensitiveSectionsLockEnabled,
            passwordAuthMethod
        ) {
            appSettingsViewModel.setSensitiveSectionsLock(context, false)
        }
    }

    val themeModeValue = stringResource(themeModeLabelRes(themeMode))
    val themeSchedule by appSettingsViewModel.themeSchedule.collectAsStateWithLifecycle()
    val themeValue = when (themeMode) {
        com.bookverse.contacts.ui.theme.ThemeMode.LIGHT -> themeModeValue
        com.bookverse.contacts.ui.theme.ThemeMode.SCHEDULED -> stringResource(
            R.string.theme_schedule_value,
            themeModeValue,
            formatMinuteOfDay(themeSchedule.darkStartMinutes),
            formatMinuteOfDay(themeSchedule.darkEndMinutes),
        )
        else -> "$themeModeValue · ${stringResource(darkModeStyleLabelRes(darkModeStyle))}"
    }
    val dynamicColor by appSettingsViewModel.dynamicColor.collectAsStateWithLifecycle()
    val selectedColorKey = accentColorKey(
        MaterialTheme.accentPalette.requestedSeed,
        appSettingsViewModel.availableColors,
        dynamicColor,
    )
    var showAccentColorPicker by remember { mutableStateOf(false) }
    val defaultAccountValue = if (defaultAccount.type == ContactAccount.LOCAL_ACCOUNT.type) {
        stringResource(CoreUiR.string.device)
    } else {
        defaultAccount.displayName
    }
    val blockedNumbersValue = pluralStringResource(
        R.plurals.settings_blocked_count,
        blockedNumbers.size,
        blockedNumbers.size,
    )
    val callSimValue = callSimPreferenceLabel(
        accounts = callSettings.simAccounts,
        preference = callSettings.effectiveSimPreference,
    )
    val enabledSpamRules = callSettings.screeningSettings.enabledRuleCount
    val spamFilterValue = if (enabledSpamRules == 0) {
        stringResource(R.string.spam_filter_value_off)
    } else {
        pluralStringResource(R.plurals.spam_filter_rules_active, enabledSpamRules, enabledSpamRules)
    }
    val speedDialValue = pluralStringResource(
        R.plurals.settings_assigned_count,
        speedDialContacts.size,
        speedDialContacts.size,
    )

    val sectionsState = SettingsSectionsState(
        hasContactsPermission = hasContactsPermission,
        themeValue = themeValue,
        accentStyleValue = stringResource(accentStyleLabelRes(accentBarStyle)),
        accentColorValue = settingsColorName(selectedColorKey),
        launcherIconValue = stringResource(launcherIconLabelRes(launcherIconState.selected)),
        fontValue = settingsFontDisplayName(fontType),
        fontScaleValue = stringResource(R.string.font_scale_value, fontScalePercent(fontScale)),
        listDensityValue = listDensityLabel(listDensity),
        animationsValue = animationsLabel(animationSpeed, transitionType),
        surpriseEffectValue = stringResource(surpriseEffectLabelRes(surpriseEffect)),
        vibrationValue = vibrationLabel(vibrationPattern, vibrationDuration),
        defaultAccountValue = defaultAccountValue,
        autoBackupValue = autoBackupValue(autoBackupState),
        blockedNumbersValue = blockedNumbersValue,
        callSimVisible = callSettings.hasMultipleSims,
        callSimValue = callSimValue,
        spamFilterValue = spamFilterValue,
        callAppearanceValue = stringResource(
            R.string.settings_value_pair,
            stringResource(callAnswerStyleLabelRes(callAnswerStyle)),
            callBackgroundLabel(callSettings.callBackground),
        ),
        callRingtoneValue = callRingtoneLabel(callSettings.callRingtone),
        speedDialValue = speedDialValue,
        quickRepliesValue = stringResource(
            if (callSettings.quickReplies == null) R.string.quick_replies_default else R.string.quick_replies_custom,
        ),
        startupScreenValue = stringResource(startupScreenLabelRes(effectiveStartupScreen)),
        languageValue = stringResource(appLanguage.labelRes),
        toolsMenuVisible = !toolsOrder.toolsMenuHidden,
        incomingCallDisplay = incomingCallDisplay,
        ringAnswerStyleSelected = isRingAnswerStyle(callAnswerStyle),
        incomingGoldRingEnabled = incomingCallAppearance.goldRing,
        incomingNameAtTopEnabled = incomingCallAppearance.nameAtTop,
        answerWithVolumeUpEnabled = answerWithVolumeUpEnabled,
        flipToSilenceEnabled = callSettings.flipToSilence.takeIf { callSettings.flipToSilenceAvailable },
        declineWithVolumeDownEnabled = declineWithVolumeDownEnabled,
        dtmfTonesEnabled = dtmfTonesEnabled == "enabled",
        passwordAuthEnabled = passwordAuthMethod != null,
        passwordManagerEnabled = passwordManagerEnabled,
        sensitiveSectionsLockEnabled = sensitiveSectionsLockEnabled,
        appLockEnabled = appLockToggle.enabled,
        appLockTimeoutValue = stringResource(appLockTimeoutLabelRes(appLockToggle.timeout)),
    )
    val sectionsActions = SettingsSectionsActions(
        onTheme = { activeSheet = SettingsSheet.THEME },
        onAccentStyle = { activeSheet = SettingsSheet.THEME_STYLE },
        onAccentColor = { activeSheet = SettingsSheet.COLOR },
        onLauncherIcon = { activeSheet = SettingsSheet.LAUNCHER_ICON },
        onFont = { activeSheet = SettingsSheet.FONT },
        onFontScale = { activeSheet = SettingsSheet.FONT_SCALE },
        onListDensity = { activeSheet = SettingsSheet.LIST_DENSITY },
        onAnimations = { activeSheet = SettingsSheet.ANIMATIONS },
        onSurpriseEffect = { activeSheet = SettingsSheet.SURPRISE_EFFECT },
        onVibration = { activeSheet = SettingsSheet.VIBRATION },
        onToolsMenuVisibleChanged = { visible -> appSettingsViewModel.setToolsMenuHidden(context, !visible) },
        onCustomizeTools = onOpenToolsOptions,
        onProfile = onNavigateToProfile,
        onDefaultAccount = { activeSheet = SettingsSheet.DEFAULT_ACCOUNT },
        onTagManager = onNavigateToTagManager,
        onDuplicateContacts = onNavigateToDuplicateContacts,
        onSimContacts = onNavigateToSimContacts,
        onBlockedNumbers = { activeSheet = SettingsSheet.BLOCKED_NUMBERS },
        onCallAppearance = { activeSheet = SettingsSheet.CALL_APPEARANCE },
        onCallRingtone = { activeSheet = SettingsSheet.CALL_RINGTONE },
        onCallOptions = { activeSheet = SettingsSheet.CALL_OPTIONS },
        onCallSim = { activeSheet = SettingsSheet.CALL_SIM },
        onSpamFilter = { activeSheet = SettingsSheet.SPAM_FILTER },
        onSpeedDial = { activeSheet = SettingsSheet.SPEED_DIAL },
        onQuickReplies = { activeSheet = SettingsSheet.QUICK_REPLIES },
        onPhoneStatus = onNavigateToPhoneStatus,
        onIncomingGoldRingChanged = { enabled -> appSettingsViewModel.setIncomingGoldRing(context, enabled) },
        onIncomingNameAtTopChanged = { enabled -> appSettingsViewModel.setIncomingNameAtTop(context, enabled) },
        onAnswerWithVolumeChanged = { enabled -> appSettingsViewModel.setAnswerWithVolumeUpEnabled(context, enabled) },
        onDeclineWithVolumeChanged = { on -> appSettingsViewModel.setDeclineWithVolumeDownEnabled(context, on) },
        onDtmfTonesChanged = { enabled ->
            appSettingsViewModel.setDtmfTonesEnabled(
                context,
                if (enabled) "enabled" else "disabled",
            )
        },
        onHomeShortcuts = { activeSheet = SettingsSheet.HOME_SHORTCUTS },
        onFavoritesWidget = { requestWidget(FavoritesWidgetProvider::class.java) },
        onNotesWidget = { requestWidget(NotesWidgetReceiver::class.java) },
        onRecentCallsWidget = { requestWidget(RecentCallsWidgetReceiver::class.java) },
        onExpensesWidget = { requestWidget(ExpensesWidgetReceiver::class.java) },
        onPasswordAuthChanged = { enabled ->
            if (enabled) {
                passwordAuthState.startSetupFlow()
            } else {
                passwordAuthState.requestRemoval(passwordAuthMethod) {
                    notesViewModel.unlockAllLockedNotes()
                    snackbar.show(
                        message = resources.getString(R.string.biometrics_disabled_snackbar),
                        type = SnackbarType.Warning,
                    )
                }
            }
        },
        onPasswordManagerChanged = { enabled ->
            if (enabled || passwordAuthMethod == null) {
                appSettingsViewModel.setPasswordManagerEnabled(context, enabled)
            } else {
                passwordAuthState.handleProtectedAction(true, passwordAuthMethod) {
                    appSettingsViewModel.setPasswordManagerEnabled(context, false)
                }
            }
        },
        onAppLockChanged = appLockToggle.onChange,
        onAppLockTimeout = { activeSheet = SettingsSheet.APP_LOCK_TIMEOUT },
        onSensitiveSectionsLockChanged = { enabled ->
            if (enabled) {
                if (passwordAuthMethod == null) {
                    passwordAuthState.startSetupFlow {
                        appSettingsViewModel.setSensitiveSectionsLock(context, true)
                    }
                } else {
                    appSettingsViewModel.setSensitiveSectionsLock(context, true)
                }
            } else {
                requestSensitiveLockDisable()
            }
        },
        onContactsBackup = { activeSheet = SettingsSheet.CONTACTS_BACKUP },
        onSaveContacts = {
            val date = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.ROOT).format(Date())
            saveJsonLauncher.launch("Contacts_$date.json")
        },
        onShareContacts = ::requestShareJson,
        onRestoreContacts = {
            restoreJsonLauncher.launch(arrayOf("application/json"))
        },
        onExportVCard = {
            if (contacts.isEmpty()) {
                snackbar.show(resources.getString(CoreUiR.string.contacts_empty), SnackbarType.Info)
            } else {
                val date = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.ROOT).format(Date())
                exportVCardLauncher.launch("Contacts_$date.vcf")
            }
        },
        onImportVCard = { importVCardLauncher.launch(VCARD_OPEN_MIME_TYPES) },
        onContactRecycleBin = onNavigateToContactRecycleBin,
        onSaveSettings = {
            val date = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.ROOT).format(Date())
            saveSettingsLauncher.launch("FunPhone_Settings_$date.json")
        },
        onRestoreSettings = {
            restoreSettingsLauncher.launch(arrayOf("application/json"))
        },
        onStartupScreen = { activeSheet = SettingsSheet.STARTUP_SCREEN },
        onLanguage = { activeSheet = SettingsSheet.LANGUAGE },
        onAbout = onNavigateToAbout,
        onFlipToSilenceChanged = callSettingsViewModel::setFlipToSilence,
        onProtectionBackup = { showProtectionBackup = true },
        onAutoBackup = { showAutoBackup = true },
    )
    val settingsSections = buildSettingsSections(state = sectionsState, actions = sectionsActions)
    val filteredSettings = filterSettingsItems(settingsSections, search)

    BackHandler {
        if (activeSheet == SettingsSheet.HOME_SHORTCUTS) {
            dismissSheet()
        } else {
            onBackClick()
        }
    }

    BackHandler(enabled = searchActive) {
        searchActive = false
        search = ""
        focusManager.clearFocus(force = true)
    }

    Scaffold(
        contentWindowInsets = WindowInsets.navigationBars,
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            SecondaryTopBar(
                title = stringResource(CoreUiR.string.settings),
                expandable = true,
                onBackClick = onBackClick,
                searchAction = com.bookverse.contacts.ui.components.AppBarSearchAction(
                    stringResource(R.string.search_setting), { searchActive = true },
                ),
                scrollBehavior = scrollBehavior,
                titleContent = if (searchActive) {
                    {
                        TopBarSearchField(
                            value = search,
                            onValueChange = { search = it },
                            placeholder = stringResource(R.string.search_setting),
                            focusRequester = focusRequester,
                            onClose = {
                                search = ""
                                focusManager.clearFocus(force = true)
                                searchActive = false
                            },
                            leadingContentDescription = stringResource(R.string.search_setting),
                            clearContentDescription = stringResource(CoreUiR.string.clear),
                        )
                    }
                } else null
            )
        },
        snackbarHost = { AppSnackbarHost(snackbar.hostState) }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(backgroundColor)
                .padding(bottom = paddingValues.calculateBottomPadding())
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .background(backgroundColor)
                    .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 0.dp),
                verticalArrangement = Arrangement.spacedBy(0.dp),
                contentPadding = PaddingValues(top = paddingValues.calculateTopPadding()),
                state = listState
            ) {
                if (searchActive) {
                    if (search.isNotBlank() && filteredSettings.isEmpty()) {
                        item {
                            EmptyState(
                                title = stringResource(CoreUiR.string.no_results),
                                icon = Lucide.SearchX,
                                size = StateViewSize.Compact,
                            )
                        }
                    } else {
                        item {
                            SectionHeader(
                                text = stringResource(
                                    if (search.isBlank()) {
                                        R.string.all_settings
                                    } else {
                                        R.string.settings_results
                                    },
                                ),
                                style = SectionHeaderStyle.Title,
                            )
                        }
                        items(
                            items = filteredSettings,
                            key = SettingsItemModel::key,
                        ) { setting ->
                            val searchItem = setting.copy(
                                onClick = {
                                    setting.onClick()
                                    searchActive = false
                                    search = ""
                                },
                                toggle = setting.toggle?.let { toggle ->
                                    toggle.copy(
                                        onCheckedChange = { checked ->
                                            toggle.onCheckedChange(checked)
                                            searchActive = false
                                            search = ""
                                        },
                                    )
                                },
                            )
                            AppCard(
                                modifier = Modifier.padding(bottom = 8.dp),
                                contentPadding = PaddingValues(0.dp),
                            ) {
                                if (searchItem.toggle == null) {
                                    SettingsItemRow(
                                        item = searchItem,
                                    )
                                } else {
                                    SettingsToggleItem(
                                        item = searchItem,
                                    )
                                }
                            }
                        }
                    }
                } else {
                    items(
                        items = settingsSections,
                        key = SettingsSectionModel::key,
                    ) { section ->
                        SettingsSectionCard(
                            section = section,
                            modifier = Modifier.padding(bottom = 10.dp),
                        )
                    }
                }
                item {
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
        }
    }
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
    ContactVCardResultHost(
        result = vCardResult,
        isImporting = isImporting,
        onConsumed = contactsViewModel.vCard::clearResult,
        onMessage = { message, type -> snackbar.show(message, type) },
    )
    if (activeSheet == SettingsSheet.APP_LOCK_TIMEOUT) {
        AppLockTimeoutSheet(
            selected = appLockToggle.timeout,
            onSelected = appLockToggle.onTimeoutChange,
            onDismiss = dismissSheet,
        )
    }
    if (showAccentColorPicker) {
        ColorPickerDialog(
            initialColor = accentSeed,
            onColorSelected = { color ->
                appSettingsViewModel.setDynamicColor(context, false)
                appSettingsViewModel.setAccentColor(color.copy(alpha = 1f))
                appSettingsViewModel.saveSettings(context)
                showAccentColorPicker = false
            },
            onDismiss = { showAccentColorPicker = false },
            appSettingsViewModel = appSettingsViewModel,
            title = stringResource(R.string.accent_custom),
        )
    }

    SettingsPreferenceSheets(
        activeSheet = activeSheet,
        state = SettingsPreferenceSheetState(
            fontType = fontType,
            animationSpeed = animationSpeed,
            transitionType = transitionType,
            vibrationDuration = vibrationDuration,
            vibrationPattern = vibrationPattern,
            accentSeed = accentSeed,
            accentKey = selectedColorKey,
            wallpaperColorsAvailable = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S,
            themeMode = themeMode,
            themeSchedule = themeSchedule,
            darkModeStyle = darkModeStyle,
            accentBarStyle = accentBarStyle,
            appLanguage = appLanguage,
            startupScreen = effectiveStartupScreen,
            startupScreenOptions = StartupDestinationPolicy.options(toolsOrder),
            fontScale = fontScale,
            listDensity = listDensity,
            glassEffects = glassEffects,
            navigationLabelMode = navigationLabelMode,
            dockIconAnimations = dockIconAnimations,
            dockTapFeedback = dockTapFeedback,
            languageOptions = appSettingsViewModel.appLanguageOptions,
            availableColors = appSettingsViewModel.availableColors,
            vibrationDurations = appSettingsViewModel.vibrationDurations,
            vibrationPatterns = appSettingsViewModel.vibrationPatterns,
            transitionOptions = appSettingsViewModel.transitionOptions,
            themeModes = appSettingsViewModel.themeModes,
            darkModeStyles = appSettingsViewModel.darkModeStyles,
        ),
        onDismiss = dismissSheet,
        onAnimationSpeedSelected = { speed -> appSettingsViewModel.setAnimationSpeed(context, speed) },
        onLanguageSelected = { language -> appSettingsViewModel.setAppLanguage(context, language) },
        onFontSelected = { chosen ->
            if (chosen != fontType) {
                appSettingsViewModel.setFontType(chosen)
                appSettingsViewModel.saveSettings(context)
                onFontChange?.invoke()
            }
        },
        onAccentStyleSelected = { style -> appSettingsViewModel.setAccentBarStyle(context, style) },
        onColorSelected = { key ->
            when (key) {
                ACCENT_KEY_WALLPAPER -> appSettingsViewModel.setDynamicColor(context, true)
                ACCENT_KEY_CUSTOM -> showAccentColorPicker = true
                else -> {
                    appSettingsViewModel.setDynamicColor(context, false)
                    appSettingsViewModel.setAccentColor(appSettingsViewModel.availableColors.getValue(key))
                    appSettingsViewModel.saveSettings(context)
                }
            }
        },
        onVibrationDurationSelected = { duration ->
            appSettingsViewModel.setVibrationDuration(context, duration)
        },
        onVibrationPatternSelected = { pattern ->
            appSettingsViewModel.setVibrationPattern(context, pattern)
        },
        onFontScaleSelected = { scale -> appSettingsViewModel.setFontScale(context, scale) },
        onListDensitySelected = { selectedDensity ->
            appSettingsViewModel.setListDensity(context, selectedDensity)
        },
        onGlassEffectsSelected = { effects -> appSettingsViewModel.setGlassEffects(context, effects) },
        onNavigationLabelModeSelected = { mode -> appSettingsViewModel.setNavigationLabelMode(context, mode) },
        onDockIconAnimationsChange = { enabled -> appSettingsViewModel.setDockIconAnimations(context, enabled) },
        onDockTapFeedbackChange = { enabled -> appSettingsViewModel.setDockTapFeedback(context, enabled) },
        onStartupScreenSelected = { screen -> appSettingsViewModel.setStartupScreen(context, screen) },
        onThemeModeSelected = { mode ->
            appSettingsViewModel.setThemeMode(context, mode)
        },
        onThemeScheduleSelected = { schedule -> appSettingsViewModel.setThemeSchedule(context, schedule) },
        onDarkModeStyleSelected = { style ->
            appSettingsViewModel.setDarkModeStyle(context, style)
        },
        onTransitionSelected = { transition ->
            appSettingsViewModel.setTransitionType(context, transition)
        },
    )
    if (activeSheet == SettingsSheet.BLOCKED_NUMBERS) {
        BlockedNumbersSheet(blocking = blockedNumbersViewModel, blockedNumbers = blockedNumbers, onDismiss = dismissSheet)
    }
    if (activeSheet == SettingsSheet.LAUNCHER_ICON) {
        LauncherIconSheet(
            state = launcherIconState,
            onLoadPreviews = launcherIconViewModel::loadPreviews,
            onSelected = launcherIconViewModel::select,
            onDismiss = dismissSheet,
        )
    }
    if (activeSheet == SettingsSheet.SURPRISE_EFFECT) {
        SurpriseEffectSheet(
            selected = surpriseEffect,
            onSelected = { effect -> appSettingsViewModel.setSurpriseEffect(context, effect) },
            onDismiss = dismissSheet,
        )
    }
    if (activeSheet == SettingsSheet.QUICK_REPLIES) {
        SavedQuickRepliesSheet(
            savedReplies = callSettings.quickReplies,
            onRepliesChanged = callSettingsViewModel::setQuickReplies,
            onDismiss = dismissSheet,
        )
    }
    if (activeSheet == SettingsSheet.CALL_APPEARANCE) {
        CallAppearanceSheet(
            answerStyles = CALL_ANSWER_STYLE_OPTIONS,
            selectedAnswerStyle = callAnswerStyle,
            background = callSettings.callBackground,
            appearance = incomingCallAppearance,
            options = callAppearanceOptions(sectionsState, sectionsActions),
            onAnswerStyleSelected = { style -> appSettingsViewModel.setCallAnswerStyle(context, style) },
            onBackgroundSelected = callSettingsViewModel::setCallBackground,
            onPickImage = {
                callBackgroundPicker.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                )
            },
            onDismiss = dismissSheet,
        )
    }
    if (activeSheet == SettingsSheet.CALL_RINGTONE) {
        CallRingtoneSettings(state = callSettings, viewModel = callSettingsViewModel, onDismiss = dismissSheet)
    }
    if (activeSheet == SettingsSheet.CALL_OPTIONS) {
        SettingsGroupSheet(
            title = stringResource(R.string.call_options_title),
            subtitle = stringResource(R.string.call_options_description),
            items = callOptionItems(sectionsState, sectionsActions),
            onDismiss = dismissSheet,
            header = {
                IncomingCallDisplayOptions(
                    selected = incomingCallDisplay,
                    onSelected = { display -> appSettingsViewModel.setIncomingCallDisplay(context, display) },
                )
            },
        )
    }
    if (activeSheet == SettingsSheet.CONTACTS_BACKUP) {
        SettingsGroupSheet(
            title = stringResource(R.string.contacts_backup_title),
            subtitle = stringResource(R.string.contacts_backup_description),
            items = contactsBackupItems(sectionsActions),
            onDismiss = dismissSheet,
        )
    }
    if (activeSheet == SettingsSheet.CALL_SIM) {
        CallSimPreferenceSheet(
            accounts = callSettings.simAccounts,
            selected = callSettings.effectiveSimPreference,
            onSelected = callSettingsViewModel::setSimPreference,
            onDismiss = dismissSheet,
        )
    }
    if (activeSheet == SettingsSheet.SPAM_FILTER) {
        CallScreeningSheet(
            settings = callSettings.screeningSettings,
            roleActive = callSettings.screeningRoleActive,
            roleAvailable = callSettings.screeningRoleAvailable,
            hasProfileNumber = callSettings.hasProfileNumber,
            onOptionChanged = callSettingsViewModel::setScreeningOption,
            onRequestRole = requestCallScreeningRole,
            onOpenPrefixes = { activeSheet = SettingsSheet.SPAM_PREFIXES },
            onOpenSchedule = { activeSheet = SettingsSheet.SPAM_SCHEDULE },
            onOpenAllowed = { activeSheet = SettingsSheet.SPAM_ALLOWED },
            onDismiss = dismissSheet,
        )
    }
    if (activeSheet == SettingsSheet.SPAM_PREFIXES) {
        CallPrefixesSheet(
            prefixes = callSettings.screeningSettings.blockedPrefixes,
            homeCallingCode = callSettings.homeCallingCode,
            onAdd = callSettingsViewModel::addBlockedPrefix,
            onRemove = callSettingsViewModel::removeBlockedPrefix,
            onDismiss = { activeSheet = SettingsSheet.SPAM_FILTER },
        )
    }
    if (activeSheet == SettingsSheet.SPAM_ALLOWED) {
        CallAllowedNumbersSheet(
            numbers = callSettings.screeningSettings.allowedNumbers,
            onRemove = callSettingsViewModel::removeAllowedNumber,
            onDismiss = { activeSheet = SettingsSheet.SPAM_FILTER },
        )
    }
    if (activeSheet == SettingsSheet.SPAM_SCHEDULE) {
        CallScheduleSheet(
            schedule = callSettings.screeningSettings.schedule,
            onScheduleChange = callSettingsViewModel::setScreeningSchedule,
            onDismiss = { activeSheet = SettingsSheet.SPAM_FILTER },
        )
    }
    if (activeSheet == SettingsSheet.HOME_SHORTCUTS) {
        val sheetScrollState = rememberScrollState()
        SettingsSheetScaffold(
            title = stringResource(R.string.home_shortcuts_sheet_title),
            subtitle = stringResource(R.string.home_shortcuts_sheet_subtitle),
            onDismiss = dismissSheet,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(sheetScrollState)
                    .weight(1f, fill = false),
            ) {
                GroupedCard(
                    items = shortcutOptions.map { option ->
                        {
                            ShortcutOptionRow(
                                option = option,
                                onAddShortcut = { painter ->
                                    handleShortcutRequest(
                                        option = option,
                                        painter = painter,
                                        backgroundColor = shortcutContainerColor,
                                        iconColor = shortcutIconColor,
                                    )
                                },
                            )
                        }
                    },
                )
            }
        }
    }

    PasswordAuthDialogs(
        state = passwordAuthState,
    )
    if (activeSheet == SettingsSheet.DEFAULT_ACCOUNT) {
        val preselected = accounts.firstOrNull {
            it.name == defaultAccount.name && it.type == defaultAccount.type
        } ?: ContactAccount.LOCAL_ACCOUNT

        SettingsSelectionSheet(
            title = stringResource(R.string.default_account_title),
            options = accounts,
            selectedOption = preselected,
            onDismiss = dismissSheet,
            onSelected = { acc ->
                appSettingsViewModel.setDefaultContactAccount(context, acc)
            },
            optionKey = { account -> "${account.name}:${account.type}" },
            optionLabel = { account ->
                if (account.type == ContactAccount.LOCAL_ACCOUNT.type) {
                    stringResource(CoreUiR.string.device)
                } else {
                    account.displayName
                }
            },
        )
    }

    if (activeSheet == SettingsSheet.SPEED_DIAL) {
        SpeedDialConfigSheet(
            onDismiss = dismissSheet,
            contacts = contacts,
            speedDialContacts = speedDialContacts,
            onAssignmentChanged = { number, contactId ->
                appSettingsViewModel.setSpeedDialContact(context, number, contactId)
            },
            loadContactPhoto = contactsViewModel::loadContactPhoto,
        )
    }
}

@Composable
private fun ShortcutOptionRow(
    option: ShortcutOption,
    onAddShortcut: (Painter) -> Unit,
) {
    val painter = rememberVectorPainter(option.icon)
    ListRow(
        title = option.title,
        supportingText = option.description,
        leadingIcon = option.icon,
        titleMaxLines = 1,
        trailing = {
            AppButton(
                text = stringResource(R.string.home_shortcuts_add_button),
                onClick = { onAddShortcut(painter) },
                variant = AppButtonVariant.Secondary,
            )
        },
    )
}

private data class ShortcutOption(
    val destination: HomeShortcutDestination,
    val title: String,
    val description: String,
    val icon: ImageVector
)
