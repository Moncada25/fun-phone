package com.bookverse.contacts.domain.expenses

import com.bookverse.contacts.data.expenses.ExpenseType
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormatSymbols
import java.text.Normalizer
import java.time.DateTimeException
import java.time.LocalDate
import java.time.chrono.IsoChronology
import java.time.format.DateTimeFormatterBuilder
import java.time.format.FormatStyle
import java.util.Locale

data class ExpenseCaptureDraft(
    val type: ExpenseType? = null,
    val amount: Double? = null,
    val date: LocalDate? = null,
    val note: String? = null,
)

object ExpenseCaptureParser {
    private const val THOUSAND = 1000
    private const val LONG_DIGIT_RUN = 9
    private const val SHARED_NOTE_LENGTH = 80
    private const val WRAPPING_CHARACTERS = "()[]{}\"\u00AB\u00BB"

    private val slashDate = Regex("""^(\d{1,2})[/-](\d{1,2})(?:[/-](\d{2}|\d{4}))?$""")
    private val isoDate = Regex("""^(\d{4})-(\d{1,2})-(\d{1,2})$""")
    private val currencyCode = Regex("""^[A-Z]{3}$""")
    private val dottedDate = Regex("""^(\d{1,2})\.(\d{1,2})\.(\d{2}|\d{4})?$""")
    private val amountToken = Regex("""^(\p{Sc}*)(\d(?:[\d.,']*\d)?)([kK]?)(\p{Sc}*)$""")
    private val trailingPunctuation = Regex("""[.,;:!?]+$""")
    private val softTrailingPunctuation = Regex("""[,;:!?]+$""")
    private val combiningMarks = Regex("""\p{Mn}+""")
    private val whitespace = Regex("""\s+""")

    private val todayPhrases = phrases("today", "hoy", "heute", "aujourd'hui", "hoje")
    private val yesterdayPhrases = phrases("yesterday", "ayer", "gestern", "ontem")
    private val frenchYesterdayPhrases = phrases("hier")
    private val dayBeforeYesterdayPhrases = phrases(
        "the day before yesterday",
        "day before yesterday",
        "antes de ayer",
        "anteayer",
        "antier",
        "vorgestern",
        "avant-hier",
        "anteontem",
    )
    private val thousandWords = setOf("k", "mil", "thousand", "tausend", "mille")

    private class Token(val raw: String) {
        val key: String = normalize(trailingPunctuation.replace(raw, ""))
        var used: Boolean = false
    }

    private class AmountCandidate(
        val value: BigDecimal,
        val marked: Boolean,
        val longDigitRun: Boolean,
        val tokens: List<Token>,
    )

    fun parse(
        text: String,
        locale: Locale,
        today: LocalDate,
        fractionDigits: Int,
    ): ExpenseCaptureDraft {
        var body = text.trim()
        var type: ExpenseType? = null
        when {
            body.startsWith("+") -> {
                type = ExpenseType.INCOME
                body = body.drop(1)
            }
            body.startsWith("-") -> {
                type = ExpenseType.EXPENSE
                body = body.drop(1)
            }
        }
        val tokens = tokenize(body)
        val date = extractDate(tokens, locale, today)
        val amount = extractAmount(tokens, locale, fractionDigits, skipLongDigitRuns = false)
        val note = tokens.filterNot { it.used || it.raw.all(::isCurrencySymbol) }
            .joinToString(" ") { it.raw }
            .trim()
            .replaceFirstChar { if (it.isLowerCase()) it.titlecase(locale) else it.toString() }
        return ExpenseCaptureDraft(
            type = type,
            amount = amount,
            date = date,
            note = note.takeIf { it.isNotEmpty() },
        )
    }

    fun parseSharedText(
        text: String,
        locale: Locale,
        today: LocalDate,
        fractionDigits: Int,
    ): ExpenseCaptureDraft {
        val tokens = tokenize(text)
        val date = extractDate(tokens, locale, today)
        val amount = extractAmount(tokens, locale, fractionDigits, skipLongDigitRuns = true)
        val note = text.lineSequence()
            .map { line -> whitespace.replace(line.trim(), " ") }
            .firstOrNull { it.isNotEmpty() }
            ?.take(SHARED_NOTE_LENGTH)
            ?.trim()
        return ExpenseCaptureDraft(amount = amount, date = date, note = note)
    }

    private fun tokenize(text: String): List<Token> =
        text.trim().split(whitespace).filter { it.isNotEmpty() }.map { Token(it) }

    private fun extractDate(tokens: List<Token>, locale: Locale, today: LocalDate): LocalDate? {
        val relative = buildList {
            dayBeforeYesterdayPhrases.forEach { add(it to 2L) }
            yesterdayPhrases.forEach { add(it to 1L) }
            if (locale.language == "fr") frenchYesterdayPhrases.forEach { add(it to 1L) }
            todayPhrases.forEach { add(it to 0L) }
        }.sortedByDescending { it.first.size }
        for (start in tokens.indices) {
            for ((phrase, daysAgo) in relative) {
                if (matchesAt(tokens, start, phrase)) {
                    phrase.indices.forEach { tokens[start + it].used = true }
                    return today.minusDays(daysAgo)
                }
            }
        }
        val monthFirst = isMonthFirst(locale)
        for (token in tokens) {
            val explicit = parseExplicitDate(
                raw = softTrailingPunctuation.replace(unwrap(token.raw), ""),
                monthFirst = monthFirst,
                dottedWithoutYear = locale.language == "de",
                today = today,
            )
            if (explicit != null) {
                token.used = true
                return explicit
            }
        }
        return null
    }

    private fun matchesAt(tokens: List<Token>, start: Int, phrase: List<String>): Boolean {
        if (start + phrase.size > tokens.size) return false
        return phrase.indices.all { !tokens[start + it].used && tokens[start + it].key == phrase[it] }
    }

    private fun parseExplicitDate(
        raw: String,
        monthFirst: Boolean,
        dottedWithoutYear: Boolean,
        today: LocalDate,
    ): LocalDate? {
        val iso = isoDate.matchEntire(raw.trimEnd('.'))
        if (iso != null) {
            return try {
                LocalDate.of(iso.groupValues[1].toInt(), iso.groupValues[2].toInt(), iso.groupValues[3].toInt())
            } catch (_: DateTimeException) {
                null
            }
        }
        val slash = slashDate.matchEntire(raw.trimEnd('.'))
        val dotted = dottedDate.matchEntire(raw)?.takeIf { dottedWithoutYear || it.groupValues[3].isNotEmpty() }
        val match = slash ?: dotted ?: return null
        val first = match.groupValues[1].toInt()
        val second = match.groupValues[2].toInt()
        val yearText = match.groupValues[3]
        val day = if (monthFirst && slash != null) second else first
        val month = if (monthFirst && slash != null) first else second
        return try {
            if (yearText.isEmpty()) {
                val thisYear = LocalDate.of(today.year, month, day)
                if (thisYear.isAfter(today)) LocalDate.of(today.year - 1, month, day) else thisYear
            } else {
                val year = if (yearText.length == 2) 2000 + yearText.toInt() else yearText.toInt()
                LocalDate.of(year, month, day)
            }
        } catch (_: DateTimeException) {
            null
        }
    }

    private fun isMonthFirst(locale: Locale): Boolean {
        val pattern = DateTimeFormatterBuilder.getLocalizedDateTimePattern(
            FormatStyle.SHORT,
            null,
            IsoChronology.INSTANCE,
            locale,
        )
        val month = pattern.indexOf('M')
        val day = pattern.indexOf('d')
        return month in 0 until day
    }

    private fun extractAmount(
        tokens: List<Token>,
        locale: Locale,
        fractionDigits: Int,
        skipLongDigitRuns: Boolean,
    ): Double? {
        val scale = fractionDigits.coerceAtLeast(0)
        val decimalSeparator = DecimalFormatSymbols(locale).decimalSeparator
        val candidates = tokens.indices.mapNotNull { index ->
            amountCandidate(tokens, index, decimalSeparator, scale)
        }.filter { candidate -> candidate.marked || !skipLongDigitRuns || !candidate.longDigitRun }
        val best = candidates.filter { it.marked }.maxByOrNull { it.value }
            ?: candidates.maxByOrNull { it.value }
            ?: return null
        best.tokens.forEach { it.used = true }
        return best.value.setScale(scale, RoundingMode.HALF_UP).toDouble()
    }

    private fun amountCandidate(
        tokens: List<Token>,
        index: Int,
        decimalSeparator: Char,
        scale: Int,
    ): AmountCandidate? {
        val token = tokens[index]
        if (token.used) return null
        val match = amountToken.matchEntire(trailingPunctuation.replace(unwrap(token.raw), "")) ?: return null
        val number = parseNumber(match.groupValues[2], decimalSeparator, scale) ?: return null
        val previous = tokens.getOrNull(index - 1)?.takeIf { !it.used }
        val next = tokens.getOrNull(index + 1)?.takeIf { !it.used }
        val consumed = mutableListOf(token)
        var value = number
        if (match.groupValues[3].isNotEmpty()) {
            value = value.multiply(BigDecimal(THOUSAND))
        } else if (next != null && next.key in thousandWords) {
            value = value.multiply(BigDecimal(THOUSAND))
            consumed += next
        }
        if (value.signum() <= 0) return null
        val attachedSymbol = match.groupValues[1].isNotEmpty() || match.groupValues[4].isNotEmpty()
        val marks = listOfNotNull(previous, next).filter(::isCurrencyMark)
        consumed += marks
        val digits = match.groupValues[2]
        return AmountCandidate(
            value = value,
            marked = attachedSymbol || marks.isNotEmpty(),
            longDigitRun = digits.length >= LONG_DIGIT_RUN && digits.all(Char::isDigit),
            tokens = consumed,
        )
    }

    private fun parseNumber(raw: String, decimalSeparator: Char, scale: Int): BigDecimal? {
        val digits = raw.replace("'", "")
        val lastDot = digits.lastIndexOf('.')
        val lastComma = digits.lastIndexOf(',')
        val decimalIndex = when {
            lastDot >= 0 && lastComma >= 0 -> maxOf(lastDot, lastComma)
            lastDot < 0 && lastComma < 0 -> -1
            else -> {
                val index = maxOf(lastDot, lastComma)
                val separator = digits[index]
                val fraction = digits.length - index - 1
                when {
                    digits.count { it == separator } > 1 -> -1
                    fraction == 3 && (scale < 3 || separator != decimalSeparator) -> -1
                    else -> index
                }
            }
        }
        val plain = if (decimalIndex < 0) {
            digits.filter(Char::isDigit)
        } else {
            digits.substring(0, decimalIndex).filter(Char::isDigit) + "." + digits.substring(decimalIndex + 1)
        }
        return plain.toBigDecimalOrNull()
    }

    private fun isCurrencyMark(token: Token): Boolean {
        val raw = trailingPunctuation.replace(unwrap(token.raw), "")
        return raw.isNotEmpty() && (raw.all(::isCurrencySymbol) || currencyCode.matches(raw))
    }

    private fun unwrap(raw: String): String = raw.trim { it in WRAPPING_CHARACTERS }

    private fun isCurrencySymbol(char: Char): Boolean =
        Character.getType(char) == Character.CURRENCY_SYMBOL.toInt()

    private fun phrases(vararg values: String): List<List<String>> =
        values.map { value -> value.split(' ').map(::normalize) }

    private fun normalize(value: String): String =
        combiningMarks.replace(Normalizer.normalize(value.lowercase(Locale.ROOT), Normalizer.Form.NFD), "")
            .replace('\u2019', '\'')
}
