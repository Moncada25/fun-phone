package com.bookverse.contacts.ui.components

import androidx.activity.ComponentActivity
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import com.bookverse.contacts.core.ui.R
import com.bookverse.contacts.settings.Countries
import com.bookverse.contacts.settings.Country
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

class CountrySelectDialogTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun searchAndChooseCountryImmediatelyThenClearThePrefix() {
        val countries = Countries.getCountryList(rule.activity).associateBy { it.countryCode }
        val current = mutableStateOf<Country?>(countries.getValue("US"))
        val open = mutableStateOf(true)
        val target = countries.getValue("CO")
        rule.setContent {
            if (open.value) {
                CountrySelectDialog({ open.value = false }, { current.value = it }, current.value)
            }
        }

        rule.onNodeWithText(countries.getValue("US").name).assertIsSelected()
        rule.onNodeWithText(rule.activity.getString(R.string.apply)).assertDoesNotExist()
        rule.onNodeWithText(rule.activity.getString(R.string.cancel)).assertDoesNotExist()
        rule.onNode(hasSetTextAction()).performTextReplacement("zzzzzzz")
        rule.onNodeWithText(rule.activity.getString(R.string.no_results)).assertExists()
        rule.onNode(hasSetTextAction()).performTextReplacement("+57")
        rule.onNodeWithText(target.name).performClick()
        rule.onNode(hasSetTextAction()).assertDoesNotExist()
        rule.runOnIdle {
            assertEquals(target.countryCode, current.value?.countryCode)
            open.value = true
        }
        rule.onNodeWithText(target.name).assertIsSelected()
        rule.onNodeWithText(rule.activity.getString(R.string.no_country_code)).performClick()
        rule.onNode(hasSetTextAction()).assertDoesNotExist()
        rule.runOnIdle { assertNull(current.value) }
    }
}
