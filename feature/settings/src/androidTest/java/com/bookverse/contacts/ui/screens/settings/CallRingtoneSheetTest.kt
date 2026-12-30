package com.bookverse.contacts.ui.screens.settings

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.platform.app.InstrumentationRegistry
import com.bookverse.contacts.core.ui.R
import com.bookverse.contacts.domain.call.CallRingtoneSettings
import com.bookverse.contacts.domain.call.ContactRingtone
import com.bookverse.contacts.domain.call.IncludedRingtone
import com.bookverse.contacts.domain.call.PlaylistRingtone
import com.bookverse.contacts.domain.call.RingtonePlaylist
import com.bookverse.contacts.domain.call.RingtonePlaylistPolicy
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class CallRingtoneSheetTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var settings by mutableStateOf(CallRingtoneSettings())
    private var additions = 0
    private var dismissals = 0

    @Test
    fun theListOnlyShowsWithRandomRingtones() {
        showSheet()

        composeRule.onNodeWithText(text(R.string.contact_ringtone_default)).assertIsSelected()
        composeRule.onNodeWithTag(CALL_RINGTONE_ADD_TAG).assertDoesNotExist()

        composeRule.onNodeWithTag(CALL_RINGTONE_RANDOM_TAG).performScrollTo().performClick()

        composeRule.onNodeWithTag(CALL_RINGTONE_RANDOM_TAG).assertIsSelected()
        composeRule.onNodeWithText(text(R.string.contact_ringtone_default)).assertIsNotSelected()
        composeRule.onNodeWithTag(includedRingtoneTag(IncludedRingtone.NEON)).performScrollTo().assertIsOn()
    }

    @Test
    fun anIncludedRingtoneCanLeaveTheList() {
        settings = CallRingtoneSettings(random = true)
        showSheet()

        composeRule.onNodeWithTag(includedRingtoneTag(IncludedRingtone.NEON)).performScrollTo().performClick()

        composeRule.onNodeWithTag(includedRingtoneTag(IncludedRingtone.NEON)).assertIsOff()
        composeRule.runOnIdle { assertEquals(IncludedRingtone.entries.toSet() - IncludedRingtone.NEON, settings.playlist.included) }
    }

    @Test
    fun ownRingtonesAreAddedAndRemoved() {
        val song = PlaylistRingtone.Own("7f0c", "My song")
        settings = CallRingtoneSettings(random = true, playlist = RingtonePlaylist(own = listOf(song)))
        showSheet()

        composeRule.onNodeWithTag(CALL_RINGTONE_ADD_TAG).performScrollTo().performClick()
        composeRule.onNodeWithTag(removeOwnRingtoneTag(song)).performScrollTo().performClick()

        composeRule.onNodeWithText(song.name).assertDoesNotExist()
        composeRule.runOnIdle { assertEquals(1, additions) }
    }

    @Test
    fun addingStopsAtTheLimit() {
        val own = List(RingtonePlaylistPolicy.MAX_OWN_RINGTONES) { PlaylistRingtone.Own("$it", "Song $it") }
        settings = CallRingtoneSettings(random = true, playlist = RingtonePlaylist(own = own))
        showSheet()

        composeRule.onNodeWithTag(CALL_RINGTONE_ADD_TAG).performScrollTo().assertIsNotEnabled()
    }

    @Test
    fun aGeneralRingtoneReplacesRandomAndKeepsTheSheetOpen() {
        settings = CallRingtoneSettings(random = true)
        showSheet()

        composeRule.onNodeWithText(text(R.string.contact_ringtone_silent)).performClick()

        composeRule.onNodeWithText(text(R.string.contact_ringtone_silent)).assertIsSelected()
        composeRule.onNodeWithTag(CALL_RINGTONE_RANDOM_TAG).assertIsNotSelected()
        composeRule.onNodeWithTag(CALL_RINGTONE_ADD_TAG).assertDoesNotExist()
        composeRule.runOnIdle { assertEquals(0, dismissals) }
    }

    @Test
    fun anIncludedRingtoneCanRingForEveryCall() {
        showSheet()

        composeRule.onNodeWithText(text(R.string.contact_ringtone_included)).performClick()
        composeRule.onNodeWithText(text(R.string.contact_ringtone_neon)).performScrollTo().performClick()

        composeRule.onNodeWithText(text(R.string.contact_ringtone_included)).assertIsSelected()
        composeRule.runOnIdle {
            assertEquals(IncludedRingtone.NEON, (settings.fixed as ContactRingtone.Included).ringtone)
        }
    }

    private fun showSheet() {
        composeRule.setContent {
            MaterialTheme {
                CallRingtoneSheet(
                    settings = settings,
                    adding = false,
                    problem = null,
                    onSelected = { settings = settings.copy(random = false, fixed = it) },
                    onRandomSelected = { settings = settings.copy(random = true) },
                    onIncludedChanged = { ringtone, playable ->
                        val included = settings.playlist.included
                        updatePlaylist { it.copy(included = if (playable) included + ringtone else included - ringtone) }
                    },
                    onAdd = { additions++ },
                    onRemove = { removed -> updatePlaylist { it.copy(own = it.own - removed) } },
                    onDismiss = { dismissals++ },
                )
            }
        }
    }

    private fun updatePlaylist(change: (RingtonePlaylist) -> RingtonePlaylist) {
        settings = settings.copy(playlist = change(settings.playlist))
    }

    private fun text(resource: Int): String =
        InstrumentationRegistry.getInstrumentation().targetContext.getString(resource)
}
