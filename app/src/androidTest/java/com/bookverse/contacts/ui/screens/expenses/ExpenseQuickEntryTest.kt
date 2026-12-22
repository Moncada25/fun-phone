package com.bookverse.contacts.ui.screens.expenses

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.platform.InterceptPlatformTextInput
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.platform.app.InstrumentationRegistry
import com.bookverse.contacts.core.ui.R
import com.bookverse.contacts.data.expenses.ExpenseCategory
import com.bookverse.contacts.data.expenses.ExpenseType
import com.bookverse.contacts.domain.expenses.ExpenseCurrency
import com.bookverse.contacts.ui.components.rememberAppSnackbarState
import com.bookverse.contacts.ui.viewmodel.AppSettingsViewModel
import java.time.LocalDate
import kotlinx.coroutines.awaitCancellation
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class ExpenseQuickEntryTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val food = ExpenseCategory(id = 1, name = "Food", colorHex = "#FF7043", type = ExpenseType.EXPENSE)

    private class Saved(val amount: Double, val date: LocalDate, val note: String?)

    private fun launchForm(onSaved: (Saved) -> Unit) {
        val appSettingsViewModel = AppSettingsViewModel()
        composeRule.setContent {
            WithoutKeyboard {
                AddTransactionScreen(
                    transaction = null,
                    categories = listOf(food),
                    currency = ExpenseCurrency("USD", "$", "US Dollar", 2),
                    onSave = { _, amount, _, date, note, _ -> onSaved(Saved(amount, date, note)) },
                    onDelete = null,
                    onCancel = {},
                    appSettingsViewModel = appSettingsViewModel,
                    snackbar = rememberAppSnackbarState(),
                )
            }
        }
    }

    @OptIn(ExperimentalComposeUiApi::class)
    @Composable
    private fun WithoutKeyboard(content: @Composable () -> Unit) {
        InterceptPlatformTextInput(interceptor = { _, _ -> awaitCancellation() }) {
            MaterialTheme(content = content)
        }
    }

    @Test
    fun quickCaptureFillsTheFormAndSaves() {
        var saved by mutableStateOf<Saved?>(null)
        launchForm { saved = it }

        composeRule.onNodeWithTag(QUICK_CAPTURE_FIELD_TAG).performTextInput("lunch 25 yesterday")
        composeRule.onNodeWithTag(QUICK_CAPTURE_APPLY_TAG).performClick()
        composeRule.onNodeWithText(text(R.string.save)).performClick()

        composeRule.runOnIdle {
            assertEquals(25.0, saved!!.amount, 0.0)
            assertEquals(LocalDate.now().minusDays(1), saved!!.date)
            assertEquals("Lunch", saved!!.note)
        }
    }

    @Test
    fun theAmountCalculatorAddsTwoAmounts() {
        var saved by mutableStateOf<Saved?>(null)
        launchForm { saved = it }

        composeRule.onNodeWithTag(AMOUNT_FIELD_TAG).performClick()
        listOf("1", "2", "+", "3").forEach { key -> composeRule.onNodeWithText(key).performClick() }
        composeRule.onNodeWithTag(AMOUNT_CALCULATOR_DISPLAY_TAG).assertIsDisplayed()
        composeRule.onNodeWithText(text(R.string.apply)).performClick()
        composeRule.onNodeWithText(text(R.string.save)).performClick()

        composeRule.runOnIdle { assertEquals(15.0, saved!!.amount, 0.0) }
    }

    private fun text(resourceId: Int): String =
        InstrumentationRegistry.getInstrumentation().targetContext.getString(resourceId)
}
