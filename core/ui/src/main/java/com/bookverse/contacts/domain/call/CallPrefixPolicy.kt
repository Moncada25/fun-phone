package com.bookverse.contacts.domain.call

object CallPrefixPolicy {
    const val MAX_PREFIXES = 50
    const val MAX_INPUT_LENGTH = 16
    private const val MIN_NATIONAL_DIGITS = 2
    private const val MAX_DIGITS = 12
    private const val MIN_NATIONAL_NUMBER_DIGITS = 8
    private const val SEPARATORS = " -()."

    fun normalize(input: String): String? {
        val trimmed = input.trim()
        val compact = trimmed.filterNot(SEPARATORS::contains)
        val international = compact.startsWith('+') || compact.startsWith("00")
        val digits = if (compact.startsWith('+')) compact.drop(1) else if (international) compact.drop(2) else compact
        if (digits.isEmpty() || digits.length > MAX_DIGITS || digits.any { it !in '0'..'9' }) return null
        return when {
            international -> if (digits.startsWith('0')) null else "+$digits"
            digits.length < MIN_NATIONAL_DIGITS -> null
            else -> digits
        }
    }

    fun matches(prefixes: Collection<String>, number: String, homeCallingCode: String?): Boolean {
        if (prefixes.isEmpty()) return false
        val forms = NumberForms.of(number, homeCallingCode?.filter(Char::isDigit)?.takeIf(String::isNotEmpty))
        return prefixes.any { prefix ->
            val digits = prefix.removePrefix("+")
            val candidates = if (prefix.startsWith('+')) forms.international else forms.national
            digits.isNotEmpty() && candidates.any { it.length > digits.length && it.startsWith(digits) }
        }
    }

    fun coversHomeCountry(prefix: String, homeCallingCode: String?): Boolean {
        val home = homeCallingCode?.filter(Char::isDigit).orEmpty()
        return home.isNotEmpty() && prefix.startsWith('+') && home.startsWith(prefix.drop(1))
    }

    fun decode(stored: Set<String>?): List<String> =
        stored.orEmpty().mapNotNull(::normalize).distinct().sorted().take(MAX_PREFIXES)

    private class NumberForms(val international: Set<String>, val national: Set<String>) {
        companion object {
            fun of(number: String, home: String?): NumberForms {
                val compact = number.filter { it.isDigit() || it == '+' }
                val digits = compact.filter(Char::isDigit)
                val significant = when {
                    compact.startsWith('+') -> digits
                    digits.startsWith("00") -> digits.drop(2)
                    home != null && digits.startsWith(home) &&
                        digits.length >= home.length + MIN_NATIONAL_NUMBER_DIGITS + 1 -> digits
                    else -> return local(digits, home)
                }
                val national = if (home != null && significant.startsWith(home)) {
                    withTrunkVariants(significant.drop(home.length))
                } else {
                    emptySet()
                }
                val redial = if (compact.startsWith('+') || digits.startsWith("00")) emptySet() else setOf(digits)
                return NumberForms(
                    international = setOf(significant) + national.mapNotNull { home?.plus(it) },
                    national = national + redial,
                )
            }

            private fun local(digits: String, home: String?): NumberForms {
                val national = withTrunkVariants(digits)
                return NumberForms(
                    international = if (home == null) emptySet() else national.map { home + it }.toSet(),
                    national = national,
                )
            }

            private fun withTrunkVariants(digits: String): Set<String> {
                val withoutTrunk = digits.trimStart('0')
                return setOf(digits, withoutTrunk, "0$withoutTrunk").filter(String::isNotEmpty).toSet()
            }
        }
    }
}
