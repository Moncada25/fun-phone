package com.bookverse.contacts.ui.components

import android.content.Context
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import androidx.test.platform.app.InstrumentationRegistry
import com.bookverse.contacts.core.ui.R
import com.bookverse.contacts.data.model.ContactAccount
import com.bookverse.contacts.settings.AppSettingsStore
import com.bookverse.contacts.ui.viewmodel.AppSettingsViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class ContactAccountPromptTest {
    @get:Rule
    val rule = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val store = MemorySettingsStore()
    private val settings = AppSettingsViewModel(store)
    private val synced = ContactAccount(name = "ada@example.com", type = "com.google")
    private val saved = mutableListOf<ContactAccount>()
    private var cancelled = 0
    private lateinit var prompt: ContactAccountPrompt

    @Test
    fun theFirstSaveAsksAndTheAnswerIsRemembered() {
        show(listOf(ContactAccount.LOCAL_ACCOUNT, synced))
        save()
        rule.runOnIdle { assertEquals(emptyList<ContactAccount>(), saved) }

        rule.onNodeWithText(synced.displayName).performClick()
        save()

        rule.runOnIdle {
            assertEquals(listOf(synced, synced), saved)
            assertEquals(0, cancelled)
        }
        assertTrue(reloaded().contactAccountChosen.value)
        assertEquals(synced.name, reloaded().defaultContactAccount.value.name)
    }

    @Test
    fun choosingTheDeviceIsAlsoRemembered() {
        show(listOf(ContactAccount.LOCAL_ACCOUNT, synced))
        save()
        rule.onNodeWithText(context.getString(R.string.device)).performClick()

        rule.runOnIdle { assertEquals(listOf(ContactAccount.LOCAL_ACCOUNT), saved) }
        assertTrue(reloaded().contactAccountChosen.value)
    }

    @Test
    fun withoutASyncedAccountItSavesWithoutAsking() {
        show(listOf(ContactAccount.LOCAL_ACCOUNT))
        save()

        rule.runOnIdle { assertEquals(listOf(ContactAccount.LOCAL_ACCOUNT), saved) }
    }

    @Test
    fun savingAnotherSettingDoesNotCountAsAChoice() {
        rule.runOnUiThread { settings.saveSettings(context) }
        rule.waitForIdle()

        assertFalse(reloaded().contactAccountChosen.value)
    }

    private fun show(accounts: List<ContactAccount>) = rule.setContent {
        MaterialTheme {
            prompt = rememberContactAccountPrompt(accounts, settings)
            ContactAccountPromptSheet(prompt, accounts, settings)
        }
    }

    private fun save() = rule.runOnIdle { prompt.withAccount(onCancel = { cancelled++ }) { saved += it } }

    private fun reloaded() = AppSettingsViewModel(store).also { fresh ->
        rule.waitForIdle()
        runBlocking { fresh.preloadSettings(context) }
    }

    private class MemorySettingsStore : AppSettingsStore, DataStore<Preferences> {
        override val data = MutableStateFlow(emptyPreferences())
        private val mutex = Mutex()

        override fun dataStore(context: Context): DataStore<Preferences> = this

        override suspend fun updateData(transform: suspend (Preferences) -> Preferences): Preferences =
            mutex.withLock { transform(data.value).also { data.value = it } }
    }
}
