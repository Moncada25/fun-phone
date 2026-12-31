package com.bookverse.contacts.ui.screens.tools

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bookverse.contacts.data.model.ToolItem
import com.bookverse.contacts.ui.components.AppCard
import com.bookverse.contacts.ui.components.AppCardVariant
import com.bookverse.contacts.ui.components.IconTile
import com.bookverse.contacts.ui.components.IconTileSize

@Composable
internal fun ToolGridTile(
    toolItem: ToolItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    showDescription: Boolean = true,
    trailing: (@Composable () -> Unit)? = null,
) {
    AppCard(
        modifier = modifier,
        variant = AppCardVariant.Outlined,
        onClick = onClick,
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconTile(icon = toolItem.icon, size = IconTileSize.Large)
            Spacer(Modifier.weight(1f))
            trailing?.invoke()
        }
        Spacer(Modifier.height(12.dp))
        Text(
            text = stringResource(toolItem.titleRes),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        if (showDescription) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = stringResource(toolItem.descriptionRes),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
