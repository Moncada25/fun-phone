package com.bookverse.contacts.data.backup

import com.bookverse.contacts.data.password.PasswordCredential
import com.bookverse.contacts.data.password.PasswordFolder
import com.bookverse.contacts.domain.passwords.Totp
import com.google.gson.Gson
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.google.gson.annotations.SerializedName

data class BackupManifest(
    @SerializedName("format") val format: Int = BackupPayload.FORMAT,
    @SerializedName("createdAt", alternate = ["a"]) val createdAt: Long = 0L,
    @SerializedName("appVersion", alternate = ["b"]) val appVersion: String = "",
    @SerializedName("sections", alternate = ["c"]) val sections: List<String> = emptyList(),
)

data class ExpenseCategoryBackup(
    @SerializedName("id", alternate = ["a"]) val id: Long = 0,
    @SerializedName("name", alternate = ["b"]) val name: String = "",
    @SerializedName("colorHex", alternate = ["c"]) val colorHex: String = "",
    @SerializedName("isDefault", alternate = ["d"]) val isDefault: Boolean = false,
    @SerializedName("createdAt", alternate = ["e"]) val createdAt: Long = 0,
    @SerializedName("type", alternate = ["f"]) val type: String = "EXPENSE",
    @SerializedName("nameResKey", alternate = ["g"]) val nameResKey: String? = null,
)

data class ExpenseTransactionBackup(
    @SerializedName("type", alternate = ["a"]) val type: String = "EXPENSE",
    @SerializedName("amount", alternate = ["b"]) val amount: Double = 0.0,
    @SerializedName("categoryId", alternate = ["c"]) val categoryId: Long? = null,
    @SerializedName("categoryName", alternate = ["d"]) val categoryName: String = "",
    @SerializedName("categoryColor", alternate = ["e"]) val categoryColor: String = "",
    @SerializedName("epochDay", alternate = ["f"]) val epochDay: Long = 0,
    @SerializedName("note", alternate = ["g"]) val note: String? = null,
    @SerializedName("createdAt", alternate = ["h"]) val createdAt: Long = 0,
    @SerializedName("updatedAt", alternate = ["i"]) val updatedAt: Long = 0,
    @SerializedName("isFixed", alternate = ["j"]) val isFixed: Boolean = false,
)

data class ExpenseBudgetBackup(
    @SerializedName("categoryId", alternate = ["a"]) val categoryId: Long = 0,
    @SerializedName("limit", alternate = ["b"]) val limit: Double = 0.0,
    @SerializedName("createdAt", alternate = ["c"]) val createdAt: Long = 0,
    @SerializedName("updatedAt", alternate = ["d"]) val updatedAt: Long = 0,
)

data class ExpensesBackup(
    @SerializedName("categories", alternate = ["a"]) val categories: List<ExpenseCategoryBackup> = emptyList(),
    @SerializedName("transactions", alternate = ["b"]) val transactions: List<ExpenseTransactionBackup> = emptyList(),
    @SerializedName("budgets", alternate = ["c"]) val budgets: List<ExpenseBudgetBackup> = emptyList(),
)

data class QrHistoryItemBackup(
    @SerializedName("content", alternate = ["a"]) val content: String = "",
    @SerializedName("isUrl", alternate = ["b"]) val isUrl: Boolean = false,
    @SerializedName("type", alternate = ["c"]) val type: String = "GENERATED",
    @SerializedName("timestamp", alternate = ["d"]) val timestamp: Long = 0,
)

data class QrHistoryBackup(
    @SerializedName("items", alternate = ["a"]) val items: List<QrHistoryItemBackup> = emptyList(),
)

data class CallNoteBackup(
    @SerializedName("normalizedNumber") val normalizedNumber: String = "",
    @SerializedName("callDate") val callDate: Long = 0,
    @SerializedName("text") val text: String = "",
    @SerializedName("createdAt") val createdAt: Long = 0,
    @SerializedName("updatedAt") val updatedAt: Long = 0,
)

data class CallNotesBackup(
    @SerializedName("items") val items: List<CallNoteBackup> = emptyList(),
)

data class GameStatsBackup(
    @SerializedName("ints", alternate = ["a"]) val ints: Map<String, Int> = emptyMap(),
    @SerializedName("longs", alternate = ["b"]) val longs: Map<String, Long> = emptyMap(),
)

data class MenstrualBackup(
    @SerializedName("startDate", alternate = ["a"]) val startDate: String? = null,
    @SerializedName("cycleLength", alternate = ["b"]) val cycleLength: Int? = null,
    @SerializedName("lutealLength", alternate = ["c"]) val lutealLength: Int? = null,
)

data class ReminderBackup(
    @SerializedName("title", alternate = ["a"]) val title: String = "",
    @SerializedName("content", alternate = ["b"]) val content: String = "",
    @SerializedName("timestamp", alternate = ["c"]) val timestamp: Long = 0,
    @SerializedName("isPinned", alternate = ["d"]) val isPinned: Boolean = false,
    @SerializedName("createdAt", alternate = ["e"]) val createdAt: Long = 0,
    @SerializedName("updatedAt", alternate = ["f"]) val updatedAt: Long = 0,
    @SerializedName("date", alternate = ["g"]) val date: Long = 0,
    @SerializedName("interval", alternate = ["h"]) val interval: Int = 0,
    @SerializedName("message", alternate = ["i"]) val message: String = "",
    @SerializedName("creationDate", alternate = ["j"]) val creationDate: Long = 0,
    @SerializedName("type", alternate = ["k"]) val type: String = "PERIODIC",
    @SerializedName("advanceNotificationMinutes", alternate = ["l"]) val advanceNotificationMinutes: Int = 0,
    @SerializedName("repeatMode", alternate = ["m"]) val repeatMode: String = "NONE",
    @SerializedName("isLocked") val isLocked: Boolean = false,
)

data class RemindersBackup(
    @SerializedName("items", alternate = ["a"]) val items: List<ReminderBackup> = emptyList(),
)

data class RecordingBackup(
    @SerializedName("title", alternate = ["a"]) val title: String = "",
    @SerializedName("content", alternate = ["b"]) val content: String = "",
    @SerializedName("timestamp", alternate = ["c"]) val timestamp: Long = 0,
    @SerializedName("isPinned", alternate = ["d"]) val isPinned: Boolean = false,
    @SerializedName("noteCreatedAt", alternate = ["e"]) val noteCreatedAt: Long = 0,
    @SerializedName("noteUpdatedAt", alternate = ["f"]) val noteUpdatedAt: Long = 0,
    @SerializedName("audioEntry", alternate = ["g"]) val audioEntry: String? = null,
    @SerializedName("duration", alternate = ["h"]) val duration: Long = 0,
    @SerializedName("createdAt", alternate = ["i"]) val createdAt: Long = 0,
    @SerializedName("transcription", alternate = ["j"]) val transcription: String = "",
    @SerializedName("isTranscribed", alternate = ["k"]) val isTranscribed: Boolean = false,
    @SerializedName("isLocked") val isLocked: Boolean = false,
)

data class RecordingsBackup(
    @SerializedName("items", alternate = ["a"]) val items: List<RecordingBackup> = emptyList(),
)

data class VaultBackup(
    val folders: List<PasswordFolder>,
    val credentials: List<PasswordCredential>,
)

object BackupPayload {
    const val FORMAT = 1
    const val MANIFEST = "manifest.json"
    const val PASSWORDS = "passwords.json"
    const val EXPENSES = "expenses.json"
    const val QR_HISTORY = "qr_history.json"
    const val CALL_NOTES = "call_notes.json"
    const val GAME_STATS = "game_stats.json"
    const val MENSTRUAL = "menstrual.json"
    const val REMINDERS = "reminders.json"
    const val RECORDINGS = "recordings.json"
    const val RECORDINGS_PREFIX = "recordings/"
    const val NOTES_PREFIX = "notes/"

    private val gson = Gson()

    fun encode(value: Any): ByteArray = gson.toJson(value).toByteArray(Charsets.UTF_8)

    fun <T : Any> decode(bytes: ByteArray, type: Class<T>): T =
        gson.fromJson(String(bytes, Charsets.UTF_8), type)
            ?: throw IllegalArgumentException("Empty backup section")

    fun decodeVault(bytes: ByteArray): VaultBackup {
        val root = JsonParser.parseString(String(bytes, Charsets.UTF_8)).asJsonObject
        val folders = root.getAsJsonArray("folders")?.mapNotNull { element ->
            val item = element.asJsonObject
            val name = item.string("name")?.trim().orEmpty()
            val id = item.long("id")
            if (name.isEmpty() || id == null) return@mapNotNull null
            PasswordFolder(
                id = id,
                name = name,
                description = item.string("description"),
                colorHex = item.string("colorHex") ?: "#90CAF9",
                createdAt = item.long("createdAt") ?: 0L,
            )
        }.orEmpty()
        val credentials = root.getAsJsonArray("credentials")?.mapNotNull { element ->
            val item = element.asJsonObject
            val name = item.string("name")?.trim().orEmpty()
            if (name.isEmpty()) return@mapNotNull null
            val updatedAt = item.long("updatedAt") ?: 0L
            PasswordCredential(
                name = name,
                username = item.string("username").orEmpty(),
                password = item.string("password").orEmpty(),
                note = item.string("note"),
                updatedAt = updatedAt,
                createdAt = item.long("createdAt") ?: updatedAt,
                folderId = item.long("folderId"),
                url = item.string("url"),
                totp = item.string("totp")?.let(Totp::parse)?.let(Totp::toUri),
            )
        }.orEmpty()
        return VaultBackup(folders, credentials)
    }

    private fun JsonObject.string(key: String): String? =
        get(key)?.takeIf { !it.isJsonNull }?.asString?.takeIf { it.isNotEmpty() }

    private fun JsonObject.long(key: String): Long? =
        get(key)?.takeIf { !it.isJsonNull }?.asLong
}

data class ExpenseTransactionIdentity(
    val type: String,
    val amount: Double,
    val epochDay: Long,
    val categoryName: String,
    val note: String,
    val isFixed: Boolean,
)

object BackupMergePolicy {
    fun identity(transaction: ExpenseTransactionBackup) = ExpenseTransactionIdentity(
        type = transaction.type,
        amount = transaction.amount,
        epochDay = transaction.epochDay,
        categoryName = transaction.categoryName.trim().lowercase(),
        note = transaction.note.orEmpty().trim(),
        isFixed = transaction.isFixed,
    )

    fun newTransactions(
        existing: List<ExpenseTransactionBackup>,
        incoming: List<ExpenseTransactionBackup>,
    ): List<ExpenseTransactionBackup> {
        val remaining = existing.groupingBy(::identity).eachCount().toMutableMap()
        return incoming.filter { transaction ->
            val key = identity(transaction)
            val count = remaining[key] ?: 0
            if (count > 0) {
                remaining[key] = count - 1
                false
            } else {
                true
            }
        }
    }

    fun newQrItems(
        existing: List<QrHistoryItemBackup>,
        incoming: List<QrHistoryItemBackup>,
    ): List<QrHistoryItemBackup> {
        val known = existing.toHashSet()
        return incoming.filter { it.content.isNotEmpty() && known.add(it) }
    }

    fun newCallNotes(
        existing: List<CallNoteBackup>,
        incoming: List<CallNoteBackup>,
    ): List<CallNoteBackup> {
        val known = existing.mapTo(HashSet()) { it.normalizedNumber to it.callDate }
        return incoming.filter { it.normalizedNumber.isNotBlank() && it.text.isNotBlank() && known.add(it.normalizedNumber to it.callDate) }
    }

    fun categoryKey(category: ExpenseCategoryBackup): String =
        category.type + "|" + categoryNameKey(category.name)

    fun categoryNameKey(name: String): String = name.trim().lowercase()
}
