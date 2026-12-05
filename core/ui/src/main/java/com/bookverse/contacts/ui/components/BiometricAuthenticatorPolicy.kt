package com.bookverse.contacts.ui.components

import android.os.Build
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK
import androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL

object BiometricAuthenticatorPolicy {
    fun allowed(sdkInt: Int, strongAvailable: Boolean): Int = when {
        strongAvailable -> BIOMETRIC_STRONG
        sdkInt >= Build.VERSION_CODES.R -> BIOMETRIC_STRONG or DEVICE_CREDENTIAL
        else -> BIOMETRIC_WEAK or DEVICE_CREDENTIAL
    }

    fun canEnroll(sdkInt: Int, strongAvailable: Boolean, weakAvailable: Boolean): Boolean =
        strongAvailable || (sdkInt < Build.VERSION_CODES.R && weakAvailable)

    fun needsNegativeButton(authenticators: Int): Boolean = authenticators and DEVICE_CREDENTIAL == 0

    fun allowed(manager: BiometricManager, sdkInt: Int = Build.VERSION.SDK_INT): Int =
        allowed(sdkInt, manager.canAuthenticate(BIOMETRIC_STRONG) == BiometricManager.BIOMETRIC_SUCCESS)

    fun isAvailable(manager: BiometricManager, sdkInt: Int = Build.VERSION.SDK_INT): Boolean =
        canEnroll(
            sdkInt,
            strongAvailable = manager.canAuthenticate(BIOMETRIC_STRONG) == BiometricManager.BIOMETRIC_SUCCESS,
            weakAvailable = manager.canAuthenticate(BIOMETRIC_WEAK) == BiometricManager.BIOMETRIC_SUCCESS,
        )
}
