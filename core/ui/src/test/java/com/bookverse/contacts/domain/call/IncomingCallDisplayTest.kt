package com.bookverse.contacts.domain.call

import org.junit.Assert.assertEquals
import org.junit.Test

class IncomingCallDisplayTest {
    @Test
    fun aStoredChoiceWinsOverTheOlderSettings() {
        assertEquals(IncomingCallDisplay.POP_UP, IncomingCallDisplay.resolve("POP_UP", immersive = true, volumeKeys = true))
        assertEquals(
            IncomingCallDisplay.FULL_SCREEN,
            IncomingCallDisplay.resolve("FULL_SCREEN", immersive = false, volumeKeys = false),
        )
    }

    @Test
    fun olderSettingsThatOpenedTheFullScreenKeepIt() {
        assertEquals(IncomingCallDisplay.FULL_SCREEN, IncomingCallDisplay.resolve(null, immersive = true, volumeKeys = false))
        assertEquals(IncomingCallDisplay.FULL_SCREEN, IncomingCallDisplay.resolve(null, immersive = false, volumeKeys = true))
    }

    @Test
    fun withoutAnyChoiceItIsAPopUp() {
        assertEquals(IncomingCallDisplay.POP_UP, IncomingCallDisplay.resolve(null, immersive = false, volumeKeys = false))
        assertEquals(IncomingCallDisplay.POP_UP, IncomingCallDisplay.resolve("OTHER", immersive = false, volumeKeys = false))
    }
}
