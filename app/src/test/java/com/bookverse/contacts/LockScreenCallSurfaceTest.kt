package com.bookverse.contacts

import com.bookverse.contacts.utils.SecondaryScreen
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LockScreenCallSurfaceTest {
    @Test
    fun leavingTheInCallScreenDuringACallHidesTheAppFromTheLockScreen() {
        val left = resolveLeftCallSurface(
            wasLeft = false,
            callActive = true,
            previousScreen = SecondaryScreen.IN_CALL,
            currentScreen = null,
        )

        assertTrue(left)
        assertFalse(shouldShowCallOverLockScreen(callActive = true, pendingCallSurface = false, leftCallSurface = left))
    }

    @Test
    fun openingTheDialerFromTheCallHidesTheAppFromTheLockScreen() {
        assertTrue(
            resolveLeftCallSurface(
                wasLeft = false,
                callActive = true,
                previousScreen = SecondaryScreen.IN_CALL,
                currentScreen = SecondaryScreen.DIALER,
            ),
        )
    }

    @Test
    fun navigatingAwayStaysHiddenUntilTheCallSurfaceReturns() {
        assertTrue(
            resolveLeftCallSurface(
                wasLeft = true,
                callActive = true,
                previousScreen = null,
                currentScreen = SecondaryScreen.DIALER,
            ),
        )
        assertFalse(
            resolveLeftCallSurface(
                wasLeft = true,
                callActive = true,
                previousScreen = SecondaryScreen.DIALER,
                currentScreen = SecondaryScreen.IN_CALL,
            ),
        )
    }

    @Test
    fun aCallThatHasNotReachedItsScreenYetStillShowsOverTheLockScreen() {
        val left = resolveLeftCallSurface(
            wasLeft = false,
            callActive = true,
            previousScreen = null,
            currentScreen = null,
        )

        assertFalse(left)
        assertTrue(shouldShowCallOverLockScreen(callActive = true, pendingCallSurface = false, leftCallSurface = left))
    }

    @Test
    fun aPendingInCallRequestShowsOverTheLockScreenEvenAfterLeaving() {
        assertTrue(shouldShowCallOverLockScreen(callActive = true, pendingCallSurface = true, leftCallSurface = true))
    }

    @Test
    fun endingTheCallResetsTheStateAndHidesTheApp() {
        val left = resolveLeftCallSurface(
            wasLeft = true,
            callActive = false,
            previousScreen = SecondaryScreen.IN_CALL,
            currentScreen = null,
        )

        assertFalse(left)
        assertFalse(shouldShowCallOverLockScreen(callActive = false, pendingCallSurface = false, leftCallSurface = left))
    }
}
