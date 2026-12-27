package com.bookverse.contacts.ui.screens.calls

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bookverse.contacts.core.ui.R
import com.bookverse.contacts.domain.call.CallBackgroundGroup
import com.bookverse.contacts.domain.call.CallBackgroundPreset

@Composable
fun CallBackgroundPresetPicker(
    selected: CallBackgroundPreset?,
    onSelected: (CallBackgroundPreset) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        CallBackgroundGroup.entries.forEach { group ->
            Text(
                text = stringResource(callBackgroundGroupLabelRes(group)),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                    .padding(start = 4.dp, top = 8.dp, end = 4.dp)
                    .semantics { heading() },
            )
            CallBackgroundGrid(
                presets = CallBackgroundPreset.entries.filter { it.group == group },
                selected = selected,
                onSelected = onSelected,
            )
        }
    }
}

@Composable
private fun CallBackgroundGrid(
    presets: List<CallBackgroundPreset>,
    selected: CallBackgroundPreset?,
    onSelected: (CallBackgroundPreset) -> Unit,
) {
    val tileMinWidth = CALL_BACKGROUND_TILE_MIN_WIDTH * LocalDensity.current.fontScale.coerceIn(1f, 1.5f)
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val columns = ((maxWidth + CALL_BACKGROUND_TILE_SPACING) / (tileMinWidth + CALL_BACKGROUND_TILE_SPACING))
            .toInt()
            .coerceAtLeast(2)
        Column(verticalArrangement = Arrangement.spacedBy(CALL_BACKGROUND_TILE_SPACING)) {
            presets.chunked(columns).forEach { rowPresets ->
                Row(horizontalArrangement = Arrangement.spacedBy(CALL_BACKGROUND_TILE_SPACING)) {
                    rowPresets.forEach { preset ->
                        CallBackgroundTile(
                            preset = preset,
                            selected = preset == selected,
                            onClick = { onSelected(preset) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag(callBackgroundOptionTag(preset.name)),
                        )
                    }
                    repeat(columns - rowPresets.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun CallBackgroundTile(
    preset: CallBackgroundPreset,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(if (selected) colors.primaryContainer else colors.surface)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(CALL_BACKGROUND_TILE_RATIO)
                .clip(RoundedCornerShape(12.dp))
                .border(1.dp, colors.outlineVariant, RoundedCornerShape(12.dp)),
        ) {
            CallBackgroundThumbnail(preset = preset, modifier = Modifier.fillMaxSize())
            if (selected) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = colors.onPrimaryContainer,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(24.dp)
                        .background(colors.primaryContainer, CircleShape)
                        .padding(4.dp),
                )
            }
        }
        Text(
            text = stringResource(callBackgroundPresetLabelRes(preset)),
            style = MaterialTheme.typography.labelMedium.copy(hyphens = Hyphens.Auto),
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = if (selected) colors.onPrimaryContainer else colors.onSurface,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@StringRes
fun callBackgroundPresetLabelRes(preset: CallBackgroundPreset): Int = when (preset) {
    CallBackgroundPreset.BLACK -> R.string.call_background_black
    CallBackgroundPreset.AURORA -> R.string.call_background_aurora
    CallBackgroundPreset.SUNSET -> R.string.call_background_sunset
    CallBackgroundPreset.OCEAN -> R.string.call_background_ocean
    CallBackgroundPreset.FOREST -> R.string.call_background_forest
    CallBackgroundPreset.MIDNIGHT -> R.string.call_background_midnight
    CallBackgroundPreset.EMBER -> R.string.call_background_ember
    CallBackgroundPreset.GRAPHITE -> R.string.call_background_graphite
    CallBackgroundPreset.STEEL -> R.string.call_background_steel
    CallBackgroundPreset.PLUM -> R.string.call_background_plum
    CallBackgroundPreset.BRONZE -> R.string.call_background_bronze
    CallBackgroundPreset.ROSE -> R.string.call_background_rose
    CallBackgroundPreset.LAGOON -> R.string.call_background_lagoon
    CallBackgroundPreset.DUNES -> R.string.call_background_dunes
    CallBackgroundPreset.PEAKS -> R.string.call_background_peaks
    CallBackgroundPreset.STARRY -> R.string.call_background_starry
    CallBackgroundPreset.WAVES -> R.string.call_background_waves
    CallBackgroundPreset.CONTOUR -> R.string.call_background_contour
}

@StringRes
private fun callBackgroundGroupLabelRes(group: CallBackgroundGroup): Int = when (group) {
    CallBackgroundGroup.COLOR -> R.string.call_background_group_colors
    CallBackgroundGroup.SCENE -> R.string.call_background_group_scenes
}

fun callBackgroundOptionTag(key: String): String = "call_background_$key"

private val CALL_BACKGROUND_TILE_MIN_WIDTH = 98.dp
private val CALL_BACKGROUND_TILE_SPACING = 8.dp
private const val CALL_BACKGROUND_TILE_RATIO = 0.72f
