package com.bookverse.contacts.ui.screens.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import com.bookverse.contacts.feature.settings.R
import com.bookverse.contacts.ui.components.AppCard
import com.bookverse.contacts.ui.components.IconTile
import com.bookverse.contacts.ui.components.ListRowChevron
import com.bookverse.contacts.ui.components.ListRowDefaults
import com.bookverse.contacts.ui.components.SettingSwitch

@Immutable
internal data class SettingsToggleModel(
    val checked: Boolean,
    val onCheckedChange: (Boolean) -> Unit,
    val enabled: Boolean = true,
)

@Immutable
internal data class SettingsItemModel(
    val key: String,
    val icon: ImageVector,
    val title: String,
    val description: String?,
    val onClick: () -> Unit,
    val currentValue: String? = null,
    val toggle: SettingsToggleModel? = null,
    val searchTerms: List<String> = emptyList(),
)

@Immutable
internal data class SettingsSectionModel(
    val key: String,
    val title: String,
    val description: String,
    val items: List<SettingsItemModel>,
)

@Composable
internal fun SettingsSectionCard(
    section: SettingsSectionModel,
    modifier: Modifier = Modifier,
) {
    var expanded by rememberSaveable(section.key) { mutableStateOf(false) }
    val arrowRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        label = "settings section arrow",
    )
    val expandedLabel = stringResource(if (expanded) R.string.collapse else R.string.expand)

    AppCard(
        modifier = modifier,
        contentPadding = PaddingValues(0.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .semantics { stateDescription = expandedLabel }
                .clickable(role = Role.Button) { expanded = !expanded }
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(ListRowDefaults.Spacing),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = section.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = section.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(
                imageVector = Icons.Default.ExpandMore,
                contentDescription = expandedLabel,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .size(24.dp)
                    .rotate(arrowRotation),
            )
        }

        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    color = MaterialTheme.colorScheme.outlineVariant,
                )
                section.items.forEachIndexed { index, item ->
                    if (item.toggle == null) {
                        SettingsItemRow(
                            item = item,
                        )
                    } else {
                        SettingsToggleItem(
                            item = item,
                        )
                    }
                    if (index != section.items.lastIndex) {
                        HorizontalDivider(
                            modifier = Modifier.padding(start = ListRowDefaults.DividerInset, end = 16.dp),
                            color = MaterialTheme.colorScheme.outlineVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun SettingsItemRow(
    item: SettingsItemModel,
    modifier: Modifier = Modifier,
) {
    SettingsItemContent(
        item = item,
        modifier = modifier.clickable(role = Role.Button, onClick = item.onClick),
        toggle = null,
    )
}

@Composable
internal fun SettingsToggleItem(
    item: SettingsItemModel,
    modifier: Modifier = Modifier,
) {
    val toggle = requireNotNull(item.toggle) { "SettingsToggleItem requires toggle state" }
    SettingsItemContent(
        item = item,
        modifier = modifier.toggleable(
            value = toggle.checked,
            enabled = toggle.enabled,
            role = Role.Switch,
            onValueChange = toggle.onCheckedChange,
        ),
        toggle = toggle,
    )
}

@Composable
private fun SettingsItemContent(
    item: SettingsItemModel,
    modifier: Modifier,
    toggle: SettingsToggleModel?,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = ListRowDefaults.MinHeight)
            .padding(ListRowDefaults.ContentPadding),
        contentAlignment = Alignment.CenterStart,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(ListRowDefaults.Spacing),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconTile(icon = item.icon)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                SettingsTitleWithValue(
                    title = {
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    },
                    value = item.currentValue?.let { value ->
                        {
                            Text(
                                text = value,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    },
                )
                if (item.description != null) {
                    Text(
                        text = item.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            when {
                toggle != null -> SettingSwitch(
                    checked = toggle.checked,
                    onCheckedChange = null,
                    enabled = toggle.enabled,
                )

                else -> ListRowChevron()
            }
        }
    }
}

@Composable
private fun SettingsTitleWithValue(
    title: @Composable () -> Unit,
    value: (@Composable () -> Unit)?,
) {
    if (value == null) {
        title()
        return
    }
    Layout(contents = listOf(title, value)) { (titleMeasurables, valueMeasurables), constraints ->
        val available = constraints.maxWidth
        val gap = VALUE_GAP.roundToPx()
        val minInline = VALUE_MIN_INLINE_WIDTH.roundToPx()
        val titlePlaceable = titleMeasurables.first().measure(constraints.copy(minWidth = 0))
        val valueMeasurable = valueMeasurables.first()
        val placement = settingsValuePlacement(
            availableWidth = available,
            titleWidth = titlePlaceable.width,
            valueWidth = valueMeasurable.maxIntrinsicWidth(titlePlaceable.height),
            gap = gap,
            minInlineWidth = minInline,
        )
        val valuePlaceable = valueMeasurable.measure(
            Constraints(minWidth = 0, maxWidth = placement.valueMaxWidth),
        )
        if (placement.inline) {
            val titleBaseline = titlePlaceable[FirstBaseline]
            val valueBaseline = valuePlaceable[FirstBaseline]
            val baseline = maxOf(titleBaseline, valueBaseline)
            val titleY = baseline - titleBaseline
            val valueY = baseline - valueBaseline
            val height = maxOf(titleY + titlePlaceable.height, valueY + valuePlaceable.height)
            layout(available, height) {
                titlePlaceable.place(0, titleY)
                valuePlaceable.place(titlePlaceable.width + gap, valueY)
            }
        } else {
            layout(available, titlePlaceable.height + valuePlaceable.height) {
                titlePlaceable.place(0, 0)
                valuePlaceable.place(0, titlePlaceable.height)
            }
        }
    }
}

@Composable
internal fun SettingsSheetSectionTitle(
    text: String,
    modifier: Modifier = Modifier,
    description: String? = null,
) {
    Column(
        modifier = modifier.padding(horizontal = 4.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = text,
            modifier = Modifier.semantics { heading() },
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        description?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

internal data class SettingsValuePlacement(val inline: Boolean, val valueMaxWidth: Int)

internal fun settingsValuePlacement(
    availableWidth: Int,
    titleWidth: Int,
    valueWidth: Int,
    gap: Int,
    minInlineWidth: Int,
): SettingsValuePlacement {
    val remaining = availableWidth - titleWidth - gap
    val fitsInline = remaining >= minOf(valueWidth, minInlineWidth)
    return if (fitsInline) {
        SettingsValuePlacement(inline = true, valueMaxWidth = remaining.coerceAtLeast(0))
    } else {
        SettingsValuePlacement(inline = false, valueMaxWidth = availableWidth)
    }
}

private val VALUE_GAP = 8.dp
private val VALUE_MIN_INLINE_WIDTH = 72.dp
