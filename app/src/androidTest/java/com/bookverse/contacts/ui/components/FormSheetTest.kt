package com.bookverse.contacts.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.platform.app.InstrumentationRegistry
import com.bookverse.contacts.core.ui.R
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.util.concurrent.atomic.AtomicBoolean

class FormSheetTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun cancelWithoutChangesDismissesImmediately() {
        val dismissed = AtomicBoolean(false)
        showSheet(hasUnsavedChanges = false, onDismiss = { dismissed.set(true) })

        composeRule.onNodeWithText(text(R.string.cancel)).performClick()

        assertTrue(dismissed.get())
    }

    @Test
    fun cancelWithChangesAsksBeforeDiscarding() {
        val dismissed = AtomicBoolean(false)
        showSheet(hasUnsavedChanges = true, onDismiss = { dismissed.set(true) })

        composeRule.onNodeWithText(text(R.string.cancel)).performClick()

        composeRule.onNodeWithText(text(R.string.form_discard_title)).assertIsDisplayed()
        assertFalse(dismissed.get())

        composeRule.onNodeWithText(text(R.string.form_discard_action)).performClick()

        assertTrue(dismissed.get())
    }

    @Test
    fun keepEditingLeavesTheFormOpen() {
        val dismissed = AtomicBoolean(false)
        showSheet(hasUnsavedChanges = true, onDismiss = { dismissed.set(true) })

        composeRule.onNodeWithText(text(R.string.cancel)).performClick()
        composeRule.onNodeWithText(text(R.string.form_keep_editing)).performClick()

        composeRule.onNodeWithText("Form body").assertIsDisplayed()
        assertFalse(dismissed.get())
    }

    @Test
    fun confirmIsDisabledUntilTheFormIsValid() {
        val confirmed = AtomicBoolean(false)
        showSheet(confirmEnabled = false, onConfirm = { confirmed.set(true) })

        composeRule.onNodeWithText(text(R.string.save)).assertIsNotEnabled().performClick()

        assertFalse(confirmed.get())
    }

    @Test
    fun confirmRunsTheSaveAction() {
        val confirmed = AtomicBoolean(false)
        showSheet(onConfirm = { confirmed.set(true) })

        composeRule.onNodeWithText(text(R.string.save)).performClick()

        assertTrue(confirmed.get())
    }

    private fun showSheet(
        hasUnsavedChanges: Boolean = false,
        confirmEnabled: Boolean = true,
        onConfirm: () -> Unit = {},
        onDismiss: () -> Unit = {},
    ) {
        composeRule.setContent {
            MaterialTheme {
                FormSheet(
                    title = "Form title",
                    onDismiss = onDismiss,
                    onConfirm = onConfirm,
                    confirmEnabled = confirmEnabled,
                    hasUnsavedChanges = hasUnsavedChanges,
                ) {
                    Text("Form body")
                }
            }
        }
    }

    private fun text(resourceId: Int): String =
        InstrumentationRegistry.getInstrumentation().targetContext.getString(resourceId)
}
