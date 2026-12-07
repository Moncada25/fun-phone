package com.bookverse.contacts.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector

@Composable
fun InfoGroupItem(
    icon: ImageVector,
    title: String,
    description: String,
    modifier: Modifier = Modifier,
) {
    ListRow(
        title = title,
        modifier = modifier,
        supportingText = description,
        leadingIcon = icon,
    )
}
