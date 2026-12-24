package com.bookverse.contacts.settings

enum class NavigationLabelMode {
    ALWAYS,
    NEVER,
    ;

    val showsLabels: Boolean get() = this == ALWAYS

    companion object {
        val DEFAULT: NavigationLabelMode = ALWAYS

        private const val RETIRED_SELECTED_ONLY = "SELECTED"

        fun fromName(name: String?): NavigationLabelMode = when (name) {
            RETIRED_SELECTED_ONLY -> ALWAYS
            else -> entries.firstOrNull { it.name == name } ?: DEFAULT
        }
    }
}
