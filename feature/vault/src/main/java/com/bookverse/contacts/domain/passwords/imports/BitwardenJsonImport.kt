package com.bookverse.contacts.domain.passwords.imports

import com.google.gson.JsonElement
import com.google.gson.JsonObject

internal object BitwardenJsonImport {
    private const val TYPE_LOGIN = "1"

    fun matches(root: JsonObject): Boolean = root.text("encrypted") != null

    fun parse(root: JsonObject, now: Long): ParsedPasswordFile {
        if (root.text("encrypted") != "false") throw PasswordFileException(PasswordFileProblem.BITWARDEN_ENCRYPTED)
        val folders = (root.objects("folders") + root.objects("collections"))
            .mapNotNull { folder -> folder.text("id")?.let { id -> id to folder.text("name").orEmpty() } }
            .toMap()
        val collector = ImportCollector(now)
        root.objects("items").forEach { item -> collector.addItem(item, folders) }
        return collector.toFile(PasswordFileSource.BITWARDEN)
    }

    private fun ImportCollector.addItem(item: JsonObject, folders: Map<String, String>) {
        val name = item.text("name").orEmpty()
        val login = item.get("login")?.takeIf(JsonElement::isJsonObject)?.asJsonObject
        when {
            item.text("deletedDate") != null -> omit(name, OmittedReason.IN_RECYCLE_BIN)
            login == null || (item.text("type") ?: TYPE_LOGIN) != TYPE_LOGIN -> omit(name, OmittedReason.NOT_A_LOGIN)
            else -> add(
                ImportEntry(
                    name = name,
                    username = login.text("username").orEmpty(),
                    password = login.text("password").orEmpty(),
                    urls = login.objects("uris").mapNotNull { it.text("uri") },
                    note = item.text("notes").orEmpty(),
                    totp = login.text("totp").orEmpty(),
                    extraFields = item.objects("fields").map { field ->
                        field.text("name").orEmpty() to field.text("value").orEmpty()
                    },
                    folder = (listOfNotNull(item.text("folderId")) + item.texts("collectionIds"))
                        .firstNotNullOfOrNull(folders::get),
                    createdAt = ImportDates.parse(item.text("creationDate")),
                    updatedAt = ImportDates.parse(item.text("revisionDate")),
                ),
            )
        }
    }

    private fun JsonObject.elements(key: String): List<JsonElement> =
        get(key)?.takeIf(JsonElement::isJsonArray)?.asJsonArray?.toList().orEmpty()

    private fun JsonObject.objects(key: String): List<JsonObject> =
        elements(key).filter(JsonElement::isJsonObject).map(JsonElement::getAsJsonObject)

    private fun JsonObject.texts(key: String): List<String> =
        elements(key).filter(JsonElement::isJsonPrimitive).map(JsonElement::getAsString)

    private fun JsonObject.text(key: String): String? =
        get(key)?.takeIf(JsonElement::isJsonPrimitive)?.asString?.takeIf(String::isNotEmpty)
}
