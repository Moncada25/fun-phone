package com.bookverse.contacts.data.repository

import android.Manifest
import android.content.ContentProviderOperation
import android.content.Context
import android.provider.ContactsContract
import android.provider.ContactsContract.CommonDataKinds
import androidx.test.platform.app.InstrumentationRegistry
import com.bookverse.contacts.data.model.Contact
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import kotlin.system.measureTimeMillis

class ContactRepositoryProviderTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context: Context = instrumentation.targetContext
    private val prefix = "FPProvider ${System.currentTimeMillis().toString().takeLast(6)}"

    @Before
    fun grantContactsAccess() {
        listOf(Manifest.permission.READ_CONTACTS, Manifest.permission.WRITE_CONTACTS).forEach {
            instrumentation.uiAutomation.grantRuntimePermission(context.packageName, it)
        }
    }

    @After
    fun removeSyntheticContacts() {
        context.contentResolver.delete(
            ContactsContract.RawContacts.CONTENT_URI.buildUpon()
                .appendQueryParameter(ContactsContract.CALLER_IS_SYNCADAPTER, "true")
                .build(),
            "${ContactsContract.RawContacts.DISPLAY_NAME_PRIMARY} LIKE ?",
            arrayOf("$prefix%"),
        )
    }

    @Test
    fun listContactsCarryTheFieldsTheListShows() = runBlocking {
        seed(count = 20)

        val loaded = ContactRepository(context).getContacts().filter { it.name.startsWith(prefix) }

        assertEquals(20, loaded.size)
        val third = loaded.single { it.name == "$prefix 0003" }
        assertEquals(listOf("5550100003", "5550200003"), third.phones.map { it.number })
        assertEquals("fp0003@example.invalid", third.email)
        assertEquals("Synthetic Org", third.company)
        assertEquals("Synthetic note 0003", third.notes)
        assertEquals(listOf("https://example.invalid/0003"), third.socialMedia)
        assertEquals(true, third.birthday != null)
        assertEquals(true, loaded.single { it.name == "$prefix 0000" }.isFavorite)
        val favorites = ContactRepository(context).getFavoriteContacts().filter { it.name.startsWith(prefix) }
        assertEquals(listOf("$prefix 0000"), favorites.map { it.name })
        assertEquals(loaded.single { it.name == "$prefix 0000" }, favorites.single())
    }

    @Test
    fun loadingTenThousandContactsIsMeasured() = runBlocking {
        val scale = InstrumentationRegistry.getArguments().getString(SCALE_ARGUMENT)?.toIntOrNull()
        assumeTrue("Pass -e $SCALE_ARGUMENT <count> to run the scale measurement", scale != null)
        seed(count = scale!!)
        val repository = ContactRepository(context)
        var loaded: List<Contact> = emptyList()
        val timings = List(RUNS) { measureTimeMillis { loaded = repository.getContacts() } }

        assertEquals(scale, loaded.count { it.name.startsWith(prefix) })
        println("FP_SCALE contacts=${loaded.size} runs=$timings median=${timings.sorted()[RUNS / 2]}ms")
    }

    private fun seed(count: Int) {
        (0 until count).chunked(CONTACTS_PER_BATCH).forEach { chunk ->
            val operations = ArrayList<ContentProviderOperation>()
            chunk.forEach { index -> operations += contactOperations(index, operations.size) }
            context.contentResolver.applyBatch(ContactsContract.AUTHORITY, operations)
        }
    }

    private fun contactOperations(index: Int, base: Int): List<ContentProviderOperation> {
        val id = index.toString().padStart(4, '0')
        fun data(mimeType: String, vararg values: Pair<String, Any>) =
            ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI)
                .withValueBackReference(ContactsContract.Data.RAW_CONTACT_ID, base)
                .withValue(ContactsContract.Data.MIMETYPE, mimeType)
                .apply { values.forEach { (key, value) -> withValue(key, value) } }
                .build()
        return listOf(
            ContentProviderOperation.newInsert(ContactsContract.RawContacts.CONTENT_URI)
                .withValue(ContactsContract.RawContacts.ACCOUNT_TYPE, null)
                .withValue(ContactsContract.RawContacts.ACCOUNT_NAME, null)
                .withValue(ContactsContract.RawContacts.STARRED, if (index == 0) 1 else 0)
                .build(),
            data(CommonDataKinds.StructuredName.CONTENT_ITEM_TYPE, CommonDataKinds.StructuredName.DISPLAY_NAME to "$prefix $id"),
            data(CommonDataKinds.Phone.CONTENT_ITEM_TYPE, CommonDataKinds.Phone.NUMBER to "555010$id", CommonDataKinds.Phone.TYPE to CommonDataKinds.Phone.TYPE_MOBILE),
            data(CommonDataKinds.Phone.CONTENT_ITEM_TYPE, CommonDataKinds.Phone.NUMBER to "555020$id", CommonDataKinds.Phone.TYPE to CommonDataKinds.Phone.TYPE_WORK),
            data(CommonDataKinds.Email.CONTENT_ITEM_TYPE, CommonDataKinds.Email.ADDRESS to "fp$id@example.invalid"),
            data(CommonDataKinds.Organization.CONTENT_ITEM_TYPE, CommonDataKinds.Organization.COMPANY to "Synthetic Org"),
            data(CommonDataKinds.Note.CONTENT_ITEM_TYPE, CommonDataKinds.Note.NOTE to "Synthetic note $id"),
            data(CommonDataKinds.Website.CONTENT_ITEM_TYPE, CommonDataKinds.Website.URL to "https://example.invalid/$id"),
            data(
                CommonDataKinds.Event.CONTENT_ITEM_TYPE,
                CommonDataKinds.Event.START_DATE to "1990-05-${(index % 28 + 1).toString().padStart(2, '0')}",
                CommonDataKinds.Event.TYPE to CommonDataKinds.Event.TYPE_BIRTHDAY,
            ),
        )
    }

    private companion object {
        const val SCALE_ARGUMENT = "contactScale"
        const val RUNS = 3
        const val CONTACTS_PER_BATCH = 50
    }
}
