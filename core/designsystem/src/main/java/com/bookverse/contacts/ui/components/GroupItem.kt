package com.bookverse.contacts.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector

@Composable
fun GroupItem(
    icon: ImageVector,
    title: String,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = AppCardDefaults.InnerShape,
        color = MaterialTheme.colorScheme.surface,
    ) {
        ListRow(
            title = title,
            supportingText = description,
            leadingIcon = icon,
            trailing = trailing,
            onClick = onClick,
            onLongClick = onLongClick,
        )
    }
}
