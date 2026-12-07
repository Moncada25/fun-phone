package com.bookverse.contacts.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.bookverse.contacts.ui.theme.AppChrome

enum class AppCardVariant {
    Surface,
    Tonal,
    Outlined,
}

enum class SectionHeaderStyle {
    Label,
    Title,
}

enum class IconTileSize(val container: Dp, val icon: Dp) {
    Small(32.dp, 18.dp),
    Medium(40.dp, 21.dp),
    Large(48.dp, 24.dp),
}

object AppCardDefaults {
    val Shape: Shape = RoundedCornerShape(AppChrome.groupCorner)
    val InnerShape: Shape = RoundedCornerShape(16.dp)
    val ContentPadding = PaddingValues(16.dp)

    @Composable
    fun containerColor(variant: AppCardVariant): Color = when (variant) {
        AppCardVariant.Surface, AppCardVariant.Outlined -> MaterialTheme.colorScheme.surface
        AppCardVariant.Tonal -> MaterialTheme.colorScheme.surfaceContainerHigh
    }

    @Composable
    fun border(variant: AppCardVariant): BorderStroke? = if (variant == AppCardVariant.Outlined) {
        BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    } else {
        null
    }
}

object ListRowDefaults {
    val MinHeight: Dp = 56.dp
    val ContentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
    val Spacing: Dp = 14.dp
    val DividerInset: Dp = 70.dp
}

@Composable
fun AppCard(
    modifier: Modifier = Modifier,
    variant: AppCardVariant = AppCardVariant.Surface,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = AppCardDefaults.ContentPadding,
    content: @Composable ColumnScope.() -> Unit,
) {
    val color = AppCardDefaults.containerColor(variant)
    val border = AppCardDefaults.border(variant)
    val body: @Composable () -> Unit = {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(contentPadding),
            content = content,
        )
    }
    if (onClick != null) {
        Surface(
            onClick = onClick,
            modifier = modifier.fillMaxWidth(),
            shape = AppCardDefaults.Shape,
            color = color,
            contentColor = MaterialTheme.colorScheme.onSurface,
            border = border,
            content = body,
        )
    } else {
        Surface(
            modifier = modifier.fillMaxWidth(),
            shape = AppCardDefaults.Shape,
            color = color,
            contentColor = MaterialTheme.colorScheme.onSurface,
            border = border,
            content = body,
        )
    }
}

@Composable
fun GroupedCard(
    items: List<@Composable () -> Unit>,
    modifier: Modifier = Modifier,
    variant: AppCardVariant = AppCardVariant.Surface,
    dividerInset: Dp = ListRowDefaults.DividerInset,
) {
    if (items.isEmpty()) return
    AppCard(
        modifier = modifier,
        variant = variant,
        contentPadding = PaddingValues(0.dp),
    ) {
        items.forEachIndexed { index, item ->
            item()
            if (index != items.lastIndex) {
                HorizontalDivider(
                    modifier = Modifier.padding(start = dividerInset, end = 16.dp),
                    color = MaterialTheme.colorScheme.outlineVariant,
                )
            }
        }
    }
}

@Composable
fun SectionHeader(
    text: String,
    modifier: Modifier = Modifier,
    style: SectionHeaderStyle = SectionHeaderStyle.Label,
    description: String? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(
                start = 4.dp,
                end = 4.dp,
                top = if (style == SectionHeaderStyle.Title) 8.dp else 12.dp,
                bottom = 8.dp,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = text,
                modifier = Modifier.semantics { heading() },
                style = when (style) {
                    SectionHeaderStyle.Label -> MaterialTheme.typography.labelLarge
                    SectionHeaderStyle.Title -> MaterialTheme.typography.titleMedium
                },
                fontWeight = FontWeight.SemiBold,
                color = when (style) {
                    SectionHeaderStyle.Label -> MaterialTheme.colorScheme.onSurfaceVariant
                    SectionHeaderStyle.Title -> MaterialTheme.colorScheme.onSurface
                },
            )
            description?.takeIf(String::isNotBlank)?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        trailing?.invoke()
    }
}

@Composable
fun IconTile(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    size: IconTileSize = IconTileSize.Medium,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHighest,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    contentDescription: String? = null,
) {
    Surface(
        modifier = modifier.size(size.container),
        shape = RoundedCornerShape(if (size == IconTileSize.Small) 10.dp else 12.dp),
        color = containerColor,
        contentColor = contentColor,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                modifier = Modifier.size(size.icon),
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ListRow(
    title: String,
    modifier: Modifier = Modifier,
    supportingText: String? = null,
    supportingAnnotatedText: AnnotatedString? = null,
    leadingIcon: ImageVector? = null,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    titleMaxLines: Int = 2,
    supportingMaxLines: Int = 2,
) {
    val clickModifier = if (onClick != null || onLongClick != null) {
        Modifier.combinedClickable(
            enabled = enabled,
            role = Role.Button,
            onClick = onClick ?: {},
            onLongClick = onLongClick,
        )
    } else {
        Modifier
    }
    ListRowLayout(
        title = title,
        modifier = modifier.then(clickModifier),
        supportingText = supportingAnnotatedText ?: supportingText?.let(::AnnotatedString),
        leadingIcon = leadingIcon,
        leading = leading,
        trailing = trailing,
        enabled = enabled,
        titleMaxLines = titleMaxLines,
        supportingMaxLines = supportingMaxLines,
    )
}

@Composable
fun SwitchListRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    supportingText: String? = null,
    leadingIcon: ImageVector? = null,
    enabled: Boolean = true,
) {
    ListRowLayout(
        title = title,
        modifier = modifier.toggleable(
            value = checked,
            enabled = enabled,
            role = Role.Switch,
            onValueChange = onCheckedChange,
        ),
        supportingText = supportingText?.let(::AnnotatedString),
        leadingIcon = leadingIcon,
        leading = null,
        trailing = {
            SettingSwitch(
                checked = checked,
                onCheckedChange = null,
                enabled = enabled,
            )
        },
        enabled = enabled,
        titleMaxLines = 2,
        supportingMaxLines = 3,
    )
}

@Composable
fun CheckboxListRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    supportingText: String? = null,
    leadingIcon: ImageVector? = null,
    leading: (@Composable () -> Unit)? = null,
    enabled: Boolean = true,
) {
    ListRowLayout(
        title = title,
        modifier = modifier.toggleable(
            value = checked,
            enabled = enabled,
            role = Role.Checkbox,
            onValueChange = onCheckedChange,
        ),
        supportingText = supportingText?.let(::AnnotatedString),
        leadingIcon = leadingIcon,
        leading = leading,
        trailing = {
            Checkbox(
                checked = checked,
                onCheckedChange = null,
                enabled = enabled,
            )
        },
        enabled = enabled,
        titleMaxLines = 2,
        supportingMaxLines = 2,
    )
}

@Composable
fun RadioListRow(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    supportingText: String? = null,
    leadingIcon: ImageVector? = null,
    leading: (@Composable () -> Unit)? = null,
    enabled: Boolean = true,
) {
    ListRowLayout(
        title = title,
        modifier = modifier.selectable(
            selected = selected,
            enabled = enabled,
            role = Role.RadioButton,
            onClick = onClick,
        ),
        supportingText = supportingText?.let(::AnnotatedString),
        leadingIcon = leadingIcon,
        leading = leading,
        trailing = {
            RadioButton(
                selected = selected,
                onClick = null,
                enabled = enabled,
            )
        },
        enabled = enabled,
        titleMaxLines = 2,
        supportingMaxLines = 2,
    )
}

@Composable
fun ListRowChevron() {
    Icon(
        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(20.dp),
    )
}

@Composable
fun ListRowValue(
    value: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
    ) {
        Text(
            text = value,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun ListRowLayout(
    title: String,
    modifier: Modifier,
    supportingText: AnnotatedString?,
    leadingIcon: ImageVector?,
    leading: (@Composable () -> Unit)?,
    trailing: (@Composable () -> Unit)?,
    enabled: Boolean,
    titleMaxLines: Int,
    supportingMaxLines: Int,
) {
    val colors = MaterialTheme.colorScheme
    val alpha = if (enabled) 1f else 0.38f
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = ListRowDefaults.MinHeight)
            .padding(ListRowDefaults.ContentPadding),
        horizontalArrangement = Arrangement.spacedBy(ListRowDefaults.Spacing),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        when {
            leading != null -> leading()
            leadingIcon != null -> IconTile(
                icon = leadingIcon,
                contentColor = colors.onSurface.copy(alpha = alpha),
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = colors.onSurface.copy(alpha = alpha),
                maxLines = titleMaxLines,
                overflow = TextOverflow.Ellipsis,
            )
            supportingText?.takeIf { it.isNotBlank() }?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant.copy(alpha = alpha),
                    maxLines = supportingMaxLines,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        trailing?.invoke()
    }
}
