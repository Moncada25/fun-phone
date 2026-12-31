package com.bookverse.contacts.domain.navigation

import com.bookverse.contacts.data.model.ToolsOrderConfig

object StartupDestinationPolicy {
    private const val FAVORITES_TAB = "favorites"
    const val CONTACTS_TAB = "contacts"
    private const val HISTORY_TAB = "history"
    const val TOOLS_TAB = "extras"
    private val phoneTabs = listOf(FAVORITES_TAB, CONTACTS_TAB, HISTORY_TAB)

    fun options(toolsOrder: ToolsOrderConfig): List<String> =
        if (toolsOrder.toolsMenuHidden) phoneTabs else phoneTabs + TOOLS_TAB

    fun effectiveTab(startupScreen: String, toolsOrder: ToolsOrderConfig): String =
        startupScreen.takeIf { it in options(toolsOrder) } ?: CONTACTS_TAB

    fun backHomeTab(effectiveTab: String): String =
        if (effectiveTab == TOOLS_TAB) TOOLS_TAB else FAVORITES_TAB
}
