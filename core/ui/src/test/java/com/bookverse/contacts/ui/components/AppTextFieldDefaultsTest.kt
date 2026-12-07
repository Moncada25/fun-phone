package com.bookverse.contacts.ui.components

import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import org.junit.Assert.assertEquals
import org.junit.Test

class AppTextFieldDefaultsTest {
    @Test
    fun onlyFreeTextCapitalizesSentences() {
        assertEquals(
            KeyboardCapitalization.Sentences,
            AppTextFieldDefaults.capitalizationFor(KeyboardType.Text),
        )
        listOf(
            KeyboardType.Password,
            KeyboardType.NumberPassword,
            KeyboardType.Email,
            KeyboardType.Uri,
            KeyboardType.Phone,
            KeyboardType.Number,
            KeyboardType.Decimal,
        ).forEach { type ->
            assertEquals(type.toString(), KeyboardCapitalization.None, AppTextFieldDefaults.capitalizationFor(type))
        }
    }
}
