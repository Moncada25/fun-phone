package com.bookverse.contacts.ui.navigation

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.bookverse.contacts.settings.NavigationLabelMode
import com.bookverse.contacts.ui.theme.LocalAppChromeStyle
import com.bookverse.contacts.ui.theme.chromePolicy

internal const val MAIN_NAVIGATION_RAIL_TAG = "main_navigation_rail"

@Composable
internal fun MainTabNavigationRail(
    tabs: List<NavigationItem>,
    indicatorProgress: Float,
    backgroundColor: Color,
    onTabSelected: (NavigationItem) -> Unit,
    labelMode: NavigationLabelMode,
    header: @Composable () -> Unit,
) {
    val textColor = MaterialTheme.colorScheme.onBackground
    val showLabels = !LocalAppChromeStyle.current.chromePolicy.floatingDock || labelMode.showsLabels
    NavigationRail(
        modifier = Modifier.testTag(MAIN_NAVIGATION_RAIL_TAG),
        containerColor = backgroundColor,
        header = {
            header()
            Spacer(Modifier.height(8.dp))
        },
    ) {
        tabs.forEachIndexed { index, tab ->
            val selected = indicatorProgress >= index - 0.5f && indicatorProgress < index + 0.5f
            val title = stringResource(id = tab.titleResId)
            NavigationRailItem(
                selected = selected,
                onClick = { onTabSelected(tab) },
                icon = {
                    Icon(
                        imageVector = tab.icon,
                        contentDescription = if (showLabels) null else title,
                    )
                },
                label = if (showLabels) {
                    {
                        Text(
                            text = title,
                            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Normal,
                        )
                    }
                } else {
                    null
                },
                colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    selectedTextColor = textColor,
                    unselectedIconColor = textColor,
                    unselectedTextColor = textColor,
                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                ),
            )
        }
    }
}
