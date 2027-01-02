package com.bookverse.contacts.ui.screens.settings

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.AddToHomeScreen
import androidx.compose.material.icons.automirrored.filled.NoteAdd
import androidx.compose.material.icons.automirrored.filled.VolumeDown
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AppBlocking
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.FontDownload
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.ManageAccounts
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.SecurityUpdateGood
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.SettingsBackupRestore
import androidx.compose.material.icons.filled.SettingsPhone
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SimCard
import androidx.compose.material.icons.filled.Transform
import androidx.compose.material.icons.filled.VerticalAlignTop
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.bookverse.contacts.domain.call.IncomingCallDisplay
import com.bookverse.contacts.feature.settings.R
import com.composables.icons.lucide.AArrowUp
import com.composables.icons.lucide.AlignJustify
import com.composables.icons.lucide.ArchiveRestore
import com.composables.icons.lucide.BadgeInfo
import com.composables.icons.lucide.BellOff
import com.composables.icons.lucide.CalendarClock
import com.composables.icons.lucide.DatabaseBackup
import com.composables.icons.lucide.Download
import com.composables.icons.lucide.FileInput
import com.composables.icons.lucide.FileOutput
import com.composables.icons.lucide.KeyRound
import com.composables.icons.lucide.Languages
import com.composables.icons.lucide.LockKeyhole
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.MessageSquareReply
import com.composables.icons.lucide.PartyPopper
import com.composables.icons.lucide.PhoneForwarded
import com.composables.icons.lucide.SaveAll
import com.composables.icons.lucide.ShieldBan
import com.composables.icons.lucide.ShieldCheck
import com.composables.icons.lucide.Timer
import com.composables.icons.lucide.Tags
import com.composables.icons.lucide.Upload
import com.composables.icons.lucide.UsersRound
import com.composables.icons.lucide.Volume2
import com.bookverse.contacts.core.ui.R as CoreUiR

internal data class SettingsSectionsState(
    val hasContactsPermission: Boolean,
    val themeValue: String,
    val accentStyleValue: String,
    val accentColorValue: String,
    val launcherIconValue: String,
    val fontValue: String,
    val fontScaleValue: String,
    val listDensityValue: String,
    val animationsValue: String,
    val surpriseEffectValue: String,
    val vibrationValue: String,
    val defaultAccountValue: String,
    val autoBackupValue: String,
    val blockedNumbersValue: String,
    val callAppearanceValue: String,
    val callRingtoneValue: String,
    val callSimVisible: Boolean,
    val callSimValue: String,
    val spamFilterValue: String,
    val speedDialValue: String,
    val quickRepliesValue: String,
    val startupScreenValue: String,
    val languageValue: String,
    val toolsMenuVisible: Boolean,
    val incomingCallDisplay: IncomingCallDisplay,
    val ringAnswerStyleSelected: Boolean,
    val incomingGoldRingEnabled: Boolean,
    val incomingNameAtTopEnabled: Boolean,
    val answerWithVolumeUpEnabled: Boolean,
    val flipToSilenceEnabled: Boolean?,
    val declineWithVolumeDownEnabled: Boolean,
    val dtmfTonesEnabled: Boolean,
    val passwordAuthEnabled: Boolean,
    val passwordManagerEnabled: Boolean,
    val sensitiveSectionsLockEnabled: Boolean,
    val appLockEnabled: Boolean,
    val appLockTimeoutValue: String,
)

internal data class SettingsSectionsActions(
    val onTheme: () -> Unit,
    val onAccentStyle: () -> Unit,
    val onAccentColor: () -> Unit,
    val onLauncherIcon: () -> Unit,
    val onFont: () -> Unit,
    val onFontScale: () -> Unit,
    val onListDensity: () -> Unit,
    val onAnimations: () -> Unit,
    val onSurpriseEffect: () -> Unit,
    val onVibration: () -> Unit,
    val onToolsMenuVisibleChanged: (Boolean) -> Unit,
    val onCustomizeTools: () -> Unit,
    val onProfile: () -> Unit,
    val onDefaultAccount: () -> Unit,
    val onTagManager: () -> Unit,
    val onDuplicateContacts: () -> Unit,
    val onSimContacts: () -> Unit,
    val onBlockedNumbers: () -> Unit,
    val onCallAppearance: () -> Unit,
    val onCallRingtone: () -> Unit,
    val onCallOptions: () -> Unit,
    val onCallSim: () -> Unit,
    val onSpamFilter: () -> Unit,
    val onSpeedDial: () -> Unit,
    val onQuickReplies: () -> Unit,
    val onPhoneStatus: () -> Unit,
    val onIncomingGoldRingChanged: (Boolean) -> Unit,
    val onIncomingNameAtTopChanged: (Boolean) -> Unit,
    val onAnswerWithVolumeChanged: (Boolean) -> Unit,
    val onDeclineWithVolumeChanged: (Boolean) -> Unit,
    val onDtmfTonesChanged: (Boolean) -> Unit,
    val onHomeShortcuts: () -> Unit,
    val onFavoritesWidget: () -> Unit,
    val onNotesWidget: () -> Unit,
    val onRecentCallsWidget: () -> Unit,
    val onExpensesWidget: () -> Unit,
    val onPasswordAuthChanged: (Boolean) -> Unit,
    val onPasswordManagerChanged: (Boolean) -> Unit,
    val onSensitiveSectionsLockChanged: (Boolean) -> Unit,
    val onAppLockChanged: (Boolean) -> Unit,
    val onAppLockTimeout: () -> Unit,
    val onContactsBackup: () -> Unit,
    val onSaveContacts: () -> Unit,
    val onShareContacts: () -> Unit,
    val onRestoreContacts: () -> Unit,
    val onExportVCard: () -> Unit,
    val onImportVCard: () -> Unit,
    val onContactRecycleBin: () -> Unit,
    val onSaveSettings: () -> Unit,
    val onRestoreSettings: () -> Unit,
    val onProtectionBackup: () -> Unit,
    val onFlipToSilenceChanged: (Boolean) -> Unit,
    val onAutoBackup: () -> Unit,
    val onStartupScreen: () -> Unit,
    val onLanguage: () -> Unit,
    val onAbout: () -> Unit,
)

internal fun filterSettingsItems(
    sections: List<SettingsSectionModel>,
    query: String,
): List<SettingsItemModel> {
    val items = sections.flatMap(SettingsSectionModel::items)
    if (query.isBlank()) return items

    return items.filter { item ->
        item.title.contains(query, ignoreCase = true) ||
            item.description?.contains(query, ignoreCase = true) == true ||
            item.currentValue?.contains(query, ignoreCase = true) == true ||
            item.searchTerms.any { it.contains(query, ignoreCase = true) }
    }
}

@Composable
internal fun buildSettingsSections(
    state: SettingsSectionsState,
    actions: SettingsSectionsActions,
): List<SettingsSectionModel> = listOf(
    SettingsSectionModel(
        key = "appearance",
        title = stringResource(R.string.appearance),
        description = stringResource(R.string.appearance_description),
        items = listOf(
            SettingsItemModel("theme", Icons.Default.DarkMode, stringResource(R.string.theme), null, actions.onTheme, state.themeValue, searchTerms = listOf(stringResource(R.string.theme_light), stringResource(R.string.theme_dark), stringResource(R.string.theme_system), stringResource(R.string.dark_mode_style_label))),
            SettingsItemModel(
                key = "accent_style",
                icon = Icons.Default.Tune,
                title = stringResource(R.string.app_appearance_title),
                description = stringResource(R.string.app_appearance_description),
                onClick = actions.onAccentStyle,
                currentValue = state.accentStyleValue,
                searchTerms = listOf(
                    stringResource(R.string.accent_usage_title),
                    stringResource(R.string.accent_usage_description),
                    stringResource(R.string.glass_effects),
                    stringResource(R.string.navigation_labels),
                ),
            ),
            SettingsItemModel("accent_color", Icons.Default.ColorLens, stringResource(R.string.accent_color), stringResource(R.string.accent_color_description), actions.onAccentColor, state.accentColorValue),
            SettingsItemModel("launcher_icon", Icons.Default.Apps, stringResource(R.string.launcher_icon_title), null, actions.onLauncherIcon, state.launcherIconValue, searchTerms = listOf(stringResource(R.string.launcher_icon_sheet_subtitle))),
            SettingsItemModel("font", Icons.Default.FontDownload, stringResource(R.string.font_type), null, actions.onFont, state.fontValue, searchTerms = listOf(stringResource(R.string.search_terms_font))),
            SettingsItemModel("font_scale", Lucide.AArrowUp, stringResource(R.string.font_scale), null, actions.onFontScale, state.fontScaleValue, searchTerms = listOf(stringResource(R.string.search_terms_font_scale))),
            SettingsItemModel("list_density", Lucide.AlignJustify, stringResource(R.string.list_density), null, actions.onListDensity, state.listDensityValue, searchTerms = listOf(stringResource(R.string.list_density_increase))),
            SettingsItemModel(
                key = "animations",
                icon = Icons.Default.Transform,
                title = stringResource(R.string.animations_settings_title),
                description = stringResource(R.string.animations_settings_description),
                onClick = actions.onAnimations,
                currentValue = state.animationsValue,
                searchTerms = listOf(stringResource(R.string.transition_speed), stringResource(R.string.transition_type)),
            ),
            SettingsItemModel("surprise_effect", Lucide.PartyPopper, stringResource(R.string.surprise_effect_title), stringResource(R.string.surprise_effect_description), actions.onSurpriseEffect, state.surpriseEffectValue),
        ),
    ),
    SettingsSectionModel(
        key = "tools",
        title = stringResource(R.string.tools_section_title),
        description = stringResource(R.string.tools_section_description),
        items = listOf(
            SettingsItemModel(
                key = "tools_visible",
                icon = Icons.Default.AppBlocking,
                title = stringResource(CoreUiR.string.tools_menu_visible_title),
                description = stringResource(CoreUiR.string.tools_menu_visible_description),
                onClick = {},
                toggle = SettingsToggleModel(state.toolsMenuVisible, actions.onToolsMenuVisibleChanged),
            ),
            SettingsItemModel("tools_customize", Icons.Default.Tune, stringResource(CoreUiR.string.tools_customize_title), stringResource(R.string.tools_customize_description), actions.onCustomizeTools),
        ),
    ),
    SettingsSectionModel(
        key = "contacts",
        title = stringResource(R.string.contacts_accounts_section),
        description = stringResource(R.string.contacts_accounts_section_description),
        items = buildList {
            if (state.hasContactsPermission) {
                add(SettingsItemModel("profile", Icons.Outlined.PersonOutline, stringResource(CoreUiR.string.profile_item), null, actions.onProfile, searchTerms = listOf(stringResource(R.string.search_terms_profile))))
            }
            add(SettingsItemModel("default_account", Icons.Default.ManageAccounts, stringResource(R.string.default_account_title), stringResource(R.string.default_account_description), actions.onDefaultAccount, state.defaultAccountValue))
            add(SettingsItemModel("tags", Lucide.Tags, stringResource(CoreUiR.string.tag_manager_title), null, actions.onTagManager, searchTerms = listOf(stringResource(R.string.search_terms_tags))))
            add(SettingsItemModel("duplicates", Lucide.UsersRound, stringResource(CoreUiR.string.duplicate_contacts_title), null, actions.onDuplicateContacts, searchTerms = listOf(stringResource(R.string.search_terms_duplicates))))
            if (state.hasContactsPermission) {
                add(SettingsItemModel("sim_contacts", Icons.Default.SimCard, stringResource(CoreUiR.string.sim_contacts_title), stringResource(R.string.sim_contacts_description), actions.onSimContacts))
            }
            add(SettingsItemModel("contact_recycle_bin", Lucide.ArchiveRestore, stringResource(CoreUiR.string.contact_recycle_bin_title), stringResource(R.string.contact_recycle_bin_description), actions.onContactRecycleBin))
            add(SettingsItemModel("blocked", Icons.Default.AppBlocking, stringResource(R.string.blocked_numbers_title), null, actions.onBlockedNumbers, state.blockedNumbersValue, searchTerms = listOf(stringResource(R.string.blocked_numbers_add_title), stringResource(R.string.blocked_numbers_unblock_confirmation_title))))
        },
    ),
    SettingsSectionModel(
        key = "calls",
        title = stringResource(R.string.calls_section),
        description = stringResource(R.string.calls_section_description),
        items = buildList {
            add(
                SettingsItemModel(
                    key = "call_appearance",
                    icon = Icons.Default.Wallpaper,
                    title = stringResource(R.string.call_appearance_title),
                    description = stringResource(R.string.call_appearance_description),
                    onClick = actions.onCallAppearance,
                    currentValue = state.callAppearanceValue,
                    searchTerms = listOf(
                        stringResource(R.string.call_answer_style_title),
                        stringResource(R.string.call_background_title),
                        stringResource(R.string.call_preview_title),
                    ) + callAppearanceOptions(state, actions).flatMap { listOfNotNull(it.title, it.description) + it.searchTerms },
                ),
            )
            add(
                SettingsItemModel(
                    key = "call_ringtone",
                    icon = Icons.Default.MusicNote,
                    title = stringResource(CoreUiR.string.ringtone),
                    description = stringResource(R.string.call_ringtone_description),
                    onClick = actions.onCallRingtone,
                    currentValue = state.callRingtoneValue,
                    searchTerms = listOf(
                        stringResource(R.string.call_ringtone_random),
                        stringResource(R.string.call_ringtone_own_title),
                        stringResource(CoreUiR.string.contact_ringtone_included),
                        stringResource(CoreUiR.string.contact_ringtone_choose),
                        stringResource(CoreUiR.string.contact_ringtone_silent),
                    ),
                ),
            )
            if (state.callSimVisible) {
                add(SettingsItemModel("call_sim", Icons.Default.SimCard, stringResource(R.string.call_sim_title), null, actions.onCallSim, state.callSimValue, searchTerms = listOf(stringResource(R.string.call_sim_sheet_subtitle))))
            }
            add(SettingsItemModel("spam_filter", Lucide.ShieldBan, stringResource(R.string.spam_filter_title), stringResource(R.string.spam_filter_description), actions.onSpamFilter, state.spamFilterValue))
            add(SettingsItemModel("speed_dial", Lucide.PhoneForwarded, stringResource(R.string.speed_dial_title), stringResource(R.string.speed_dial_description), actions.onSpeedDial, state.speedDialValue))
            add(SettingsItemModel("quick_replies", Lucide.MessageSquareReply, stringResource(R.string.quick_replies_title), stringResource(R.string.quick_replies_description), actions.onQuickReplies, state.quickRepliesValue))
            add(
                SettingsItemModel(
                    key = "vibration",
                    icon = Icons.Default.Vibration,
                    title = stringResource(R.string.vibration_settings_title),
                    description = stringResource(R.string.vibration_settings_description),
                    onClick = actions.onVibration,
                    currentValue = state.vibrationValue,
                    searchTerms = listOf(stringResource(R.string.vibration_pattern), stringResource(R.string.vibration_duration)),
                ),
            )
            add(callOptionsItem(state, actions))
        },
    ),
    SettingsSectionModel(
        key = "home",
        title = stringResource(R.string.home_shortcuts_section_title),
        description = stringResource(R.string.home_shortcuts_section_description),
        items = listOf(
            SettingsItemModel("shortcuts", Icons.AutoMirrored.Filled.AddToHomeScreen, stringResource(R.string.home_shortcuts_card_title), stringResource(R.string.home_shortcuts_card_description), actions.onHomeShortcuts),
            SettingsItemModel("favorites_widget", Icons.Default.Widgets, stringResource(CoreUiR.string.home_widget_card_title), stringResource(R.string.home_widget_card_description), actions.onFavoritesWidget),
            SettingsItemModel("notes_widget", Icons.AutoMirrored.Filled.NoteAdd, stringResource(CoreUiR.string.notes_widget_card_title), stringResource(R.string.notes_widget_card_description), actions.onNotesWidget),
            SettingsItemModel("recent_calls_widget", Icons.Default.History, stringResource(CoreUiR.string.recent_calls_widget_card_title), stringResource(R.string.recent_calls_widget_card_description), actions.onRecentCallsWidget),
            SettingsItemModel("expenses_widget", Icons.Default.Savings, stringResource(CoreUiR.string.expenses_widget_card_title), stringResource(R.string.expenses_widget_card_description), actions.onExpensesWidget),
        ),
    ),
    SettingsSectionModel(
        key = "security",
        title = stringResource(R.string.security_settings),
        description = stringResource(R.string.security_settings_description),
        items = buildList {
            add(SettingsItemModel("app_lock", Lucide.LockKeyhole, stringResource(R.string.app_lock_setting_title), stringResource(R.string.app_lock_setting_description), {}, toggle = SettingsToggleModel(state.appLockEnabled, actions.onAppLockChanged)))
            if (state.appLockEnabled) {
                add(SettingsItemModel("app_lock_timeout", Lucide.Timer, stringResource(R.string.app_lock_timeout_title), stringResource(R.string.app_lock_timeout_description), actions.onAppLockTimeout, state.appLockTimeoutValue))
            }
            addAll(securityItems(state, actions))
        },
    ),
    SettingsSectionModel(
        key = "backup",
        title = stringResource(R.string.backup_section),
        description = stringResource(R.string.backup_section_description),
        items = listOf(
            contactsBackupItem(actions),
            SettingsItemModel("export_vcard", Lucide.FileOutput, stringResource(R.string.vcard_export_title), stringResource(R.string.vcard_export_description), actions.onExportVCard),
            SettingsItemModel("import_vcard", Lucide.FileInput, stringResource(R.string.vcard_import_title), stringResource(R.string.vcard_import_description), actions.onImportVCard),
            SettingsItemModel("save_settings", Lucide.Download, stringResource(R.string.save_settings_title), stringResource(R.string.save_settings_description), actions.onSaveSettings),
            SettingsItemModel("restore_settings", Lucide.Upload, stringResource(R.string.restore_settings_title), stringResource(R.string.restore_settings_description), actions.onRestoreSettings),
            SettingsItemModel("protection_backup", Lucide.DatabaseBackup, stringResource(R.string.full_backup_title), stringResource(R.string.protection_backup_description), actions.onProtectionBackup),
            SettingsItemModel("auto_backup", Lucide.CalendarClock, stringResource(R.string.auto_backup_title), stringResource(R.string.auto_backup_description), actions.onAutoBackup, state.autoBackupValue),
        ),
    ),
    SettingsSectionModel(
        key = "general",
        title = stringResource(R.string.general_section),
        description = stringResource(R.string.general_section_description),
        items = listOf(
            SettingsItemModel("startup", Icons.Default.Home, stringResource(R.string.startup_screen_title), null, actions.onStartupScreen, state.startupScreenValue, searchTerms = listOf(stringResource(R.string.search_terms_startup))),
            SettingsItemModel("language", Lucide.Languages, stringResource(R.string.app_language_title), null, actions.onLanguage, state.languageValue),
            SettingsItemModel("phone_status", Icons.Default.SecurityUpdateGood, stringResource(R.string.status_resume), stringResource(R.string.phone_status_description), actions.onPhoneStatus),
            SettingsItemModel("about", Lucide.BadgeInfo, stringResource(R.string.about_title_item), null, actions.onAbout, searchTerms = listOf(stringResource(R.string.about_developer_title), stringResource(R.string.about_developer_email), stringResource(R.string.about_license))),
        ),
    ),
)

@Composable
private fun securityItems(
    state: SettingsSectionsState,
    actions: SettingsSectionsActions,
): List<SettingsItemModel> = listOf(
    SettingsItemModel("biometrics", Icons.Default.Fingerprint, stringResource(CoreUiR.string.security_biometrics), stringResource(R.string.biometrics_protection), {}, toggle = SettingsToggleModel(state.passwordAuthEnabled, actions.onPasswordAuthChanged)),
    SettingsItemModel("passwords", Lucide.KeyRound, stringResource(CoreUiR.string.passwords_item), stringResource(R.string.password_manager_switch), {}, toggle = SettingsToggleModel(state.passwordManagerEnabled, actions.onPasswordManagerChanged)),
    SettingsItemModel("sensitive_lock", Lucide.ShieldCheck, stringResource(R.string.expenses_lock_title), stringResource(R.string.expenses_lock_description), {}, toggle = SettingsToggleModel(state.sensitiveSectionsLockEnabled, actions.onSensitiveSectionsLockChanged)),
)

@Composable
internal fun callOptionItems(
    state: SettingsSectionsState,
    actions: SettingsSectionsActions,
): List<SettingsItemModel> = buildList {
    val fullScreen = state.incomingCallDisplay == IncomingCallDisplay.FULL_SCREEN
    val needsFullScreen = stringResource(R.string.volume_keys_need_full_screen)
    add(
        SettingsItemModel(
            key = "volume_answer",
            icon = Icons.AutoMirrored.Filled.VolumeUp,
            title = stringResource(R.string.answer_with_volume_title),
            description = if (fullScreen) stringResource(R.string.answer_with_volume_description) else needsFullScreen,
            onClick = {},
            toggle = SettingsToggleModel(
                checked = fullScreen && state.answerWithVolumeUpEnabled,
                onCheckedChange = actions.onAnswerWithVolumeChanged,
                enabled = fullScreen,
            ),
        ),
    )
    add(
        SettingsItemModel(
            key = "volume_decline",
            icon = Icons.AutoMirrored.Filled.VolumeDown,
            title = stringResource(R.string.decline_with_volume_title),
            description = if (fullScreen) stringResource(R.string.decline_with_volume_description) else needsFullScreen,
            onClick = {},
            toggle = SettingsToggleModel(
                checked = fullScreen && state.declineWithVolumeDownEnabled,
                onCheckedChange = actions.onDeclineWithVolumeChanged,
                enabled = fullScreen,
            ),
        ),
    )
    state.flipToSilenceEnabled?.let { enabled ->
        add(SettingsItemModel("flip_to_silence", Lucide.BellOff, stringResource(R.string.flip_to_silence_title), stringResource(R.string.flip_to_silence_description), {}, toggle = SettingsToggleModel(enabled, actions.onFlipToSilenceChanged)))
    }
    add(SettingsItemModel("dtmf", Lucide.Volume2, stringResource(R.string.dtmf_tones_title), null, {}, toggle = SettingsToggleModel(state.dtmfTonesEnabled, actions.onDtmfTonesChanged), searchTerms = listOf(stringResource(R.string.search_terms_dtmf))))
}

@Composable
internal fun callAppearanceOptions(
    state: SettingsSectionsState,
    actions: SettingsSectionsActions,
): List<SettingsItemModel> = buildList {
    if (state.ringAnswerStyleSelected) {
        add(SettingsItemModel("incoming_gold_ring", Icons.Default.RadioButtonUnchecked, stringResource(R.string.incoming_gold_ring_title), stringResource(R.string.incoming_gold_ring_description), {}, toggle = SettingsToggleModel(state.incomingGoldRingEnabled, actions.onIncomingGoldRingChanged)))
    }
    add(SettingsItemModel("incoming_name_top", Icons.Default.VerticalAlignTop, stringResource(R.string.incoming_name_at_top_title), stringResource(R.string.incoming_name_at_top_description), {}, toggle = SettingsToggleModel(state.incomingNameAtTopEnabled, actions.onIncomingNameAtTopChanged)))
}

@Composable
private fun callOptionsItem(
    state: SettingsSectionsState,
    actions: SettingsSectionsActions,
): SettingsItemModel {
    val options = callOptionItems(state, actions)
    return SettingsItemModel(
        key = "call_options",
        icon = Icons.Default.SettingsPhone,
        title = stringResource(R.string.call_options_title),
        description = stringResource(R.string.call_options_description),
        onClick = actions.onCallOptions,
        currentValue = stringResource(
            R.string.call_options_value,
            options.count { it.toggle?.checked == true },
            options.size,
        ),
        searchTerms = options.flatMap { listOfNotNull(it.title, it.description) + it.searchTerms } + listOf(
            stringResource(R.string.incoming_call_display_title),
            stringResource(R.string.incoming_call_display_pop_up),
            stringResource(R.string.incoming_call_display_full_screen),
            stringResource(R.string.incoming_call_immersive_title),
        ),
    )
}

@Composable
internal fun contactsBackupItems(actions: SettingsSectionsActions): List<SettingsItemModel> = listOf(
    SettingsItemModel("save_contacts", Lucide.SaveAll, stringResource(R.string.extras_save_contacts), stringResource(R.string.save_contacts_description), actions.onSaveContacts),
    SettingsItemModel("share_contacts", Icons.Default.Share, stringResource(R.string.extras_share_contacts), stringResource(R.string.share_contacts_description), actions.onShareContacts),
    SettingsItemModel("restore_contacts", Icons.Default.SettingsBackupRestore, stringResource(CoreUiR.string.extras_restore_contacts), stringResource(R.string.restore_contacts_description), actions.onRestoreContacts),
)

@Composable
private fun contactsBackupItem(actions: SettingsSectionsActions): SettingsItemModel {
    val options = contactsBackupItems(actions)
    return SettingsItemModel(
        key = "contacts_backup",
        icon = Lucide.SaveAll,
        title = stringResource(R.string.contacts_backup_title),
        description = stringResource(R.string.contacts_backup_description),
        onClick = actions.onContactsBackup,
        searchTerms = options.flatMap { listOfNotNull(it.title, it.description) + it.searchTerms } + listOf(
            stringResource(R.string.incoming_call_display_title),
            stringResource(R.string.incoming_call_display_pop_up),
            stringResource(R.string.incoming_call_display_full_screen),
            stringResource(R.string.incoming_call_immersive_title),
        ),
    )
}
