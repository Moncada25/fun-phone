package com.bookverse.contacts.domain.passwords.imports

import java.util.Locale

internal object PasswordCsvImport {
    private const val BITWARDEN_LOGIN = "login"
    private const val KEEPASS_ROOT_GROUP = "root"
    private val KEEPASS_CLASSIC_HEADER = arrayOf("account", "login name", "password", "web site", "comments")
    private val URI_SEPARATOR = Regex("[\\r\\n]+|,(?=\\s*[A-Za-z][A-Za-z0-9+.-]*://)")

    fun parse(text: String, now: Long): ParsedPasswordFile? {
        val table = DelimitedText.parse(text) ?: return null
        val columns = Columns(table.header)
        return when {
            columns.hasAll("type", "name", "login_username", "login_password") ->
                table.read(PasswordFileSource.BITWARDEN, now) { row -> bitwarden(row, columns) }
            columns.hasAll(*KEEPASS_CLASSIC_HEADER) ->
                DelimitedText.parse(text, backslashEscapes = true)
                    ?.read(PasswordFileSource.KEEPASS, now) { row -> keePassClassic(row, columns) }
            columns.hasAll("title", "username", "password") ->
                table.read(PasswordFileSource.KEEPASS, now) { row -> keePassXc(row, columns) }
            columns.hasAll("url", "username", "password") ->
                table.read(PasswordFileSource.BROWSER, now) { row -> browser(row, columns) }
            else -> null
        }
    }

    private fun DelimitedTable.read(
        source: PasswordFileSource,
        now: Long,
        entryOf: ImportCollector.(List<String>) -> ImportEntry?,
    ): ParsedPasswordFile {
        val collector = ImportCollector(now)
        rows.forEach { row -> collector.entryOf(row)?.let(collector::add) }
        return collector.toFile(source)
    }

    private fun ImportCollector.bitwarden(row: List<String>, columns: Columns): ImportEntry? {
        val name = columns.value(row, "name")
        val type = columns.value(row, "type").trim()
        if (type.isNotEmpty() && !type.equals(BITWARDEN_LOGIN, ignoreCase = true)) {
            omit(name, OmittedReason.NOT_A_LOGIN)
            return null
        }
        return ImportEntry(
            name = name,
            username = columns.value(row, "login_username"),
            password = columns.value(row, "login_password"),
            urls = columns.value(row, "login_uri").split(URI_SEPARATOR),
            note = columns.value(row, "notes"),
            totp = columns.value(row, "login_totp"),
            extraFields = columns.value(row, "fields").lines().map { "" to it },
            folder = columns.value(row, "folder"),
        )
    }

    private fun keePassXc(row: List<String>, columns: Columns) = ImportEntry(
        name = columns.value(row, "title"),
        username = columns.value(row, "username"),
        password = columns.value(row, "password"),
        urls = listOf(columns.value(row, "url")),
        note = columns.value(row, "notes"),
        totp = columns.value(row, "totp"),
        folder = keePassFolder(columns.value(row, "group")),
        createdAt = ImportDates.parse(columns.value(row, "created")),
        updatedAt = ImportDates.parse(columns.value(row, "last modified")),
    )

    private fun keePassFolder(group: String): String {
        val path = group.split('/').map(String::trim).filter(String::isNotEmpty)
        val belowRoot = if (path.firstOrNull().equals(KEEPASS_ROOT_GROUP, ignoreCase = true)) path.drop(1) else path
        return belowRoot.joinToString(FOLDER_SEPARATOR)
    }

    private fun keePassClassic(row: List<String>, columns: Columns) = ImportEntry(
        name = columns.value(row, "account"),
        username = columns.value(row, "login name"),
        password = columns.value(row, "password"),
        urls = listOf(columns.value(row, "web site")),
        note = columns.value(row, "comments"),
    )

    private fun browser(row: List<String>, columns: Columns) = ImportEntry(
        name = columns.value(row, "name"),
        username = columns.value(row, "username"),
        password = columns.value(row, "password"),
        urls = listOf(columns.value(row, "url")),
        note = columns.value(row, "note").ifEmpty { columns.value(row, "notes") },
    )

    private class Columns(header: List<String>) {
        private val positions = header
            .mapIndexed { index, name -> name.lowercase(Locale.ROOT) to index }
            .distinctBy { it.first }
            .toMap()

        fun hasAll(vararg columns: String): Boolean = columns.all(positions::containsKey)

        fun value(row: List<String>, column: String): String =
            positions[column]?.let(row::getOrNull).orEmpty()
    }
}

internal const val FOLDER_SEPARATOR = " / "
