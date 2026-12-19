package com.bookverse.contacts.data.expenses

import java.math.BigDecimal
import java.time.LocalDate

data class ExpenseCsvHeaders(
    val date: String,
    val type: String,
    val amount: String,
    val currency: String,
    val category: String,
    val note: String,
    val recurring: String,
) {
    fun toRow(): List<String> = listOf(date, type, amount, currency, category, note, recurring)
}

data class ExpenseCsvRow(
    val date: LocalDate,
    val type: ExpenseType,
    val amount: Double,
    val category: String,
    val note: String?,
    val isFixed: Boolean,
)

data class ExpenseCsvImportSummary(val imported: Int, val duplicates: Int)

object ExpenseCsv {
    const val DELIMITER = ','
    private const val SEMICOLON = ';'
    const val LINE_BREAK = "\r\n"
    const val BYTE_ORDER_MARK = "\uFEFF"
    const val MIME_TYPE = "text/csv"
    val IMPORT_MIME_TYPES = arrayOf(
        MIME_TYPE,
        "text/comma-separated-values",
        "application/csv",
        "text/plain",
        "application/octet-stream",
    )

    private const val QUOTE = '"'
    private const val FORMULA_GUARD = '\''
    private val formulaTriggers = charArrayOf('=', '+', '-', '@', '\t', '\r')

    fun escapeField(value: String): String {
        val needsQuoting = value.any { it == DELIMITER || it == QUOTE || it == '\r' || it == '\n' }
        if (!needsQuoting) return value
        val builder = StringBuilder(value.length + 2)
        builder.append(QUOTE)
        value.forEach { char ->
            if (char == QUOTE) builder.append(QUOTE)
            builder.append(char)
        }
        builder.append(QUOTE)
        return builder.toString()
    }

    fun neutralizeFormula(value: String): String =
        if (value.isNotEmpty() && value[0] in formulaTriggers) "$FORMULA_GUARD$value" else value

    fun formatAmount(amount: Double): String {
        if (amount.isNaN() || amount.isInfinite()) return ""
        val plain = BigDecimal.valueOf(amount).stripTrailingZeros().toPlainString()
        return if (plain == "-0") "0" else plain
    }

    fun row(fields: List<String>): String =
        fields.joinToString(separator = DELIMITER.toString(), transform = ::escapeField)

    fun transactionRow(transaction: ExpenseTransaction, currencyCode: String): String = row(
        listOf(
            transaction.date.toString(),
            transaction.type.name,
            formatAmount(transaction.amount),
            currencyCode,
            neutralizeFormula(transaction.categoryName),
            neutralizeFormula(transaction.note.orEmpty()),
            transaction.isFixed.toString(),
        )
    )

    fun write(
        out: Appendable,
        headers: ExpenseCsvHeaders,
        transactions: Iterable<ExpenseTransaction>,
        currencyCode: String,
    ): Int {
        out.append(BYTE_ORDER_MARK)
        out.append(row(headers.toRow())).append(LINE_BREAK)
        var count = 0
        transactions.forEach { transaction ->
            out.append(transactionRow(transaction, currencyCode)).append(LINE_BREAK)
            count++
        }
        return count
    }

    private const val COLUMN_COUNT = 7

    fun restoreFormula(value: String): String =
        if (value.length > 1 && value[0] == FORMULA_GUARD && value[1] in formulaTriggers) value.substring(1) else value

    fun parseRecords(text: String, delimiter: Char = DELIMITER): List<List<String>> {
        val input = text.removePrefix(BYTE_ORDER_MARK)
        val records = mutableListOf<List<String>>()
        var fields = mutableListOf<String>()
        val field = StringBuilder()
        var inQuotes = false
        var fieldStarted = false
        var index = 0
        fun endField() {
            fields.add(field.toString())
            field.setLength(0)
            fieldStarted = false
        }
        fun endRecord() {
            endField()
            if (fields.size > 1 || fields[0].isNotEmpty()) records.add(fields)
            fields = mutableListOf()
        }
        while (index < input.length) {
            val char = input[index]
            if (inQuotes) {
                if (char == QUOTE) {
                    if (index + 1 < input.length && input[index + 1] == QUOTE) {
                        field.append(QUOTE)
                        index++
                    } else {
                        inQuotes = false
                    }
                } else {
                    field.append(char)
                }
            } else {
                when (char) {
                    QUOTE -> if (!fieldStarted && field.isEmpty()) inQuotes = true else field.append(char)
                    delimiter -> endField()
                    '\r' -> {
                        endRecord()
                        if (index + 1 < input.length && input[index + 1] == '\n') index++
                    }
                    '\n' -> endRecord()
                    else -> {
                        field.append(char)
                        fieldStarted = true
                    }
                }
            }
            index++
        }
        if (field.isNotEmpty() || fields.isNotEmpty()) endRecord()
        return records
    }

    fun parseRow(fields: List<String>): ExpenseCsvRow? {
        if (fields.size < COLUMN_COUNT) return null
        val date = runCatching { LocalDate.parse(fields[0].trim()) }.getOrNull() ?: return null
        val type = ExpenseType.entries.firstOrNull { it.name.equals(fields[1].trim(), ignoreCase = true) }
            ?: return null
        val amount = normalizeDecimal(fields[2].trim())?.toBigDecimalOrNull()?.toDouble() ?: return null
        if (amount <= 0.0 || amount.isInfinite()) return null
        val category = restoreFormula(fields[4]).trim()
        if (category.isEmpty()) return null
        val note = restoreFormula(fields[5]).takeIf { it.isNotBlank() }
        val isFixed = fields[6].trim().equals("true", ignoreCase = true)
        return ExpenseCsvRow(date, type, amount, category, note, isFixed)
    }

    fun detectDelimiter(text: String): Char {
        val firstLine = text.removePrefix(BYTE_ORDER_MARK).lineSequence().firstOrNull().orEmpty()
        var inQuotes = false
        var commas = 0
        var semicolons = 0
        firstLine.forEach { char ->
            when {
                char == QUOTE -> inQuotes = !inQuotes
                inQuotes -> Unit
                char == DELIMITER -> commas++
                char == SEMICOLON -> semicolons++
            }
        }
        return if (semicolons > commas) SEMICOLON else DELIMITER
    }

    internal fun normalizeDecimal(amount: String): String? {
        val lastComma = amount.lastIndexOf(',')
        val lastDot = amount.lastIndexOf('.')
        val (grouping, decimal) = when {
            lastComma < 0 && lastDot < 0 -> return amount
            lastComma >= 0 && lastDot >= 0 -> if (lastComma > lastDot) '.' to ',' else ',' to '.'
            lastComma >= 0 -> if (isDecimalComma(amount, lastComma)) null to ',' else ',' to null
            else -> if (amount.count { it == '.' } == 1) null to '.' else '.' to null
        }
        val decimalIndex = decimal?.let(amount::lastIndexOf) ?: amount.length
        val integerPart = amount.substring(0, decimalIndex)
        if (grouping != null && grouping in integerPart && !isGroupedInteger(integerPart, grouping)) return null
        val digits = if (grouping != null) integerPart.replace(grouping.toString(), "") else integerPart
        return if (decimal != null) "$digits.${amount.substring(decimalIndex + 1)}" else digits
    }

    private fun isDecimalComma(amount: String, commaIndex: Int): Boolean =
        amount.count { it == ',' } == 1 && amount.length - commaIndex - 1 in 1..2

    private fun isGroupedInteger(integerPart: String, separator: Char): Boolean =
        Regex("""\d{1,3}(\Q$separator\E\d{3})+""").matches(integerPart)

    fun read(text: String): List<ExpenseCsvRow> {
        val records = parseRecords(text, detectDelimiter(text))
        if (records.isEmpty()) throw IllegalArgumentException("Empty CSV file")
        val dataRecords = if (parseRow(records.first()) == null) records.drop(1) else records
        val rows = dataRecords.mapNotNull(::parseRow)
        if (rows.isEmpty()) throw IllegalArgumentException("No valid transactions found")
        return rows
    }

    fun duplicateKey(
        date: LocalDate,
        type: ExpenseType,
        amount: Double,
        category: String,
        note: String?,
        isFixed: Boolean,
    ): String = listOf(
        date.toString(),
        type.name,
        formatAmount(amount),
        category.trim().lowercase(),
        note?.trim().orEmpty(),
        isFixed.toString(),
    ).joinToString("\u0000")

    fun duplicateKey(row: ExpenseCsvRow): String =
        duplicateKey(row.date, row.type, row.amount, row.category, row.note, row.isFixed)

    fun duplicateKey(transaction: ExpenseTransaction): String = duplicateKey(
        transaction.date,
        transaction.type,
        transaction.amount,
        transaction.categoryName,
        transaction.note,
        transaction.isFixed,
    )
}
