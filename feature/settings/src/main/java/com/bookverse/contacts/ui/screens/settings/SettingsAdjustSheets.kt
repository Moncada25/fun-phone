package com.bookverse.contacts.ui.screens.settings

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.bookverse.contacts.feature.settings.R
import com.bookverse.contacts.settings.AnimationSpeed
import com.bookverse.contacts.settings.FONT_SCALE_DEFAULT_PERCENT
import com.bookverse.contacts.settings.FONT_SCALE_MAX_PERCENT
import com.bookverse.contacts.settings.FONT_SCALE_MIN_PERCENT
import com.bookverse.contacts.settings.FontCatalog
import com.bookverse.contacts.settings.FontCategory
import com.bookverse.contacts.settings.Fonts
import com.bookverse.contacts.settings.ListDensity
import com.bookverse.contacts.settings.TransitionType
import com.bookverse.contacts.ui.components.AppButton
import com.bookverse.contacts.ui.components.AppButtonVariant
import com.bookverse.contacts.ui.components.AppCard
import com.bookverse.contacts.ui.components.AppFilterChip
import kotlin.math.roundToInt
import com.bookverse.contacts.core.ui.R as CoreUiR

@Composable
internal fun SettingsFontCatalogSheet(
    selectedFontKey: String,
    onFontSelected: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val previewText = stringResource(R.string.font_preview_text)
    val grouped = remember { FontCatalog.orderedKeys().groupBy(FontCatalog::category) }
    SettingsSheetScaffold(
        title = stringResource(R.string.font_type),
        onDismiss = onDismiss,
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxWidth().weight(1f, fill = false),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FontCategory.entries.forEach { category ->
                val fonts = grouped[category].orEmpty()
                if (fonts.isNotEmpty()) {
                    item(key = category.name) {
                        Text(
                            stringResource(fontCategoryLabel(category)),
                            modifier = Modifier.padding(top = 8.dp, start = 4.dp),
                            style = MaterialTheme.typography.titleSmall,
                        )
                    }
                    items(fonts, key = { it }) { font ->
                        val family = Fonts.getFontFamily(font)
                        SettingsChoiceRow(
                            label = settingsFontDisplayName(font),
                            selected = font == selectedFontKey,
                            onClick = {
                                onFontSelected(font)
                                onDismiss()
                            },
                            fontFamily = family,
                            supportingText = previewText,
                            leadingContent = {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = stringResource(R.string.font_sample_glyphs),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontFamily = family,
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
internal fun SettingsFontScaleSheet(
    fontScale: Float,
    onFontScaleSelected: (Float) -> Unit,
    onDismiss: () -> Unit,
) {
    val applied = fontScalePercent(fontScale).coerceIn(FONT_SCALE_MIN_PERCENT, FONT_SCALE_MAX_PERCENT)
    SettingsSheetScaffold(title = stringResource(R.string.font_scale), onDismiss = onDismiss) {
        SettingsStepSlider(
            label = stringResource(R.string.font_scale),
            appliedValue = applied,
            valueLabel = { stringResource(R.string.font_scale_value, it) },
            range = FONT_SCALE_MIN_PERCENT..FONT_SCALE_MAX_PERCENT,
            defaultValue = FONT_SCALE_DEFAULT_PERCENT,
            decreaseLabel = stringResource(R.string.font_scale_decrease),
            increaseLabel = stringResource(R.string.font_scale_increase),
            onCommit = { onFontScaleSelected(it / 100f) },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SettingsAnimationsSheet(
    speed: AnimationSpeed,
    transition: TransitionType,
    transitionOptions: List<TransitionType>,
    onSpeedSelected: (AnimationSpeed) -> Unit,
    onTransitionSelected: (TransitionType) -> Unit,
    onDismiss: () -> Unit,
) {
    var showPreview by rememberSaveable { mutableStateOf(false) }
    SettingsSheetScaffold(
        title = stringResource(R.string.animations_settings_title),
        subtitle = stringResource(R.string.animations_settings_description),
        onDismiss = onDismiss,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SettingsSheetSectionTitle(stringResource(R.string.transition_speed))
            SettingsStepSlider(
                label = stringResource(R.string.transition_speed),
                appliedValue = animationSpeedSliderValue(speed),
                valueLabel = { animationSpeedLabel(animationSpeedFromSliderValue(it)) },
                range = AnimationSpeed.MIN_STEP..AnimationSpeed.MAX_STEP,
                defaultValue = animationSpeedSliderValue(AnimationSpeed.NORMAL),
                decreaseLabel = stringResource(R.string.animation_speed_slower),
                increaseLabel = stringResource(R.string.animation_speed_faster),
                onCommit = { onSpeedSelected(animationSpeedFromSliderValue(it)) },
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ANIMATION_SPEED_PRESETS.forEach { preset ->
                        AppFilterChip(
                            selected = speed == preset,
                            onClick = { onSpeedSelected(preset) },
                            label = animationSpeedLabel(preset),
                        )
                    }
                }
            }
            SettingsSheetSectionTitle(
                text = stringResource(R.string.transition_type),
                modifier = Modifier.padding(top = 8.dp),
            )
            transitionOptions.forEach { option ->
                SettingsChoiceRow(
                    label = stringResource(transitionTypeLabelRes(option)),
                    selected = option == transition,
                    onClick = { onTransitionSelected(option) },
                    modifier = Modifier.testTag(transitionOptionTag(option)),
                )
            }
        }
        AppButton(
            text = stringResource(R.string.animation_preview_action),
            onClick = { showPreview = true },
            variant = AppButtonVariant.Secondary,
            icon = Icons.Default.PlayArrow,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 16.dp)
                .testTag(ANIMATION_PREVIEW_ACTION_TAG),
        )
    }

    if (showPreview) {
        AnimationPreviewDialog(
            speed = speed,
            transition = transition,
            onDismiss = { showPreview = false },
        )
    }
}

@Composable
internal fun SettingsVibrationSheet(
    duration: Int,
    pattern: String,
    durations: List<Int>,
    patterns: List<String>,
    onDurationSelected: (Int) -> Unit,
    onPatternSelected: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    SettingsSheetScaffold(
        title = stringResource(R.string.vibration_settings_title),
        subtitle = stringResource(R.string.vibration_settings_description),
        onDismiss = onDismiss,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SettingsSheetSectionTitle(stringResource(R.string.vibration_pattern))
            patterns.forEach { option ->
                SettingsChoiceRow(
                    label = stringResource(vibrationPatternLabelRes(option)),
                    selected = option == pattern,
                    onClick = { onPatternSelected(option) },
                    modifier = Modifier.testTag(vibrationPatternOptionTag(option)),
                )
            }
            SettingsSheetSectionTitle(
                text = stringResource(R.string.vibration_duration),
                modifier = Modifier.padding(top = 8.dp),
            )
            durations.forEach { option ->
                SettingsChoiceRow(
                    label = stringResource(R.string.vibration_duration_value, option),
                    selected = option == duration,
                    onClick = { onDurationSelected(option) },
                    enabled = pattern != VIBRATION_PATTERN_OFF,
                    modifier = Modifier.testTag(vibrationDurationOptionTag(option)),
                )
            }
        }
    }
}

internal fun transitionOptionTag(transition: TransitionType): String = "transition_${transition.name}"

internal fun vibrationPatternOptionTag(pattern: String): String = "vibration_pattern_$pattern"

internal fun vibrationDurationOptionTag(duration: Int): String = "vibration_duration_$duration"

internal const val VIBRATION_PATTERN_OFF = "off"

internal fun animationSpeedSliderValue(speed: AnimationSpeed): Int = AnimationSpeed.MAX_STEP - speed.step

internal fun animationSpeedFromSliderValue(value: Int): AnimationSpeed =
    AnimationSpeed.ofStep(AnimationSpeed.MAX_STEP - value)

private val ANIMATION_SPEED_PRESETS = listOf(
    AnimationSpeed.SLOW,
    AnimationSpeed.NORMAL,
    AnimationSpeed.FAST,
    AnimationSpeed.OFF,
)

@Composable
internal fun SettingsListDensitySheet(
    density: ListDensity,
    onDensitySelected: (ListDensity) -> Unit,
    onDismiss: () -> Unit,
) {
    SettingsSheetScaffold(title = stringResource(R.string.list_density), onDismiss = onDismiss) {
        SettingsStepSlider(
            label = stringResource(R.string.list_density),
            appliedValue = density.spacing,
            valueLabel = { listDensityLabel(ListDensity.of(it)) },
            range = ListDensity.MIN_SPACING..ListDensity.MAX_SPACING,
            defaultValue = ListDensity.NORMAL.spacing,
            decreaseLabel = stringResource(R.string.list_density_decrease),
            increaseLabel = stringResource(R.string.list_density_increase),
            onCommit = { onDensitySelected(ListDensity.of(it)) },
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ListDensity.presets.forEach { preset ->
                    AppFilterChip(
                        selected = density == preset,
                        onClick = { onDensitySelected(preset) },
                        label = listDensityLabel(preset),
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsStepSlider(
    label: String,
    appliedValue: Int,
    valueLabel: @Composable (Int) -> String,
    range: IntRange,
    defaultValue: Int,
    decreaseLabel: String,
    increaseLabel: String,
    onCommit: (Int) -> Unit,
    presets: (@Composable () -> Unit)? = null,
) {
    var dragValue by remember(appliedValue) { mutableIntStateOf(appliedValue) }
    val commit: (Int) -> Unit = { value ->
        val clamped = value.coerceIn(range.first, range.last)
        dragValue = clamped
        if (clamped != appliedValue) onCommit(clamped)
    }
    val currentLabel = valueLabel(dragValue)
    AppCard(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)) {
        Column(Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    currentLabel,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                AppButton(
                    text = stringResource(CoreUiR.string.reset_label),
                    onClick = { commit(defaultValue) },
                    variant = AppButtonVariant.Text,
                    enabled = dragValue != defaultValue,
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { commit(dragValue - 1) }, enabled = dragValue > range.first) {
                    Icon(Icons.Default.Remove, decreaseLabel)
                }
                Slider(
                    value = dragValue.toFloat(),
                    onValueChange = { dragValue = it.roundToInt().coerceIn(range.first, range.last) },
                    onValueChangeFinished = { commit(dragValue) },
                    valueRange = range.first.toFloat()..range.last.toFloat(),
                    modifier = Modifier.weight(1f).semantics {
                        contentDescription = label
                        stateDescription = currentLabel
                    },
                )
                IconButton(onClick = { commit(dragValue + 1) }, enabled = dragValue < range.last) {
                    Icon(Icons.Default.Add, increaseLabel)
                }
            }
            presets?.invoke()
        }
    }
}

private fun fontCategoryLabel(category: FontCategory): Int = when (category) {
    FontCategory.RECOMMENDED -> R.string.font_category_recommended
    FontCategory.SANS -> R.string.font_category_sans
    FontCategory.SERIF -> R.string.font_category_serif
    FontCategory.MONOSPACE -> R.string.font_category_monospace
    FontCategory.EXPRESSIVE -> R.string.font_category_expressive
}
