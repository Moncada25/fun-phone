package com.bookverse.contacts.domain.passwords.imports

internal class DelimitedTable(
    val header: List<String>,
    val rows: List<List<String>>,
)

internal object DelimitedText {
    private val DELIMITERS = listOf(',', ';', '\t', '|')
    private val SEPARATOR_HINT = Regex("^sep=(.)\\r?\\n", RegexOption.IGNORE_CASE)

    fun parse(text: String, backslashEscapes: Boolean = false): DelimitedTable? {
        val hint = SEPARATOR_HINT.find(text)
        val body = if (hint == null) text else text.substring(hint.range.last + 1)
        val delimiter = hint?.groupValues?.get(1)?.single() ?: detectDelimiter(body)
        val records = records(body, delimiter, backslashEscapes)
        val header = records.firstOrNull() ?: return null
        return DelimitedTable(header.map(String::trim), records.drop(1))
    }

    private fun detectDelimiter(text: String): Char {
        val counts = DELIMITERS.associateWith { 0 }.toMutableMap()
        var quoted = false
        for (char in text.trimStart('\r', '\n')) {
            when {
                char == '"' -> quoted = !quoted
                quoted -> Unit
                char == '\n' || char == '\r' -> break
                char in counts -> counts[char] = counts.getValue(char) + 1
            }
        }
        return DELIMITERS.maxBy(counts::getValue)
    }

    private fun records(text: String, delimiter: Char, backslashEscapes: Boolean): List<List<String>> {
        val records = mutableListOf<List<String>>()
        var fields = mutableListOf<String>()
        val field = StringBuilder()
        var quoted = false
        var index = 0

        fun endField() {
            fields += field.toString()
            field.setLength(0)
        }

        fun endRecord() {
            endField()
            if (fields.any(String::isNotBlank)) records += fields
            fields = mutableListOf()
        }

        while (index < text.length) {
            val char = text[index]
            val next = text.getOrNull(index + 1)
            when {
                quoted && backslashEscapes && char == '\\' && (next == '"' || next == '\\') -> {
                    field.append(next)
                    index++
                }
                quoted && !backslashEscapes && char == '"' && next == '"' -> {
                    field.append('"')
                    index++
                }
                quoted && char == '"' -> quoted = false
                quoted -> field.append(char)
                char == '"' && field.isBlank() -> {
                    field.setLength(0)
                    quoted = true
                }
                char == delimiter -> endField()
                char == '\r' && next == '\n' -> Unit
                char == '\n' || char == '\r' -> endRecord()
                else -> field.append(char)
            }
            index++
        }
        if (field.isNotEmpty() || fields.isNotEmpty()) endRecord()
        return records
    }
}
