package com.bookverse.contacts.domain.navigation

import com.bookverse.contacts.data.model.ToolsOrderConfig
import com.bookverse.contacts.utils.SecondaryScreen

data class StartupDestination(
    val tab: String,
    val secondaryScreen: SecondaryScreen? = null,
)

object StartupDestinationPolicy {
    const val NOTES = "notes"
    const val PASSWORDS = "passwords"
    private const val FAVORITES_TAB = "favorites"
    const val CONTACTS_TAB = "contacts"
    private const val HISTORY_TAB = "history"
    const val TOOLS_TAB = "extras"
    private val phoneTabs = listOf(FAVORITES_TAB, CONTACTS_TAB, HISTORY_TAB)
    private val toolScreens = linkedMapOf(
        NOTES to SecondaryScreen.NOTES,
        PASSWORDS to SecondaryScreen.PASSWORD_LIST,
    )

    fun options(toolsOrder: ToolsOrderConfig, passwordManagerEnabled: Boolean): List<String> =
        if (toolsOrder.toolsMenuHidden) {
            phoneTabs
        } else {
            phoneTabs + TOOLS_TAB + toolScreens.keys.filter { tool ->
                tool !in toolsOrder.hiddenItems && (tool != PASSWORDS || passwordManagerEnabled)
            }
        }

    fun effectiveScreen(
        startupScreen: String,
        toolsOrder: ToolsOrderConfig,
        passwordManagerEnabled: Boolean,
    ): String = startupScreen.takeIf { it in options(toolsOrder, passwordManagerEnabled) } ?: CONTACTS_TAB

    fun destination(effectiveScreen: String): StartupDestination {
        val toolScreen = toolScreens[effectiveScreen]
        return if (toolScreen == null) StartupDestination(effectiveScreen) else StartupDestination(TOOLS_TAB, toolScreen)
    }

    fun backHomeTab(effectiveScreen: String): String =
        if (effectiveScreen == TOOLS_TAB || effectiveScreen in toolScreens) TOOLS_TAB else FAVORITES_TAB

    fun isStartupTool(screen: SecondaryScreen): Boolean = screen in toolScreens.values
}
