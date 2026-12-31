package com.bookverse.contacts.data.model

enum class ToolsViewMode {
    LIST,
    GRID,
    ;

    companion object {
        fun fromName(name: String?): ToolsViewMode = entries.firstOrNull { it.name == name } ?: LIST
    }
}
