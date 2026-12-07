package com.bookverse.contacts.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class AppButtonVariant {
    Primary,
    Secondary,
    Text,
    Destructive,
    Danger,
}

object AppButtonDefaults {
    val Shape: Shape = RoundedCornerShape(16.dp)
    val MinHeight: Dp = 52.dp
    val IconSize: Dp = 20.dp
    val IconSpacing: Dp = 8.dp
    val ContentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp)
    val ActionSpacing: Dp = 8.dp

    @Composable
    fun colors(variant: AppButtonVariant): ButtonColors {
        val colorScheme = MaterialTheme.colorScheme
        return when (variant) {
            AppButtonVariant.Primary -> ButtonDefaults.buttonColors(
                containerColor = colorScheme.primary,
                contentColor = colorScheme.onPrimary,
            )
            AppButtonVariant.Secondary -> ButtonDefaults.filledTonalButtonColors(
                containerColor = colorScheme.surface,
                contentColor = colorScheme.onSurface,
            )
            AppButtonVariant.Text -> ButtonDefaults.textButtonColors(
                contentColor = colorScheme.onSurface,
            )
            AppButtonVariant.Destructive -> ButtonDefaults.textButtonColors(
                contentColor = colorScheme.error,
            )
            AppButtonVariant.Danger -> ButtonDefaults.buttonColors(
                containerColor = colorScheme.error,
                contentColor = colorScheme.onError,
            )
        }
    }

    @Composable
    fun border(variant: AppButtonVariant, enabled: Boolean): BorderStroke? = if (variant == AppButtonVariant.Secondary) {
        val color = MaterialTheme.colorScheme.outlineVariant
        BorderStroke(1.dp, if (enabled) color else color.copy(alpha = 0.38f))
    } else {
        null
    }
}

@Composable
fun AppButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: AppButtonVariant = AppButtonVariant.Primary,
    icon: ImageVector? = null,
    iconContentDescription: String? = null,
    enabled: Boolean = true,
    loading: Boolean = false,
) {
    val colors = AppButtonDefaults.colors(variant)
    val currentOnClick by rememberUpdatedState(onClick)
    val guardedOnClick: () -> Unit = { if (!loading) currentOnClick() }
    val buttonModifier = modifier.heightIn(min = AppButtonDefaults.MinHeight)
    val content: @Composable RowScope.() -> Unit = {
        AppButtonContent(
            text = text,
            icon = icon,
            iconContentDescription = iconContentDescription,
            loading = loading,
        )
    }
    when (variant) {
        AppButtonVariant.Primary, AppButtonVariant.Danger -> Button(
            onClick = guardedOnClick,
            modifier = buttonModifier,
            enabled = enabled,
            shape = AppButtonDefaults.Shape,
            colors = colors,
            contentPadding = AppButtonDefaults.ContentPadding,
            content = content,
        )
        AppButtonVariant.Secondary -> FilledTonalButton(
            onClick = guardedOnClick,
            modifier = buttonModifier,
            enabled = enabled,
            shape = AppButtonDefaults.Shape,
            colors = colors,
            border = AppButtonDefaults.border(variant, enabled),
            contentPadding = AppButtonDefaults.ContentPadding,
            content = content,
        )
        AppButtonVariant.Text, AppButtonVariant.Destructive -> TextButton(
            onClick = guardedOnClick,
            modifier = buttonModifier,
            enabled = enabled,
            shape = AppButtonDefaults.Shape,
            colors = colors,
            contentPadding = AppButtonDefaults.ContentPadding,
            content = content,
        )
    }
}

@Composable
fun AppActionRow(
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(AppButtonDefaults.ActionSpacing),
        content = content,
    )
}

@Composable
private fun AppButtonContent(
    text: String,
    icon: ImageVector?,
    iconContentDescription: String?,
    loading: Boolean,
) {
    if (loading) {
        CircularProgressIndicator(
            modifier = Modifier
                .size(AppButtonDefaults.IconSize)
                .semantics { contentDescription = text },
            color = LocalContentColor.current,
            strokeWidth = 2.dp,
        )
        return
    }
    if (icon != null) {
        Icon(
            imageVector = icon,
            contentDescription = iconContentDescription,
            modifier = Modifier.size(AppButtonDefaults.IconSize),
        )
        Spacer(modifier = Modifier.width(AppButtonDefaults.IconSpacing))
    }
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
    )
}
