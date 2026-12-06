package com.bookverse.contacts.ui.screens.qr

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.platform.app.InstrumentationRegistry
import com.bookverse.contacts.core.ui.R
import com.bookverse.contacts.utils.QRContentType
import java.util.concurrent.atomic.AtomicInteger
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import com.bookverse.contacts.feature.qr.R as QrR

class QRContentDialogTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun textContentSheetShowsContentAndClosesSavingHistory() {
        val dismissed = AtomicInteger()
        val saved = AtomicInteger()
        composeRule.setContent {
            MaterialTheme {
                QRContentDialog(
                    content = CONTENT,
                    contentType = QRContentType.TEXT,
                    onDismiss = { dismissed.incrementAndGet() },
                    onSaveToHistory = { saved.incrementAndGet() },
                )
            }
        }

        composeRule.onNodeWithText(text(QrR.string.qr_content_text)).assertIsDisplayed()
        composeRule.onNodeWithText(CONTENT).assertIsDisplayed()
        composeRule.onNodeWithText(text(QrR.string.qr_copy_text)).assertIsDisplayed()
        composeRule.onNodeWithText(text(R.string.close)).performClick()

        assertEquals(1, dismissed.get())
        assertEquals(1, saved.get())
    }

    @Test
    fun linkContentSheetOffersOpenAndCopyActions() {
        composeRule.setContent {
            MaterialTheme {
                QRContentDialog(
                    content = LINK,
                    contentType = QRContentType.WEB_URL,
                    onDismiss = {},
                )
            }
        }

        composeRule.onNodeWithText(text(QrR.string.qr_content_link)).assertIsDisplayed()
        composeRule.onNodeWithText(text(QrR.string.qr_open_link)).assertIsDisplayed()
        composeRule.onNodeWithText(text(QrR.string.qr_copy_text)).assertIsDisplayed()
    }

    private fun text(resourceId: Int): String =
        InstrumentationRegistry.getInstrumentation().targetContext.getString(resourceId)

    private companion object {
        const val CONTENT = "Plain QR payload"
        const val LINK = "https://example.com"
    }
}
