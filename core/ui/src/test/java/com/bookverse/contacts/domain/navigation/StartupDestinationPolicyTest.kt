package com.bookverse.contacts.domain.navigation

import com.bookverse.contacts.data.model.ToolsOrderConfig
import com.bookverse.contacts.data.model.ToolsPreset
import org.junit.Assert.assertEquals
import org.junit.Test

class StartupDestinationPolicyTest {
    private val everything = ToolsOrderConfig.default().applyPreset(ToolsPreset.EVERYTHING)

    @Test
    fun onlyTheNavigationBarTabsAreOffered() {
        val tabs = listOf("favorites", "contacts", "history", "extras")

        assertEquals(tabs, StartupDestinationPolicy.options(everything))
        tabs.forEach { tab -> assertEquals(tab, StartupDestinationPolicy.effectiveTab(tab, everything)) }
    }

    @Test
    fun aHiddenToolsTabOffersOnlyThePhoneTabs() {
        val hiddenMenu = everything.withMenuHidden(true)

        assertEquals(listOf("favorites", "contacts", "history"), StartupDestinationPolicy.options(hiddenMenu))
        assertEquals("contacts", StartupDestinationPolicy.effectiveTab("extras", hiddenMenu))
    }

    @Test
    fun aStoredValueThatIsNotATabFallsBackToContacts() {
        listOf("notes", "passwords", "not-a-screen").forEach { stored ->
            assertEquals("contacts", StartupDestinationPolicy.effectiveTab(stored, everything))
        }
    }

    @Test
    fun backEndsInToolsOnlyWhenTheAppStartsThere() {
        assertEquals("extras", StartupDestinationPolicy.backHomeTab("extras"))
        assertEquals("favorites", StartupDestinationPolicy.backHomeTab("contacts"))
    }
}
