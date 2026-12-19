package com.bookverse.contacts.domain.qr

import com.bookverse.contacts.data.model.Contact
import com.bookverse.contacts.data.model.ContactPhone
import com.bookverse.contacts.utils.ContactShareFormat
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import contacts.core.entities.PhoneEntity

object SharedContactParser {
    private const val MAX_NAME_LENGTH = 200
    private const val MAX_FIELD_LENGTH = 500
    private const val MAX_NUMBER_LENGTH = 40
    private const val MAX_PHONES = 20
    private const val MAX_LINKS = 20

    fun parse(raw: String): Contact? {
        if (!raw.startsWith(ContactShareFormat.CONTACT_OBJECT)) return null
        val source = try {
            JsonParser.parseString(raw.substring(ContactShareFormat.CONTACT_OBJECT.length))
                .takeIf { it.isJsonObject }
                ?.asJsonObject
        } catch (_: RuntimeException) {
            null
        } ?: return null
        val phones = source.items("phones").mapNotNull(::phoneOf).take(MAX_PHONES)
        if (phones.isEmpty()) return null
        return Contact(
            id = "",
            name = source.text("name").orEmpty().trim().take(MAX_NAME_LENGTH),
            phones = phones,
            birthday = source.primitive("birthday")?.takeIf { it.isNumber }?.asLong,
            email = source.text("email")?.take(MAX_FIELD_LENGTH),
            company = source.text("company")?.take(MAX_FIELD_LENGTH),
            socialMedia = source.items("socialMedia")
                .mapNotNull { item -> item.takeIf { it.isJsonPrimitive }?.asString?.takeIf(String::isNotBlank) }
                .map { it.take(MAX_FIELD_LENGTH) }
                .take(MAX_LINKS),
        )
    }

    fun summary(contact: Contact): String =
        (listOf(contact.name) + contact.phones.map { it.number })
            .filter(String::isNotBlank)
            .joinToString(separator = "\n")

    private fun phoneOf(element: JsonElement): ContactPhone? {
        if (!element.isJsonObject) return null
        val source = element.asJsonObject
        val number = source.text("number")?.trim()?.takeIf(String::isNotEmpty) ?: return null
        val typeName = source.text("type")
        return ContactPhone(
            number = number.take(MAX_NUMBER_LENGTH),
            type = PhoneEntity.Type.entries.firstOrNull { it.name == typeName },
        )
    }

    private fun JsonObject.primitive(name: String) =
        get(name)?.takeIf { it.isJsonPrimitive }?.asJsonPrimitive

    private fun JsonObject.text(name: String): String? = primitive(name)?.takeIf { it.isString }?.asString

    private fun JsonObject.items(name: String): List<JsonElement> =
        get(name)?.takeIf { it.isJsonArray }?.asJsonArray?.toList().orEmpty()
}
