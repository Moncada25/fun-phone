package com.bookverse.contacts.ui.navigation

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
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
) {
    val scheme = MaterialTheme.colorScheme
    val dark = scheme.surface.luminance() < 0.5f
    // Glass shifts with whatever scrolls beneath it, so the accent leans toward the neutral content color.
    val selectedContent = lerp(scheme.primary, scheme.onSurface, if (dark) 0.40f else 0.45f)
    LiquidGlassSurface(
        Modifier.widthIn(max = AppChrome.dockMaxWidth).fillMaxWidth()
            .padding(horizontal = AppChrome.dockMargin),
    ) {
        val selectedIndex = progress.roundToInt().coerceIn(0, tabs.lastIndex)
        val itemMinHeight = if (labelMode == NavigationLabelMode.NEVER) DockIconOnlyItemMinHeight else DockItemMinHeight
        Row(
            Modifier.fillMaxWidth().padding(6.dp).selectableGroup().drawBehind {
                val cell = size.width / tabs.size
                val position = progress.coerceIn(0f, tabs.lastIndex.toFloat())
                val stretch = cell * 0.12f * sin((position - floor(position)) * PI).toFloat()
                val width = cell + stretch
                val left = (cell * position - stretch / 2f).coerceIn(0f, size.width - width)
                drawLiquidGlassLens(
                    topLeft = Offset(left, 0f), size = Size(width, size.height),
                    contentColor = scheme.onSurface, dark = dark,
                )
            },
        ) {
            tabs.forEachIndexed { index, tab ->
                val selected = index == selectedIndex
                val emphasis = (1f - abs(progress - index)).coerceIn(0f, 1f)
                val color = lerp(scheme.onSurfaceVariant, selectedContent, emphasis)
                Column(
                    modifier = Modifier.weight(1f)
                        .clip(CircleShape)
                        .selectable(selected = selected, role = Role.Tab, onClick = { onTabSelected(tab) })
                        .heightIn(min = itemMinHeight).padding(horizontal = 4.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    val title = stringResource(tab.titleResId)
                    val labelVisible = labelMode.showsLabel(selected)
                    val iconSize by animateDpAsState(
                        targetValue = dockIconSize(labelMode),
                        label = "dockIconSize",
                    )
                    if (labelMode == NavigationLabelMode.NEVER) {
                        DockMorphingIcon(
                            tab = tab,
                            emphasis = emphasis,
                            selected = selected,
                            tint = color,
                            contentDescription = title,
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
                    AnimatedVisibility(
                        visible = labelVisible,
                        enter = fadeIn() + expandVertically(expandFrom = Alignment.Top),
                        exit = fadeOut() + shrinkVertically(shrinkTowards = Alignment.Top),
                        label = "dockLabel",
                    ) {
                        Text(
                            title,
                            color = color,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DockMorphingIcon(
    tab: NavigationItem,
    emphasis: Float,
    selected: Boolean,
    tint: Color,
    contentDescription: String,
    modifier: Modifier = Modifier,
) {
    val pop = remember { Animatable(1f) }
    var settled by remember { mutableStateOf(false) }
    LaunchedEffect(selected) {
        if (selected && settled) {
            pop.snapTo(DockIconPopStart)
            pop.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMediumLow))
        }
        settled = true
    }
    Box(
        modifier = Modifier.graphicsLayer {
            val scale = pop.value * (DockIconRestScale + (1f - DockIconRestScale) * emphasis)
            scaleX = scale
            scaleY = scale
        },
    ) {
        Icon(
            tab.outlinedIcon,
            contentDescription = null,
            tint = tint,
            modifier = modifier.graphicsLayer { alpha = 1f - emphasis },
        )
        Icon(
            tab.icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = modifier.graphicsLayer { alpha = emphasis },
        )
    }
}

internal fun dockIconSize(labelMode: NavigationLabelMode) =
    if (labelMode == NavigationLabelMode.NEVER) DockIconOnlySize else DockIconSize

private const val DockIconPopStart = 0.78f
private const val DockIconRestScale = 0.9f
internal val DockIconSize = 22.dp
internal val DockIconOnlySize = 28.dp
internal val DockItemMinHeight = 64.dp
internal val DockIconOnlyItemMinHeight = 52.dp
