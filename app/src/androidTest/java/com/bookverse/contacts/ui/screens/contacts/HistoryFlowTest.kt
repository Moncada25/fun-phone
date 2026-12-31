package com.bookverse.contacts.ui.screens.contacts

import com.bookverse.contacts.ui.viewmodel.BlockedNumbersViewModel
import com.bookverse.contacts.ui.screens.history.CallHistoryViewModel
import com.bookverse.contacts.ui.screens.history.HistoryScreen
import com.bookverse.contacts.utils.PhoneActions
import android.os.Build
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.longClick
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModelProvider
import com.bookverse.contacts.App
import com.bookverse.contacts.core.ui.R
import com.bookverse.contacts.data.model.Contact
import com.bookverse.contacts.data.model.ContactPhone
import com.bookverse.contacts.data.model.RecentType
import com.bookverse.contacts.testing.ComposeTestContent
import com.bookverse.contacts.testing.ComposeTestHostActivity
import com.bookverse.contacts.ui.viewmodel.AppSettingsViewModel
import com.bookverse.contacts.ui.viewmodel.ContactsViewModel
import com.bookverse.contacts.ui.viewmodel.NavigationViewModel
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import com.bookverse.contacts.feature.dialer.R as DialerR

class HistoryFlowTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComposeTestHostActivity>()

    @Test
    fun searchThenDeleteRemovesOnlySelectedLocalHistory() {
        assumeTrue("Synthetic history mutation runs only on an emulator", isEmulator())
        val suffix = System.currentTimeMillis().toString().takeLast(8)
        val selectedName = "FunPhoneHistory Alpha $suffix"
        val retainedName = "FunPhoneHistory Beta $suffix"
        val app = composeRule.activity.application as App
        val contactsViewModel = ViewModelProvider(
            composeRule.activity,
            app.container.contactsViewModelFactory,
        )[ContactsViewModel::class.java]
        val historyViewModel = ViewModelProvider(
            composeRule.activity,
            app.container.callHistoryViewModelFactory,
        )[CallHistoryViewModel::class.java]
        val blockedNumbersViewModel = ViewModelProvider(
            composeRule.activity,
            app.container.blockedNumbersViewModelFactory,
        )[BlockedNumbersViewModel::class.java]
        val settingsViewModel = AppSettingsViewModel()
        val navigationViewModel = NavigationViewModel(SavedStateHandle())

        addHistory(historyViewModel, selectedName, "5550101001")
        addHistory(historyViewModel, retainedName, "5550101002")
        composeRule.waitUntil(timeoutMillis = 10_000) {
            historyViewModel.localNames().contains(selectedName) &&
                historyViewModel.localNames().contains(retainedName)
        }

        try {
            composeRule.runOnUiThread {
                ComposeTestContent.show {
                    MaterialTheme {
                        HistoryScreen(
                            callHistory = contactsViewModel,
                            history = historyViewModel,
                            blocking = blockedNumbersViewModel,
                            onOpenSecondary = { navigationViewModel.openSecondary(it) },
                            phoneActions = PhoneActions,
                            onDialerPhoneNumberChange = {},
                            isLimitedMode = true,
                            listState = rememberLazyListState(),
                        )
                    }
                }
            }

            val searchMatcher = hasText(composeRule.activity.getString(DialerR.string.search_history)) or
                hasContentDescription(composeRule.activity.getString(DialerR.string.search_history))
            composeRule.waitUntil(timeoutMillis = 10_000) {
                composeRule.onAllNodes(searchMatcher).fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNode(searchMatcher).performClick()
            composeRule
                .onAllNodes(hasSetTextAction())[0]
                .performTextInput("Alpha $suffix")
            composeRule.waitUntil(timeoutMillis = 10_000) {
                composeRule.onAllNodes(hasText(retainedName)).fetchSemanticsNodes().isEmpty()
            }
            composeRule.onNodeWithText(selectedName).assertIsDisplayed()
            composeRule.onNodeWithText(retainedName).assertDoesNotExist()

            composeRule
                .onNodeWithText(selectedName)
                .performTouchInput { longClick() }
            composeRule
                .onNodeWithContentDescription(composeRule.activity.getString(R.string.delete))
                .performClick()
            composeRule
                .onNodeWithText(composeRule.activity.getString(R.string.delete))
                .performClick()

            composeRule.waitUntil(timeoutMillis = 10_000) {
                !historyViewModel.localNames().contains(selectedName)
            }
            composeRule.onNodeWithText(selectedName).assertDoesNotExist()
        } finally {
            cleanupHistory(historyViewModel, suffix)
        }
    }

    private fun addHistory(
        historyViewModel: CallHistoryViewModel,
        name: String,
        phone: String,
    ) {
        historyViewModel.addOperation(
            contact = Contact(
                id = "synthetic-$phone",
                name = name,
                phones = listOf(ContactPhone(phone, type = null)),
            ),
            type = RecentType.WHATSAPP_OPEN,
            target = phone,
        )
    }

    private fun cleanupHistory(historyViewModel: CallHistoryViewModel, suffix: String) {
        val operations = historyViewModel.uiState.value.localOperations
            .filter { it.contact.name.endsWith(suffix) }
        val ids = operations.map { it.id }
        if (operations.isNotEmpty()) {
            historyViewModel.deleteOperations(operations)
            composeRule.waitUntil(timeoutMillis = 10_000) {
                historyViewModel.uiState.value.localOperations.none { it.id in ids }
            }
        }
    }

    private fun CallHistoryViewModel.localNames(): Set<String> =
        uiState.value.localOperations.map { it.contact.name }.toSet()

    private fun isEmulator(): Boolean {
        return Build.FINGERPRINT.startsWith("generic") ||
            Build.FINGERPRINT.contains("emulator") ||
            Build.MODEL.contains("sdk_gphone")
    }
}
