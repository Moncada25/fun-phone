package com.bookverse.contacts.domain.passwords.imports

import com.bookverse.contacts.data.password.PasswordCredential
import com.bookverse.contacts.domain.passwords.Totp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class ExternalPasswordFileTest {
    private val now = 1_800_000_000_000L
    private val secret = "JBSWY3DPEHPK3PXP"

    private fun parse(text: String): ParsedPasswordFile = checkNotNull(ExternalPasswordFile.parse(text, now))

    private fun credentials(text: String): List<PasswordCredential> = parse(text).candidates.map { it.credential }

    private fun problemOf(block: () -> Unit): PasswordFileProblem =
        assertThrows(PasswordFileException::class.java) { block() }.problem

    @Test
    fun readsTheChromeFileWithQuotesCommasAndLineBreaksInsideFields() {
        val file = parse(
            "name,url,username,password,note\r\n" +
                "example.com,https://example.com/login,ana@example.com,\"p,a\"\"ss\nword\",\"first line\r\nsecond, line\"\r\n",
        )

        assertEquals(PasswordFileSource.BROWSER, file.source)
        val credential = file.candidates.single().credential
        assertEquals("example.com", credential.name)
        assertEquals("ana@example.com", credential.username)
        assertEquals("p,a\"ss\nword", credential.password)
        assertEquals("first line\r\nsecond, line", credential.note)
        assertEquals("https://example.com/login", credential.url)
        assertEquals(now, credential.createdAt)
    }

    @Test
    fun acceptsOtherColumnOrdersSeparatorsAndSpacesAtTheEdgesOfAPassword() {
        val semicolons = credentials("password;note;username;url;name\n secret ;;ana;https://a.example;Site A\n")
        val tabs = credentials("url\tusername\tpassword\nhttps://b.example\tbea\tk3y\n")
        val hinted = credentials("sep=|\nname|url|username|password\nC|https://c.example|carl|a;b,c\n")

        assertEquals(listOf("Site A", "ana", " secret "), semicolons.single().run { listOf(name, username, password) })
        assertEquals(listOf("b.example", "bea", "k3y"), tabs.single().run { listOf(name, username, password) })
        assertEquals("a;b,c", hinted.single().password)
    }

    @Test
    fun rowsWithoutAPasswordOrWithMissingColumnsAreOmittedWithTheirName() {
        val file = parse(
            "name,url,username,password\n" +
                "Complete,https://a.example,ana,secret\n" +
                "No password,https://b.example,bea,\n" +
                "Cut short\n" +
                "\n" +
                ",,,orphan\n",
        )

        assertEquals(listOf("Complete"), file.candidates.map { it.credential.name })
        assertEquals(
            listOf(
                OmittedEntry("No password", OmittedReason.INCOMPLETE),
                OmittedEntry("Cut short", OmittedReason.INCOMPLETE),
                OmittedEntry("", OmittedReason.INCOMPLETE),
            ),
            file.omitted,
        )
    }

    @Test
    fun readsTheBitwardenCsvWithFoldersFieldsTotpAndSeveralAddresses() {
        val file = parse(
            "folder,favorite,type,name,notes,fields,reprompt,login_uri,login_username,login_password,login_totp\n" +
                "Work,1,login,Mail,a note,\"pin: 1234\ncolor: blue\",0," +
                "\"https://mail.example,https://alt.example\",ana,secret,$secret\n" +
                ",,note,Wifi,key,,0,,,,\n" +
                ",,login,Game,,,0,https://game.example,bea,other,steam://ABCDEF\n",
        )

        assertEquals(PasswordFileSource.BITWARDEN, file.source)
        val (mail, game) = file.candidates
        assertEquals("Work", mail.folderName)
        assertEquals("https://mail.example", mail.credential.url)
        assertEquals("a note\nhttps://alt.example\npin: 1234\ncolor: blue", mail.credential.note)
        assertEquals(secret, Totp.parse(mail.credential.totp)?.secret)
        assertNull(game.folderName)
        assertNull(game.credential.totp)
        assertEquals("TOTP: steam://ABCDEF", game.credential.note)
        assertEquals(listOf(OmittedEntry("Wifi", OmittedReason.NOT_A_LOGIN)), file.omitted)
    }

    @Test
    fun readsTheBitwardenJsonAndLeavesOutCardsAndDeletedItems() {
        val file = parse(
            """
            {"encrypted": false,
             "folders": [{"id": "f1", "name": "Personal"}],
             "items": [
               {"type": 1, "name": "Bank", "folderId": "f1", "notes": null,
                "creationDate": "2024-01-02T03:04:05.678Z", "revisionDate": "2025-01-02T03:04:05.678Z",
                "fields": [{"name": "PIN", "value": "0000", "type": 1}, {"name": "empty", "value": null}],
                "login": {"username": "ana", "password": "s3cret",
                          "totp": "otpauth://totp/Bank:ana?secret=$secret&digits=8&period=60",
                          "uris": [{"match": null, "uri": "https://bank.example"}, {"uri": "androidapp://com.bank"}]}},
               {"type": 3, "name": "Visa", "card": {"number": "4111"}},
               {"type": 1, "name": "Old", "deletedDate": "2025-05-05T00:00:00Z", "login": {"password": "x"}}
             ]}
            """.trimIndent(),
        )

        val bank = file.candidates.single()
        assertEquals("Personal", bank.folderName)
        assertEquals("https://bank.example", bank.credential.url)
        assertEquals("androidapp://com.bank\nPIN: 0000", bank.credential.note)
        assertEquals(Instant.parse("2024-01-02T03:04:05.678Z").toEpochMilli(), bank.credential.createdAt)
        assertEquals(Instant.parse("2025-01-02T03:04:05.678Z").toEpochMilli(), bank.credential.updatedAt)
        assertEquals(8 to 60, Totp.parse(bank.credential.totp)?.let { it.digits to it.periodSeconds })
        assertEquals(
            listOf(
                OmittedEntry("Visa", OmittedReason.NOT_A_LOGIN),
                OmittedEntry("Old", OmittedReason.IN_RECYCLE_BIN),
            ),
            file.omitted,
        )
    }

    @Test
    fun rejectsAnEncryptedBitwardenFile() {
        assertEquals(
            PasswordFileProblem.BITWARDEN_ENCRYPTED,
            problemOf { ExternalPasswordFile.parse("""{"encrypted": true, "data": "2.abc"}""", now) },
        )
    }

    @Test
    fun readsTheKeePassXcCsvWithNestedGroupsAndDates() {
        val file = parse(
            "\"Group\",\"Title\",\"Username\",\"Password\",\"URL\",\"Notes\",\"TOTP\",\"Icon\",\"Last Modified\",\"Created\"\n" +
                "\"Root/Work/Servers\",\"Host\",\"root\",\"a\\\"\"b\",\"https://host.example\",\"\"," +
                "\"otpauth://totp/x?secret=$secret\",\"0\",\"2025-01-02T03:04:05Z\",\"2024-01-02T03:04:05Z\"\n" +
                "\"Root\",\"Top\",\"\",\"pw\",\"\",\"\",\"\",\"0\",\"\",\"\"\n",
        )

        val (host, top) = file.candidates
        assertEquals(PasswordFileSource.KEEPASS, file.source)
        assertEquals("Work / Servers", host.folderName)
        assertEquals("a\\\"b", host.credential.password)
        assertEquals(Instant.parse("2024-01-02T03:04:05Z").toEpochMilli(), host.credential.createdAt)
        assertTrue(host.credential.totp.orEmpty().contains(secret))
        assertNull(top.folderName)
        assertNull(top.credential.url)
    }

    @Test
    fun readsTheClassicKeePassCsvWithBackslashEscapes() {
        val credential = credentials(
            "\"Account\",\"Login Name\",\"Password\",\"Web Site\",\"Comments\"\n" +
                "\"Shop\",\"ana\",\"q\\\"u\\\\o\",\"https://shop.example\",\"line one\nline two\"\n",
        ).single()

        assertEquals("q\"u\\o", credential.password)
        assertEquals("line one\nline two", credential.note)
    }

    @Test
    fun readsTheKeePassXmlSkippingHistoryRecycleBinAndProtectedValues() {
        val file = parse(
            """
            <?xml version="1.0" encoding="utf-8" standalone="yes"?>
            <KeePassFile>
              <Meta><RecycleBinUUID>BIN=</RecycleBinUUID></Meta>
              <Root><Group><UUID>ROOT=</UUID><Name>Database</Name>
                <Group><UUID>A=</UUID><Name>Home &amp; garden</Name>
                  <Entry><UUID>E1=</UUID>
                    <Times><CreationTime>2024-01-02T03:04:05Z</CreationTime>
                      <LastModificationTime>2025-01-02T03:04:05Z</LastModificationTime></Times>
                    <String><Key>Title</Key><Value>Router</Value></String>
                    <String><Key>UserName</Key><Value>admin</Value></String>
                    <String><Key>Password</Key><Value ProtectInMemory="True">&lt;new&gt;</Value></String>
                    <String><Key>TOTP Seed</Key><Value>JBSW Y3DP EHPK 3PXP</Value></String>
                    <String><Key>TOTP Settings</Key><Value>60;8</Value></String>
                    <String><Key>Serial</Key><Value>XYZ</Value></String>
                    <History><Entry>
                      <String><Key>Title</Key><Value>Router</Value></String>
                      <String><Key>Password</Key><Value>old</Value></String>
                    </Entry></History>
                  </Entry>
                </Group>
                <Entry><String><Key>Title</Key><Value>Locked</Value></String>
                  <String><Key>Password</Key><Value Protected="True">c2VjcmV0</Value></String></Entry>
                <Group><UUID>BIN=</UUID><Name>Recycle Bin</Name>
                  <Entry><String><Key>Title</Key><Value>Gone</Value></String>
                    <String><Key>Password</Key><Value>x</Value></String></Entry></Group>
              </Group></Root>
            </KeePassFile>
            """.trimIndent(),
        )

        val router = file.candidates.single()
        assertEquals("Home & garden", router.folderName)
        assertEquals("<new>", router.credential.password)
        assertEquals("Serial: XYZ", router.credential.note)
        assertEquals(8 to 60, Totp.parse(router.credential.totp)?.let { it.digits to it.periodSeconds })
        assertEquals(Instant.parse("2025-01-02T03:04:05Z").toEpochMilli(), router.credential.updatedAt)
        assertEquals(
            listOf(
                OmittedEntry("Locked", OmittedReason.INCOMPLETE),
                OmittedEntry("Gone", OmittedReason.IN_RECYCLE_BIN),
            ),
            file.omitted,
        )
    }

    @Test
    fun readsTheKeePassOneXml() {
        val entry = parse(
            "<pwlist><pwentry><group tree=\"General\">Mail</group><title>Post</title><username>ana</username>" +
                "<url>https://post.example</url><password>pw</password><notes>n</notes></pwentry></pwlist>",
        ).candidates.single()

        assertEquals("Mail", entry.folderName)
        assertEquals(listOf("Post", "ana", "pw", "n"), entry.credential.run { listOf(name, username, password, note) })
    }

    @Test
    fun rejectsXmlWithADocumentTypeBeforeResolvingEntities() {
        val xml = "<!DOCTYPE x [<!ENTITY e SYSTEM \"file:///etc/hosts\">]><KeePassFile><Root/></KeePassFile>"

        assertEquals(PasswordFileProblem.UNKNOWN_FORMAT, problemOf { ExternalPasswordFile.parse(xml, now) })
    }

    @Test
    fun leavesFunPhoneJsonToItsOwnReaderAndRejectsTheRest() {
        assertNull(ExternalPasswordFile.parse("""{"type":"passwords","credentials":[]}""", now))
        assertNull(ExternalPasswordFile.parse("[]", now))
        for (text in listOf("", "hello", "a,b,c\n1,2,3\n", "<html/>", "{broken")) {
            assertEquals(PasswordFileProblem.UNKNOWN_FORMAT, problemOf { ExternalPasswordFile.parse(text, now) })
        }
    }

    @Test
    fun problemsNeverCarryTheContentOfTheFile() {
        val error = assertThrows(PasswordFileException::class.java) {
            ExternalPasswordFile.parse("{\"password\":\"hunter2\"", now)
        }

        assertFalse(error.stackTraceToString().contains("hunter2"))
    }

    @Test
    fun decodesByteOrderMarksAndRecognizesAKeePassDatabase() {
        val csv = "name,url,username,password\nCafé,https://a.example,ana,contraseña\n"
        val utf8 = byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()) + csv.toByteArray()
        val utf16 = byteArrayOf(0xFF.toByte(), 0xFE.toByte()) + csv.toByteArray(Charsets.UTF_16LE)
        val database = byteArrayOf(0x03, 0xD9.toByte(), 0xA2.toByte(), 0x9A.toByte(), 0x67, 0xFB.toByte())

        assertEquals(csv, PasswordFileText.decode(utf8))
        assertEquals(csv, PasswordFileText.decode(utf16))
        assertEquals(csv, PasswordFileText.decode(csv.toByteArray()))
        assertEquals("contraseña", credentials(PasswordFileText.decode(utf8)).single().password)
        assertEquals(PasswordFileProblem.KEEPASS_DATABASE, problemOf { PasswordFileText.decode(database) })
    }
}
