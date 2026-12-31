package com.bookverse.contacts.domain.passwords.imports

import org.xml.sax.Attributes
import org.xml.sax.InputSource
import org.xml.sax.SAXException
import org.xml.sax.helpers.DefaultHandler
import java.io.StringReader
import javax.xml.parsers.SAXParserFactory

internal object KeePassXmlImport {
    private val DOCTYPE = Regex("<!DOCTYPE", RegexOption.IGNORE_CASE)

    fun parse(text: String, now: Long): ParsedPasswordFile? {
        if (DOCTYPE.containsMatchIn(text)) return null
        val handler = KeePassXmlHandler(now)
        try {
            SAXParserFactory.newInstance().newSAXParser().parse(InputSource(StringReader(text)), handler)
        } catch (_: SAXException) {
            return null
        }
        return handler.toFile()
    }
}

private class KeePassXmlHandler(now: Long) : DefaultHandler() {
    private class Group(var uuid: String = "", var name: String = "")

    private class Entry {
        val strings = linkedMapOf<String, String>()
        var createdAt: Long? = null
        var updatedAt: Long? = null
        var unreadable = false
    }

    private val collector = ImportCollector(now)
    private val path = mutableListOf<String>()
    private val groups = mutableListOf<Group>()
    private val text = StringBuilder()
    private var entry: Entry? = null
    private var historyDepth = 0
    private var key = ""
    private var value = ""
    private var valueProtected = false
    private var recycleBinUuid = ""
    private var recognized = false

    override fun startElement(uri: String?, localName: String?, qName: String, attributes: Attributes) {
        if (path.isEmpty()) recognized = qName == ROOT_V2 || qName == ROOT_V1
        path += qName
        text.setLength(0)
        when (qName) {
            "History" -> historyDepth++
            "Group" -> groups += Group()
            ENTRY_V2, ENTRY_V1 -> if (historyDepth == 0) entry = Entry()
            "String" -> {
                key = ""
                value = ""
                valueProtected = false
            }
            "Value" -> valueProtected = attributes.getValue("Protected").equals("True", ignoreCase = true)
        }
    }

    override fun characters(ch: CharArray, start: Int, length: Int) {
        text.append(ch, start, length)
    }

    override fun endElement(uri: String?, localName: String?, qName: String) {
        val content = text.toString()
        text.setLength(0)
        path.removeAt(path.lastIndex)
        when {
            qName == "History" -> historyDepth--
            historyDepth > 0 -> Unit
            qName == "RecycleBinUUID" -> recycleBinUuid = content.trim()
            qName == "Group" -> groups.removeAt(groups.lastIndex)
            else -> entry?.let { readEntry(it, qName, content) } ?: readGroup(qName, content)
        }
    }

    private fun readGroup(element: String, content: String) {
        if (path.lastOrNull() != "Group") return
        when (element) {
            "UUID" -> groups.last().uuid = content.trim()
            "Name" -> groups.last().name = content.trim()
        }
    }

    private fun readEntry(current: Entry, element: String, content: String) {
        val parent = path.lastOrNull()
        when {
            element == ENTRY_V2 || element == ENTRY_V1 -> {
                finish(current)
                entry = null
            }
            parent == ENTRY_V1 -> V1_KEYS[element]?.let { current.strings[it] = content }
            parent == "String" && element == "Key" -> key = content
            parent == "String" && element == "Value" -> value = content
            element == "String" -> {
                if (valueProtected && value.isNotEmpty()) current.unreadable = true
                current.strings[key] = value
            }
            parent == "Times" && element == "CreationTime" -> current.createdAt = ImportDates.parse(content)
            parent == "Times" && element == "LastModificationTime" -> current.updatedAt = ImportDates.parse(content)
        }
    }

    private fun finish(entry: Entry) {
        val strings = entry.strings
        val title = strings["Title"].orEmpty()
        val inRecycleBin = recycleBinUuid.isNotEmpty() && groups.any { it.uuid == recycleBinUuid }
        when {
            inRecycleBin -> collector.omit(title, OmittedReason.IN_RECYCLE_BIN)
            entry.unreadable -> collector.omit(title, OmittedReason.INCOMPLETE)
            else -> collector.add(
                ImportEntry(
                    name = title,
                    username = strings["UserName"].orEmpty(),
                    password = strings["Password"].orEmpty(),
                    urls = listOf(strings["URL"].orEmpty()),
                    note = strings["Notes"].orEmpty(),
                    totp = totp(strings),
                    extraFields = strings.filterKeys { it !in KNOWN_KEYS }.toList(),
                    folder = strings[V1_GROUP] ?: groups.drop(1).map(Group::name)
                        .filter(String::isNotEmpty).joinToString(FOLDER_SEPARATOR),
                    createdAt = entry.createdAt,
                    updatedAt = entry.updatedAt,
                ),
            )
        }
    }

    private fun totp(strings: Map<String, String>): String {
        fun setting(name: String): String? = strings[name]?.trim()?.takeIf(String::isNotEmpty)
        setting("otp")?.let { return it }
        setting("TOTP Seed")?.let { seed ->
            val settings = setting("TOTP Settings").orEmpty().split(';').map(String::trim)
            return totpUri(seed, period = settings.getOrNull(0), digits = settings.getOrNull(1))
        }
        setting("TimeOtp-Secret-Base32")?.let { secret ->
            return totpUri(
                secret = secret,
                period = setting("TimeOtp-Period"),
                digits = setting("TimeOtp-Length"),
                algorithm = setting("TimeOtp-Algorithm")?.removePrefix("HMAC-"),
            )
        }
        return ""
    }

    private fun totpUri(secret: String, period: String?, digits: String?, algorithm: String? = null): String =
        buildString {
            append("otpauth://totp/?secret=").append(secret.filterNot(Char::isWhitespace))
            if (!period.isNullOrEmpty()) append("&period=").append(period)
            if (!digits.isNullOrEmpty()) append("&digits=").append(digits)
            if (algorithm != null) append("&algorithm=").append(algorithm)
        }

    fun toFile(): ParsedPasswordFile? = if (recognized) collector.toFile(PasswordFileSource.KEEPASS) else null

    private companion object {
        const val ROOT_V2 = "KeePassFile"
        const val ROOT_V1 = "pwlist"
        const val ENTRY_V2 = "Entry"
        const val ENTRY_V1 = "pwentry"
        const val V1_GROUP = "pwentry/group"
        val V1_KEYS = mapOf(
            "title" to "Title",
            "username" to "UserName",
            "password" to "Password",
            "url" to "URL",
            "notes" to "Notes",
            "group" to V1_GROUP,
        )
        val KNOWN_KEYS = setOf(
            "Title", "UserName", "Password", "URL", "Notes", "otp", "TOTP Seed", "TOTP Settings",
            "TimeOtp-Secret-Base32", "TimeOtp-Algorithm", "TimeOtp-Period", "TimeOtp-Length", V1_GROUP,
        )
    }
}
