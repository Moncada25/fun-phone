package com.bookverse.contacts.ui.screens.history

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.platform.app.InstrumentationRegistry
import com.bookverse.contacts.data.model.Contact
import com.bookverse.contacts.data.model.RecentOperation
import com.bookverse.contacts.data.model.RecentType
import com.bookverse.contacts.data.model.ScreeningNote
import com.bookverse.contacts.feature.dialer.R
import com.bookverse.contacts.ui.components.HistoryItem
import org.junit.Rule
import org.junit.Test
import com.bookverse.contacts.core.ui.R as CoreUiR

class HistoryScreeningTest {
    @get:Rule
    val rule = createComposeRule()

    private val resources = InstrumentationRegistry.getInstrumentation().targetContext.resources

    @Test
    fun aFilteredCallShowsItsReasonAndCanBeAllowedAndUndone() {
        var isAllowed by mutableStateOf(false)
        rule.setContent {
            MaterialTheme {
                Column {
                    HistoryItem(
                        operation = filteredCall(),
                        textColor = MaterialTheme.colorScheme.onSurface,
                        secondaryTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    HistoryAllowAction(isAllowed = isAllowed) { isAllowed = !isAllowed }
                }
            }
        }

        rule.onNodeWithText(resources.getString(CoreUiR.string.screening_reason_prefix)).assertIsDisplayed()
        rule.onNodeWithText(resources.getString(R.string.history_allow_number)).assertIsDisplayed()
        rule.onNodeWithTag(HISTORY_ALLOW_TAG).performClick()
        rule.onNodeWithText(resources.getString(R.string.history_stop_allowing_number)).assertIsDisplayed()
    }

    @Test
    fun aCallShowsTheSimItUsed() {
        rule.setContent {
            MaterialTheme {
                HistoryItem(
                    operation = filteredCall().copy(simLabel = "SIM 2 · Movistar"),
                    textColor = MaterialTheme.colorScheme.onSurface,
                    secondaryTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        rule.onNodeWithText("SIM 2 · Movistar").assertIsDisplayed()
    }

    private fun filteredCall() = RecentOperation(
        contact = Contact(id = "", name = "+1 555 0100", phones = emptyList()),
        date = 1_800_000_000_000L,
        type = RecentType.CALL_BLOCKED,
        target = "+1 555 0100",
        screening = ScreeningNote("prefix", recordedByApp = true),
    )
}
