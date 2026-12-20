package com.bookverse.contacts.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Contacts
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.ui.graphics.vector.ImageVector
import com.bookverse.contacts.core.ui.R
import com.composables.icons.lucide.History
import com.composables.icons.lucide.Lucide

sealed class NavigationItem(
    val route: String,
    val titleResId: Int,
    val icon: ImageVector,
    val outlinedIcon: ImageVector = icon,
) {
    data object Favorites : NavigationItem(
        route = "favorites",
        titleResId = R.string.tab_favorites,
        icon = Icons.Filled.Favorite,
        outlinedIcon = Icons.Outlined.FavoriteBorder,
    )

    data object Contacts : NavigationItem(
        route = "contacts",
        titleResId = R.string.tab_contacts,
        icon = Icons.Filled.Contacts,
        outlinedIcon = Icons.Outlined.Contacts,
    )

    data object Recents : NavigationItem(
        route = "history",
        titleResId = R.string.tab_history,
        icon = Lucide.History
    )

    data object Extras : NavigationItem(
        route = "extras",
        titleResId = R.string.tab_extras,
        icon = Icons.Filled.Star,
        outlinedIcon = Icons.Outlined.StarBorder,
    )
}
