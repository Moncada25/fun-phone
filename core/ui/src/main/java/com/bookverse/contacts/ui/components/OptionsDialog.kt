package com.bookverse.contacts.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bookverse.contacts.core.ui.R

@Composable
fun OptionsDialog(
    title: String,
    options: List<String>,
    onOptionSelected: (Int) -> Unit,
    onDismiss: () -> Unit,
    icons: List<ImageVector?> = emptyList(),
) {
    val currentOnOptionSelected by rememberUpdatedState(onOptionSelected)
    OptionsDialog(
        title = title,
        options = options.mapIndexed { index, label ->
            OptionsDialogItem(
                label = label,
                icon = icons.getOrNull(index),
                onClick = { currentOnOptionSelected(index) },
            )
        },
        onDismiss = onDismiss,
        dismissOnOptionClick = false,
    )
}

@Immutable
data class OptionsDialogItem(
    val label: String,
    val icon: ImageVector?,
    val description: String? = null,
    val selected: Boolean = false,
    val enabled: Boolean = true,
    val destructive: Boolean = false,
    val onClick: () -> Unit
)

@Composable
fun OptionsDialog(
    title: String,
    options: List<OptionsDialogItem>,
    onDismiss: () -> Unit,
    footerLines: List<String> = emptyList(),
) {
    OptionsDialog(
        title = title,
        options = options,
        onDismiss = onDismiss,
        dismissOnOptionClick = true,
        footerLines = footerLines,
    )
}

@Composable
private fun OptionsDialog(
    title: String,
    options: List<OptionsDialogItem>,
    onDismiss: () -> Unit,
    dismissOnOptionClick: Boolean,
    footerLines: List<String> = emptyList(),
) {
    ButtonSheetScaffold(
        title = title,
        onDismiss = onDismiss,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            itemsIndexed(
                items = options,
                key = { index, option -> "${option.label}-$index" },
            ) { _, option ->
                OptionRow(
                    option = option,
                    onDismiss = if (dismissOnOptionClick) onDismiss else ({}),
                )
            }
        }
        if (footerLines.isNotEmpty()) {
            OptionsDialogFooter(lines = footerLines)
        }
    }
}

@Composable
private fun OptionsDialogFooter(lines: List<String>) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 14.dp, end = 14.dp, top = 12.dp)
            .semantics(mergeDescendants = true) {},
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        lines.forEach { line ->
            Text(
                text = line,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun OptionRow(
    option: OptionsDialogItem,
    onDismiss: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val actionColor = if (option.destructive) {
        colors.error
    } else if (option.selected) {
        colors.onPrimaryContainer
    } else {
        colors.onSurface
    }
    val contentColor = if (option.enabled) {
        if (option.destructive) colors.error
        else if (option.selected) colors.onPrimaryContainer
        else colors.onSurface
    } else {
        colors.onSurface.copy(alpha = 0.4f)
    }
    val iconTint = if (option.enabled) actionColor else actionColor.copy(alpha = 0.4f)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(
                color = if (option.selected) colors.primaryContainer else Color.Transparent,
                shape = RoundedCornerShape(16.dp),
            )
            .clickable(
                enabled = option.enabled,
                role = Role.Button,
            ) {
                onDismiss()
                option.onClick()
            }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        option.icon?.let { icon ->
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(
                        color = iconTint.copy(alpha = 0.12f),
                        shape = CircleShape,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                )
            }
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = option.label,
                color = contentColor,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = if (option.selected) FontWeight.SemiBold else FontWeight.Medium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            option.description?.takeIf(String::isNotBlank)?.let { desc ->
                Text(
                    text = desc,
                    color = contentColor.copy(alpha = 0.75f),
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (option.selected) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = stringResource(R.string.cd_selected),
                tint = colors.onPrimaryContainer,
            )
        }
    }
}
