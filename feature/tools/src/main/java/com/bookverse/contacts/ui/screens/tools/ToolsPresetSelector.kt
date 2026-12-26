package com.bookverse.contacts.ui.screens.tools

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

@Composable
fun ToolsPresetSelector(
    toolsOrder: ToolsOrderConfig,
    onPresetSelected: (ToolsPreset) -> Unit,
    modifier: Modifier = Modifier,
    customSelected: Boolean = false,
    onCustomSelected: (() -> Unit)? = null,
) {
    val selectedPreset = toolsOrder.matchingPreset().takeUnless { customSelected }
    val presetRows: List<@Composable () -> Unit> = ToolsPreset.entries.map { preset ->
        {
            RadioListRow(
                title = stringResource(preset.titleRes()),
                selected = selectedPreset == preset,
                onClick = { onPresetSelected(preset) },
                supportingText = stringResource(preset.descriptionRes()),
            )
        }
    }
    val customRow: List<@Composable () -> Unit> = if (selectedPreset == null || onCustomSelected != null) {
        listOf(
            {
                RadioListRow(
                    title = stringResource(R.string.tools_preset_custom),
                    selected = selectedPreset == null,
                    onClick = { onCustomSelected?.invoke() },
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

private fun ToolsPreset.titleRes(): Int = when (this) {
    ToolsPreset.ESSENTIAL_PHONE -> R.string.tools_preset_essential_phone
    ToolsPreset.PHONE_AND_ORGANIZE -> R.string.tools_preset_phone_and_organize
    ToolsPreset.EVERYTHING -> R.string.tools_preset_everything
}

private fun ToolsPreset.descriptionRes(): Int = when (this) {
    ToolsPreset.ESSENTIAL_PHONE -> R.string.tools_preset_essential_phone_description
    ToolsPreset.PHONE_AND_ORGANIZE -> R.string.tools_preset_phone_and_organize_description
    ToolsPreset.EVERYTHING -> R.string.tools_preset_everything_description
}
