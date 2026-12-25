package com.bookverse.contacts.ui.screens.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag

@Composable
internal fun SettingsGroupSheet(
    title: String,
    subtitle: String,
    items: List<SettingsItemModel>,
    onDismiss: () -> Unit,
    header: @Composable ColumnScope.() -> Unit = {},
) {
    SettingsSheetScaffold(
        title = title,
        subtitle = subtitle,
        onDismiss = onDismiss,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState()),
        ) {
            header()
            items.forEach { item ->
                val modifier = Modifier.testTag(settingsGroupItemTag(item.key))
                if (item.toggle != null) {
                    SettingsToggleItem(item = item, modifier = modifier)
                } else {
                    SettingsItemRow(
                        item = item.copy(
                            onClick = {
                                onDismiss()
                                item.onClick()
                            },
                        ),
                        modifier = modifier,
                    )
                }
            }
        }
    }
}

internal fun settingsGroupItemTag(key: String): String = "settings_group_item_$key"
