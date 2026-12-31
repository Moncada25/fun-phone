package com.bookverse.contacts.ui.screens.tools

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import com.bookverse.contacts.feature.tools.R
import com.bookverse.contacts.ui.components.AppScreenScaffold as Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.ui.platform.LocalDensity
import com.bookverse.contacts.data.model.ToolsViewMode
import com.bookverse.contacts.domain.tools.ToolsGridPolicy
import com.bookverse.contacts.data.model.ToolItem
import com.bookverse.contacts.ui.components.AppCardDefaults
import com.bookverse.contacts.ui.components.AppSnackbarHost
import com.bookverse.contacts.ui.components.GroupItem
import com.bookverse.contacts.ui.components.SecondaryTopBar
import com.bookverse.contacts.ui.components.SettingSwitch
import com.bookverse.contacts.ui.components.rememberAppBarScrollBehavior
import com.bookverse.contacts.ui.components.moveItem
import com.bookverse.contacts.ui.components.rememberAppSnackbarState
import com.bookverse.contacts.ui.components.rememberDestinationListState
import com.bookverse.contacts.ui.components.rememberReorderState
import com.bookverse.contacts.ui.components.reorderGestures
import com.bookverse.contacts.ui.components.reorderableItem
import com.bookverse.contacts.ui.theme.LocalAppChromeStyle
import com.bookverse.contacts.ui.theme.AccentBarStyle
import com.bookverse.contacts.ui.viewmodel.AppSettingsViewModel
import com.bookverse.contacts.utils.ToolsRegistry

private const val LEADING_ITEMS = 1
private const val LIFT_SCALE_DELTA = 0.03f
private const val HIDDEN_TOOL_ALPHA = 0.45f

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ToolsReorderScreen(
    appSettingsViewModel: AppSettingsViewModel,
    onBackClick: () -> Unit,
) {
    val toolsOrder by appSettingsViewModel.toolsOrder.collectAsStateWithLifecycle()
    val viewMode by appSettingsViewModel.toolsViewMode.collectAsStateWithLifecycle()
    val passwordManagerEnabled by appSettingsViewModel.passwordManagerEnabled.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val hapticFeedback = LocalHapticFeedback.current

    val toolItems = remember(toolsOrder, passwordManagerEnabled) {
        ToolsRegistry.getToolItems(toolsOrder, passwordManagerEnabled, includeHidden = true)
    }

    val reorderItems = remember { mutableStateListOf<ToolItem>().apply { addAll(toolItems) } }

    LaunchedEffect(toolItems) {
        if (reorderItems.toList() != toolItems) {
            reorderItems.clear()
            reorderItems.addAll(toolItems)
        }
    }

    val grid = viewMode == ToolsViewMode.GRID
    val listState = rememberDestinationListState()
    val gridState = rememberLazyGridState()
    val snackbar = rememberAppSnackbarState()
    val disabledToolMessage = stringResource(R.string.tools_order_disabled_tool)
    val indexOf: (String) -> Int = { id -> reorderItems.indexOfFirst { it.id == id } }
    val canDrag: (String) -> Boolean = { id -> id !in toolsOrder.hiddenItems }
    val onBlocked: () -> Unit = {
        hapticFeedback.performHapticFeedback(HapticFeedbackType.Reject)
        if (snackbar.hostState.currentSnackbarData == null) snackbar.show(disabledToolMessage)
    }
    val onLift: () -> Unit = { hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress) }
    val onMove: (Int, Int) -> Unit = { from, to ->
        reorderItems.moveItem(from, to)
        hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }
    val onDrop: () -> Unit = {
        if (reorderItems.toList() != toolItems) {
            appSettingsViewModel.setToolsOrder(context, toolsOrder.withShownOrder(reorderItems.map { it.id }))
        }
    }
    val reorderState = if (grid) {
        rememberReorderState(
            gridState = gridState,
            leadingItems = LEADING_ITEMS,
            indexOf = indexOf,
            canDrag = canDrag,
            onBlocked = onBlocked,
            onLift = onLift,
            onMove = onMove,
            onDrop = onDrop,
        )
    } else {
        rememberReorderState(
            listState = listState,
            leadingItems = LEADING_ITEMS,
            indexOf = indexOf,
            canDrag = canDrag,
            onBlocked = onBlocked,
            onLift = onLift,
            onMove = onMove,
            onDrop = onDrop,
        )
    }
    val modern = LocalAppChromeStyle.current == AccentBarStyle.MODERN
    val scrollBehavior = rememberAppBarScrollBehavior { modern && reorderState.draggingKey == null }
    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            SecondaryTopBar(
                title = stringResource(R.string.tools_order_title),
                onBackClick = onBackClick,
                expandable = true,
                scrollBehavior = scrollBehavior,
            )
        },
        snackbarHost = { AppSnackbarHost(snackbar.hostState) },
    ) { paddingValues ->
        val contentModifier = Modifier
            .fillMaxSize()
            .padding(paddingValues)
            .reorderGestures(reorderState)
        val contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
        if (grid) {
            BoxWithConstraints {
                val columns = ToolsGridPolicy.columns((maxWidth - 32.dp).value, LocalDensity.current.fontScale)
                LazyVerticalGrid(
                    columns = GridCells.Fixed(columns),
                    state = gridState,
                    modifier = contentModifier,
                    contentPadding = contentPadding,
                    horizontalArrangement = Arrangement.spacedBy(ToolsGridPolicy.SPACING_DP.dp),
                    verticalArrangement = Arrangement.spacedBy(ToolsGridPolicy.SPACING_DP.dp),
                ) {
                    item(span = { GridItemSpan(maxLineSpan) }) { ToolsOrderInstructions() }
                    items(reorderItems, key = { it.id }) { toolItem ->
                        val isHidden = toolItem.id in toolsOrder.hiddenItems
                        ToolGridTile(
                            toolItem = toolItem,
                            onClick = { appSettingsViewModel.setToolHidden(context, toolItem.id, !isHidden) },
                            showDescription = false,
                            trailing = {
                                SettingSwitch(
                                    checked = !isHidden,
                                    onCheckedChange = { checked ->
                                        appSettingsViewModel.setToolHidden(context, toolItem.id, !checked)
                                    },
                                )
                            },
                            modifier = Modifier.reorderableItem(
                                itemScope = this,
                                state = reorderState,
                                key = toolItem.id,
                                shape = AppCardDefaults.Shape,
                                liftScaleDelta = LIFT_SCALE_DELTA,
                            ).alpha(if (isHidden) HIDDEN_TOOL_ALPHA else 1f),
                        )
                    }
                }
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = contentModifier,
                contentPadding = contentPadding,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item { ToolsOrderInstructions() }
                items(reorderItems, key = { it.id }) { toolItem ->
                    val isHidden = toolItem.id in toolsOrder.hiddenItems

                    GroupItem(
                        icon = toolItem.icon,
                        title = stringResource(toolItem.titleRes),
                        description = stringResource(toolItem.descriptionRes),
                        onClick = {
                            appSettingsViewModel.setToolHidden(context, toolItem.id, !isHidden)
                        },
                        trailing = {
                            SettingSwitch(
                                checked = !isHidden,
                                onCheckedChange = { checked ->
                                    appSettingsViewModel.setToolHidden(context, toolItem.id, !checked)
                                },
                            )
                        },
                        modifier = Modifier.reorderableItem(
                            itemScope = this,
                            state = reorderState,
                            key = toolItem.id,
                            shape = AppCardDefaults.InnerShape,
                            liftScaleDelta = LIFT_SCALE_DELTA,
                        ).alpha(if (isHidden) HIDDEN_TOOL_ALPHA else 1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun ToolsOrderInstructions() {
    Text(
        text = stringResource(R.string.tools_order_instructions),
        style = MaterialTheme.typography.bodyMedium,
        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        color = MaterialTheme.colorScheme.onSurface,
    )
}
