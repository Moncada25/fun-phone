package com.bookverse.contacts.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.SecureFlagPolicy

object AppDialogDefaults {
    val Shape: Shape = RoundedCornerShape(28.dp)
    val HeaderShape: Shape = RoundedCornerShape(20.dp)
    val ContentPadding: Dp = 20.dp
    val ContentSpacing: Dp = 16.dp
    val MaxWidth: Dp = 560.dp
    val WindowMargin: Dp = 16.dp

    fun properties(
        dismissOnBackPress: Boolean = true,
        dismissOnClickOutside: Boolean = true,
        secure: Boolean = false,
    ): DialogProperties = DialogProperties(
        dismissOnBackPress = dismissOnBackPress,
        dismissOnClickOutside = dismissOnClickOutside,
        securePolicy = if (secure) {
            SecureFlagPolicy.SecureOn
        } else {
            SecureFlagPolicy.Inherit
        },
        usePlatformDefaultWidth = false,
    )
}

@Composable
fun AppDialogSurface(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    title: String? = null,
    subtitle: String? = null,
    properties: DialogProperties = AppDialogDefaults.properties(),
    scrollable: Boolean = true,
    actions: (@Composable RowScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = properties,
    ) {
        Surface(
            modifier = modifier
                .padding(horizontal = AppDialogDefaults.WindowMargin)
                .widthIn(max = AppDialogDefaults.MaxWidth)
                .fillMaxWidth(),
            shape = AppDialogDefaults.Shape,
            color = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ) {
            Column(
                modifier = Modifier.padding(AppDialogDefaults.ContentPadding),
                verticalArrangement = Arrangement.spacedBy(AppDialogDefaults.ContentSpacing),
            ) {
                if (title != null) {
                    AppDialogHeader(title = title, subtitle = subtitle)
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .then(
                            if (scrollable) {
                                Modifier.verticalScroll(rememberScrollState())
                            } else {
                                Modifier
                            },
                        ),
                    verticalArrangement = Arrangement.spacedBy(AppDialogDefaults.ContentSpacing),
                    content = content,
                )
                if (actions != null) {
                    AppActionRow(content = actions)
                }
            }
        }
    }
}

@Composable
fun AppDialogHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
) {
    val contentColor = MaterialTheme.colorScheme.onSurface
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = AppDialogDefaults.HeaderShape,
        color = contentColor.copy(alpha = 0.06f),
        contentColor = contentColor,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
            )
            subtitle?.takeIf(String::isNotBlank)?.let { supportingText ->
                Text(
                    text = supportingText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = contentColor.copy(alpha = 0.78f),
                )
            }
        }
    }
}
