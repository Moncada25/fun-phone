package com.bookverse.contacts.ui.components

import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK
import androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BiometricAuthenticatorPolicyTest {
    @Test
    fun modernDevicesRequireStrongBiometricsWithDeviceCredentialFallback() {
        listOf(30, 34, 37).forEach { sdk ->
            listOf(true, false).forEach { strong ->
                val allowed = BiometricAuthenticatorPolicy.allowed(sdk, strong)
                assertEquals(BIOMETRIC_STRONG or DEVICE_CREDENTIAL, allowed)
                assertEquals(0, allowed and BIOMETRIC_WEAK and BIOMETRIC_STRONG.inv())
                assertFalse(BiometricAuthenticatorPolicy.needsNegativeButton(allowed))
            }
        }
    }

    @Test
    fun android10UsesStrongBiometricsWhenAvailable() {
        val allowed = BiometricAuthenticatorPolicy.allowed(29, strongAvailable = true)
        assertEquals(BIOMETRIC_STRONG, allowed)
        assertTrue(BiometricAuthenticatorPolicy.needsNegativeButton(allowed))
    }

    @Test
    fun android10WithoutStrongBiometricsKeepsAccessThroughDeviceCredential() {
        val allowed = BiometricAuthenticatorPolicy.allowed(29, strongAvailable = false)
        assertEquals(BIOMETRIC_WEAK or DEVICE_CREDENTIAL, allowed)
        assertFalse(BiometricAuthenticatorPolicy.needsNegativeButton(allowed))
    }
}
