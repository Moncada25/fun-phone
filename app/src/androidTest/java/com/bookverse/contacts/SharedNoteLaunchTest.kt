package com.bookverse.contacts

import android.content.Context
import android.content.Intent
import androidx.core.content.edit
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.BySelector
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import com.bookverse.contacts.core.ui.R as CoreUiR
import com.bookverse.contacts.domain.notes.PendingSharedNote
import com.bookverse.contacts.domain.notes.SharedNoteDraft
import com.bookverse.contacts.feature.notes.R as NotesR
import com.bookverse.contacts.ui.activities.AddNoteShareActivity
import com.bookverse.contacts.ui.navigation.DynamicShortcuts
import com.bookverse.contacts.ui.navigation.HomeShortcutDestination
import org.junit.After
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

class SharedNoteLaunchTest {
    private val device = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val onboarding = context.getSharedPreferences("onboarding", Context.MODE_PRIVATE)
    private val originalOnboarding = onboarding.all

    @Before
    fun completeOnboarding() {
        onboarding.edit(commit = true) { putBoolean("completed", true) }
    }

    @After
    fun restoreOnboarding() {
        PendingSharedNote.take()
        onboarding.edit(commit = true) {
            for (key in listOf("completed", "limited_mode")) {
                val original = originalOnboarding[key] as? Boolean
                if (original == null) remove(key) else putBoolean(key, original)
            }
        }
    }

    private fun sharedNoteIntent(subject: String, text: String): Intent {
        PendingSharedNote.offer(SharedNoteDraft(id = subject, subject = subject, text = text))
        return DynamicShortcuts.launchIntent(context, HomeShortcutDestination.SHARED_NOTE)
    }

    @Test
    fun coldStartShowsTheDraftSurvivesRecreationAndAsksBeforeLeaving() {
        ActivityScenario.launch<MainActivity>(sharedNoteIntent("Synthetic trip", "Synthetic body")).use { scenario ->
            awaitObject(By.textContains("Synthetic body"))
            awaitObject(By.textContains("Synthetic trip"))
            assertNull(PendingSharedNote.take())

            scenario.recreate()
            awaitObject(By.textContains("Synthetic body"))

            scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
            awaitObject(By.text(context.getString(NotesR.string.note_shared_save_title)))
            awaitObject(By.text(context.getString(CoreUiR.string.form_discard_action))).click()
            check(device.wait(Until.gone(By.textContains("Synthetic body")), UI_TIMEOUT_MS))
        }
    }

    @Test
    fun aShareWithTheAppOpenShowsTheNewDraft() {
        val open = Intent(context, MainActivity::class.java).setAction(Intent.ACTION_VIEW)
        ActivityScenario.launch<MainActivity>(open).use { scenario ->
            val tab = context.getString(CoreUiR.string.tab_contacts)
            check(device.wait({ it.hasObject(By.desc(tab)) || it.hasObject(By.text(tab)) }, UI_TIMEOUT_MS)) { "Expected $tab" }
            val share = Intent(context, AddNoteShareActivity::class.java)
                .setAction(Intent.ACTION_SEND)
                .setType("text/plain")
                .putExtra(Intent.EXTRA_TEXT, "Synthetic open app")
            scenario.onActivity { it.startActivity(share) }

            awaitObject(By.textContains("Synthetic open app"))
            scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
            awaitObject(By.text(context.getString(CoreUiR.string.form_discard_action))).click()
            check(device.wait(Until.gone(By.textContains("Synthetic open app")), UI_TIMEOUT_MS))
        }
    }

    private fun awaitObject(selector: BySelector) =
        checkNotNull(device.wait(Until.findObject(selector), UI_TIMEOUT_MS)) { "Expected visible element: $selector" }

    private companion object {
        const val UI_TIMEOUT_MS = 20_000L
    }
}
