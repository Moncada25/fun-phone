package com.bookverse.contacts.ui.components

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.ChevronRight
import com.composables.icons.lucide.Lucide

@Composable
fun OutlinedListCard(
    items: List<@Composable () -> Unit>,
    modifier: Modifier = Modifier,
) {
    GroupedCard(
        items = items,
        modifier = modifier,
        variant = AppCardVariant.Outlined,
    )
}

@Composable
fun OutlinedListRow(
    icon: ImageVector,
    title: String,
    summary: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    trailingIcon: ImageVector? = Lucide.ChevronRight,
) {
    ListRow(
        title = title,
        modifier = modifier,
        supportingText = summary,
        leadingIcon = icon,
        onClick = onClick,
        trailing = trailingIcon?.let { trailingVector ->
            {
                Icon(
                    imageVector = trailingVector,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
        },
    )
}
