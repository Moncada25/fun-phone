package com.bookverse.contacts.ui.screens.settings

import com.bookverse.contacts.feature.settings.R
import kotlin.math.roundToInt
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import com.bookverse.contacts.settings.AnimationSpeed
import com.bookverse.contacts.settings.GlassEffects
import com.bookverse.contacts.settings.ListDensity
import com.bookverse.contacts.settings.NavigationLabelMode
import com.bookverse.contacts.settings.TransitionType
import com.bookverse.contacts.ui.theme.AccentBarStyle
import com.bookverse.contacts.ui.screens.calls.CALL_ANSWER_STYLE_BUTTONS
import com.bookverse.contacts.ui.screens.calls.CALL_ANSWER_STYLE_RING
import com.bookverse.contacts.ui.screens.calls.CALL_ANSWER_STYLE_SWIPE
import com.bookverse.contacts.ui.screens.calls.CALL_ANSWER_STYLE_VERTICAL
import com.bookverse.contacts.ui.viewmodel.AppLanguage
import com.bookverse.contacts.ui.theme.DarkModeStyle
import com.bookverse.contacts.ui.theme.ThemeMode
import com.bookverse.contacts.ui.theme.ThemeSchedule
import com.bookverse.contacts.core.ui.R as CoreUiR

internal enum class SettingsPreferenceSheet {
    ANIMATION_SPEED,
    LANGUAGE,
    FONT,
    ACCENT_STYLE,
    COLOR,
    VIBRATION_DURATION,
    VIBRATION_PATTERN,
    FONT_SCALE,
    LIST_DENSITY,
    GLASS_EFFECTS,
    NAVIGATION_LABELS,
    STARTUP_SCREEN,
    CALL_ANSWER_STYLE,
    THEME,
    TRANSITION,
}

internal data class SettingsPreferenceSheetState(
    val fontType: String,
    val animationSpeed: AnimationSpeed,
    val transitionType: TransitionType,
    val vibrationDuration: Int,
    val vibrationPattern: String,
    val accentSeed: Color,
    val accentKey: String,
    val wallpaperColorsAvailable: Boolean,
    val themeMode: ThemeMode,
    val themeSchedule: ThemeSchedule,
    val darkModeStyle: DarkModeStyle,
    val accentBarStyle: AccentBarStyle,
    val appLanguage: AppLanguage,
    val startupScreen: String,
    val callAnswerStyle: String,
    val fontScale: Float,
    val listDensity: ListDensity,
    val glassEffects: GlassEffects,
    val navigationLabelMode: NavigationLabelMode,
    val languageOptions: List<AppLanguage>,
    val availableColors: Map<String, Color>,
    val vibrationDurations: List<Int>,
    val vibrationPatterns: List<String>,
    val transitionOptions: List<TransitionType>,
    val themeModes: List<ThemeMode>,
    val darkModeStyles: List<DarkModeStyle>,
)

@Composable
internal fun SettingsPreferenceSheets(
    activeSheet: SettingsPreferenceSheet?,
    state: SettingsPreferenceSheetState,
    onDismiss: () -> Unit,
    onAnimationSpeedSelected: (AnimationSpeed) -> Unit,
    onLanguageSelected: (AppLanguage) -> Unit,
    onFontSelected: (String) -> Unit,
    onAccentStyleSelected: (AccentBarStyle) -> Unit,
    onColorSelected: (String) -> Unit,
    onVibrationDurationSelected: (Int) -> Unit,
    onVibrationPatternSelected: (String) -> Unit,
    onFontScaleSelected: (Float) -> Unit,
    onListDensitySelected: (ListDensity) -> Unit,
    onGlassEffectsSelected: (GlassEffects) -> Unit,
    onNavigationLabelModeSelected: (NavigationLabelMode) -> Unit,
    onStartupScreenSelected: (String) -> Unit,
    onCallAnswerStyleSelected: (String) -> Unit,
    onThemeModeSelected: (ThemeMode) -> Unit,
    onDarkModeStyleSelected: (DarkModeStyle) -> Unit,
    onThemeScheduleSelected: (ThemeSchedule) -> Unit,
    onTransitionSelected: (TransitionType) -> Unit,
) {
    when (activeSheet) {
        SettingsPreferenceSheet.ANIMATION_SPEED -> SettingsAnimationSpeedSheet(
            speed = state.animationSpeed,
            onSpeedSelected = onAnimationSpeedSelected,
            onDismiss = onDismiss,
        )

        SettingsPreferenceSheet.LANGUAGE -> SettingsSelectionSheet(
            title = stringResource(R.string.app_language_title),
            options = state.languageOptions,
            selectedOption = state.appLanguage,
            onSelected = onLanguageSelected,
            onDismiss = onDismiss,
            optionKey = AppLanguage::name,
            optionLabel = { language -> stringResource(language.labelRes) },
        )

        SettingsPreferenceSheet.FONT -> SettingsFontCatalogSheet(
            selectedFontKey = state.fontType,
            onFontSelected = onFontSelected,
            onDismiss = onDismiss,
        )

        SettingsPreferenceSheet.ACCENT_STYLE -> SettingsSelectionSheet(
            title = stringResource(R.string.accent_usage_title),
            options = AccentBarStyle.entries,
            selectedOption = state.accentBarStyle,
            onSelected = onAccentStyleSelected,
            onDismiss = onDismiss,
            optionKey = AccentBarStyle::name,
            optionLabel = { style -> stringResource(accentStyleLabelRes(style)) },
            optionSupportingText = { style -> stringResource(accentStyleDescriptionRes(style)) },
        )

        SettingsPreferenceSheet.COLOR -> SettingsColorSheet(
            selectedKey = state.accentKey,
            currentSeed = state.accentSeed,
            availableColors = state.availableColors,
            wallpaperColorsAvailable = state.wallpaperColorsAvailable,
            onColorSelected = onColorSelected,
            onDismiss = onDismiss,
        )

        SettingsPreferenceSheet.VIBRATION_DURATION -> SettingsSelectionSheet(
            title = stringResource(R.string.vibration_duration),
            options = state.vibrationDurations,
            selectedOption = state.vibrationDuration,
            onSelected = onVibrationDurationSelected,
            onDismiss = onDismiss,
            optionKey = { duration -> duration },
            optionLabel = { duration -> stringResource(R.string.vibration_duration_value, duration) },
        )

        SettingsPreferenceSheet.VIBRATION_PATTERN -> SettingsSelectionSheet(
            title = stringResource(R.string.vibration_pattern),
            options = state.vibrationPatterns,
            selectedOption = state.vibrationPattern,
            onSelected = onVibrationPatternSelected,
            onDismiss = onDismiss,
            optionKey = { pattern -> pattern },
            optionLabel = { pattern -> stringResource(vibrationPatternLabelRes(pattern)) },
        )

        SettingsPreferenceSheet.FONT_SCALE -> SettingsFontScaleSheet(
            fontScale = state.fontScale,
            onFontScaleSelected = onFontScaleSelected,
            onDismiss = onDismiss,
        )

        SettingsPreferenceSheet.LIST_DENSITY -> SettingsListDensitySheet(
            density = state.listDensity,
            onDensitySelected = onListDensitySelected,
            onDismiss = onDismiss,
        )

        SettingsPreferenceSheet.GLASS_EFFECTS -> SettingsSelectionSheet(
            title = stringResource(R.string.glass_effects),
            options = GlassEffects.entries,
            selectedOption = state.glassEffects,
            onSelected = onGlassEffectsSelected,
            onDismiss = onDismiss,
            optionKey = GlassEffects::name,
            optionLabel = { effects -> stringResource(glassEffectsLabelRes(effects)) },
        )

        SettingsPreferenceSheet.NAVIGATION_LABELS -> SettingsSelectionSheet(
            title = stringResource(R.string.navigation_labels),
            options = NavigationLabelMode.entries,
            selectedOption = state.navigationLabelMode,
            onSelected = onNavigationLabelModeSelected,
            onDismiss = onDismiss,
            optionKey = NavigationLabelMode::name,
            optionLabel = { mode -> stringResource(navigationLabelModeLabelRes(mode)) },
        )

        SettingsPreferenceSheet.STARTUP_SCREEN -> SettingsSelectionSheet(
            title = stringResource(R.string.startup_screen_title),
            options = STARTUP_SCREEN_OPTIONS,
            selectedOption = state.startupScreen,
            onSelected = onStartupScreenSelected,
            onDismiss = onDismiss,
            optionKey = { screen -> screen },
            optionLabel = { screen -> stringResource(startupScreenLabelRes(screen)) },
        )

        SettingsPreferenceSheet.CALL_ANSWER_STYLE -> CallAnswerStyleSheet(
            options = CALL_ANSWER_STYLE_OPTIONS,
            selectedStyle = state.callAnswerStyle,
            onSelected = onCallAnswerStyleSelected,
            onDismiss = onDismiss,
        )

        SettingsPreferenceSheet.THEME -> SettingsThemeSheet(
            selectedMode = state.themeMode,
            selectedDarkStyle = state.darkModeStyle,
            themeModes = state.themeModes,
            darkModeStyles = state.darkModeStyles,
            onThemeModeSelected = onThemeModeSelected,
            onDarkModeStyleSelected = onDarkModeStyleSelected,
            themeSchedule = state.themeSchedule,
            onThemeScheduleSelected = onThemeScheduleSelected,
            onDismiss = onDismiss,
        )

        SettingsPreferenceSheet.TRANSITION -> SettingsSelectionSheet(
            title = stringResource(R.string.transition_type),
            options = state.transitionOptions,
            selectedOption = state.transitionType,
            onSelected = onTransitionSelected,
            onDismiss = onDismiss,
            optionKey = TransitionType::name,
            optionLabel = { transition -> stringResource(transitionTypeLabelRes(transition)) },
        )

        null -> Unit
    }
}

internal val CALL_ANSWER_STYLE_OPTIONS = listOf(
    CALL_ANSWER_STYLE_SWIPE,
    CALL_ANSWER_STYLE_RING,
    CALL_ANSWER_STYLE_VERTICAL,
    CALL_ANSWER_STYLE_BUTTONS,
)

@StringRes
internal fun animationSpeedPresetLabelRes(speed: AnimationSpeed): Int? = when (speed) {
    AnimationSpeed.FAST -> R.string.fast
    AnimationSpeed.NORMAL -> CoreUiR.string.normal
    AnimationSpeed.SLOW -> R.string.slow
    AnimationSpeed.OFF -> R.string.off
    else -> null
}

@Composable
internal fun animationSpeedLabel(speed: AnimationSpeed): String =
    animationSpeedPresetLabelRes(speed)?.let { stringResource(it) }
        ?: stringResource(R.string.animation_speed_custom_value, speed.durationMs)

@StringRes
internal fun accentStyleLabelRes(style: AccentBarStyle): Int = when (style) {
    AccentBarStyle.MODERN -> R.string.accent_usage_modern
    AccentBarStyle.MINIMAL -> R.string.accent_usage_minimal
    AccentBarStyle.RETRO -> R.string.accent_usage_retro
}

@StringRes
internal fun accentStyleDescriptionRes(style: AccentBarStyle): Int = when (style) {
    AccentBarStyle.MODERN -> R.string.accent_usage_modern_description
    AccentBarStyle.MINIMAL -> R.string.accent_usage_minimal_description
    AccentBarStyle.RETRO -> R.string.accent_usage_retro_description
}

@StringRes
internal fun glassEffectsLabelRes(effects: GlassEffects): Int = when (effects) {
    GlassEffects.AUTO -> R.string.glass_effects_auto
    GlassEffects.ON -> R.string.glass_effects_on
    GlassEffects.OFF -> R.string.glass_effects_off
}

@StringRes
internal fun navigationLabelModeLabelRes(mode: NavigationLabelMode): Int = when (mode) {
    NavigationLabelMode.ALWAYS -> R.string.navigation_labels_always
    NavigationLabelMode.SELECTED -> R.string.navigation_labels_selected
    NavigationLabelMode.NEVER -> R.string.navigation_labels_never
}

@StringRes
internal fun vibrationPatternLabelRes(pattern: String): Int = when (pattern) {
    "off" -> R.string.off
    "simple" -> R.string.vibration_pattern_simple
    "double" -> R.string.vibration_pattern_double
    "triple" -> R.string.vibration_pattern_triple
    else -> R.string.vibration_pattern_simple
}

@StringRes
internal fun listDensityPresetLabelRes(density: ListDensity): Int? = when (density) {
    ListDensity.COMPACT -> R.string.list_density_compact
    ListDensity.NORMAL -> R.string.list_density_normal
    ListDensity.SPACIOUS -> R.string.list_density_spacious
    else -> null
}

@Composable
internal fun listDensityLabel(density: ListDensity): String =
    listDensityPresetLabelRes(density)?.let { stringResource(it) }
        ?: stringResource(R.string.list_density_custom_value, density.spacing)

@StringRes
internal fun startupScreenLabelRes(screen: String): Int = when (screen) {
    "favorites" -> CoreUiR.string.tab_favorites
    "contacts" -> CoreUiR.string.tab_contacts
    "history" -> CoreUiR.string.tab_history
    "extras" -> CoreUiR.string.tab_extras
    else -> CoreUiR.string.tab_contacts
}

@StringRes
internal fun callAnswerStyleLabelRes(style: String): Int = when (style) {
    CALL_ANSWER_STYLE_BUTTONS -> R.string.call_answer_style_buttons
    CALL_ANSWER_STYLE_VERTICAL -> R.string.call_answer_style_vertical
    CALL_ANSWER_STYLE_RING -> R.string.call_answer_style_ring
    else -> R.string.call_answer_style_swipe
}

@StringRes
internal fun transitionTypeLabelRes(transition: TransitionType): Int = when (transition) {
    TransitionType.SCALE -> R.string.transition_scale
    TransitionType.SLIDE -> R.string.transition_slide
    TransitionType.FADE -> R.string.transition_fade
    TransitionType.FLIP -> R.string.transition_flip
    TransitionType.SHRINK -> R.string.transition_shrink
    TransitionType.EXPAND -> R.string.transition_expand
    TransitionType.ELASTIC -> R.string.transition_elastic
    TransitionType.CIRCLE_REVEAL -> R.string.transition_circle_reveal
    TransitionType.ROTATE -> R.string.transition_rotate
    TransitionType.ZOOM_BLUR -> R.string.transition_zoom_blur
    TransitionType.WAVE -> R.string.transition_wave
    TransitionType.SHARED_AXIS -> R.string.transition_shared_axis
    TransitionType.FADE_THROUGH -> R.string.transition_fade_through
    TransitionType.CUBE -> R.string.transition_cube
    TransitionType.STACK -> R.string.transition_stack
}

internal fun fontScalePercent(scale: Float): Int = (scale * 100).roundToInt()

private val STARTUP_SCREEN_OPTIONS = listOf("favorites", "contacts", "history", "extras")
