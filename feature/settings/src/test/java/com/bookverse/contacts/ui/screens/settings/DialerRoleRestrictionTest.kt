package com.bookverse.contacts.ui.screens.settings

import org.junit.Assert.assertEquals
import org.junit.Test

class DialerRoleRestrictionTest {
    @Test
    fun denialAfterInstallingFromAFileIsRestrictedSinceAndroid15() {
        assertEquals(SetupOutcome.RESTRICTED, outcome(fromFile = true))
        assertEquals(SetupOutcome.DENIED, outcome(sdkInt = 34, fromFile = true))
    }

    @Test
    fun denialAfterInstallingWithAnotherUserAppIsRestricted() {
        assertEquals(SetupOutcome.RESTRICTED, outcome(installer = "dev.imranr.obtainium", systemInstaller = false))
    }

    @Test
    fun denialAfterInstallingFromAStoreIsTheUsersChoice() {
        assertEquals(SetupOutcome.DENIED, outcome(installer = "com.android.vending", systemInstaller = true))
        assertEquals(SetupOutcome.DENIED, outcome(installer = "com.android.vending", systemInstaller = false))
        assertEquals(SetupOutcome.DENIED, outcome(installer = "com.vendor.store", systemInstaller = true))
    }

    @Test
    fun denialWithoutAKnownInstallerIsTheUsersChoice() {
        assertEquals(SetupOutcome.DENIED, outcome(installer = null, systemInstaller = false))
    }

    private fun outcome(
        sdkInt: Int = 35,
        fromFile: Boolean = false,
        installer: String? = "com.android.packageinstaller",
        systemInstaller: Boolean = true,
    ) = dialerRoleDenialOutcome(sdkInt, fromFile, installer, systemInstaller)
}
