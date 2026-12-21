package com.bookverse.contacts.ui.components

import androidx.activity.ComponentActivity
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.Density
import com.bookverse.contacts.core.ui.R
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class CallNoteSheetTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private fun text(resource: Int) = composeRule.activity.getString(resource)

    @Test
    fun newNoteIsSavedAtLargeFontScale() {
        var saved: String? = null
        show(initialText = null) { saved = it }

        composeRule.onNodeWithText(text(R.string.call_note_title)).assertIsDisplayed()
        composeRule.onNodeWithText(text(R.string.save)).assertIsNotEnabled()
        composeRule.onNodeWithTag(CALL_NOTE_FIELD_TAG).performTextInput("Call back on Monday")
        composeRule.onNodeWithText(text(R.string.save)).assertIsEnabled().performClick()

        assertEquals("Call back on Monday", saved)
        composeRule.onNodeWithText(text(R.string.delete)).assertDoesNotExist()
    }

    @Test
    fun anExistingNoteCanBeDeleted() {
        var saved: String? = null
        show(initialText = "Old note") { saved = it }

        composeRule.onNodeWithText("Old note").assertIsDisplayed()
        composeRule.onNodeWithText(text(R.string.delete)).performClick()

        assertEquals("", saved)
    }

    private fun show(initialText: String?, onSave: (String) -> Unit) {
        composeRule.setContent {
            val density = Density(LocalDensity.current.density, fontScale = 2f)
            CompositionLocalProvider(LocalDensity provides density) {
                MaterialTheme {
                    CallNoteSheet(initialText = initialText, subtitle = "5550108", onSave = onSave, onDismiss = {})
                }
            }
        }
    }
}
