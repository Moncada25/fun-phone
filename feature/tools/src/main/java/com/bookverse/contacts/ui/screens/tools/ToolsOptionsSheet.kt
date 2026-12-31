package com.bookverse.contacts.ui.screens.tools

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.GridView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bookverse.contacts.data.model.ToolsPreset
import com.bookverse.contacts.data.model.ToolsViewMode
import com.bookverse.contacts.feature.tools.R
import com.bookverse.contacts.ui.components.AppCardDefaults
import com.bookverse.contacts.ui.components.ButtonSheetScaffold
import com.bookverse.contacts.ui.components.IconSegment
import com.bookverse.contacts.ui.components.IconSegmentedRow
import com.bookverse.contacts.ui.components.ListRowChevron
import com.bookverse.contacts.ui.components.SectionHeader
import com.bookverse.contacts.ui.components.SectionHeaderStyle
import com.bookverse.contacts.ui.viewmodel.AppSettingsViewModel
import com.bookverse.contacts.core.ui.R as CoreUiR

@Composable
fun ToolsOptionsSheet(
    appSettingsViewModel: AppSettingsViewModel,
    onDismiss: () -> Unit,
    onOpenOrder: () -> Unit,
    onPresetSelected: (ToolsPreset) -> Unit,
) {
    val context = LocalContext.current
    val toolsOrder by appSettingsViewModel.toolsOrder.collectAsStateWithLifecycle()
    val viewMode by appSettingsViewModel.toolsViewMode.collectAsStateWithLifecycle()

    ButtonSheetScaffold(
        title = stringResource(CoreUiR.string.tools_customize_title),
        onDismiss = onDismiss,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionHeader(text = stringResource(R.string.tools_view_title), style = SectionHeaderStyle.Title)
                IconSegmentedRow(
                    segments = listOf(
                        IconSegment(stringResource(R.string.tools_view_list), Icons.AutoMirrored.Filled.ViewList),
                        IconSegment(stringResource(R.string.tools_view_grid), Icons.Default.GridView),
                    ),
                    selectedIndex = viewMode.ordinal,
                    onSelected = { index ->
                        appSettingsViewModel.setToolsViewMode(context, ToolsViewMode.entries[index])
                    },
                )
            }
            ToolsPresetSelector(
                toolsOrder = toolsOrder,
                onPresetSelected = { preset ->
                    onPresetSelected(preset)
                    appSettingsViewModel.setToolsOrder(context, toolsOrder.applyPreset(preset))
                },
                modifier = Modifier.fillMaxWidth(),
            )
            SectionHeader(
                text = stringResource(R.string.tools_order_title),
                description = stringResource(R.string.tools_order_description),
                style = SectionHeaderStyle.Title,
                trailing = { ListRowChevron() },
                modifier = Modifier
                    .clip(AppCardDefaults.InnerShape)
                    .clickable(role = Role.Button, onClick = onOpenOrder)
                    .heightIn(min = 56.dp),
            )
        }
    }
}
