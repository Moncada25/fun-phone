package com.bookverse.contacts.data.model

import androidx.compose.runtime.Immutable

@Immutable
data class MainTabsConfig(
    val order: List<String> = DEFAULT_ORDER,
    val hidden: Set<String> = emptySet(),
) {
    fun normalized(): MainTabsConfig {
        val known = order.filter { it in DEFAULT_ORDER }.distinct()
        return MainTabsConfig(
            order = known + DEFAULT_ORDER.filterNot { it in known },
            hidden = hidden.filterTo(mutableSetOf()) { it in HIDEABLE },
        )
    }

    fun visibleRoutes(extrasHidden: Boolean): List<String> =
        normalized().let { config ->
            config.order.filterNot { route ->
                route in config.hidden || (route == EXTRAS && extrasHidden)
            }
        }

    fun moved(route: String, offset: Int): MainTabsConfig {
        val current = normalized()
        val from = current.order.indexOf(route)
        val to = from + offset
        if (from < 0 || to !in current.order.indices) return current
        val reordered = current.order.toMutableList().apply { add(to, removeAt(from)) }
        return current.copy(order = reordered)
    }

    fun withHidden(route: String, isHidden: Boolean): MainTabsConfig {
        val current = normalized()
        if (route !in HIDEABLE) return current
        return current.copy(hidden = if (isHidden) current.hidden + route else current.hidden - route)
    }

    fun toStoredValue(): String = normalized().let { config ->
        config.order.joinToString(ITEM_SEPARATOR) + SECTION_SEPARATOR +
            config.hidden.sorted().joinToString(ITEM_SEPARATOR)
    }

    companion object {
        const val FAVORITES = "favorites"
        const val CONTACTS = "contacts"
        const val RECENTS = "history"
        const val EXTRAS = "extras"

        val DEFAULT_ORDER = listOf(FAVORITES, CONTACTS, RECENTS, EXTRAS)
        val HIDEABLE = setOf(FAVORITES)

        private const val ITEM_SEPARATOR = ","
        private const val SECTION_SEPARATOR = "|"

        fun fromStoredValue(stored: String?): MainTabsConfig {
            if (stored.isNullOrBlank()) return MainTabsConfig()
            val sections = stored.split(SECTION_SEPARATOR)
            fun items(index: Int) = sections.getOrNull(index).orEmpty()
                .split(ITEM_SEPARATOR)
                .map(String::trim)
                .filter(String::isNotEmpty)
            return MainTabsConfig(order = items(0), hidden = items(1).toSet()).normalized()
        }

        fun homeRoute(visibleRoutes: List<String>): String = visibleRoutes.firstOrNull() ?: CONTACTS

        fun startupRoute(requested: String?, visibleRoutes: List<String>): String =
            requested?.takeIf { it in visibleRoutes } ?: homeRoute(visibleRoutes)
    }
}
