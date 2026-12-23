package com.bookverse.contacts.ui.screens.settings

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.bookverse.contacts.data.model.ToolItem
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
import com.bookverse.contacts.ui.components.ListRowValue
import com.bookverse.contacts.ui.components.SettingSwitch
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
    dockIconAnimations: Boolean = false,
    onDockIconAnimationsChange: (Boolean) -> Unit = {},
    dockTapFeedback: Boolean = false,
    onDockTapFeedbackChange: (Boolean) -> Unit = {},
    dockTool: ToolItem? = null,
    onChooseDockTool: () -> Unit = {},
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
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            THEME_STYLE_SHEET_ORDER.forEach { style ->
                SettingsChoiceRow(
                    label = stringResource(accentStyleLabelRes(style)),
                    supportingText = stringResource(accentStyleDescriptionRes(style)),
                    selected = style == selectedStyle,
                    onClick = { onStyleSelected(style) },
                    modifier = Modifier.testTag(themeStyleOptionTag(style)),
                )
            }
            AnimatedVisibility(visible = policy.backdrop) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SettingsSheetSectionTitle(
                        text = stringResource(R.string.glass_effects),
                        description = stringResource(R.string.glass_effects_description),
                        modifier = Modifier.padding(top = 8.dp),
                    )
                    GlassEffects.entries.forEach { effects ->
                        SettingsChoiceRow(
                            label = stringResource(glassEffectsLabelRes(effects)),
                            selected = effects == glassEffects,
                            onClick = { onGlassEffectsSelected(effects) },
                            modifier = Modifier.testTag(glassEffectsOptionTag(effects)),
                        )
                    }
                }
            }
            AnimatedVisibility(visible = policy.floatingDock) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    DockOptionSwitch(
                        title = stringResource(R.string.navigation_labels),
                        description = stringResource(R.string.navigation_labels_description),
                        checked = navigationLabelMode.showsLabels,
                        onCheckedChange = { shown ->
                            onNavigationLabelModeSelected(
                                if (shown) NavigationLabelMode.ALWAYS else NavigationLabelMode.NEVER,
                            )
                        },
                        modifier = Modifier.padding(top = 8.dp).testTag(NAVIGATION_LABELS_TAG),
                    )
                    AnimatedVisibility(visible = !navigationLabelMode.showsLabels) {
                        DockToolRow(
                            tool = dockTool,
                            onClick = onChooseDockTool,
                            modifier = Modifier.testTag(DOCK_TOOL_TAG),
                        )
                    }
                    DockOptionSwitch(
                        title = stringResource(R.string.dock_icon_animations),
                        description = stringResource(R.string.dock_icon_animations_description),
                        checked = dockIconAnimations,
                        onCheckedChange = onDockIconAnimationsChange,
                        modifier = Modifier.testTag(DOCK_ICON_ANIMATIONS_TAG),
                    )
                    DockOptionSwitch(
                        title = stringResource(R.string.dock_tap_feedback),
                        description = stringResource(R.string.dock_tap_feedback_description),
                        checked = dockTapFeedback,
                        onCheckedChange = onDockTapFeedbackChange,
                        modifier = Modifier.testTag(DOCK_TAP_FEEDBACK_TAG),
                    )
                }
            }
        }
    }
}

@Composable
private fun DockOptionSwitch(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        DockOptionText(title = title, description = description, modifier = Modifier.weight(1f))
        SettingSwitch(checked = checked, onCheckedChange = null)
    }
}

@Composable
private fun DockToolRow(
    tool: ToolItem?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(role = Role.Button, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        DockOptionText(
            title = stringResource(R.string.dock_tool_title),
            description = stringResource(R.string.dock_tool_description),
            modifier = Modifier.weight(1f),
        )
        ListRowValue(
            value = stringResource(tool?.titleRes ?: R.string.dock_tool_none),
            modifier = Modifier.widthIn(max = 140.dp),
        )
    }
}

@Composable
private fun DockOptionText(
    title: String,
    description: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(horizontal = 4.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = description,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
internal fun SettingsDockToolSheet(
    tools: List<ToolItem>,
    selectedTool: ToolItem?,
    onToolSelected: (ToolItem?) -> Unit,
    onDismiss: () -> Unit,
) {
    SettingsSelectionSheet(
        title = stringResource(R.string.dock_tool_title),
        subtitle = stringResource(R.string.dock_tool_description),
        options = listOf(null) + tools,
        selectedOption = selectedTool,
        onSelected = onToolSelected,
        onDismiss = onDismiss,
        optionKey = { tool -> tool?.id.orEmpty() },
        optionLabel = { tool -> stringResource(tool?.titleRes ?: R.string.dock_tool_none) },
        optionLeadingContent = { tool ->
            Icon(imageVector = tool?.icon ?: Icons.Default.Block, contentDescription = null)
        },
    )
}

internal const val DOCK_ICON_ANIMATIONS_TAG = "dock_icon_animations"
internal const val DOCK_TAP_FEEDBACK_TAG = "dock_tap_feedback"
internal const val DOCK_TOOL_TAG = "dock_tool"

internal val THEME_STYLE_SHEET_ORDER = listOf(AccentBarStyle.MINIMAL, AccentBarStyle.RETRO, AccentBarStyle.MODERN)

internal fun themeStyleOptionTag(style: AccentBarStyle): String = "theme_style_${style.name}"

internal fun glassEffectsOptionTag(effects: GlassEffects): String = "glass_effects_${effects.name}"

internal const val NAVIGATION_LABELS_TAG = "navigation_labels"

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
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SettingsSheetSectionTitle(stringResource(R.string.theme_mode_label))
            themeModes.forEach { mode ->
                SettingsChoiceRow(
                    label = stringResource(themeModeLabelRes(mode)),
                    selected = mode == selectedMode,
                    onClick = { onThemeModeSelected(mode) },
                    leadingContent = { ThemeModeSwatch(mode) },
                )
            }

            if (selectedMode == ThemeMode.SCHEDULED) {
                Spacer(modifier = Modifier.height(8.dp))
                SettingsSheetSectionTitle(stringResource(R.string.theme_schedule_label))
                SettingsChoiceRow(
                    label = stringResource(R.string.theme_schedule_start),
                    supportingText = formatMinuteOfDay(themeSchedule.darkStartMinutes),
                    selected = false,
                    onClick = { editingScheduleStart = true },
                    modifier = Modifier.testTag(THEME_SCHEDULE_START_TAG),
                )
                SettingsChoiceRow(
                    label = stringResource(R.string.theme_schedule_end),
                    supportingText = formatMinuteOfDay(themeSchedule.darkEndMinutes),
                    selected = false,
                    onClick = { editingScheduleStart = false },
                    modifier = Modifier.testTag(THEME_SCHEDULE_END_TAG),
                )
            }

            val darkStylesEnabled = selectedMode != ThemeMode.LIGHT
            Spacer(modifier = Modifier.height(8.dp))
            Column(
                modifier = Modifier.alpha(if (darkStylesEnabled) 1f else DISABLED_SECTION_ALPHA),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SettingsSheetSectionTitle(stringResource(R.string.dark_mode_style_label))
                darkModeStyles.forEach { style ->
                    SettingsChoiceRow(
                        label = stringResource(darkModeStyleLabelRes(style)),
                        supportingText = stringResource(darkModeStyleDescriptionRes(style)),
                        selected = style == selectedDarkStyle,
                        onClick = { onDarkModeStyleSelected(style) },
                        enabled = darkStylesEnabled,
                        leadingContent = { DarkStyleSwatch(style) },
                    )
                }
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
