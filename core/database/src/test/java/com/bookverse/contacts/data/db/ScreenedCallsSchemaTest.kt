package com.bookverse.contacts.data.db

import com.google.gson.JsonParser
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File

class ScreenedCallsSchemaTest {
    @Test
    fun schema34OnlyAddsTheScreenedCallsTable() {
        val previous = entities(33)
        val current = entities(34)

        assertEquals(previous.keys + "screened_calls", current.keys)
        assertEquals(previous, current - "screened_calls")
    }

    private fun entities(version: Int): Map<String, String> = JsonParser
        .parseString(File("schemas/com.bookverse.contacts.data.db.AppDatabase", "$version.json").readText())
        .asJsonObject
        .getAsJsonObject("database")
        .getAsJsonArray("entities")
        .associate { entity -> entity.asJsonObject.let { it.get("tableName").asString to it.toString() } }
}
