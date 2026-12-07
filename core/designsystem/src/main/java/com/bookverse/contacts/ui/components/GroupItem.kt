package com.bookverse.contacts.ui.components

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
    ListRow(
        title = title,
        modifier = modifier,
        supportingText = description,
        leadingIcon = icon,
        trailing = trailing,
        onClick = onClick,
        onLongClick = onLongClick,
    )
}
