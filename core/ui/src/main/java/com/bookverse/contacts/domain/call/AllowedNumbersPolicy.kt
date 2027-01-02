package com.bookverse.contacts.domain.call

object AllowedNumbersPolicy {
    const val MAX_NUMBERS = 200
    private const val MIN_DIGITS = 3
    private const val MAX_DIGITS = 17
    private const val SEPARATORS = " -()./"

    fun normalize(number: String): String? {
        val compact = number.trim().filterNot(SEPARATORS::contains)
        val digits = compact.removePrefix("+")
        if (digits.length !in MIN_DIGITS..MAX_DIGITS || digits.any { it !in '0'..'9' }) return null
        return compact
    }

    fun decode(stored: Set<String>?): List<String> =
        stored.orEmpty().mapNotNull(::normalize).distinct().sorted().take(MAX_NUMBERS)
}
