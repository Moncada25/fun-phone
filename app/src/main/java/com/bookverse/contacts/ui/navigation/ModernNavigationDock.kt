package com.bookverse.contacts.ui.navigation

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.bookverse.contacts.data.model.ToolItem
import com.bookverse.contacts.settings.NavigationLabelMode
import com.bookverse.contacts.ui.components.LiquidGlassSurface
import com.bookverse.contacts.ui.components.drawLiquidGlassLens
import com.bookverse.contacts.ui.theme.AppChrome
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
internal fun ModernNavigationDock(
    tabs: List<NavigationItem>,
    progress: Float,
    onTabSelected: (NavigationItem) -> Unit,
    labelMode: NavigationLabelMode = NavigationLabelMode.DEFAULT,
    iconAnimations: Boolean = false,
    tapFeedback: Boolean = false,
    tool: ToolItem? = null,
    onToolClick: (ToolItem) -> Unit = {},
) {
    val scheme = MaterialTheme.colorScheme
    val dark = scheme.surface.luminance() < 0.5f
    val haptics = LocalHapticFeedback.current
    // Glass shifts with whatever scrolls beneath it, so the accent leans toward the neutral content color.
    val selectedContent = lerp(scheme.primary, scheme.onSurface, if (dark) 0.40f else 0.45f)
    LiquidGlassSurface(
        Modifier.widthIn(max = AppChrome.dockMaxWidth).fillMaxWidth()
            .padding(horizontal = AppChrome.dockMargin),
    ) {
        val selectedIndex = progress.roundToInt().coerceIn(0, tabs.lastIndex)
        val labeled = labelMode.showsLabels
        val itemMinHeight = if (labeled) DockItemMinHeight else DockIconOnlyItemMinHeight
        val dockTool = tool.takeUnless { labeled }
        val toolSlot = dockTool?.let { dockToolSlot(tabs.size) }
        val slots = if (toolSlot == null) tabs.size else tabs.size + 1
        val dockPadding = if (labeled) DockPadding else DockIconOnlyPadding
        Row(
            Modifier.fillMaxWidth().padding(dockPadding).selectableGroup().drawBehind {
                val cell = size.width / slots
                val position = progress.coerceIn(0f, tabs.lastIndex.toFloat())
                val rest = if (labeled) minOf(cell, DockLensWidth.toPx()) else cell
                val stretch = rest * 0.12f * sin((position - floor(position)) * PI).toFloat()
                val width = rest + stretch
                val left = (cell * dockSlotPosition(position, toolSlot) + (cell - width) / 2f).coerceIn(0f, size.width - width)
                val height = if (labeled) DockLensHeight.toPx() else size.height
                drawLiquidGlassLens(
                    topLeft = Offset(left, 0f), size = Size(width, height),
                    contentColor = scheme.onSurface, dark = dark,
                )
            },
        ) {
            tabs.forEachIndexed { index, tab ->
                if (dockTool != null && index == toolSlot) {
                    DockToolButton(
                        tool = dockTool,
                        onClick = {
                            if (tapFeedback) haptics.performHapticFeedback(HapticFeedbackType.ContextClick)
                            onToolClick(dockTool)
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
                val selected = index == selectedIndex
                val emphasis = (1f - abs(progress - index)).coerceIn(0f, 1f)
                val color = lerp(scheme.onSurfaceVariant, selectedContent, emphasis)
                var plays by remember(tab) { mutableIntStateOf(0) }
                var settled by remember(tab) { mutableStateOf(false) }
                LaunchedEffect(selected) {
                    if (selected && settled) plays++
                    settled = true
                }
                val interactions = remember(tab) { MutableInteractionSource() }
                val indication = LocalIndication.current
                Column(
                    modifier = Modifier.weight(1f)
                        .clip(CircleShape)
                        .selectable(
                            selected = selected,
                            interactionSource = interactions,
                            indication = if (labeled) null else indication,
                            role = Role.Tab,
                            onClick = {
                                if (tapFeedback) haptics.performHapticFeedback(HapticFeedbackType.ContextClick)
                                if (selected) plays++
                                onTabSelected(tab)
                            },
                        )
                        .heightIn(min = itemMinHeight),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = if (labeled) Arrangement.Top else Arrangement.Center,
                ) {
                    val title = stringResource(tab.titleResId)
                    val iconSize = dockIconSize(labelMode)
                    Box(
                        modifier = if (labeled) {
                            Modifier
                                .width(DockLensWidth)
                                .height(DockLensHeight)
                                .clip(CircleShape)
                                .indication(interactions, indication)
                        } else {
                            Modifier
                        },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (iconAnimations) {
                            DockAnimatedIcon(
                                tab = tab,
                                emphasis = emphasis,
                                plays = plays,
                                tint = color,
                                contentDescription = if (labeled) null else title,
                                modifier = Modifier.size(iconSize),
                            )
                        } else {
                            Icon(
                                tab.icon,
                                contentDescription = if (labeled) null else title,
                                tint = color,
                                modifier = Modifier.size(iconSize),
                            )
                        }
                    }
                    if (labeled) {
                        Text(
                            title,
                            color = lerp(scheme.onSurfaceVariant, scheme.onSurface, emphasis),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            modifier = Modifier.padding(start = 4.dp, top = 2.dp, end = 4.dp, bottom = 4.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DockToolButton(tool: ToolItem, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val interactions = remember(tool.id) { MutableInteractionSource() }
    Box(
        modifier = modifier
            .heightIn(min = DockIconOnlyItemMinHeight)
            .clickable(
                interactionSource = interactions,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(DockToolButtonSize)
                .clip(CircleShape)
                .background(scheme.primary)
                .indication(interactions, LocalIndication.current),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                tool.icon,
                contentDescription = stringResource(tool.titleRes),
                tint = scheme.onPrimary,
                modifier = Modifier.size(DockIconSize),
            )
        }
    }
}

internal fun dockIconSize(labelMode: NavigationLabelMode): Dp =
    if (labelMode.showsLabels) DockIconSize else DockIconOnlySize

internal val DockLensWidth = 64.dp
internal val DockLensHeight = 38.dp
internal val DockIconSize = 22.dp
internal val DockIconOnlySize = 28.dp
internal val DockItemMinHeight = 64.dp
internal val DockIconOnlyItemMinHeight = 48.dp
internal val DockToolButtonSize = 40.dp
private val DockPadding = 6.dp
private val DockIconOnlyPadding = 4.dp
