package com.bookverse.contacts.data.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ToolsOrderConfigTest {
    @Test
    fun shouldHideToolsMenuForNewInstallDefault() {
        val config = ToolsOrderConfig.default()

        assertTrue(config.toolsMenuHidden)
        assertEquals(config.items.toSet(), config.hiddenItems.toSet())
        assertEquals(ToolsPreset.ESSENTIAL_PHONE, config.matchingPreset())
    }

    @Test
    fun shouldKeepCustomOrderWhenApplyingPhoneAndOrganizePreset() {
        val config = ToolsOrderConfig.default().copy(items = listOf("voice", "notes", "games"))

        val presetConfig = config.applyPreset(ToolsPreset.PHONE_AND_ORGANIZE)

        assertEquals(listOf("voice", "notes", "games"), presetConfig.items)
        assertEquals(listOf("games"), presetConfig.hiddenItems)
        assertTrue(!presetConfig.toolsMenuHidden)
    }

    @Test
    fun organizeShowsPasswordsAndExpensesAndHidesLeisure() {
        val config = ToolsOrderConfig.default().applyPreset(ToolsPreset.PHONE_AND_ORGANIZE)

        assertEquals(setOf("games", "paint", "menstrual_calendar"), config.hiddenItems.toSet())
        assertEquals(ToolsPreset.PHONE_AND_ORGANIZE, config.matchingPreset())
    }

    @Test
    fun theOrganizePresetSavedBeforeKeepsItsToolsAndShowsAsCustom() {
        val hiddenBefore = listOf("expense_manager", "games", "paint", "passwords", "menstrual_calendar")
        val saved = ToolsOrderConfig.default().copy(hiddenItems = hiddenBefore, toolsMenuHidden = false)

        val restored = requireNotNull(ToolsOrderConfig.fromJson(saved.toJson()))

        assertEquals(hiddenBefore, restored.hiddenItems)
        assertNull(restored.matchingPreset())
    }

    @Test
    fun shouldShowEveryToolWhenApplyingEverythingPreset() {
        val config = ToolsOrderConfig.default()

        val presetConfig = config.applyPreset(ToolsPreset.EVERYTHING)

        assertTrue(!presetConfig.toolsMenuHidden)
        assertTrue(presetConfig.hiddenItems.isEmpty())
        assertEquals(ToolsPreset.EVERYTHING, presetConfig.matchingPreset())
    }

    @Test
    fun shouldNotMatchAPresetAfterChoosingToolsIndividually() {
        val customConfig = ToolsOrderConfig.default()
            .applyPreset(ToolsPreset.EVERYTHING)
            .withToolHidden("notes", true)

        assertNull(customConfig.matchingPreset())
    }

    @Test
    fun shouldEnableFirstToolWhenShowingAnEmptyToolsMenu() {
        val config = ToolsOrderConfig.default()

        val visibleConfig = config.withMenuHidden(false)

        assertTrue(!visibleConfig.toolsMenuHidden)
        assertEquals("notes", visibleConfig.items.first { it !in visibleConfig.hiddenItems })
    }

    @Test
    fun shouldHideToolsMenuWhenLastVisibleToolIsDisabled() {
        val config = ToolsOrderConfig.default()
            .withMenuHidden(false)

        val hiddenConfig = config.withToolHidden("notes", true)

        assertTrue(hiddenConfig.toolsMenuHidden)
        assertEquals(hiddenConfig.items.toSet(), hiddenConfig.hiddenItems.toSet())
    }

    @Test
    fun turningOnAToolShowsTheHiddenMenuAndTurningOneOffKeepsItHidden() {
        val essential = ToolsOrderConfig.default()
        assertFalse(essential.withToolHidden("notes", false).toolsMenuHidden)

        val hiddenMenu = essential.applyPreset(ToolsPreset.EVERYTHING).withMenuHidden(true)
        assertTrue(hiddenMenu.withToolHidden("notes", true).toolsMenuHidden)
    }

    @Test
    fun shouldHideToolsMenuWhenOnlyVisibleToolIsUnavailable() {
        val config = ToolsOrderConfig.default().copy(
            hiddenItems = ToolsOrderConfig.default().items - "passwords",
            toolsMenuHidden = false
        )

        val normalizedConfig = config.normalized(setOf("passwords"))

        assertTrue(normalizedConfig.toolsMenuHidden)
    }

    @Test
    fun shouldRemoveRetiredAcademicToolFromStoredConfiguration() {
        val config = ToolsOrderConfig.fromJson(
            """
            {
              "items": ["academic_manager", "notes"],
              "hiddenItems": ["academic_manager"],
              "toolsMenuHidden": false
            }
            """.trimIndent()
        )

        requireNotNull(config)
        assertEquals(listOf("notes"), config.items)
        assertTrue("academic_manager" !in config.hiddenItems)
    }

    @Test
    fun reorderingTheShownToolsKeepsTheUnavailableOneInItsPlace() {
        val config = ToolsOrderConfig(items = listOf("notes", "passwords", "games", "paint"))

        val reordered = config.withShownOrder(listOf("paint", "notes", "games"))

        assertEquals(listOf("paint", "passwords", "notes", "games"), reordered.items)
    }

    @Test
    fun reorderingAddsShownToolsThatWereNotSavedYet() {
        val config = ToolsOrderConfig(items = listOf("notes", "games"))

        assertEquals(listOf("pomodoro", "notes", "games"), config.withShownOrder(listOf("pomodoro", "notes", "games")).items)
    }
}
