package com.bookverse.contacts.domain.notes

object NoteTitlePolicy {
    const val DERIVED_TITLE_LENGTH = 30

    fun titleFor(content: String, currentTitle: String?): String {
        val kept = currentTitle?.trim().orEmpty()
        val firstLine = content.lineSequence().first().trim()
        return if (kept.isNotEmpty() && kept == firstLine) kept else content.take(DERIVED_TITLE_LENGTH)
    }
}
