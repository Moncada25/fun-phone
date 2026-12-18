package com.bookverse.contacts.domain.qr

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

class SharedContactParserTest {
    private fun parse(json: String) = SharedContactParser.parse("CONTACT_DATA:$json")

    @Test
    fun aValidPayloadBecomesAContactThatIsNeverAFavorite() {
        val contact = parse(
            """{"name":" Ada ","phones":[{"number":"+57 300 123 4567","type":"MOBILE"}],
               "email":"ada@example.com","isFavorite":true,"socialMedia":["https://a.example"]}""",
        )!!

        assertEquals("Ada", contact.name)
        assertEquals(listOf("+57 300 123 4567"), contact.phones.map { it.number })
        assertEquals("ada@example.com", contact.email)
        assertEquals(listOf("https://a.example"), contact.socialMedia)
        assertFalse(contact.isFavorite)
        assertEquals("Ada\n+57 300 123 4567", SharedContactParser.summary(contact))
    }

    @Test
    fun phonesWithoutANumberAreDroppedAndAContactWithoutPhonesIsRejected() {
        assertNull(parse("""{"name":"x","phones":[{}]}"""))
        assertNull(parse("""{"name":"x","phones":[null]}"""))
        assertNull(parse("""{"name":"x"}"""))
        assertEquals(1, parse("""{"phones":[{},null,{"number":"1"}]}""")!!.phones.size)
    }

    @Test
    fun malformedOrForeignContentIsRejectedInsteadOfThrowing() {
        assertNull(parse("not json"))
        assertNull(parse("[1,2]"))
        assertNull(SharedContactParser.parse("""{"name":"x","phones":[{"number":"1"}]}"""))
        assertNull(parse("""{"name":"x","phones":[{"number":"1"}],"birthday":"abc"}""")?.birthday)
    }

    @Test
    fun oversizedFieldsAreCapped() {
        val contact = parse("""{"name":"${"n".repeat(10_000)}","phones":[{"number":"${"9".repeat(500)}"}]}""")!!

        assertEquals(200, contact.name.length)
        assertEquals(40, contact.phones.single().number.length)
    }
}
