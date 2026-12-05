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
    fun strongBiometricsNeverAcceptTheDeviceCredential() {
        listOf(29, 30, 34, 37).forEach { sdk ->
            val allowed = BiometricAuthenticatorPolicy.allowed(sdk, strongAvailable = true)
            assertEquals(BIOMETRIC_STRONG, allowed)
            assertEquals(0, allowed and DEVICE_CREDENTIAL)
            assertTrue(BiometricAuthenticatorPolicy.needsNegativeButton(allowed))
        }
    }

    @Test
    fun modernDevicesWithoutStrongBiometricsKeepAccessThroughDeviceCredential() {
        listOf(30, 34, 37).forEach { sdk ->
            val allowed = BiometricAuthenticatorPolicy.allowed(sdk, strongAvailable = false)
            assertEquals(BIOMETRIC_STRONG or DEVICE_CREDENTIAL, allowed)
            assertEquals(0, allowed and BIOMETRIC_WEAK and BIOMETRIC_STRONG.inv())
            assertFalse(BiometricAuthenticatorPolicy.needsNegativeButton(allowed))
        }
    }

    @Test
    fun android10WithoutStrongBiometricsKeepsAccessThroughDeviceCredential() {
        val allowed = BiometricAuthenticatorPolicy.allowed(29, strongAvailable = false)
        assertEquals(BIOMETRIC_WEAK or DEVICE_CREDENTIAL, allowed)
        assertFalse(BiometricAuthenticatorPolicy.needsNegativeButton(allowed))
    }

    @Test
    fun enrollmentRequiresRealBiometrics() {
        listOf(29, 30, 37).forEach { sdk ->
            assertTrue(BiometricAuthenticatorPolicy.canEnroll(sdk, strongAvailable = true, weakAvailable = true))
            assertFalse(BiometricAuthenticatorPolicy.canEnroll(sdk, strongAvailable = false, weakAvailable = false))
        }
        assertTrue(BiometricAuthenticatorPolicy.canEnroll(29, strongAvailable = false, weakAvailable = true))
        assertFalse(BiometricAuthenticatorPolicy.canEnroll(30, strongAvailable = false, weakAvailable = true))
    }
}
