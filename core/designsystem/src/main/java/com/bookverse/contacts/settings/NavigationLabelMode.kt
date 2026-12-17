package com.bookverse.contacts.settings

enum class NavigationLabelMode {
    ALWAYS,
    SELECTED,
    NEVER,
    ;

    fun showsLabel(selected: Boolean): Boolean = when (this) {
        ALWAYS -> true
        SELECTED -> selected
        NEVER -> false
    }

    companion object {
        fun fromName(name: String?): NavigationLabelMode = entries.firstOrNull { it.name == name } ?: ALWAYS
    }
}
