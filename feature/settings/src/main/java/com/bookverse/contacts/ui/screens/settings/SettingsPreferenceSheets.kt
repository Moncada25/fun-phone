package com.bookverse.contacts.ui.screens.settings

import com.bookverse.contacts.domain.navigation.StartupDestinationPolicy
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
import com.bookverse.contacts.ui.screens.calls.CALL_ANSWER_STYLE_HOLD
import com.bookverse.contacts.ui.screens.calls.CALL_ANSWER_STYLE_RING
import com.bookverse.contacts.ui.screens.calls.CALL_ANSWER_STYLE_SWIPE
import com.bookverse.contacts.ui.screens.calls.CALL_ANSWER_STYLE_VERTICAL
import com.bookverse.contacts.ui.viewmodel.AppLanguage
import com.bookverse.contacts.ui.theme.DarkModeStyle
import com.bookverse.contacts.ui.theme.ThemeMode
import com.bookverse.contacts.ui.theme.ThemeSchedule
import com.bookverse.contacts.core.ui.R as CoreUiR

internal enum class SettingsSheet {
    THEME,
    THEME_STYLE,
    COLOR,
    LAUNCHER_ICON,
    FONT,
    FONT_SCALE,
    LIST_DENSITY,
    ANIMATIONS,
    SURPRISE_EFFECT,
    VIBRATION,
    DEFAULT_ACCOUNT,
    BLOCKED_NUMBERS,
    CALL_APPEARANCE,
    CALL_RINGTONE,
    CALL_OPTIONS,
    CONTACTS_BACKUP,
    CALL_SIM,
    SPAM_FILTER,
    SPAM_PREFIXES,
    SPAM_SCHEDULE,
    SPEED_DIAL,
    QUICK_REPLIES,
    HOME_SHORTCUTS,
    APP_LOCK_TIMEOUT,
    STARTUP_SCREEN,
    LANGUAGE,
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
    val startupScreenOptions: List<String>,
    val fontScale: Float,
    val listDensity: ListDensity,
    val glassEffects: GlassEffects,
    val navigationLabelMode: NavigationLabelMode,
    val dockIconAnimations: Boolean,
    val dockTapFeedback: Boolean,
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
    activeSheet: SettingsSheet?,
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
    onDockIconAnimationsChange: (Boolean) -> Unit,
    onDockTapFeedbackChange: (Boolean) -> Unit,
    onStartupScreenSelected: (String) -> Unit,
    onThemeModeSelected: (ThemeMode) -> Unit,
    onDarkModeStyleSelected: (DarkModeStyle) -> Unit,
    onThemeScheduleSelected: (ThemeSchedule) -> Unit,
    onTransitionSelected: (TransitionType) -> Unit,
) {
    when (activeSheet) {
        SettingsSheet.ANIMATIONS -> SettingsAnimationsSheet(
            speed = state.animationSpeed,
            transition = state.transitionType,
            transitionOptions = state.transitionOptions,
            onSpeedSelected = onAnimationSpeedSelected,
            onTransitionSelected = onTransitionSelected,
            onDismiss = onDismiss,
        )

        SettingsSheet.LANGUAGE -> SettingsSelectionSheet(
            title = stringResource(R.string.app_language_title),
            options = state.languageOptions,
            selectedOption = state.appLanguage,
            onSelected = onLanguageSelected,
            onDismiss = onDismiss,
            optionKey = AppLanguage::name,
            optionLabel = { language -> stringResource(language.labelRes) },
        )

        SettingsSheet.FONT -> SettingsFontCatalogSheet(
            selectedFontKey = state.fontType,
            onFontSelected = onFontSelected,
            onDismiss = onDismiss,
        )

        SettingsSheet.THEME_STYLE -> SettingsThemeStyleSheet(
            selectedStyle = state.accentBarStyle,
            glassEffects = state.glassEffects,
            navigationLabelMode = state.navigationLabelMode,
            onStyleSelected = onAccentStyleSelected,
            onGlassEffectsSelected = onGlassEffectsSelected,
            onNavigationLabelModeSelected = onNavigationLabelModeSelected,
            dockIconAnimations = state.dockIconAnimations,
            onDockIconAnimationsChange = onDockIconAnimationsChange,
            dockTapFeedback = state.dockTapFeedback,
            onDockTapFeedbackChange = onDockTapFeedbackChange,
            onDismiss = onDismiss,
        )

        SettingsSheet.COLOR -> SettingsColorSheet(
            selectedKey = state.accentKey,
            currentSeed = state.accentSeed,
            availableColors = state.availableColors,
            wallpaperColorsAvailable = state.wallpaperColorsAvailable,
            onColorSelected = onColorSelected,
            onDismiss = onDismiss,
        )

        SettingsSheet.VIBRATION -> SettingsVibrationSheet(
            duration = state.vibrationDuration,
            pattern = state.vibrationPattern,
            durations = state.vibrationDurations,
            patterns = state.vibrationPatterns,
            onDurationSelected = onVibrationDurationSelected,
            onPatternSelected = onVibrationPatternSelected,
            onDismiss = onDismiss,
        )

        SettingsSheet.FONT_SCALE -> SettingsFontScaleSheet(
            fontScale = state.fontScale,
            onFontScaleSelected = onFontScaleSelected,
            onDismiss = onDismiss,
        )

        SettingsSheet.LIST_DENSITY -> SettingsListDensitySheet(
            density = state.listDensity,
            onDensitySelected = onListDensitySelected,
            onDismiss = onDismiss,
        )

        SettingsSheet.STARTUP_SCREEN -> SettingsSelectionSheet(
            title = stringResource(R.string.startup_screen_title),
            options = state.startupScreenOptions,
            selectedOption = state.startupScreen,
            onSelected = onStartupScreenSelected,
            onDismiss = onDismiss,
            optionKey = { screen -> screen },
            optionLabel = { screen -> stringResource(startupScreenLabelRes(screen)) },
        )

        SettingsSheet.THEME -> SettingsThemeSheet(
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

        else -> Unit
    }
}

internal val CALL_ANSWER_STYLE_OPTIONS = listOf(
    CALL_ANSWER_STYLE_RING,
    CALL_ANSWER_STYLE_SWIPE,
    CALL_ANSWER_STYLE_VERTICAL,
    CALL_ANSWER_STYLE_BUTTONS,
    CALL_ANSWER_STYLE_HOLD,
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

@Composable
internal fun animationsLabel(speed: AnimationSpeed, transition: TransitionType): String = stringResource(
    R.string.settings_value_pair,
    animationSpeedLabel(speed),
    stringResource(transitionTypeLabelRes(transition)),
)

@Composable
internal fun vibrationLabel(pattern: String, durationMillis: Int): String {
    val patternLabel = stringResource(vibrationPatternLabelRes(pattern))
    if (pattern == VIBRATION_PATTERN_OFF) return patternLabel
    return stringResource(
        R.string.settings_value_pair,
        patternLabel,
        stringResource(R.string.vibration_duration_value, durationMillis),
    )
}

@StringRes
internal fun startupScreenLabelRes(screen: String): Int = when (screen) {
    "favorites" -> CoreUiR.string.tab_favorites
    "contacts" -> CoreUiR.string.tab_contacts
    "history" -> CoreUiR.string.tab_history
    "extras" -> CoreUiR.string.tab_extras
    StartupDestinationPolicy.NOTES -> CoreUiR.string.notes_title
    StartupDestinationPolicy.PASSWORDS -> CoreUiR.string.passwords_title
    else -> CoreUiR.string.tab_contacts
}

internal fun isRingAnswerStyle(style: String): Boolean =
    style !in setOf(
        CALL_ANSWER_STYLE_BUTTONS,
        CALL_ANSWER_STYLE_HOLD,
        CALL_ANSWER_STYLE_VERTICAL,
        CALL_ANSWER_STYLE_SWIPE,
    )

@StringRes
internal fun callAnswerStyleLabelRes(style: String): Int = when (style) {
    CALL_ANSWER_STYLE_BUTTONS -> R.string.call_answer_style_buttons
    CALL_ANSWER_STYLE_HOLD -> R.string.call_answer_style_hold
    CALL_ANSWER_STYLE_VERTICAL -> R.string.call_answer_style_vertical
    CALL_ANSWER_STYLE_SWIPE -> R.string.call_answer_style_swipe
    else -> R.string.call_answer_style_ring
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
