package com.bookverse.contacts.ui.navigation

import android.content.Intent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SharedExpenseTextTest {
    @Test
    fun acceptsPlainTextSentToTheApp() {
        assertEquals("Compra por 20", resolveSharedExpenseText(Intent.ACTION_SEND, "text/plain", "  Compra por 20\n"))
    }

    @Test
    fun acceptsPlainTextWithCharsetParameter() {
        assertEquals("Taxi 25000", resolveSharedExpenseText(Intent.ACTION_SEND, "text/plain; charset=UTF-8", "Taxi 25000"))
        assertEquals("Taxi 25000", resolveSharedExpenseText(Intent.ACTION_SEND, "Text/Plain", "Taxi 25000"))
    }

    @Test
    fun ignoresOtherActionsTypesAndEmptyText() {
        assertNull(resolveSharedExpenseText(Intent.ACTION_VIEW, "text/plain", "Compra por 20"))
        assertNull(resolveSharedExpenseText(Intent.ACTION_SEND, "image/png", "Compra por 20"))
        assertNull(resolveSharedExpenseText(Intent.ACTION_SEND, null, "Compra por 20"))
        assertNull(resolveSharedExpenseText(Intent.ACTION_SEND, "text/plain", null))
        assertNull(resolveSharedExpenseText(Intent.ACTION_SEND, "text/plain", "   "))
    }

    @Test
    fun cutsVeryLongText() {
        val text = resolveSharedExpenseText(Intent.ACTION_SEND, "text/plain", "9".repeat(SHARED_EXPENSE_TEXT_LIMIT * 2))

        assertEquals(SHARED_EXPENSE_TEXT_LIMIT, text!!.length)
    }
}
