package com.bookverse.contacts.ui.screens.settings

import com.bookverse.contacts.data.model.ToolsPreset
import com.bookverse.contacts.domain.navigation.StartupDestinationPolicy

enum class OnboardingPurpose(
    val preset: ToolsPreset,
    val startupScreen: String,
    val needsPhoneSetup: Boolean,
) {
    PHONE(ToolsPreset.ESSENTIAL_PHONE, StartupDestinationPolicy.CONTACTS_TAB, needsPhoneSetup = true),
    TOOLS(ToolsPreset.EVERYTHING, StartupDestinationPolicy.TOOLS_TAB, needsPhoneSetup = false),
    EVERYTHING(ToolsPreset.EVERYTHING, StartupDestinationPolicy.CONTACTS_TAB, needsPhoneSetup = true),
}
