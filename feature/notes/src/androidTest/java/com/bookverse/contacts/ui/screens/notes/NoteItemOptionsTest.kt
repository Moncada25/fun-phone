package com.bookverse.contacts.ui.screens.notes

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.bookverse.contacts.feature.notes.R
import com.bookverse.contacts.ui.components.NoteItem
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import com.bookverse.contacts.core.ui.R as CoreUiR

class NoteItemOptionsTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun reminderOptionsOpenWithViewAction() {
        checkOpenAction(isReminder = true, label = R.string.view_reminder, absentLabel = CoreUiR.string.edit)
    }

    @Test
    fun otherNotesOpenWithEditAction() {
        checkOpenAction(isReminder = false, label = CoreUiR.string.edit, absentLabel = R.string.view_reminder)
    }

    private fun checkOpenAction(isReminder: Boolean, label: Int, absentLabel: Int) {
        var opened = false
        composeRule.setContent {
            NoteItem(
                icon = Icons.Default.Notifications,
                title = "Test",
                onClick = { opened = true },
                onDeleteClick = {},
                onShareClick = null,
                onSaveClick = null,
                onLockClick = null,
                isReminder = isReminder,
            )
        }

        composeRule.onNodeWithContentDescription(composeRule.activity.getString(CoreUiR.string.more_options))
            .performClick()
        composeRule.onNodeWithText(composeRule.activity.getString(absentLabel)).assertDoesNotExist()
        composeRule.onNodeWithText(composeRule.activity.getString(label)).performClick()
        composeRule.runOnIdle { assertTrue(opened) }
    }
}
