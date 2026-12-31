package com.bookverse.contacts.ui.screens.tools

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.bookverse.contacts.data.model.ToolsOrderConfig
import com.bookverse.contacts.data.model.ToolsPreset
import com.bookverse.contacts.feature.tools.R
import com.bookverse.contacts.ui.components.GroupedCard
import com.bookverse.contacts.ui.components.RadioListRow
import com.bookverse.contacts.ui.components.SectionHeader

private data class PresetOption(
    val preset: ToolsPreset,
    @param:StringRes val titleRes: Int,
    @param:StringRes val descriptionRes: Int,
)

private val presetOptions = listOf(
    PresetOption(
        ToolsPreset.ESSENTIAL_PHONE,
        R.string.tools_preset_essential_phone,
        R.string.tools_preset_essential_phone_description,
    ),
    PresetOption(
        ToolsPreset.PHONE_AND_ORGANIZE,
        R.string.tools_preset_phone_and_organize,
        R.string.tools_preset_phone_and_organize_description,
    ),
    PresetOption(
        ToolsPreset.EVERYTHING,
        R.string.tools_preset_everything,
        R.string.tools_preset_everything_description,
    ),
)

@Composable
fun ToolsPresetSelector(
    toolsOrder: ToolsOrderConfig,
    onPresetSelected: (ToolsPreset) -> Unit,
    modifier: Modifier = Modifier,
) {
    val selectedPreset = if (toolsOrder.toolsMenuHidden) ToolsPreset.ESSENTIAL_PHONE else toolsOrder.matchingPreset()
    val presetRows: List<@Composable () -> Unit> = presetOptions.map { option ->
        {
            RadioListRow(
                title = stringResource(option.titleRes),
                selected = selectedPreset == option.preset,
                onClick = { onPresetSelected(option.preset) },
                supportingText = stringResource(option.descriptionRes),
            )
        }
    }
    val customRow: List<@Composable () -> Unit> = if (selectedPreset == null) {
        listOf(
            {
                RadioListRow(
                    title = stringResource(R.string.tools_preset_custom),
                    selected = true,
                    onClick = {},
                    supportingText = stringResource(R.string.tools_preset_custom_description),
                )
            },
        )
    } else {
        emptyList()
    }

    Column(modifier = modifier) {
        SectionHeader(
            text = stringResource(R.string.tools_presets_title),
            description = stringResource(R.string.tools_presets_description),
        )
        GroupedCard(
            items = presetRows + customRow,
            modifier = Modifier.selectableGroup(),
            dividerInset = 16.dp,
        )
    }
}
