package com.bookverse.contacts.ui.screens.settings

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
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

    private var playlist by mutableStateOf(RingtonePlaylist())
    private var additions = 0

    @Test
    fun theListOnlyShowsWithRandomRingtones() {
        showSheet()

        composeRule.onNodeWithTag(CALL_RINGTONE_DEFAULT_TAG).assertIsSelected()
        composeRule.onNodeWithTag(CALL_RINGTONE_ADD_TAG).assertDoesNotExist()

        composeRule.onNodeWithTag(CALL_RINGTONE_RANDOM_TAG).performClick()

        composeRule.onNodeWithTag(CALL_RINGTONE_RANDOM_TAG).assertIsSelected()
        composeRule.onNodeWithTag(includedRingtoneTag(IncludedRingtone.NEON)).performScrollTo().assertIsOn()
    }

    @Test
    fun anIncludedRingtoneCanLeaveTheList() {
        playlist = RingtonePlaylist(random = true)
        showSheet()

        composeRule.onNodeWithTag(includedRingtoneTag(IncludedRingtone.NEON)).performScrollTo().performClick()

        composeRule.onNodeWithTag(includedRingtoneTag(IncludedRingtone.NEON)).assertIsOff()
        composeRule.runOnIdle { assertEquals(IncludedRingtone.entries.toSet() - IncludedRingtone.NEON, playlist.included) }
    }

    @Test
    fun ownRingtonesAreAddedAndRemoved() {
        val song = PlaylistRingtone.Own("7f0c", "My song")
        playlist = RingtonePlaylist(random = true, own = listOf(song))
        showSheet()

        composeRule.onNodeWithTag(CALL_RINGTONE_ADD_TAG).performScrollTo().performClick()
        composeRule.onNodeWithTag(removeOwnRingtoneTag(song)).performScrollTo().performClick()

        composeRule.onNodeWithText(song.name).assertDoesNotExist()
        composeRule.runOnIdle { assertEquals(1, additions) }
    }

    @Test
    fun addingStopsAtTheLimit() {
        playlist = RingtonePlaylist(
            random = true,
            own = List(RingtonePlaylistPolicy.MAX_OWN_RINGTONES) { PlaylistRingtone.Own("$it", "Song $it") },
        )
        showSheet()

        composeRule.onNodeWithTag(CALL_RINGTONE_ADD_TAG).performScrollTo().assertIsNotEnabled()
    }

    private fun showSheet() {
        composeRule.setContent {
            MaterialTheme {
                CallRingtoneSheet(
                    playlist = playlist,
                    adding = false,
                    problem = null,
                    onRandomChanged = { playlist = playlist.copy(random = it) },
                    onIncludedChanged = { ringtone, playable ->
                        val included = playlist.included
                        playlist = playlist.copy(included = if (playable) included + ringtone else included - ringtone)
                    },
                    onAdd = { additions++ },
                    onRemove = { playlist = playlist.copy(own = playlist.own - it) },
                    onDismiss = {},
                )
            }
        }
    }
}
