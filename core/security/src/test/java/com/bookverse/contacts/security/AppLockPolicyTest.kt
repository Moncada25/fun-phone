package com.bookverse.contacts.security

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.assertFalse
import org.junit.Test

class AppLockPolicyTest {
    private fun surface(
        enabled: Boolean? = true,
        locked: Boolean = true,
        onCallScreen: Boolean = false,
        callActive: Boolean = false,
        callGraceElapsed: Boolean = false,
    ) = AppLockPolicy.surface(enabled, locked, onCallScreen, callActive, callGraceElapsed)

    @Test
    fun locksWhenEnabledAndLocked() {
        assertEquals(AppLockSurface.LOCK, surface())
        assertEquals(AppLockSurface.NONE, surface(locked = false))
        assertEquals(AppLockSurface.NONE, surface(enabled = false))
    }

    @Test
    fun otherPromptsWaitWhileTheAppIsLockedOrTheSettingIsUnknown() {
        assertTrue(AppLockPolicy.holdsOtherPrompts(enabled = true, locked = true))
        assertTrue(AppLockPolicy.holdsOtherPrompts(enabled = null, locked = true))
        assertFalse(AppLockPolicy.holdsOtherPrompts(enabled = true, locked = false))
        assertFalse(AppLockPolicy.holdsOtherPrompts(enabled = false, locked = true))
    }

    @Test
    fun coversContentUntilTheSettingIsKnown() {
        assertEquals(AppLockSurface.COVER, surface(enabled = null))
        assertEquals(AppLockSurface.COVER, surface(enabled = null, locked = false))
    }

    @Test
    fun callScreensAreNeverCovered() {
        assertEquals(AppLockSurface.NONE, surface(onCallScreen = true))
        assertEquals(AppLockSurface.NONE, surface(enabled = null, onCallScreen = true))
        assertEquals(AppLockSurface.NONE, surface(onCallScreen = true, callActive = true, callGraceElapsed = true))
    }

    @Test
    fun activeCallGetsAGracePeriodToReachItsScreenThenLocksElsewhere() {
        assertEquals(AppLockSurface.NONE, surface(callActive = true))
        assertEquals(AppLockSurface.NONE, surface(enabled = null, callActive = true))
        assertEquals(AppLockSurface.LOCK, surface(callActive = true, callGraceElapsed = true))
        assertEquals(AppLockSurface.NONE, surface(locked = false, callActive = true, callGraceElapsed = true))
    }

    @Test
    fun returningFromAnActivityTheAppLaunchedDoesNotLock() {
        val tracker = AppLockResultTracker(graceMillis = 1_000)
        tracker.onLaunched(nowMillis = 0)
        assertEquals(false, tracker.shouldLockOnStop(nowMillis = 100))
        assertEquals(false, tracker.shouldLockOnResult(nowMillis = 900))
        assertEquals(true, tracker.shouldLockOnStop(nowMillis = 2_000))
    }

    @Test
    fun aLateResultOrAnUnrelatedStopStillLocks() {
        val tracker = AppLockResultTracker(graceMillis = 1_000)
        assertEquals(true, tracker.shouldLockOnStop(nowMillis = 0))
        tracker.onLaunched(nowMillis = 0)
        assertEquals(false, tracker.shouldLockOnStop(nowMillis = 100))
        assertEquals(true, tracker.shouldLockOnResult(nowMillis = 5_000))
        assertEquals(false, tracker.shouldLockOnResult(nowMillis = 5_100))
    }

    @Test
    fun aLaunchThatNeverReturnsAResultLocksWhenTheAppComesBackAfterTheGrace() {
        val tracker = AppLockResultTracker(graceMillis = 1_000)
        tracker.onLaunched(nowMillis = 0)
        assertFalse(tracker.shouldLockOnStop(nowMillis = 100))
        assertFalse(tracker.shouldLockOnStart(nowMillis = 900))
        assertTrue(tracker.shouldLockOnStart(nowMillis = 5_000))
        assertFalse(tracker.shouldLockOnStart(nowMillis = 5_100))
    }

    @Test
    fun aLaunchThatNeverStoppedTheAppDoesNotSwallowALaterStop() {
        val tracker = AppLockResultTracker(graceMillis = 1_000, launchWindowMillis = 500)
        tracker.onLaunched(nowMillis = 0)
        assertTrue(tracker.shouldLockOnStop(nowMillis = 60_000))
        assertFalse(tracker.shouldLockOnStart(nowMillis = 120_000))
    }

    @Test
    fun aPlainActivityStartIsNotALaunchForResult() {
        AppLockSession.unlock()
        AppLockSession.timeout = AppLockTimeout.IMMEDIATE
        AppLockSession.onOwnActivityLaunchedForResult(requestCode = -1, nowMillis = 0)
        AppLockSession.onStopped(nowMillis = 100)
        assertTrue(AppLockSession.locked.value)
    }

    @Test
    fun olderAndroidVersionsNeedASecureWindowWhileTheLockIsOnOrUnknown() {
        assertTrue(AppLockPolicy.secureWindowRequired(lockEnabled = true, platformHidesRecents = false))
        assertTrue(AppLockPolicy.secureWindowRequired(lockEnabled = null, platformHidesRecents = false))
        assertFalse(AppLockPolicy.secureWindowRequired(lockEnabled = false, platformHidesRecents = false))
        assertFalse(AppLockPolicy.secureWindowRequired(lockEnabled = true, platformHidesRecents = true))
    }

    @Test
    fun immediateTimeoutLocksAsSoonAsTheAppStops() {
        val timer = AppLockBackgroundTimer()

        assertTrue(timer.shouldLockOnStop(nowMillis = 0, timeout = AppLockTimeout.IMMEDIATE))
        assertFalse(timer.shouldLockOnStart(nowMillis = 10, timeout = AppLockTimeout.IMMEDIATE))
    }

    @Test
    fun delayedTimeoutOnlyLocksAfterTheChosenTimeInBackground() {
        val timer = AppLockBackgroundTimer()

        assertFalse(timer.shouldLockOnStop(nowMillis = 1_000, timeout = AppLockTimeout.ONE_MINUTE))
        assertFalse(timer.shouldLockOnStart(nowMillis = 60_999, timeout = AppLockTimeout.ONE_MINUTE))

        assertFalse(timer.shouldLockOnStop(nowMillis = 100_000, timeout = AppLockTimeout.ONE_MINUTE))
        assertTrue(timer.shouldLockOnStart(nowMillis = 160_000, timeout = AppLockTimeout.ONE_MINUTE))
        assertFalse(timer.shouldLockOnStart(nowMillis = 900_000, timeout = AppLockTimeout.ONE_MINUTE))
    }

    @Test
    fun shorteningTheTimeoutWhileInBackgroundAppliesOnReturn() {
        val timer = AppLockBackgroundTimer()

        assertFalse(timer.shouldLockOnStop(nowMillis = 0, timeout = AppLockTimeout.FIFTEEN_MINUTES))
        assertTrue(timer.shouldLockOnStart(nowMillis = 120_000, timeout = AppLockTimeout.ONE_MINUTE))
    }

    @Test
    fun unknownTimeoutNamesFallBackToImmediate() {
        assertEquals(AppLockTimeout.IMMEDIATE, AppLockTimeout.fromName(null))
        assertEquals(AppLockTimeout.IMMEDIATE, AppLockTimeout.fromName("SOON"))
        assertEquals(AppLockTimeout.FIVE_MINUTES, AppLockTimeout.fromName("FIVE_MINUTES"))
    }

    @Test
    fun failsOpenOnlyWhenTheDeviceHasNoSecureKeyguard() {
        assertTrue(AppLockPolicy.shouldFailOpen(canAuthenticate = false, deviceSecure = false))
        assertFalse(AppLockPolicy.shouldFailOpen(canAuthenticate = false, deviceSecure = true))
        assertFalse(AppLockPolicy.shouldFailOpen(canAuthenticate = true, deviceSecure = true))
        assertFalse(AppLockPolicy.shouldFailOpen(canAuthenticate = true, deviceSecure = false))
    }

    @Test
    fun recentsThumbnailIsOnlyAllowedOnceTheLockIsKnownToBeOff() {
        assertTrue(AppLockPolicy.recentsScreenshotEnabled(false))
        assertFalse(AppLockPolicy.recentsScreenshotEnabled(true))
        assertFalse(AppLockPolicy.recentsScreenshotEnabled(null))
    }
}
