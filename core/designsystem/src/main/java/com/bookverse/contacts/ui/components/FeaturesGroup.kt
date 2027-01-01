package com.bookverse.contacts.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bookverse.contacts.settings.AnimationSpeed.Companion.LocalAnimationSpeed

private const val MAX_SELECTION_FADE_MILLIS = 200

@Immutable
data class FeatureItem(
    val label: String,
    val detail: String,
    val icon: ImageVector,
)

@Composable
fun FeaturesGroup(
    features: List<FeatureItem>,
    modifier: Modifier = Modifier,
) {
    if (features.isEmpty()) return
    var selectedIndex by rememberSaveable { mutableIntStateOf(0) }

    val fontScale = LocalDensity.current.fontScale

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val columns = FeatureGridPolicy.columns(
            availableWidthDp = maxWidth.value,
            fontScale = fontScale,
            itemCount = features.size,
        )
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            FeaturesGrid(
                features = features,
                columns = columns,
                selectedIndex = selectedIndex,
                onSelect = { selectedIndex = it },
            )
            FeatureDetail(
                text = features[selectedIndex.coerceIn(features.indices)].detail,
                minLines = if (columns == FeatureGridPolicy.MAX_COLUMNS) 1 else 2,
            )
        }
    }
}

@Composable
private fun FeaturesGrid(
    features: List<FeatureItem>,
    columns: Int,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
) {
    Column(
        modifier = Modifier.selectableGroup(),
        verticalArrangement = Arrangement.spacedBy(FeatureGridPolicy.SPACING_DP.dp),
    ) {
        features.indices.chunked(columns).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(FeatureGridPolicy.SPACING_DP.dp)) {
                row.forEach { index ->
                    FeatureTile(
                        feature = features[index],
                        selected = index == selectedIndex,
                        onClick = { onSelect(index) },
                        modifier = Modifier.weight(1f),
                    )
                }
                repeat(columns - row.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun FeatureTile(
    feature: FeatureItem,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val fade = tween<Color>(
        LocalAnimationSpeed.current.durationMs.coerceAtMost(MAX_SELECTION_FADE_MILLIS),
    )
    val containerColor by animateColorAsState(
        targetValue = if (selected) colorScheme.primaryContainer else colorScheme.surface,
        animationSpec = fade,
        label = "featureTileContainer",
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) colorScheme.onPrimaryContainer else colorScheme.onSurface,
        animationSpec = fade,
        label = "featureTileContent",
    )
    val iconContainerColor by animateColorAsState(
        targetValue = if (selected) colorScheme.primaryContainer else colorScheme.surfaceContainerHighest,
        animationSpec = fade,
        label = "featureTileIcon",
    )

    Column(
        modifier = modifier
            .clip(AppCardDefaults.InnerShape)
            .background(containerColor)
            .selectable(selected = selected, role = Role.Tab, onClick = onClick)
            .padding(horizontal = 2.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        IconTile(
            icon = feature.icon,
            size = IconTileSize.Small,
            containerColor = iconContainerColor,
            contentColor = contentColor,
        )
        Text(
            text = feature.label,
            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.sp),
            color = contentColor,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun FeatureDetail(text: String, minLines: Int) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = AppCardDefaults.InnerShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            minLines = minLines,
            modifier = Modifier
                .padding(horizontal = 14.dp, vertical = 10.dp)
                .semantics { liveRegion = LiveRegionMode.Polite },
        )
    }
}
