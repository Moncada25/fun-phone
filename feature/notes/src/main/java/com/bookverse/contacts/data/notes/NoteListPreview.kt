package com.bookverse.contacts.data.notes

const val NOTE_PREVIEW_MAX_LENGTH = 140

fun notePreview(title: String, html: String): String? {
    val text = htmlToPlainText(html).replace('\n', ' ').trim()
    val firstLine = title.substringBefore('\n').trim()
    val rest = if (firstLine.isNotEmpty() && text.startsWith(firstLine)) text.substring(firstLine.length) else text
    return rest.trim().take(NOTE_PREVIEW_MAX_LENGTH).takeIf { it.isNotEmpty() }
}
