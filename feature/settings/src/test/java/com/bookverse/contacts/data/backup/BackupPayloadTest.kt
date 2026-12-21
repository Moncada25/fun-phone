package com.bookverse.contacts.data.backup

import com.bookverse.contacts.data.password.PasswordCredential
import com.bookverse.contacts.data.password.PasswordFolder
import com.bookverse.contacts.domain.backup.BackupArchive
import com.bookverse.contacts.domain.backup.BackupPassphraseException
import com.bookverse.contacts.utils.PasswordJsonUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream

class BackupPayloadTest {
    private val totp = "otpauth://totp/Example:alice?secret=JBSWY3DPEHPK3PXP&issuer=Example&algorithm=SHA1&digits=6&period=30"

    private fun credential(name: String, deleted: Boolean = false) = PasswordCredential(
        id = 9,
        name = name,
        username = "alice",
        password = "pä\$\$\"w0rd",
        note = "línea 1\nlínea 2",
        updatedAt = 20,
        createdAt = 10,
        folderId = 3,
        isDeleted = deleted,
        url = "https://example.com",
        totp = totp,
    )

    @Test
    fun vaultSectionRoundTripsThroughAnEncryptedArchive() {
        val folders = listOf(PasswordFolder(id = 3, name = "Work", description = "d", colorHex = "#112233", createdAt = 5))
        val json = PasswordJsonUtils.buildPasswordsBackupJson(listOf(credential("Mail"), credential("Gone", deleted = true)), folders)
        val passphrase = "a long passphrase".toCharArray()
        val file = ByteArrayOutputStream()
        BackupArchive.write(file, passphrase, 10_000) { zip ->
            BackupArchive.putEntry(zip, BackupPayload.MANIFEST, BackupPayload.encode(BackupManifest(createdAt = 1, sections = listOf("passwords"))))
            BackupArchive.putEntry(zip, BackupPayload.PASSWORDS, json.toByteArray())
        }

        val sections = mutableMapOf<String, ByteArray>()
        BackupArchive.read(ByteArrayInputStream(file.toByteArray()), passphrase) { name, content ->
            sections[name] = content.readBytes()
        }
        val manifest = BackupPayload.decode(sections.getValue(BackupPayload.MANIFEST), BackupManifest::class.java)
        assertEquals(listOf("passwords"), manifest.sections)
        val vault = BackupPayload.decodeVault(sections.getValue(BackupPayload.PASSWORDS))
        assertEquals(folders, vault.folders)
        assertEquals(listOf(credential("Mail").copy(id = 0)), vault.credentials)

        assertThrows(BackupPassphraseException::class.java) {
            BackupArchive.read(ByteArrayInputStream(file.toByteArray()), "another passphrase".toCharArray()) { _, _ -> }
        }
    }

    @Test
    fun vaultDecodingToleratesLegacyEntriesWithoutNewFields() {
        val vault = BackupPayload.decodeVault(
            """{"credentials":[{"name":" Bank ","username":"u","password":"p","note":null,"updatedAt":7},{"name":""}]}"""
                .toByteArray(),
        )
        assertEquals(1, vault.credentials.size)
        val credential = vault.credentials.single()
        assertEquals("Bank", credential.name)
        assertEquals(7L, credential.createdAt)
        assertNull(credential.url)
        assertNull(credential.totp)
        assertNull(credential.folderId)
    }

    @Test
    fun dataSectionsRoundTripAsJson() {
        val expenses = ExpensesBackup(
            categories = listOf(ExpenseCategoryBackup(1, "Food", "#fff", true, 3, "EXPENSE", "food")),
            transactions = listOf(ExpenseTransactionBackup("INCOME", 1234.56, 1, "Food", "#fff", 19000, "a \"note\"", 1, 2, true)),
            budgets = listOf(ExpenseBudgetBackup(1, 99.5, 1, 2)),
        )
        assertEquals(expenses, BackupPayload.decode(BackupPayload.encode(expenses), ExpensesBackup::class.java))
        val stats = GameStatsBackup(mapOf("wins_snake" to 3), mapOf("last_started_snake" to 99L))
        assertEquals(stats, BackupPayload.decode(BackupPayload.encode(stats), GameStatsBackup::class.java))
        val menstrual = MenstrualBackup("2026-01-02", 28, 14)
        assertEquals(menstrual, BackupPayload.decode(BackupPayload.encode(menstrual), MenstrualBackup::class.java))
        val reminders = RemindersBackup(listOf(ReminderBackup(title = "Rent", date = 5, type = "SINGLE_EVENT", repeatMode = "MONTHLY")))
        assertEquals(reminders, BackupPayload.decode(BackupPayload.encode(reminders), RemindersBackup::class.java))
    }

    @Test
    fun lockedRemindersAndRecordingsStayLockedAndOlderBackupsReadAsUnlocked() {
        val reminders = RemindersBackup(listOf(ReminderBackup(title = "Rent", isLocked = true)))
        val recordings = RecordingsBackup(listOf(RecordingBackup(title = "Memo", isLocked = true)))

        assertEquals(reminders, BackupPayload.decode(BackupPayload.encode(reminders), RemindersBackup::class.java))
        assertEquals(recordings, BackupPayload.decode(BackupPayload.encode(recordings), RecordingsBackup::class.java))

        val older = """{"items":[{"title":"Rent"}]}""".toByteArray()
        assertEquals(false, BackupPayload.decode(older, RemindersBackup::class.java).items.single().isLocked)
        assertEquals(false, BackupPayload.decode(older, RecordingsBackup::class.java).items.single().isLocked)
    }

    @Test
    fun sectionsAreWrittenWithStableKeyNames() {
        val expenses = String(
            BackupPayload.encode(
                ExpensesBackup(
                    categories = listOf(ExpenseCategoryBackup(id = 1, name = "Food", colorHex = "#fff")),
                    transactions = listOf(ExpenseTransactionBackup("EXPENSE", 3.5, 1, "Food", "#fff", 100, "coffee")),
                    budgets = listOf(ExpenseBudgetBackup(categoryId = 1, limit = 50.0)),
                ),
            ),
        )
        for (key in listOf("categories", "transactions", "budgets", "colorHex", "epochDay", "categoryName", "limit", "isFixed")) {
            assertEquals(key, true, expenses.contains("\"$key\":"))
        }
        val manifest = String(BackupPayload.encode(BackupManifest(createdAt = 1, appVersion = "3.22.7", sections = listOf("x"))))
        assertEquals("""{"format":1,"createdAt":1,"appVersion":"3.22.7","sections":["x"]}""", manifest)
    }

    @Test
    fun backupsWrittenByMinifiedReleasesAreStillReadable() {
        val expenses = BackupPayload.decode(
            """{"a":[{"a":4,"b":"Food","c":"#fff","d":true,"e":9,"f":"EXPENSE","g":"food"}],
               "b":[{"a":"INCOME","b":12.5,"c":4,"d":"Food","e":"#fff","f":100,"g":"coffee","h":7,"i":8,"j":true}],
               "c":[{"a":4,"b":50.0,"c":1,"d":2}]}""".toByteArray(),
            ExpensesBackup::class.java,
        )
        assertEquals(ExpenseCategoryBackup(4, "Food", "#fff", true, 9, "EXPENSE", "food"), expenses.categories.single())
        assertEquals(
            ExpenseTransactionBackup("INCOME", 12.5, 4, "Food", "#fff", 100, "coffee", 7, 8, true),
            expenses.transactions.single(),
        )
        assertEquals(ExpenseBudgetBackup(4, 50.0, 1, 2), expenses.budgets.single())

        val manifest = BackupPayload.decode("""{"a":5,"b":"3.22.6","c":["expenses"]}""".toByteArray(), BackupManifest::class.java)
        assertEquals(BackupManifest(BackupPayload.FORMAT, 5, "3.22.6", listOf("expenses")), manifest)

        val reminders = BackupPayload.decode(
            """{"a":[{"a":"Rent","b":"","c":1,"d":true,"e":2,"f":3,"g":4,"h":60,"i":"pay","j":5,"k":"SINGLE_EVENT","l":10,"m":"MONTHLY"}]}"""
                .toByteArray(),
            RemindersBackup::class.java,
        )
        assertEquals(
            ReminderBackup("Rent", "", 1, true, 2, 3, 4, 60, "pay", 5, "SINGLE_EVENT", 10, "MONTHLY", false),
            reminders.items.single(),
        )

        val recordings = BackupPayload.decode(
            """{"a":[{"a":"Memo","b":"","c":1,"d":false,"e":2,"f":3,"g":"recordings/0.m4a","h":9,"i":4,"j":"hi","k":true}]}"""
                .toByteArray(),
            RecordingsBackup::class.java,
        )
        assertEquals(
            RecordingBackup("Memo", "", 1, false, 2, 3, "recordings/0.m4a", 9, 4, "hi", true, false),
            recordings.items.single(),
        )

        val qr = BackupPayload.decode("""{"a":[{"a":"https://a","b":true,"c":"SCANNED","d":1}]}""".toByteArray(), QrHistoryBackup::class.java)
        assertEquals(QrHistoryItemBackup("https://a", true, "SCANNED", 1), qr.items.single())

        val games = BackupPayload.decode("""{"a":{"x":1},"b":{"y":2}}""".toByteArray(), GameStatsBackup::class.java)
        assertEquals(GameStatsBackup(mapOf("x" to 1), mapOf("y" to 2L)), games)

        val cycle = BackupPayload.decode("""{"a":"2026-01-02","b":28,"c":14}""".toByteArray(), MenstrualBackup::class.java)
        assertEquals(MenstrualBackup("2026-01-02", 28, 14), cycle)
    }

    @Test
    fun aVaultSectionThatIsNotRestoredIsReportedAsSkipped() {
        assertEquals(true, AppBackupSummary.vaultSkipped(archiveHasVault = true, restoreVault = false))
        assertEquals(false, AppBackupSummary.vaultSkipped(archiveHasVault = true, restoreVault = true))
        assertEquals(false, AppBackupSummary.vaultSkipped(archiveHasVault = false, restoreVault = false))
    }

    @Test
    fun restoreSkipsTransactionsAndQrItemsThatAlreadyExist() {
        val coffee = ExpenseTransactionBackup("EXPENSE", 3.5, 1, "Food", "#fff", 100, "coffee")
        val existing = listOf(coffee.copy(categoryId = 8, categoryName = " food ", createdAt = 77))
        val incoming = listOf(coffee, coffee, coffee.copy(amount = 4.0), coffee.copy(epochDay = 101))
        assertEquals(
            listOf(coffee, coffee.copy(amount = 4.0), coffee.copy(epochDay = 101)),
            BackupMergePolicy.newTransactions(existing, incoming),
        )
        val qr = QrHistoryItemBackup("https://a", true, "SCANNED", 1)
        assertEquals(
            listOf(qr.copy(timestamp = 2)),
            BackupMergePolicy.newQrItems(listOf(qr), listOf(qr, qr.copy(timestamp = 2), qr.copy(timestamp = 2), qr.copy(content = ""))),
        )
        assertEquals(
            BackupMergePolicy.categoryKey(ExpenseCategoryBackup(name = " Food", type = "EXPENSE")),
            BackupMergePolicy.categoryKey(ExpenseCategoryBackup(name = "food ", type = "EXPENSE")),
        )
        assertEquals(
            BackupMergePolicy.categoryNameKey(ExpenseCategoryBackup(name = " Food", type = "EXPENSE").name),
            BackupMergePolicy.categoryNameKey(ExpenseCategoryBackup(name = "food ", type = "INCOME").name),
        )
    }

    @Test
    fun callNotesRoundTripAndOlderBackupsWithoutThemStillDecode() {
        val notes = CallNotesBackup(listOf(CallNoteBackup("+15550108", 9000, "call \"back\" later", 1, 2)))
        assertEquals(notes, BackupPayload.decode(BackupPayload.encode(notes), CallNotesBackup::class.java))
        val encoded = String(BackupPayload.encode(notes))
        for (key in listOf("items", "normalizedNumber", "callDate", "text", "createdAt", "updatedAt")) {
            assertEquals(key, true, encoded.contains("\"$key\":"))
        }
        assertEquals(emptyList<CallNoteBackup>(), BackupPayload.decode("{}".toByteArray(), CallNotesBackup::class.java).items)
    }

    @Test
    fun restoreAddsOnlyCallNotesForCallsWithoutANote() {
        val existing = CallNoteBackup("+15550108", 9000, "kept", 1, 1)
        val sameCall = existing.copy(text = "incoming duplicate", updatedAt = 5)
        val otherCall = existing.copy(callDate = 9500, text = "new")
        val blank = existing.copy(callDate = 9600, text = " ")

        assertEquals(
            listOf(otherCall),
            BackupMergePolicy.newCallNotes(listOf(existing), listOf(sameCall, otherCall, otherCall, blank)),
        )
    }
}
