package com.bookverse.contacts.domain.contacts

import com.bookverse.contacts.data.model.Contact
import com.bookverse.contacts.data.model.ContactAccount
import com.bookverse.contacts.data.model.ContactPhone
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import contacts.core.entities.PhoneEntity

data class ContactJsonImportPlan(
    val toImport: List<Contact>,
    val duplicates: Int,
    val invalid: Int,
)

object ContactJsonImportPlanner {
    fun plan(json: String, existing: List<Contact>, account: ContactAccount): ContactJsonImportPlan {
        val root = JsonParser.parseString(json)
        require(root.isJsonArray)
        val parsed = root.asJsonArray.map { element ->
            contactOf(element)?.let { ContactImportPolicy.prepare(it, account) }
        }
        val valid = parsed.filterNotNull()
        val plan = ContactDuplicatePolicy.plan(existing, valid) { it }
        return ContactJsonImportPlan(
            toImport = plan.unique,
            duplicates = plan.duplicates,
            invalid = parsed.size - valid.size,
        )
    }

    private fun contactOf(element: JsonElement): Contact? {
        if (!element.isJsonObject) return null
        val source = element.asJsonObject
        return Contact(
            id = "",
            name = source.text("name").orEmpty(),
            phones = source.items("phones").mapNotNull(::phoneOf),
            birthday = source.primitive("birthday")?.takeIf { it.isNumber }?.asLong,
            email = source.text("email"),
            company = source.text("company"),
            isFavorite = source.primitive("isFavorite")?.takeIf { it.isBoolean }?.asBoolean ?: false,
            socialMedia = source.items("socialMedia").mapNotNull { item ->
                item.takeIf { it.isJsonPrimitive }?.asString?.takeIf(String::isNotBlank)
            },
        )
    }

    private fun phoneOf(element: JsonElement): ContactPhone? {
        if (!element.isJsonObject) return null
        val source = element.asJsonObject
        val number = source.text("number")?.takeIf(String::isNotBlank) ?: return null
        val typeName = source.text("type")
        return ContactPhone(
            number = number,
            type = PhoneEntity.Type.entries.firstOrNull { it.name == typeName },
            countryCode = source.text("countryCode"),
        )
    }

    private fun JsonObject.primitive(name: String) =
        get(name)?.takeIf { it.isJsonPrimitive }?.asJsonPrimitive

    private fun JsonObject.text(name: String): String? = primitive(name)?.takeIf { it.isString }?.asString

    private fun JsonObject.items(name: String): List<JsonElement> =
        get(name)?.takeIf { it.isJsonArray }?.asJsonArray?.toList().orEmpty()
}
