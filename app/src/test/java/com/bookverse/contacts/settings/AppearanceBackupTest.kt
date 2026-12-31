package com.bookverse.contacts.settings

import com.bookverse.contacts.data.model.AppSettingsBackup
import com.bookverse.contacts.data.model.ToolsOrderConfig
import com.bookverse.contacts.ui.theme.AccentBarStyle
import com.google.gson.JsonParser
import org.junit.Assert.assertEquals
import org.junit.Test

class AppearanceBackupTest {
    @Test
    fun everyStyleAndNewSeedSurvivesExportAndImport() {
        AccentBarStyle.entries.forEach { style ->
            listOf("sage", "petrol", "terracotta", "mauve", "sand", "graphite").forEach { seed ->
                val original = backup().copy(accentBarStyle = style.name, accentColorName = seed)
                assertEquals(original, AppSettingsBackup.fromJson(original.toJson()))
            }
        }
    }

    @Test
    fun customSeedAndDarkVariantArePreserved() {
        val original = backup().copy(accentColorName = "custom", customAccentColor = "12345678", darkModeStyle = "DIM")
        assertEquals(original, AppSettingsBackup.fromJson(original.toJson()))
    }

    @Test
    fun aToolAsStartupScreenSurvivesExport() {
        listOf("notes", "passwords").forEach { screen ->
            assertEquals(screen, AppSettingsBackup.fromJson(backup().copy(startupScreen = screen).toJson())?.startupScreen)
        }
    }

    @Test
    fun theToolsGridSurvivesExportAndOldBackupsUseTheList() {
        val original = backup().copy(toolsViewMode = "GRID")
        assertEquals(original, AppSettingsBackup.fromJson(original.toJson()))

        val json = JsonParser.parseString(original.toJson()).asJsonObject
        json.remove("toolsViewMode")
        assertEquals("LIST", AppSettingsBackup.fromJson(json.toString())?.toolsViewMode)
    }

    @Test
    fun oldBackupsKeepTheirExplicitStyleAndDefaultMissingDarkVariant() {
        val json = JsonParser.parseString(backup().copy(accentBarStyle = "MINIMAL").toJson()).asJsonObject
        json.remove("darkModeStyle")
        json.remove("customAccentColor")
        val imported = AppSettingsBackup.fromJson(json.toString())
        assertEquals("AMOLED", imported?.darkModeStyle)
        assertEquals("MINIMAL", imported?.accentBarStyle)
    }

    @Test
    fun dockIconAnimationsSurviveExportAndStayOffInOldBackups() {
        val original = backup().copy(dockIconAnimations = true)
        assertEquals(original, AppSettingsBackup.fromJson(original.toJson()))

        val json = JsonParser.parseString(backup().toJson()).asJsonObject
        json.remove("dockIconAnimations")
        assertEquals(false, AppSettingsBackup.fromJson(json.toString())?.dockIconAnimations)
    }

    @Test
    fun dockTapFeedbackSurvivesExportAndIsOnInOldBackups() {
        val original = backup().copy(dockTapFeedback = false)
        assertEquals(original, AppSettingsBackup.fromJson(original.toJson()))

        val json = JsonParser.parseString(backup().toJson()).asJsonObject
        json.remove("dockTapFeedback")
        assertEquals(true, AppSettingsBackup.fromJson(json.toString())?.dockTapFeedback)
    }

    @Test
    fun incomingCallAppearanceSurvivesExportAndStaysOffInOldBackups() {
        val original = backup().copy(incomingGoldRing = true, incomingNameAtTop = true)
        assertEquals(original, AppSettingsBackup.fromJson(original.toJson()))

        val json = JsonParser.parseString(original.toJson()).asJsonObject
        json.remove("incomingGoldRing")
        json.remove("incomingNameAtTop")
        val imported = AppSettingsBackup.fromJson(json.toString())
        assertEquals(false, imported?.incomingGoldRing)
        assertEquals(false, imported?.incomingNameAtTop)
    }

    @Test
    fun navigationLabelModeSurvivesExportAndImport() {
        NavigationLabelMode.entries.forEach { mode ->
            val original = backup().copy(navigationLabelMode = mode.name)
            assertEquals(original, AppSettingsBackup.fromJson(original.toJson()))
        }
    }

    @Test
    fun surpriseEffectSurvivesExportAndIsConfettiInOldOrUnknownBackups() {
        SurpriseEffect.entries.forEach { effect ->
            val original = backup().copy(surpriseEffect = effect.name)
            assertEquals(original, AppSettingsBackup.fromJson(original.toJson()))
        }

        val json = JsonParser.parseString(backup().toJson()).asJsonObject
        json.addProperty("surpriseEffect", "LASERS")
        assertEquals(SurpriseEffect.CONFETTI.name, AppSettingsBackup.fromJson(json.toString())?.surpriseEffect)
        json.remove("surpriseEffect")
        assertEquals(SurpriseEffect.CONFETTI.name, AppSettingsBackup.fromJson(json.toString())?.surpriseEffect)
    }

    @Test
    fun oldBackupsWithoutNavigationLabelModeKeepLabelsVisible() {
        val json = JsonParser.parseString(backup().toJson()).asJsonObject
        json.remove("navigationLabelMode")
        val imported = AppSettingsBackup.fromJson(json.toString())
        assertEquals(NavigationLabelMode.ALWAYS.name, imported?.navigationLabelMode)
    }

    @Test
    fun aBackupWithoutOptionalFieldsImportsTheirDefaults() {
        val json = JsonParser.parseString(backup().toJson()).asJsonObject
        listOf("fontScale", "listDensity", "callAnswerStyle", "defaultContactAccountType").forEach(json::remove)

        val imported = AppSettingsBackup.fromJson(json.toString())

        assertEquals(1f, imported?.fontScale)
        assertEquals("NORMAL", imported?.listDensity)
        assertEquals(backup().callAnswerStyle, imported?.callAnswerStyle)
        assertEquals(null, imported?.defaultContactAccountType)
    }

    @Test
    fun outOfRangeValuesAreBroughtBackIntoRange() {
        val json = JsonParser.parseString(backup().toJson()).asJsonObject
        json.addProperty("fontScale", 0)
        json.addProperty("favoritesColumns", 9)
        json.addProperty("vibrationDuration", -5)

        val imported = AppSettingsBackup.fromJson(json.toString())

        assertEquals(1f, imported?.fontScale)
        assertEquals(3, imported?.favoritesColumns)
        assertEquals(0, imported?.vibrationDuration)
        assertEquals(1.5f, AppSettingsBackup.clampFontScale(4f))
        assertEquals(0.8f, AppSettingsBackup.clampFontScale(0.2f))
    }

    @Test
    fun aBackupMissingARequiredFieldIsRejected() {
        for (key in listOf("toolsOrder", "favoritesCustomOrder", "expenseCurrency")) {
            val json = JsonParser.parseString(backup().toJson()).asJsonObject
            json.remove(key)

            assertEquals(key, null, AppSettingsBackup.fromJson(json.toString()))
        }
    }

    @Test
    fun theDefaultContactAccountKeepsItsType() {
        val original = backup().copy(defaultContactAccount = "ada@example.com", defaultContactAccountType = "com.google")

        assertEquals("com.google", AppSettingsBackup.fromJson(original.toJson())?.defaultContactAccountType)
    }

    private fun backup() = AppSettingsBackup(
        accentColorName = "sage", fontType = "manrope", animationSpeed = "NORMAL",
        vibrationDuration = 50, vibrationPattern = "simple", themeMode = "LIGHT",
        transitionType = "SLIDE", defaultDialerConsent = false, passwordManagerEnabled = true,
        sensitiveSectionsLockEnabled = false, defaultContactAccount = "local", favoritesColumns = 2,
        favoritesSortOrder = "ALPHABETICAL", favoritesCustomOrder = emptyList(),
        accentBarStyle = "MODERN", appLanguage = "system", expenseCurrency = "COP",
        toolsOrder = ToolsOrderConfig.default(), startupScreen = "contacts",
    )
}
