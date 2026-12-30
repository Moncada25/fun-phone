package com.bookverse.contacts.ui.screens.dialer

import java.text.Normalizer
import java.util.Locale

internal const val NUMBER_ONLY_SYMBOLS = "+*#"

private const val KEYPAD_DIGITS = "22233344455566677778889999"
private const val LAST_ASCII_CHAR = '\u007F'
private val expandedLetters = mapOf('ß' to "ss", 'æ' to "ae", 'œ' to "oe", 'ø' to "o")

internal fun keypadNameKeys(name: String): List<String> {
    val words = keypadWords(name)
    return words.indices.map { start -> words.subList(start, words.size).joinToString("") }
}

private fun keypadWords(name: String): List<String> {
    val lowercase = name.lowercase(Locale.ROOT)
    val letters = if (lowercase.all { it <= LAST_ASCII_CHAR }) {
        lowercase
    } else {
        Normalizer.normalize(lowercase, Normalizer.Form.NFD)
            .filterNot { Character.getType(it) == Character.NON_SPACING_MARK.toInt() }
            .map { letter -> expandedLetters[letter] ?: letter.toString() }
            .joinToString("")
    }
    val digits = letters.map { letter ->
        when (letter) {
            in 'a'..'z' -> KEYPAD_DIGITS[letter - 'a']
            in '0'..'9' -> letter
            else -> ' '
        }
    }
    return digits.joinToString("").split(' ').filter { it.isNotEmpty() }
}
