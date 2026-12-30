package com.bookverse.contacts.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.platform.app.InstrumentationRegistry
import com.bookverse.contacts.domain.call.ContactRingtone
import com.bookverse.contacts.domain.call.IncludedRingtone
import com.bookverse.contacts.feature.contacts.R
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import com.bookverse.contacts.core.ui.R as CoreUiR

class ContactRingtoneSheetTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val chosen = mutableListOf<ContactRingtone>()
    private var dismissals = 0

    @Test
    fun marksTheCurrentChoice() {
        showSheet(ContactRingtone.Silent)

        composeRule.onNodeWithText(text(R.string.contact_ringtone_silent)).assertIsSelected()
        composeRule.onNodeWithText(text(CoreUiR.string.contact_ringtone_default)).assertIsNotSelected()
        composeRule.onNodeWithText(text(R.string.contact_ringtone_choose)).assertIsNotSelected()
    }

    @Test
    fun choosingSilentAppliesItAndCloses() {
        showSheet(ContactRingtone.Default)

        composeRule.onNodeWithText(text(R.string.contact_ringtone_silent)).performClick()

        composeRule.runOnIdle {
            assertEquals(listOf<ContactRingtone>(ContactRingtone.Silent), chosen)
            assertEquals(1, dismissals)
        }
    }

    @Test
    fun choosingTheDefaultReplacesASoundFromThePhone() {
        showSheet(ContactRingtone.Custom("content://synthetic/ringtone"))

        composeRule.onNodeWithText(text(R.string.contact_ringtone_choose)).assertIsSelected()
        composeRule.onNodeWithText(text(CoreUiR.string.contact_ringtone_default)).performClick()

        composeRule.runOnIdle {
            assertEquals(listOf<ContactRingtone>(ContactRingtone.Default), chosen)
        }
    }

    @Test
    fun choosingAnIncludedRingtoneAppliesIt() {
        showSheet(ContactRingtone.Default)

        composeRule.onNodeWithText(text(CoreUiR.string.contact_ringtone_neon)).assertDoesNotExist()
        composeRule.onNodeWithText(text(CoreUiR.string.contact_ringtone_included)).performClick()
        composeRule.onNodeWithText(text(CoreUiR.string.contact_ringtone_neon)).performScrollTo().performClick()

        composeRule.runOnIdle {
            assertEquals(
                IncludedRingtone.NEON,
                (chosen.single() as ContactRingtone.Included).ringtone,
            )
        }
    }

    @Test
    fun backReturnsFromTheIncludedRingtonesToTheOptions() {
        showSheet(ContactRingtone.Default)

        composeRule.onNodeWithText(text(CoreUiR.string.contact_ringtone_included)).performClick()
        composeRule.onNodeWithContentDescription(text(CoreUiR.string.back)).performClick()

        composeRule.onNodeWithText(text(R.string.contact_ringtone_silent)).assertIsDisplayed()
        composeRule.runOnIdle { assertEquals(0, dismissals) }
    }

    private fun showSheet(selected: ContactRingtone) {
        composeRule.setContent {
            MaterialTheme {
                ContactRingtoneSheet(
                    selected = selected,
                    onSelected = chosen::add,
                    onDismiss = { dismissals++ },
                )
            }
        }
    }

    private fun text(resource: Int): String =
        InstrumentationRegistry.getInstrumentation().targetContext.getString(resource)
}
