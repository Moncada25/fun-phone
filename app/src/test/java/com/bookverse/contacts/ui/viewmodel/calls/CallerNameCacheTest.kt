package com.bookverse.contacts.ui.viewmodel.calls

import android.graphics.Bitmap
import android.net.Uri
import com.bookverse.contacts.domain.call.CallContactLookup
import com.bookverse.contacts.domain.call.CallContactPresentation
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CallerNameCacheTest {
    private class FakeLookup(private val names: Map<String, String>) : CallContactLookup {
        val queries = mutableListOf<String>()

        override suspend fun findByPhoneNumber(phoneNumber: String): CallContactPresentation? {
            queries += phoneNumber
            return names[phoneNumber]?.let { CallContactPresentation(name = it, photoUri = null, phones = emptyList()) }
        }

        override suspend fun loadPhoto(uri: Uri): Bitmap? = null
    }

    @Test
    fun eachNumberIsLookedUpOnceAndUnknownNumbersStayOut() {
        val lookup = FakeLookup(mapOf("3001" to "Ada", "3002" to "Grace"))
        val cache = CallerNameCache(TestScope(UnconfinedTestDispatcher()))

        cache.resolve(listOf("3001", "3002", "3999", ""), lookup)
        cache.resolve(listOf("3001", "3002"), lookup)

        assertEquals(listOf("3001", "3002", "3999"), lookup.queries)
        assertEquals(mapOf("3001" to "Ada", "3002" to "Grace"), cache.names.value)
    }
}
