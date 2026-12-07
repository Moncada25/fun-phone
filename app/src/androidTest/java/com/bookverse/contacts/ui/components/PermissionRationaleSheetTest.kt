package com.bookverse.contacts.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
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

class PermissionRationaleSheetTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun grantRunsTheRequestWithoutDismissing() {
        val granted = AtomicBoolean(false)
        val dismissed = AtomicBoolean(false)
        showSheet(
            onGrant = { granted.set(true) },
            onDismiss = { dismissed.set(true) },
        )

        composeRule.onNodeWithText(text(R.string.permission_required)).assertIsDisplayed()
        composeRule.onNodeWithText("Camera access is needed").assertIsDisplayed()
        composeRule.onNodeWithText(text(R.string.grant_permission)).performClick()

        assertTrue(granted.get())
        assertFalse(dismissed.get())
    }

    @Test
    fun cancelDismissesWithoutRequesting() {
        val granted = AtomicBoolean(false)
        val dismissed = AtomicBoolean(false)
        showSheet(
            onGrant = { granted.set(true) },
            onDismiss = { dismissed.set(true) },
        )

        composeRule.onNodeWithText(text(R.string.cancel)).performClick()

        assertFalse(granted.get())
        assertTrue(dismissed.get())
    }

    private fun showSheet(
        onGrant: () -> Unit,
        onDismiss: () -> Unit,
    ) {
        composeRule.setContent {
            MaterialTheme {
                PermissionRationaleSheet(
                    message = "Camera access is needed",
                    icon = Icons.Default.CameraAlt,
                    onGrant = onGrant,
                    onDismiss = onDismiss,
                )
            }
        }
    }

    private fun text(resourceId: Int): String =
        InstrumentationRegistry.getInstrumentation().targetContext.getString(resourceId)
}
