package com.bookverse.contacts.ui.navigation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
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
        val labeled = labelMode != NavigationLabelMode.NEVER
        val itemMinHeight = if (labeled) DockItemMinHeight else DockIconOnlyItemMinHeight
        Row(
            Modifier.fillMaxWidth().padding(6.dp).selectableGroup().drawBehind {
                val cell = size.width / tabs.size
                val position = progress.coerceIn(0f, tabs.lastIndex.toFloat())
                val stretch = cell * 0.12f * sin((position - floor(position)) * PI).toFloat()
                val width = cell + stretch
                val left = (cell * position - stretch / 2f).coerceIn(0f, size.width - width)
                val height = if (labeled) DockLensHeight.toPx() else size.height
                drawLiquidGlassLens(
                    topLeft = Offset(left, 0f), size = Size(width, height),
                    contentColor = scheme.onSurface, dark = dark,
                )
            },
        ) {
            tabs.forEachIndexed { index, tab ->
                val selected = index == selectedIndex
                val emphasis = (1f - abs(progress - index)).coerceIn(0f, 1f)
                val color = lerp(scheme.onSurfaceVariant, selectedContent, emphasis)
                val labelPresence = dockLabelPresence(labelMode, emphasis)
                var labelHeight by remember(tab) { mutableIntStateOf(0) }
                var plays by remember(tab) { mutableIntStateOf(0) }
                var settled by remember(tab) { mutableStateOf(false) }
                LaunchedEffect(selected) {
                    if (selected && settled) plays++
                    settled = true
                }
                Column(
                    modifier = Modifier.weight(1f)
                        .clip(CircleShape)
                        .selectable(
                            selected = selected,
                            role = Role.Tab,
                            onClick = {
                                if (tapFeedback) haptics.performHapticFeedback(HapticFeedbackType.ContextClick)
                                if (selected) plays++
                                onTabSelected(tab)
                            },
                        )
                        .heightIn(min = itemMinHeight)
                        .padding(horizontal = 4.dp, vertical = if (labeled) 0.dp else 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = if (labeled) Arrangement.Top else Arrangement.Center,
                ) {
                    val title = stringResource(tab.titleResId)
                    val labelVisible = labelMode.showsLabel(selected)
                    val iconSize = dockIconSize(labelMode, emphasis)
                    Box(
                        modifier = if (labeled) {
                            Modifier.height(DockLensHeight).graphicsLayer {
                                translationY = (1f - labelPresence) * labelHeight / 2f
                            }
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
                                contentDescription = if (labelVisible) null else title,
                                modifier = Modifier.size(iconSize),
                            )
                        } else {
                            Icon(
                                tab.icon,
                                contentDescription = if (labelVisible) null else title,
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
                            modifier = Modifier
                                .onSizeChanged { labelHeight = it.height }
                                .padding(top = 2.dp, bottom = 4.dp)
                                .graphicsLayer { alpha = labelPresence }
                                .then(if (labelVisible) Modifier else Modifier.clearAndSetSemantics {}),
                        )
                    }
                }
            }
        }
    }
}

internal fun dockLabelPresence(labelMode: NavigationLabelMode, emphasis: Float): Float = when (labelMode) {
    NavigationLabelMode.ALWAYS -> 1f
    NavigationLabelMode.SELECTED -> emphasis.coerceIn(0f, 1f)
    NavigationLabelMode.NEVER -> 0f
}

internal fun dockIconSize(labelMode: NavigationLabelMode, emphasis: Float): Dp = when (labelMode) {
    NavigationLabelMode.NEVER -> DockIconOnlySize
    NavigationLabelMode.ALWAYS -> DockIconSize
    NavigationLabelMode.SELECTED -> lerp(DockIconOnlySize, DockIconSize, emphasis.coerceIn(0f, 1f))
}

internal val DockLensHeight = 38.dp
internal val DockIconSize = 22.dp
internal val DockIconOnlySize = 28.dp
internal val DockItemMinHeight = 64.dp
internal val DockIconOnlyItemMinHeight = 52.dp
