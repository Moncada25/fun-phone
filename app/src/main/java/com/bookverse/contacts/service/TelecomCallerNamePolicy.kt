package com.bookverse.contacts.service

internal object TelecomCallerNamePolicy {
    fun usableName(
        telecomName: String?,
        number: String,
    ): String? {
        val name = telecomName?.trim().orEmpty()
        if (name.isEmpty()) return null
        if (digitsOf(name).isNotEmpty() && digitsOf(name) == digitsOf(number) && name.none(Char::isLetter)) {
            return null
        }
        return name
    }

    private fun digitsOf(text: String): String = text.filter(Char::isDigit)
}
