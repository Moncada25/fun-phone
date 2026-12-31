package com.bookverse.contacts.domain.passwords.imports

import com.google.gson.JsonParseException
import com.google.gson.JsonParser

object ExternalPasswordFile {
    fun parse(text: String, now: Long): ParsedPasswordFile? {
        val content = text.trimStart()
        return when (content.firstOrNull()) {
            '[' -> null
            '{' -> parseJson(content, now)
            '<' -> KeePassXmlImport.parse(content, now) ?: throw unknownFormat()
            else -> PasswordCsvImport.parse(content, now) ?: throw unknownFormat()
        }
    }

    private fun parseJson(text: String, now: Long): ParsedPasswordFile? {
        val root = try {
            JsonParser.parseString(text).asJsonObject
        } catch (_: JsonParseException) {
            throw unknownFormat()
        }
        return if (BitwardenJsonImport.matches(root)) BitwardenJsonImport.parse(root, now) else null
    }

    private fun unknownFormat() = PasswordFileException(PasswordFileProblem.UNKNOWN_FORMAT)
}
