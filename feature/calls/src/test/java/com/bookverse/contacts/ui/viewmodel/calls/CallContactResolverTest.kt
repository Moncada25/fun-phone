package com.bookverse.contacts.ui.viewmodel.calls

import android.graphics.Bitmap
import android.net.Uri
import com.bookverse.contacts.domain.call.CallContactLookup
import com.bookverse.contacts.domain.call.CallContactPresentation
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CallContactResolverTest {
    private val ada = CallContactPresentation(name = "Ada", photoUri = null, phones = emptyList())
    private val grace = CallContactPresentation(name = "Grace", photoUri = null, phones = emptyList())

    private class FakeLookup(private val contacts: Map<String, CallContactPresentation>) : CallContactLookup {
        val queries = mutableListOf<String>()

        override suspend fun findByPhoneNumber(phoneNumber: String): CallContactPresentation? {
            queries += phoneNumber
            return contacts[phoneNumber]
        }

        override suspend fun loadPhoto(uri: Uri): Bitmap? = null
    }

    private fun resolver() = CallContactResolver(TestScope(UnconfinedTestDispatcher()))

    @Test
    fun theSameNumberIsLookedUpOnce() {
        val lookup = FakeLookup(mapOf("3001" to ada))
        val resolver = resolver()

        resolver.resolve("3001", lookup)
        resolver.resolve("3001", lookup)

        assertEquals(listOf("3001"), lookup.queries)
        assertEquals(ada, resolver.contact.value)
    }

    @Test
    fun aBlankNumberKeepsTheLastContact() {
        val lookup = FakeLookup(mapOf("3001" to ada))
        val resolver = resolver()

        resolver.resolve("3001", lookup)
        resolver.resolve("", lookup)
        resolver.resolve(null, lookup)

        assertEquals(ada, resolver.contact.value)
        assertEquals("3001", resolver.number.value)
        assertEquals(listOf("3001"), lookup.queries)
    }

    @Test
    fun aDifferentNumberReplacesTheContact() {
        val lookup = FakeLookup(mapOf("3001" to ada, "3002" to grace))
        val resolver = resolver()

        resolver.resolve("3001", lookup)
        resolver.resolve("3002", lookup)

        assertEquals(grace, resolver.contact.value)
        resolver.resolve("3999", lookup)
        assertNull(resolver.contact.value)
    }

    @Test
    fun aMissingContactIsLookedUpAgain() {
        val contacts = mutableMapOf<String, CallContactPresentation>()
        val lookup = object : CallContactLookup {
            val queries = mutableListOf<String>()

            override suspend fun findByPhoneNumber(phoneNumber: String): CallContactPresentation? {
                queries += phoneNumber
                return contacts[phoneNumber]
            }

            override suspend fun loadPhoto(uri: Uri): Bitmap? = null
        }
        val resolver = resolver()

        resolver.resolve("3001", lookup)
        assertNull(resolver.contact.value)
        contacts["3001"] = ada
        resolver.resolve("3001", lookup)

        assertEquals(ada, resolver.contact.value)
        assertEquals(listOf("3001", "3001"), lookup.queries)
    }

    @Test
    fun resetForgetsTheLastCall() {
        val lookup = FakeLookup(mapOf("3001" to ada))
        val resolver = resolver()

        resolver.resolve("3001", lookup)
        resolver.reset()

        assertNull(resolver.contact.value)
        assertNull(resolver.number.value)
        resolver.resolve("3001", lookup)
        assertEquals(ada, resolver.contact.value)
        assertEquals(listOf("3001", "3001"), lookup.queries)
    }

    @Test
    fun theCallerIsSettledOnceTheLookupEndsWithOrWithoutAContact() {
        val answer = CompletableDeferred<CallContactPresentation?>()
        val lookup = object : CallContactLookup {
            override suspend fun findByPhoneNumber(phoneNumber: String): CallContactPresentation? = answer.await()

            override suspend fun loadPhoto(uri: Uri): Bitmap? = null
        }
        val resolver = resolver()

        resolver.resolve("3999", lookup)
        assertFalse(resolver.settled.value)

        answer.complete(null)
        assertTrue(resolver.settled.value)

        resolver.reset()
        assertFalse(resolver.settled.value)
    }

    @Test
    fun aPrivateNumberIsSettledWithoutALookup() {
        val lookup = FakeLookup(emptyMap())
        val resolver = resolver()

        resolver.resolve("", lookup)

        assertTrue(resolver.settled.value)
        assertEquals(emptyList<String>(), lookup.queries)
    }
}
