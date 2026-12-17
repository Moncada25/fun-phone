package com.bookverse.contacts.ui.navigation

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import com.bookverse.contacts.settings.NavigationLabelMode
import com.bookverse.contacts.ui.theme.chromePolicy
import com.bookverse.contacts.ui.theme.LocalAppChromeStyle
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
internal fun MainTabNavigationBar(
    tabs: List<NavigationItem>,
    indicatorProgress: Float,
    backgroundColor: Color,
    onTabSelected: (NavigationItem) -> Unit,
    labelMode: NavigationLabelMode = NavigationLabelMode.ALWAYS,
) {
    if (LocalAppChromeStyle.current.chromePolicy.floatingDock) {
        ModernNavigationDock(tabs, indicatorProgress, onTabSelected, labelMode)
        return
    }
    val textColor = MaterialTheme.colorScheme.onBackground
    val selectedColor = MaterialTheme.colorScheme.primary
    Column {
        HorizontalDivider(
            thickness = 0.3.dp,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f),
        )
        NavigationBar(
            containerColor = backgroundColor,
            tonalElevation = 0.dp,
        ) {
            tabs.forEachIndexed { index, tab ->
                val selected =
                    indicatorProgress >= index - 0.5f && indicatorProgress < index + 0.5f
                val title = stringResource(id = tab.titleResId)
                val labelVisible = labelMode.showsLabel(selected)
                NavigationBarItem(
                    icon = { Icon(tab.icon, contentDescription = title) },
                    label = if (labelMode == NavigationLabelMode.NEVER) {
                        null
                    } else {
                        {
                            Text(
                                text = title,
                                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Normal,
                                modifier = if (labelVisible) Modifier else Modifier.clearAndSetSemantics {},
                            )
                        }
                    },
                    alwaysShowLabel = labelMode == NavigationLabelMode.ALWAYS,
                    selected = selected,
                    onClick = { onTabSelected(tab) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = selectedColor,
                        selectedTextColor = selectedColor,
                        unselectedIconColor = textColor,
                        unselectedTextColor = textColor,
                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                    ),
                )
            }
        }
    }
}
