package com.bookverse.contacts.settings

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsImportPolicyTest {
    @Test
    fun importNeverDisablesAnEnabledSensitiveLock() {
        assertTrue(SettingsImportPolicy.sensitiveSectionsLock(current = true, imported = false, authConfigured = true))
        assertTrue(SettingsImportPolicy.sensitiveSectionsLock(current = true, imported = true, authConfigured = true))
    }

    @Test
    fun importMayEnableTheSensitiveLockOnlyWhenAuthenticationExists() {
        assertTrue(SettingsImportPolicy.sensitiveSectionsLock(current = false, imported = true, authConfigured = true))
        assertFalse(SettingsImportPolicy.sensitiveSectionsLock(current = false, imported = true, authConfigured = false))
        assertFalse(SettingsImportPolicy.sensitiveSectionsLock(current = false, imported = false, authConfigured = true))
    }

    @Test
    fun importNeverReEnablesADisabledPasswordManager() {
        assertFalse(SettingsImportPolicy.passwordManagerEnabled(current = false, imported = true))
        assertFalse(SettingsImportPolicy.passwordManagerEnabled(current = false, imported = false))
    }

    @Test
    fun importMayDisableThePasswordManagerOrKeepItEnabled() {
        assertFalse(SettingsImportPolicy.passwordManagerEnabled(current = true, imported = false))
        assertTrue(SettingsImportPolicy.passwordManagerEnabled(current = true, imported = true))
    }
}
