package com.bookverse.contacts.data.model

enum class PasswordsViewMode {
    LIST,
    GRID,
    ;

    companion object {
        fun fromName(name: String?): PasswordsViewMode = entries.firstOrNull { it.name == name } ?: LIST
    }
}

enum class PasswordsSortOrder {
    NAME,
    MODIFIED,
    CREATED,
    ;

    companion object {
        fun fromName(name: String?): PasswordsSortOrder = entries.firstOrNull { it.name == name } ?: NAME
    }
}
