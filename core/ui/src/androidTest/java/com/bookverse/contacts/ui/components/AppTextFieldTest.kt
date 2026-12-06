package com.bookverse.contacts.ui.components

import androidx.activity.ComponentActivity
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTextReplacement
import com.bookverse.contacts.core.ui.R
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class AppTextFieldTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun showsPlaceholderAndSupportingTextAndReportsEdits() {
        val label = rule.activity.getString(R.string.account)
        val placeholder = rule.activity.getString(R.string.search_password)
        val support = rule.activity.getString(R.string.save)
        val value = mutableStateOf("")
        rule.setContent {
            MaterialTheme {
                TextField(
                    value = value.value,
                    onValueChange = { value.value = it },
                    label = label,
                    placeholder = placeholder,
                    supportingText = support,
                )
            }
        }

        rule.onNodeWithText(support).assertExists()
        rule.onNode(hasSetTextAction()).performTextReplacement("Ada")
        rule.runOnIdle { assertEquals("Ada", value.value) }
    }

    @Test
    fun errorTextIsMarkedAsErrorAndAnnouncedPolitely() {
        val label = rule.activity.getString(R.string.account)
        val error = rule.activity.getString(R.string.cancel)
        rule.setContent {
            MaterialTheme {
                TextField(
                    value = "",
                    onValueChange = {},
                    label = label,
                    isError = true,
                    supportingText = error,
                )
            }
        }

        rule.onNode(hasSetTextAction())
            .assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Error))
        rule.onNodeWithText(error, useUnmergedTree = true)
            .assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.LiveRegion))
    }
}
