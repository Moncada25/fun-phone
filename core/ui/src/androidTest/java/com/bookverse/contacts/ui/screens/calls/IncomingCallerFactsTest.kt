package com.bookverse.contacts.ui.screens.calls

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.test.platform.app.InstrumentationRegistry
import com.bookverse.contacts.core.ui.R
import com.bookverse.contacts.domain.call.CallerFact
import com.bookverse.contacts.ui.theme.ContactsAppTheme
import com.bookverse.contacts.ui.theme.ThemeMode
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate

class IncomingCallerFactsTest {
    @get:Rule
    val rule = createComposeRule()

    private val resources = InstrumentationRegistry.getInstrumentation().targetContext.resources
    private val facts = listOf(
        CallerFact.VerificationFailed,
        CallerFact.LastDialed(LocalDate.of(2027, 1, 10), daysAgo = 1),
    )

    @Test
    fun anUnknownCallerShowsTheFactsAndKeepsTheButtons() {
        rule.setContent { Layout(facts) }

        rule.onNodeWithText(resources.getString(R.string.caller_context_verification_failed), substring = true)
            .assertIsDisplayed()
        rule.onNodeWithText(resources.getString(R.string.caller_context_dialed_yesterday), substring = true)
            .assertIsDisplayed()
        rule.onNodeWithTag(INCOMING_ANSWER_TAG).assertIsDisplayed()
        rule.onNodeWithTag(INCOMING_REJECT_TAG).assertIsDisplayed()
    }

    @Test
    fun withLargeTextTheFactsCanBeReachedAndTheButtonsStay() {
        rule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = 2f)) {
                Layout(facts)
            }
        }

        rule.onNodeWithTag(INCOMING_CALLER_FACTS_TAG).performScrollTo().assertIsDisplayed()
        rule.onNodeWithTag(INCOMING_ANSWER_TAG).assertIsDisplayed()
        rule.onNodeWithTag(INCOMING_REJECT_TAG).assertIsDisplayed()
    }

    @Test
    fun withoutFactsTheScreenStaysAsBefore() {
        rule.setContent { Layout(emptyList()) }

        rule.onNodeWithTag(INCOMING_CALLER_FACTS_TAG).assertDoesNotExist()
    }

    @Test
    fun theReceivingSimIsShownAndTheButtonsStay() {
        rule.setContent { Layout(facts, simLabel = "SIM 2 · Movistar") }

        rule.onNodeWithTag(INCOMING_SIM_TAG).assertIsDisplayed().assertTextEquals("SIM 2 · Movistar")
        rule.onNodeWithTag(INCOMING_ANSWER_TAG).assertIsDisplayed()
        rule.onNodeWithTag(INCOMING_REJECT_TAG).assertIsDisplayed()
    }

    @Test
    fun withOneSimTheScreenShowsNoSim() {
        rule.setContent { Layout(facts) }

        rule.onNodeWithTag(INCOMING_SIM_TAG).assertDoesNotExist()
    }

    @Composable
    private fun Layout(facts: List<CallerFact>, simLabel: String? = null) {
        ContactsAppTheme(themeMode = ThemeMode.LIGHT) {
            IncomingCallLayout(
                displayName = "+1 555 0100",
                contactName = null,
                phoneLabel = null,
                photo = null,
                backgroundUri = null,
                callAnswerStyle = CALL_ANSWER_STYLE_BUTTONS,
                canReplyWithMessage = true,
                onReplyWithMessage = {},
                onAnswer = {},
                onReject = {},
                dragOffset = 0f,
                isDragging = false,
                onDragOffsetChange = {},
                onDraggingChange = {},
                callerFacts = facts,
                simLabel = simLabel,
            )
        }
    }
}
