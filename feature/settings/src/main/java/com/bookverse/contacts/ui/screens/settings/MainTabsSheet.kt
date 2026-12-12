package com.bookverse.contacts.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bookverse.contacts.data.model.MainTabsConfig
import com.bookverse.contacts.feature.settings.R
import com.bookverse.contacts.ui.components.AppCard
import com.bookverse.contacts.ui.components.SettingSwitch

@Composable
internal fun MainTabsSheet(
    config: MainTabsConfig,
    extrasHidden: Boolean,
    onConfigChanged: (MainTabsConfig) -> Unit,
    onExtrasHiddenChanged: (Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val order = config.normalized().order
    SettingsSheetScaffold(
        title = stringResource(R.string.main_tabs_title),
        subtitle = stringResource(R.string.main_tabs_sheet_subtitle),
        onDismiss = onDismiss,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            order.forEachIndexed { index, route ->
                val label = stringResource(startupScreenLabelRes(route))
                val hidden = if (route == MainTabsConfig.EXTRAS) extrasHidden else route in config.hidden
                val canHide = route == MainTabsConfig.EXTRAS || route in MainTabsConfig.HIDEABLE
                AppCard(modifier = Modifier.testTag(mainTabRowTag(route))) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .padding(start = 16.dp, end = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = label,
                            modifier = Modifier
                                .weight(1f)
                                .alpha(if (hidden) HIDDEN_TAB_ALPHA else 1f),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        IconButton(
                            onClick = { onConfigChanged(config.moved(route, -1)) },
                            enabled = index > 0,
                            modifier = Modifier.testTag(mainTabMoveUpTag(route)),
                        ) {
                            Icon(
                                imageVector = Icons.Default.KeyboardArrowUp,
                                contentDescription = stringResource(R.string.main_tabs_move_up, label),
                            )
                        }
                        IconButton(
                            onClick = { onConfigChanged(config.moved(route, 1)) },
                            enabled = index < order.lastIndex,
                            modifier = Modifier.testTag(mainTabMoveDownTag(route)),
                        ) {
                            Icon(
                                imageVector = Icons.Default.KeyboardArrowDown,
                                contentDescription = stringResource(R.string.main_tabs_move_down, label),
                            )
                        }
                        if (canHide) {
                            val showLabel = stringResource(R.string.main_tabs_show, label)
                            SettingSwitch(
                                checked = !hidden,
                                onCheckedChange = { visible ->
                                    if (route == MainTabsConfig.EXTRAS) {
                                        onExtrasHiddenChanged(!visible)
                                    } else {
                                        onConfigChanged(config.withHidden(route, !visible))
                                    }
                                },
                                modifier = Modifier
                                    .testTag(mainTabSwitchTag(route))
                                    .semantics { contentDescription = showLabel },
                            )
                        }
                    }
                }
            }
        }
    }
}

internal fun mainTabRowTag(route: String): String = "main_tab_row_$route"

internal fun mainTabMoveUpTag(route: String): String = "main_tab_up_$route"

internal fun mainTabMoveDownTag(route: String): String = "main_tab_down_$route"

internal fun mainTabSwitchTag(route: String): String = "main_tab_switch_$route"

private const val HIDDEN_TAB_ALPHA = 0.45f
