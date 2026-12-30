package com.bookverse.contacts.domain.contacts.sim

import java.text.Normalizer

object SimContactInputPolicy {
    const val UNSUPPORTED_NAME_LENGTH = -1
    private const val GSM_SYMBOLS = " @£${'$'}¥_!\"#¤%&'()*+,-./:;<=>?¡§¿"
    private const val GSM_LETTERS = "èéùìòÇØøÅåΔΦΓΛΩΠΨΣΘΞÆæßÉÄÖÑÜäöñüà"
    private const val SERVICE_NUMBER_SYMBOLS = "+*#"
    private const val DIALABLE_SYMBOLS = "*#,;"

    fun normalizeName(name: String): String = name.trim().replace(Regex("\\s+"), " ")

    fun toGsmName(name: String): String? = buildString {
        name.forEach { char ->
            val supported = char.takeIf(::isGsm)
                ?: Normalizer.normalize(char.toString(), Normalizer.Form.NFD).first().takeIf(::isGsm)
                ?: return null
            append(supported)
        }
    }

    private fun isGsm(char: Char): Boolean =
        char in 'a'..'z' || char in 'A'..'Z' || char in '0'..'9' || char in GSM_SYMBOLS || char in GSM_LETTERS

    fun normalizeNumber(number: String): String = buildString {
        number.forEach { char ->
            when {
                char.isDigit() -> append(char.digitToInt())
                char == '+' && isEmpty() -> append(char)
                char in DIALABLE_SYMBOLS -> append(char)
            }
        }
    }

    fun numberWithCountry(number: String, countryCode: String?): String {
        val clean = normalizeNumber(number)
        val code = countryCode?.filter(Char::isDigit).orEmpty()
        return if (code.isEmpty() || clean.any { it in SERVICE_NUMBER_SYMBOLS }) clean else "+$code${clean.removePrefix(code)}"
    }

    fun check(
        card: SimCard,
        name: String,
        number: String,
        encodedNameLength: (String) -> Int?,
    ): SimWriteResult? {
        if (number.none(Char::isDigit)) return SimWriteResult.INVALID_NUMBER
        if (card.numberMaxLength != null && number.length > card.numberMaxLength) {
            return SimWriteResult.NUMBER_TOO_LONG
        }
        if (name.isNotEmpty()) {
            val length = encodedNameLength(name) ?: name.length
            if (length == UNSUPPORTED_NAME_LENGTH) return SimWriteResult.NAME_UNSUPPORTED
            if (card.nameMaxLength != null && length > card.nameMaxLength) return SimWriteResult.NAME_TOO_LONG
        }
        return null
    }
}
