package com.bookverse.contacts.domain.passwords.imports

import java.nio.charset.Charset

object PasswordFileText {
    private val UTF8_BOM = byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte())
    private val UTF16_LE_BOM = byteArrayOf(0xFF.toByte(), 0xFE.toByte())
    private val UTF16_BE_BOM = byteArrayOf(0xFE.toByte(), 0xFF.toByte())
    private val KEEPASS_SIGNATURE = byteArrayOf(0x03, 0xD9.toByte(), 0xA2.toByte(), 0x9A.toByte())

    fun decode(bytes: ByteArray): String = when {
        bytes.startsWith(KEEPASS_SIGNATURE) -> throw PasswordFileException(PasswordFileProblem.KEEPASS_DATABASE)
        bytes.startsWith(UTF8_BOM) -> bytes.decode(UTF8_BOM.size, Charsets.UTF_8)
        bytes.startsWith(UTF16_LE_BOM) -> bytes.decode(UTF16_LE_BOM.size, Charsets.UTF_16LE)
        bytes.startsWith(UTF16_BE_BOM) -> bytes.decode(UTF16_BE_BOM.size, Charsets.UTF_16BE)
        else -> bytes.decode(0, Charsets.UTF_8)
    }

    private fun ByteArray.startsWith(prefix: ByteArray): Boolean =
        size >= prefix.size && prefix.indices.all { this[it] == prefix[it] }

    private fun ByteArray.decode(offset: Int, charset: Charset): String =
        String(this, offset, size - offset, charset)
}
