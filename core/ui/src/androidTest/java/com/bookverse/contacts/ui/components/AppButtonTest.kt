package com.bookverse.contacts.ui.components

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.bookverse.contacts.core.ui.R
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class AppButtonTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun everyVariantIsAnAccessibleButtonWithTheSharedMinimumHeight() {
        val label = rule.activity.getString(R.string.save)
        var clicks = 0
        rule.setContent {
            MaterialTheme {
                Column {
                    AppButtonVariant.entries.forEach { variant ->
                        AppButton(
                            text = "$label ${variant.ordinal}",
                            onClick = { clicks++ },
                            variant = variant,
                            icon = Icons.Default.Check,
                        )
                    }
                }
            }
        }

        AppButtonVariant.entries.forEach { variant ->
            rule.onNodeWithText("$label ${variant.ordinal}")
                .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
                .assertHeightIsAtLeast(AppButtonDefaults.MinHeight)
                .assertIsEnabled()
                .performClick()
        }
        rule.runOnIdle { assertEquals(AppButtonVariant.entries.size, clicks) }
    }

    @Test
    fun disabledButtonIgnoresClicks() {
        val label = rule.activity.getString(R.string.save)
        var clicks = 0
        rule.setContent {
            MaterialTheme {
                AppButton(
                    text = label,
                    onClick = { clicks++ },
                    enabled = false,
                )
            }
        }

        rule.onNodeWithText(label).assertIsNotEnabled().performClick()
        rule.runOnIdle { assertEquals(0, clicks) }
        assertEquals(52.dp, AppButtonDefaults.MinHeight)
    }

    @Test
    fun loadingButtonIgnoresClicks() {
        val label = rule.activity.getString(R.string.save)
        var clicks = 0
        rule.setContent {
            MaterialTheme {
                AppButton(
                    text = label,
                    onClick = { clicks++ },
                    loading = true,
                )
            }
        }

        rule.onNodeWithContentDescription(label).performClick()
        rule.runOnIdle { assertEquals(0, clicks) }
    }
}
