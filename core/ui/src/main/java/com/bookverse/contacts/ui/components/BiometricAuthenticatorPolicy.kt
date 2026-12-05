package com.bookverse.contacts.ui.components

import android.os.Build
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK
import androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL

/** Strong biometrics with the device credential as fallback, so no enrolled user loses access. */
object BiometricAuthenticatorPolicy {
    fun allowed(sdkInt: Int, strongAvailable: Boolean): Int = when {
        sdkInt >= Build.VERSION_CODES.R -> BIOMETRIC_STRONG or DEVICE_CREDENTIAL
        strongAvailable -> BIOMETRIC_STRONG
        else -> BIOMETRIC_WEAK or DEVICE_CREDENTIAL
    }

    fun needsNegativeButton(authenticators: Int): Boolean = authenticators and DEVICE_CREDENTIAL == 0

    fun allowed(manager: BiometricManager, sdkInt: Int = Build.VERSION.SDK_INT): Int =
        allowed(sdkInt, manager.canAuthenticate(BIOMETRIC_STRONG) == BiometricManager.BIOMETRIC_SUCCESS)

    fun isAvailable(manager: BiometricManager, sdkInt: Int = Build.VERSION.SDK_INT): Boolean =
        manager.canAuthenticate(allowed(manager, sdkInt)) == BiometricManager.BIOMETRIC_SUCCESS
}
