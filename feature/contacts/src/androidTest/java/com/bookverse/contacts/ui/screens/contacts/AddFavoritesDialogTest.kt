package com.bookverse.contacts.ui.screens.contacts

import androidx.activity.ComponentActivity
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import com.bookverse.contacts.core.ui.R
import com.bookverse.contacts.data.model.Contact
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class AddFavoritesDialogTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val contacts = listOf(
        Contact("1", "Ada", emptyList(), isFavorite = true),
        Contact("2", "Grace", emptyList()),
        Contact("3", "Linus", emptyList()),
    )

    @Test
    fun applyIncludesHiddenSelectionsAndContactsLoadedAfterOpening() {
        val loaded = mutableStateOf(emptyList<Contact>())
        var applied: List<String>? = null
        var dismissed = false
        rule.setContent {
            AddFavoritesDialog(loaded.value, { null }, { dismissed = true }, { applied = it })
        }
        rule.runOnIdle { loaded.value = contacts }
        rule.onNodeWithText("Ada").assertIsOn().performClick()
        rule.onNodeWithText("Grace").assertIsOff().performClick()
        rule.onNode(hasSetTextAction()).performTextReplacement("Linus")
        rule.onNodeWithText("Grace").assertDoesNotExist()
        rule.onNode(hasText("Linus") and isToggleable()).assertIsOff().performClick()
        rule.runOnIdle { assertEquals(null, applied) }
        rule.onNodeWithText(rule.activity.getString(R.string.apply)).performClick()
        rule.runOnIdle {
            assertEquals(setOf("2", "3"), applied?.toSet())
            assertTrue(dismissed)
        }
    }

    @Test
    fun closeDiscardsPendingChanges() {
        var dismissed = false
        rule.setContent {
            AddFavoritesDialog(contacts, { null }, { dismissed = true }, { error("Unexpected apply") })
        }
        rule.onNodeWithText("Ada").performClick().assertIsOff()
        rule.onNodeWithContentDescription(rule.activity.getString(R.string.close)).performClick()
        rule.runOnIdle { assertTrue(dismissed) }
    }
}
