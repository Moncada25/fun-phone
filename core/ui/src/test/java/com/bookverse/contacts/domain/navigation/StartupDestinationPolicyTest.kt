package com.bookverse.contacts.domain.navigation

import com.bookverse.contacts.data.model.ToolsOrderConfig
import com.bookverse.contacts.data.model.ToolsPreset
import com.bookverse.contacts.utils.SecondaryScreen
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StartupDestinationPolicyTest {
    private val everything = ToolsOrderConfig.default().applyPreset(ToolsPreset.EVERYTHING)

    private fun effective(
        startupScreen: String,
        toolsOrder: ToolsOrderConfig = everything,
        vault: Boolean = true,
    ) = StartupDestinationPolicy.effectiveScreen(startupScreen, toolsOrder, vault)

    @Test
    fun everyTabOpensAloneAndToolsOpenOverTheirTab() {
        listOf("favorites", "contacts", "history", "extras").forEach { tab ->
            assertEquals(StartupDestination(tab), StartupDestinationPolicy.destination(effective(tab)))
        }
        assertEquals(StartupDestination("extras", SecondaryScreen.NOTES), StartupDestinationPolicy.destination(effective("notes")))
        assertEquals(
            StartupDestination("extras", SecondaryScreen.PASSWORD_LIST),
            StartupDestinationPolicy.destination(effective("passwords")),
        )
    }

    @Test
    fun aHiddenToolFallsBackToContactsAndIsNotOffered() {
        val withoutNotes = everything.withToolHidden("notes", true)

        assertEquals("contacts", effective("notes", withoutNotes))
        assertEquals("passwords", effective("passwords", withoutNotes))
        assertFalse("notes" in StartupDestinationPolicy.options(withoutNotes, passwordManagerEnabled = true))
    }

    @Test
    fun aHiddenToolsTabOffersOnlyThePhoneTabs() {
        val hiddenMenu = everything.withMenuHidden(true)

        assertEquals("contacts", effective("notes", hiddenMenu))
        assertEquals(
            listOf("favorites", "contacts", "history"),
            StartupDestinationPolicy.options(hiddenMenu, passwordManagerEnabled = true),
        )
        assertEquals("contacts", effective("extras", hiddenMenu))
    }

    @Test
    fun aDisabledVaultFallsBackToContactsWithoutAffectingNotes() {
        assertEquals("contacts", effective("passwords", vault = false))
        assertEquals("notes", effective("notes", vault = false))
    }

    @Test
    fun anUnknownStoredValueFallsBackToContacts() {
        assertEquals("contacts", effective("not-a-screen"))
    }

    @Test
    fun backEndsInToolsWhenTheAppStartsInToolsOrInOneOfThem() {
        assertEquals("extras", StartupDestinationPolicy.backHomeTab("notes"))
        assertEquals("extras", StartupDestinationPolicy.backHomeTab("passwords"))
        assertEquals("favorites", StartupDestinationPolicy.backHomeTab("contacts"))
        assertEquals("extras", StartupDestinationPolicy.backHomeTab("extras"))
    }

    @Test
    fun onlyTheLandingScreensCountAsStartupTools() {
        assertTrue(StartupDestinationPolicy.isStartupTool(SecondaryScreen.NOTES))
        assertTrue(StartupDestinationPolicy.isStartupTool(SecondaryScreen.PASSWORD_LIST))
        assertFalse(StartupDestinationPolicy.isStartupTool(SecondaryScreen.NOTE))
    }
}
