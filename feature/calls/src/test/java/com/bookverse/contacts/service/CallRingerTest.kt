package com.bookverse.contacts.service

import android.media.AudioManager
import com.bookverse.contacts.domain.call.ContactRingtone
import com.bookverse.contacts.domain.call.IncludedRingtone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CallRingerTest {
    @Test
    fun ringsAndVibrates_whenRingerIsNormalWithVolume() {
        assertEquals(
            RingerOutputs(playRingtone = true, vibrate = true, playWaitingTone = false),
            resolveRingerOutputs(AudioManager.RINGER_MODE_NORMAL, ringVolume = 5, callWaiting = false),
        )
    }

    @Test
    fun onlyVibrates_whenRingVolumeIsZero() {
        assertEquals(
            RingerOutputs(playRingtone = false, vibrate = true, playWaitingTone = false),
            resolveRingerOutputs(AudioManager.RINGER_MODE_NORMAL, ringVolume = 0, callWaiting = false),
        )
    }

    @Test
    fun onlyVibrates_whenRingerIsVibrate() {
        assertEquals(
            RingerOutputs(playRingtone = false, vibrate = true, playWaitingTone = false),
            resolveRingerOutputs(AudioManager.RINGER_MODE_VIBRATE, ringVolume = 5, callWaiting = false),
        )
    }

    @Test
    fun staysQuiet_whenRingerIsSilent() {
        assertEquals(
            RingerOutputs(playRingtone = false, vibrate = false, playWaitingTone = false),
            resolveRingerOutputs(AudioManager.RINGER_MODE_SILENT, ringVolume = 5, callWaiting = false),
        )
    }

    @Test
    fun usesThePhoneRingerMode_whenDoNotDisturbLetsTheCallThrough() {
        assertEquals(
            AudioManager.RINGER_MODE_NORMAL,
            resolveRingerMode(
                reportedMode = AudioManager.RINGER_MODE_SILENT,
                phoneMode = AudioManager.RINGER_MODE_NORMAL,
                allowedInDoNotDisturb = true,
            ),
        )
        assertEquals(
            AudioManager.RINGER_MODE_VIBRATE,
            resolveRingerMode(
                reportedMode = AudioManager.RINGER_MODE_SILENT,
                phoneMode = AudioManager.RINGER_MODE_VIBRATE,
                allowedInDoNotDisturb = true,
            ),
        )
    }

    @Test
    fun keepsTheReportedRingerMode_whenDoNotDisturbDoesNotLetTheCallThrough() {
        assertEquals(
            AudioManager.RINGER_MODE_SILENT,
            resolveRingerMode(
                reportedMode = AudioManager.RINGER_MODE_SILENT,
                phoneMode = AudioManager.RINGER_MODE_NORMAL,
                allowedInDoNotDisturb = false,
            ),
        )
    }

    @Test
    fun playsWaitingToneOnly_duringAnotherCall() {
        assertEquals(
            RingerOutputs(playRingtone = false, vibrate = false, playWaitingTone = true),
            resolveRingerOutputs(AudioManager.RINGER_MODE_NORMAL, ringVolume = 5, callWaiting = true),
        )
    }

    @Test
    fun staysQuiet_whenTheScreeningServiceSilencedTheCall() {
        val outputs = resolveRingerOutputs(
            ringerMode = AudioManager.RINGER_MODE_NORMAL,
            ringVolume = 5,
            callWaiting = true,
            silenced = true,
        )

        assertEquals(RingerOutputs(playRingtone = false, vibrate = false, playWaitingTone = false), outputs)
    }

    @Test
    fun onlyVibrates_whenTheContactRingtoneIsSilent() {
        val outputs = resolveRingerOutputs(
            ringerMode = AudioManager.RINGER_MODE_NORMAL,
            ringVolume = 5,
            callWaiting = false,
            chosenRingtone = ContactRingtone.Silent,
        )

        assertEquals(RingerOutputs(playRingtone = false, vibrate = true, playWaitingTone = false), outputs)
    }

    @Test
    fun playsTheContactRingtone_whenItHasOne() {
        val playing = firstPlayingRingtone(
            chosenRingtone = ContactRingtone.Custom("content://synthetic/ringtone"),
            playIncludedRingtone = { null },
            playCustomRingtone = { uri -> uri },
            playDefaultRingtone = { "default" },
        )

        assertEquals("content://synthetic/ringtone", playing)
    }

    @Test
    fun playsAnIncludedRingtone_whenTheContactHasOne() {
        val playing = firstPlayingRingtone(
            chosenRingtone = ContactRingtone.Included(IncludedRingtone.NEON, "com.bookverse.contacts"),
            playIncludedRingtone = { ringtone -> ringtone.name },
            playCustomRingtone = { uri -> uri },
            playDefaultRingtone = { "default" },
        )

        assertEquals("NEON", playing)
    }

    @Test
    fun fallsBackToTheDefaultRingtone_whenTheContactOneCannotPlay() {
        val playing = firstPlayingRingtone(
            chosenRingtone = ContactRingtone.Custom("content://synthetic/deleted"),
            playIncludedRingtone = { null },
            playCustomRingtone = { null },
            playDefaultRingtone = { "default" },
        )

        assertEquals("default", playing)
    }

    @Test
    fun playsTheDefaultRingtone_whenTheContactHasNone() {
        val attempted = mutableListOf<String>()
        val playing = firstPlayingRingtone(
            chosenRingtone = ContactRingtone.Default,
            playIncludedRingtone = { null },
            playCustomRingtone = { uri -> uri.also(attempted::add) },
            playDefaultRingtone = { "default" },
        )

        assertEquals("default", playing)
        assertTrue(attempted.isEmpty())
    }

    @Test
    fun playsTheRandomRingtone_whenTheContactHasNone() {
        assertEquals("random", firstPlayingWithRandom(ContactRingtone.Default) { "random" })
    }

    @Test
    fun keepsTheContactRingtone_whenRandomRingtonesAreOn() {
        val custom = ContactRingtone.Custom("content://synthetic/ringtone")
        val included = ContactRingtone.Included(IncludedRingtone.NEON, "com.bookverse.contacts")

        assertEquals("content://synthetic/ringtone", firstPlayingWithRandom(custom) { "random" })
        assertEquals("NEON", firstPlayingWithRandom(included) { "random" })
    }

    @Test
    fun fallsBackToTheDefaultRingtone_whenTheRandomOneCannotPlay() {
        assertEquals("default", firstPlayingWithRandom(ContactRingtone.Default) { null })
    }

    private fun firstPlayingWithRandom(chosenRingtone: ContactRingtone, playRandom: () -> String?): String? =
        firstPlayingRingtone(
            chosenRingtone = chosenRingtone,
            playIncludedRingtone = { ringtone -> ringtone.name },
            playCustomRingtone = { uri -> uri },
            playDefaultRingtone = { "default" },
            playRandomRingtone = playRandom,
        )

    @Test
    fun reportsNothingPlaying_whenNoRingtoneCanPlay() {
        assertNull(
            firstPlayingRingtone<String>(
                chosenRingtone = ContactRingtone.Default,
                playIncludedRingtone = { null },
                playCustomRingtone = { null },
                playDefaultRingtone = { null },
            ),
        )
    }

    @Test
    fun startsSoundOnce_forConcurrentRingingCalls() {
        val tracker = RingingCallTracker()

        assertTrue(tracker.onRinging("a"))
        assertFalse(tracker.onRinging("a"))
        assertFalse(tracker.onRinging("b"))
    }

    @Test
    fun stopsSound_onlyWhenLastRingingCallEnds() {
        val tracker = RingingCallTracker()
        tracker.onRinging("a")
        tracker.onRinging("b")

        assertFalse(tracker.onStopped("a"))
        assertTrue(tracker.isRinging)
        assertTrue(tracker.onStopped("b"))
        assertFalse(tracker.isRinging)
    }

    @Test
    fun ignoresStop_forUnknownCall() {
        val tracker = RingingCallTracker()

        assertFalse(tracker.onStopped("missing"))
    }

    @Test
    fun silencesOnce_whileCallKeepsRinging() {
        val tracker = RingingCallTracker()
        tracker.onRinging("a")

        assertTrue(tracker.silence())
        assertFalse(tracker.silence())
        assertTrue(tracker.isRinging)
    }

    @Test
    fun silenceIsNoOp_whenNothingRings() {
        assertFalse(RingingCallTracker().silence())
    }

    @Test
    fun newRingingPeriod_resetsSilence() {
        val tracker = RingingCallTracker()
        tracker.onRinging("a")
        tracker.silence()
        tracker.onStopped("a")

        assertTrue(tracker.onRinging("b"))
        assertTrue(tracker.silence())
    }

    @Test
    fun clear_reportsWhetherAnythingWasRinging() {
        val tracker = RingingCallTracker()

        assertFalse(tracker.clear())
        tracker.onRinging("a")
        assertTrue(tracker.clear())
        assertFalse(tracker.isRinging)
    }

    @Test
    fun flipListensOnlyWhileTheOptionIsOnAndThePhoneIsAudibleOrVibrating() {
        val ringing = RingerOutputs(playRingtone = true, vibrate = true, playWaitingTone = false)
        val vibrating = ringing.copy(playRingtone = false)
        val silent = RingerOutputs(playRingtone = false, vibrate = false, playWaitingTone = false)

        assertTrue(listensForFlip(ringing, flipToSilence = true))
        assertTrue(listensForFlip(vibrating, flipToSilence = true))
        assertFalse(listensForFlip(ringing, flipToSilence = false))
        assertFalse(listensForFlip(silent, flipToSilence = true))
        assertFalse(listensForFlip(silent.copy(playWaitingTone = true), flipToSilence = true))
    }
}
