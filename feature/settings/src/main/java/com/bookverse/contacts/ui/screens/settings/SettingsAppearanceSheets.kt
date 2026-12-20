package com.bookverse.contacts.ui.screens.settings

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.bookverse.contacts.feature.settings.R
import com.bookverse.contacts.settings.AccentColorCatalog
import com.bookverse.contacts.settings.Fonts
import com.bookverse.contacts.settings.GlassEffects
import com.bookverse.contacts.settings.NavigationLabelMode
import com.bookverse.contacts.ui.theme.AccentBarStyle
import com.bookverse.contacts.ui.theme.chromePolicy
import com.bookverse.contacts.ui.theme.DarkBackgroundColor
import com.bookverse.contacts.ui.theme.DarkGrayBackgroundColor
import com.bookverse.contacts.ui.theme.DimBackgroundColor
import com.bookverse.contacts.ui.theme.createAccentPalette
import com.bookverse.contacts.ui.theme.DarkModeStyle
import com.bookverse.contacts.ui.theme.LocalThemeRevealState
import com.bookverse.contacts.ui.components.GroupedCard
import com.bookverse.contacts.ui.components.ListRow
import com.bookverse.contacts.ui.components.ListRowValue
import com.bookverse.contacts.ui.components.RadioListRow
import com.bookverse.contacts.ui.components.SectionHeader
import com.bookverse.contacts.ui.components.SectionHeaderStyle
import com.bookverse.contacts.ui.components.TimePickerDialog
import com.bookverse.contacts.ui.theme.ThemeMode
import com.bookverse.contacts.ui.theme.ThemeSchedule
import java.util.Calendar
import com.bookverse.contacts.ui.theme.themeRevealOrigin

internal const val ACCENT_KEY_WALLPAPER = "wallpaper"
internal const val ACCENT_KEY_CUSTOM = "custom"

internal fun accentColorKey(
    seed: Color,
    availableColors: Map<String, Color>,
    dynamicColor: Boolean,
): String = when {
    dynamicColor -> ACCENT_KEY_WALLPAPER
    else -> availableColors.entries.firstOrNull { it.value == seed }?.key ?: ACCENT_KEY_CUSTOM
}

@Composable
internal fun SettingsColorSheet(
    selectedKey: String,
    currentSeed: Color,
    availableColors: Map<String, Color>,
    wallpaperColorsAvailable: Boolean,
    onColorSelected: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val options = remember(availableColors, wallpaperColorsAvailable) {
        buildList {
            if (wallpaperColorsAvailable) add(ACCENT_KEY_WALLPAPER)
            add(ACCENT_KEY_CUSTOM)
            addAll(availableColors.keys)
        }
    }
    SettingsSelectionSheet(
        title = stringResource(R.string.accent_color),
        options = options,
        selectedOption = selectedKey.takeIf { it in options },
        onSelected = onColorSelected,
        onDismiss = onDismiss,
        optionKey = { key -> key },
        optionLabel = { key -> settingsColorName(key) },
        optionSupportingText = { key ->
            when (key) {
                ACCENT_KEY_WALLPAPER -> stringResource(R.string.accent_wallpaper_description)
                ACCENT_KEY_CUSTOM -> stringResource(R.string.accent_custom_description)
                AccentColorCatalog.MONOCHROME_NAME -> stringResource(R.string.accent_monochrome_description)
                else -> null
            }
        },
        optionLeadingContent = { key ->
            val swatch = availableColors[key] ?: currentSeed.takeIf { key == selectedKey }
            if (swatch != null) {
                AccentSwatch(seed = swatch)
            } else {
                AccentOptionIcon(
                    icon = if (key == ACCENT_KEY_WALLPAPER) Icons.Default.Wallpaper else Icons.Default.Palette,
                )
            }
        },
    )
}

@Composable
private fun AccentSwatch(seed: Color) {
    val colorScheme = MaterialTheme.colorScheme
    val preview = remember(seed, colorScheme) {
        createAccentPalette(
            seed = seed,
            background = colorScheme.background,
            surface = colorScheme.surface,
            onBackground = colorScheme.onBackground,
            isDark = colorScheme.background.luminance() < 0.5f,
        )
    }
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(preview.primaryContainer)
            .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(16.dp)
                .clip(CircleShape)
                .background(preview.seed)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape),
        )
    }
}

@Composable
private fun AccentOptionIcon(icon: ImageVector) {
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
internal fun SettingsThemeStyleSheet(
    selectedStyle: AccentBarStyle,
    glassEffects: GlassEffects,
    navigationLabelMode: NavigationLabelMode,
    onStyleSelected: (AccentBarStyle) -> Unit,
    onGlassEffectsSelected: (GlassEffects) -> Unit,
    onNavigationLabelModeSelected: (NavigationLabelMode) -> Unit,
    onDismiss: () -> Unit,
) {
    val policy = selectedStyle.chromePolicy
    SettingsSheetScaffold(
        title = stringResource(R.string.accent_usage_title),
        subtitle = stringResource(R.string.accent_usage_description),
        onDismiss = onDismiss,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState()),
        ) {
            RadioOptionGroup(
                THEME_STYLE_SHEET_ORDER.map { style ->
                    {
                        RadioListRow(
                            title = stringResource(accentStyleLabelRes(style)),
                            supportingText = stringResource(accentStyleDescriptionRes(style)),
                            selected = style == selectedStyle,
                            onClick = { onStyleSelected(style) },
                            modifier = Modifier.testTag(themeStyleOptionTag(style)),
                        )
                    }
                },
            )
            AnimatedVisibility(visible = policy.backdrop || policy.floatingDock) {
                Column {
                    SectionHeader(
                        text = stringResource(
                            R.string.theme_style_options_title,
                            stringResource(accentStyleLabelRes(selectedStyle)),
                        ),
                        style = SectionHeaderStyle.Title,
                        description = stringResource(R.string.theme_style_options_description),
                        modifier = Modifier.testTag(THEME_STYLE_OPTIONS_TAG),
                    )
                    if (policy.backdrop) {
                        SectionHeader(
                            text = stringResource(R.string.glass_effects),
                            description = stringResource(R.string.glass_effects_description),
                        )
                        RadioOptionGroup(
                            GlassEffects.entries.map { effects ->
                                {
                                    RadioListRow(
                                        title = stringResource(glassEffectsLabelRes(effects)),
                                        selected = effects == glassEffects,
                                        onClick = { onGlassEffectsSelected(effects) },
                                        modifier = Modifier.testTag(glassEffectsOptionTag(effects)),
                                    )
                                }
                            },
                        )
                    }
                    if (policy.floatingDock) {
                        SectionHeader(
                            text = stringResource(R.string.navigation_labels),
                            description = stringResource(R.string.navigation_labels_description),
                        )
                        RadioOptionGroup(
                            NavigationLabelMode.entries.map { mode ->
                                {
                                    RadioListRow(
                                        title = stringResource(navigationLabelModeLabelRes(mode)),
                                        selected = mode == navigationLabelMode,
                                        onClick = { onNavigationLabelModeSelected(mode) },
                                        modifier = Modifier.testTag(navigationLabelModeOptionTag(mode)),
                                    )
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RadioOptionGroup(rows: List<@Composable () -> Unit>) {
    GroupedCard(
        items = rows,
        modifier = Modifier.selectableGroup(),
        dividerInset = 16.dp,
    )
}

internal const val THEME_STYLE_OPTIONS_TAG = "theme_style_options"

internal val THEME_STYLE_SHEET_ORDER = listOf(AccentBarStyle.MINIMAL, AccentBarStyle.RETRO, AccentBarStyle.MODERN)

internal fun themeStyleOptionTag(style: AccentBarStyle): String = "theme_style_${style.name}"

internal fun glassEffectsOptionTag(effects: GlassEffects): String = "glass_effects_${effects.name}"

internal fun navigationLabelModeOptionTag(mode: NavigationLabelMode): String = "navigation_labels_${mode.name}"

@Composable
internal fun SettingsThemeSheet(
    selectedMode: ThemeMode,
    selectedDarkStyle: DarkModeStyle,
    themeModes: List<ThemeMode>,
    darkModeStyles: List<DarkModeStyle>,
    onThemeModeSelected: (ThemeMode) -> Unit,
    onDarkModeStyleSelected: (DarkModeStyle) -> Unit,
    onDismiss: () -> Unit,
    themeSchedule: ThemeSchedule = ThemeSchedule(),
    onThemeScheduleSelected: (ThemeSchedule) -> Unit = {},
) {
    var editingScheduleStart by remember { mutableStateOf<Boolean?>(null) }
    editingScheduleStart?.let { editingStart ->
        val minutes = if (editingStart) themeSchedule.darkStartMinutes else themeSchedule.darkEndMinutes
        TimePickerDialog(
            selectedDate = minutesToTodayMillis(minutes),
            onTimeSelected = { millis ->
                val picked = millisToMinuteOfDay(millis)
                onThemeScheduleSelected(
                    if (editingStart) {
                        themeSchedule.copy(darkStartMinutes = picked)
                    } else {
                        themeSchedule.copy(darkEndMinutes = picked)
                    },
                )
                editingScheduleStart = null
            },
            onDismiss = { editingScheduleStart = null },
            title = stringResource(
                if (editingStart) R.string.theme_schedule_start else R.string.theme_schedule_end,
            ),
        )
    }

    SettingsSheetScaffold(
        title = stringResource(R.string.theme),
        onDismiss = onDismiss,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .themeRevealOrigin(LocalThemeRevealState.current)
                .verticalScroll(rememberScrollState()),
        ) {
            SectionHeader(text = stringResource(R.string.theme_mode_label))
            RadioOptionGroup(
                themeModes.map { mode ->
                    {
                        RadioListRow(
                            title = stringResource(themeModeLabelRes(mode)),
                            selected = mode == selectedMode,
                            onClick = { onThemeModeSelected(mode) },
                            leading = { ThemeModeSwatch(mode) },
                        )
                    }
                },
            )

            if (selectedMode == ThemeMode.SCHEDULED) {
                SectionHeader(text = stringResource(R.string.theme_schedule_label))
                GroupedCard(
                    items = listOf(
                        {
                            ListRow(
                                title = stringResource(R.string.theme_schedule_start),
                                trailing = { ListRowValue(formatMinuteOfDay(themeSchedule.darkStartMinutes)) },
                                onClick = { editingScheduleStart = true },
                                modifier = Modifier.testTag(THEME_SCHEDULE_START_TAG),
                            )
                        },
                        {
                            ListRow(
                                title = stringResource(R.string.theme_schedule_end),
                                trailing = { ListRowValue(formatMinuteOfDay(themeSchedule.darkEndMinutes)) },
                                onClick = { editingScheduleStart = false },
                                modifier = Modifier.testTag(THEME_SCHEDULE_END_TAG),
                            )
                        },
                    ),
                    dividerInset = 16.dp,
                )
            }

            val darkStylesEnabled = selectedMode != ThemeMode.LIGHT
            Column(modifier = Modifier.alpha(if (darkStylesEnabled) 1f else DISABLED_SECTION_ALPHA)) {
                SectionHeader(text = stringResource(R.string.dark_mode_style_label))
                RadioOptionGroup(
                    darkModeStyles.map { style ->
                        {
                            RadioListRow(
                                title = stringResource(darkModeStyleLabelRes(style)),
                                supportingText = stringResource(darkModeStyleDescriptionRes(style)),
                                selected = style == selectedDarkStyle,
                                onClick = { onDarkModeStyleSelected(style) },
                                enabled = darkStylesEnabled,
                                leading = { DarkStyleSwatch(style) },
                            )
                        }
                    },
                )
            }
        }
    }
}

@Composable
internal fun settingsFontDisplayName(key: String): String =
    stringResource(FONT_NAME_RES[key] ?: R.string.font_default)

@Composable
internal fun settingsColorName(key: String): String = stringResource(
    when (key) {
        ACCENT_KEY_WALLPAPER -> R.string.accent_wallpaper
        ACCENT_KEY_CUSTOM -> R.string.accent_custom
        else -> COLOR_NAME_RES[key] ?: R.string.accent_color
    },
)

@StringRes
internal fun themeModeLabelRes(mode: ThemeMode): Int = when (mode) {
    ThemeMode.LIGHT -> R.string.theme_light
    ThemeMode.DARK -> R.string.theme_dark
    ThemeMode.SYSTEM -> R.string.theme_system
    ThemeMode.SCHEDULED -> R.string.theme_scheduled
}

internal const val THEME_SCHEDULE_START_TAG = "theme_schedule_start"
internal const val THEME_SCHEDULE_END_TAG = "theme_schedule_end"

@Composable
internal fun formatMinuteOfDay(minutes: Int): String {
    val context = LocalContext.current
    return remember(minutes, context) {
        android.text.format.DateFormat.getTimeFormat(context).format(java.util.Date(minutesToTodayMillis(minutes)))
    }
}

private fun minutesToTodayMillis(minutes: Int): Long = Calendar.getInstance().apply {
    set(Calendar.HOUR_OF_DAY, minutes / 60)
    set(Calendar.MINUTE, minutes % 60)
    set(Calendar.SECOND, 0)
    set(Calendar.MILLISECOND, 0)
}.timeInMillis

private fun millisToMinuteOfDay(millis: Long): Int = Calendar.getInstance().run {
    timeInMillis = millis
    get(Calendar.HOUR_OF_DAY) * 60 + get(Calendar.MINUTE)
}

@StringRes
internal fun darkModeStyleLabelRes(style: DarkModeStyle): Int = when (style) {
    DarkModeStyle.AMOLED -> R.string.dark_style_amoled
    DarkModeStyle.DARK_GRAY -> R.string.dark_style_dark_gray
    DarkModeStyle.DIM -> R.string.dark_style_dim
}

@StringRes
private fun darkModeStyleDescriptionRes(style: DarkModeStyle): Int = when (style) {
    DarkModeStyle.AMOLED -> R.string.dark_style_amoled_desc
    DarkModeStyle.DARK_GRAY -> R.string.dark_style_dark_gray_desc
    DarkModeStyle.DIM -> R.string.dark_style_dim_desc
}

@Composable
private fun ThemeModeSwatch(mode: ThemeMode) {
    val lightColor = Color(0xFFF3F4F6)
    val darkColor = Color(0xFF0F1114)
    Canvas(
        modifier = Modifier
            .size(30.dp)
            .clip(CircleShape),
    ) {
        when (mode) {
            ThemeMode.LIGHT -> drawCircle(lightColor)
            ThemeMode.DARK -> drawCircle(darkColor)
            ThemeMode.SYSTEM -> {
                drawArc(lightColor, 90f, 180f, true)
                drawArc(darkColor, 270f, 180f, true)
            }
            ThemeMode.SCHEDULED -> {
                drawArc(lightColor, 180f, 180f, true)
                drawArc(darkColor, 0f, 180f, true)
            }
        }
        drawCircle(
            color = Color.Gray,
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.dp.toPx()),
        )
    }
}

@Composable
private fun DarkStyleSwatch(style: DarkModeStyle) {
    val color = when (style) {
        DarkModeStyle.AMOLED -> DarkBackgroundColor
        DarkModeStyle.DARK_GRAY -> DarkGrayBackgroundColor
        DarkModeStyle.DIM -> DimBackgroundColor
    }
    Box(
        modifier = Modifier
            .size(30.dp)
            .clip(CircleShape)
            .background(color)
            .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape),
    )
}

private val FONT_NAME_RES = mapOf(
    Fonts.DEFAULT.font to R.string.font_default,
    Fonts.SERIF.font to R.string.font_serif,
    Fonts.MONOSPACE.font to R.string.font_monospace,
    Fonts.CURSIVE.font to R.string.font_cursive,
    Fonts.LATO.font to R.string.font_lato,
    Fonts.PLAYFAIR.font to R.string.font_playfair,
    Fonts.PLAYPEN.font to R.string.font_playpen,
    Fonts.PLAYWRITE.font to R.string.font_playwrite,
    Fonts.YELLOWTAIL.font to R.string.font_yellowtail,
    Fonts.DOTO.font to R.string.doto,
    Fonts.HENNY_PENNY.font to R.string.font_henny_penny,
    Fonts.INTER.font to R.string.font_inter,
    Fonts.ROBOTO_CONDENSED.font to R.string.font_roboto_condensed,
    Fonts.NOTO_SANS.font to R.string.font_noto_sans,
    Fonts.NOTO_SERIF.font to R.string.font_noto_serif,
    Fonts.MANROPE.font to R.string.font_manrope,
    Fonts.RUBIK.font to R.string.font_rubik,
    Fonts.URBANIST.font to R.string.font_urbanist,
    Fonts.NUNITO.font to R.string.font_nunito,
    Fonts.ATKINSON_HYPERLEGIBLE.font to R.string.font_atkinson_hyperlegible,
    Fonts.JETBRAINS_MONO.font to R.string.font_jetbrains_mono,
    Fonts.CAVEAT.font to R.string.font_caveat,
    Fonts.LOBSTER.font to R.string.font_lobster,
    Fonts.PACIFICO.font to R.string.font_pacifico,
    Fonts.GREAT_VIBES.font to R.string.font_great_vibes,
    Fonts.PIXELIFY_SANS.font to R.string.font_pixelify_sans,
)

private val COLOR_NAME_RES = mapOf(
    AccentColorCatalog.MONOCHROME_NAME to R.string.color_monochrome,
    "sage" to R.string.color_sage,
    "petrol" to R.string.color_petrol,
    "terracotta" to R.string.color_terracotta,
    "mauve" to R.string.color_mauve,
    "sand" to R.string.color_sand,
    "graphite" to R.string.color_graphite,
    "blue" to R.string.blue,
    "blue_dark" to R.string.blue_dark,
    "blue_light" to R.string.blue_light,
    "green" to R.string.green,
    "green_dark" to R.string.green_dark,
    "green_light" to R.string.green_light,
    "red" to R.string.red,
    "red_dark" to R.string.red_dark,
    "red_light" to R.string.red_light,
    "orange" to R.string.orange,
    "orange_dark" to R.string.orange_dark,
    "orange_light" to R.string.orange_light,
    "purple" to R.string.purple,
    "purple_dark" to R.string.purple_dark,
    "purple_light" to R.string.purple_light,
    "pink" to R.string.pink,
    "pink_dark" to R.string.pink_dark,
    "pink_light" to R.string.pink_light,
    "yellow" to R.string.yellow,
    "amber" to R.string.amber,
    "teal" to R.string.teal,
    "teal_dark" to R.string.teal_dark,
    "teal_light" to R.string.teal_light,
    "cyan" to R.string.cyan,
    "cyan_light" to R.string.cyan_light,
    "indigo" to R.string.indigo,
    "blue_grey" to R.string.blue_grey,
)

private const val DISABLED_SECTION_ALPHA = 0.38f
