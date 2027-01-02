package com.bookverse.contacts.ui.screens.settings

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import com.bookverse.contacts.data.model.ToolsOrderConfig
import com.bookverse.contacts.data.model.ToolsPreset
import com.bookverse.contacts.domain.navigation.StartupDestinationPolicy
import com.bookverse.contacts.feature.settings.R
import com.bookverse.contacts.settings.FONT_SCALE_MAX_PERCENT
import com.bookverse.contacts.settings.FONT_SCALE_MIN_PERCENT
import com.bookverse.contacts.settings.TransitionType
import com.bookverse.contacts.ui.theme.AccentBarStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import com.bookverse.contacts.core.ui.R as CoreUiR

class SettingsPreferencePolicyTest {
    @Test
    fun shouldResolveEveryTransitionToADistinctLabel() {
        val labels = TransitionType.entries.map(::transitionTypeLabelRes)

        assertEquals(TransitionType.entries.size, labels.toSet().size)
    }

    @Test
    fun shouldPreserveSafeFallbacksForStoredStringValues() {
        assertEquals(CoreUiR.string.tab_contacts, startupScreenLabelRes("unknown"))
        assertEquals(R.string.call_answer_style_ring, callAnswerStyleLabelRes("unknown"))
        assertEquals(R.string.call_answer_style_vertical, callAnswerStyleLabelRes("vertical"))
        assertEquals(R.string.call_answer_style_ring, callAnswerStyleLabelRes("ring"))
        assertEquals(R.string.vibration_pattern_simple, vibrationPatternLabelRes("unknown"))
        assertNotEquals(startupScreenLabelRes("favorites"), startupScreenLabelRes("contacts"))
    }

    @Test
    fun shouldGiveEveryOfferedStartupScreenADistinctLabel() {
        val everything = ToolsOrderConfig.default().applyPreset(ToolsPreset.EVERYTHING)
        val options = StartupDestinationPolicy.options(everything)

        assertEquals(listOf("favorites", "contacts", "history", "extras"), options)
        assertEquals(options.size, options.map(::startupScreenLabelRes).toSet().size)
    }

    @Test
    fun shouldOfferTheGoldRingOnlyForTheCircleStyle() {
        assertEquals(listOf("ring"), CALL_ANSWER_STYLE_OPTIONS.filter(::isRingAnswerStyle))
        assertEquals(true, isRingAnswerStyle("unknown"))
    }

    @Test
    fun shouldGiveEveryCallAnswerStyleADistinctLabel() {
        val labels = CALL_ANSWER_STYLE_OPTIONS.map(::callAnswerStyleLabelRes)

        assertEquals(listOf("ring", "swipe", "vertical", "buttons", "hold"), CALL_ANSWER_STYLE_OPTIONS)
        assertEquals(CALL_ANSWER_STYLE_OPTIONS.size, labels.toSet().size)
    }

    @Test
    fun shouldConvertSupportedFontScalesToWholePercentages() {
        assertEquals(listOf(80, 90, 100, 110, 120), listOf(0.8f, 0.9f, 1f, 1.1f, 1.2f).map(::fontScalePercent))
    }

    @Test
    fun shouldKeepEveryOnePercentFontScaleStepExact() {
        val percents = (FONT_SCALE_MIN_PERCENT..FONT_SCALE_MAX_PERCENT).toList()

        assertEquals(percents, percents.map { percent -> fontScalePercent(percent / 100f) })
    }

    @Test
    fun shouldSearchTitlesDescriptionsAndCurrentValuesFromTheSameModels() {
        val section = SettingsSectionModel(
            key = "appearance",
            title = "Appearance",
            description = "Visual options",
            items = listOf(
                SettingsItemModel(
                    key = "theme",
                    icon = Icons.Default.Settings,
                    title = "Theme",
                    description = "Choose the interface theme",
                    currentValue = "System · AMOLED",
                    onClick = {},
                ),
            ),
        )

        assertEquals("theme", filterSettingsItems(listOf(section), "amoled").single().key)
        assertEquals("theme", filterSettingsItems(listOf(section), "interface").single().key)
        assertEquals("theme", filterSettingsItems(listOf(section), "theme").single().key)
    }

    @Test
    fun shouldFindSettingsWithoutDescriptionByTheirSearchTerms() {
        val section = SettingsSectionModel(
            key = "appearance",
            title = "Appearance",
            description = "Visual options",
            items = listOf(
                SettingsItemModel(
                    key = "font",
                    icon = Icons.Default.Settings,
                    title = "Font type",
                    description = null,
                    onClick = {},
                    searchTerms = listOf("typeface, typography"),
                ),
            ),
        )

        assertEquals("font", filterSettingsItems(listOf(section), "typography").single().key)
        assertEquals(emptyList<SettingsItemModel>(), filterSettingsItems(listOf(section), "wallpaper"))
    }

    @Test
    fun shouldFindMergedSettingsByTheNamesOfTheOptionsTheyNowContain() {
        val section = SettingsSectionModel(
            key = "calls",
            title = "Calls",
            description = "Call options",
            items = listOf(
                SettingsItemModel(
                    key = "call_options",
                    icon = Icons.Default.Settings,
                    title = "Call options",
                    description = "Immersive incoming call, volume keys and dial tones",
                    onClick = {},
                    searchTerms = listOf("Answer with volume", "Decline with volume"),
                ),
                SettingsItemModel(
                    key = "spam_filter",
                    icon = Icons.Default.Settings,
                    title = "Spam filter",
                    description = "Block unwanted calls",
                    onClick = {},
                ),
            ),
        )

        assertEquals("call_options", filterSettingsItems(listOf(section), "decline with").single().key)
        assertEquals("call_options", filterSettingsItems(listOf(section), "ANSWER WITH VOLUME").single().key)
        assertEquals(emptyList<SettingsItemModel>(), filterSettingsItems(listOf(section), "wallpaper"))
    }

    @Test
    fun shouldListEveryThemeStyleOnceWithModernLastSoItsOptionsUnfoldBelowIt() {
        assertEquals(AccentBarStyle.entries.toSet(), THEME_STYLE_SHEET_ORDER.toSet())
        assertEquals(AccentBarStyle.entries.size, THEME_STYLE_SHEET_ORDER.size)
        assertEquals(AccentBarStyle.MODERN, THEME_STYLE_SHEET_ORDER.last())
    }

    @Test
    fun shouldListEveryVibrationPatternIncludingOff() {
        assertEquals(R.string.off, vibrationPatternLabelRes(VIBRATION_PATTERN_OFF))
    }
}
