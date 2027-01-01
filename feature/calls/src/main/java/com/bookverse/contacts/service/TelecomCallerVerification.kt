package com.bookverse.contacts.service

import android.os.Build
import android.telecom.Call
import android.telecom.Connection
import com.bookverse.contacts.domain.call.CallerVerification

internal fun callerVerification(callDetails: Call.Details): CallerVerification =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        when (callDetails.callerNumberVerificationStatus) {
            Connection.VERIFICATION_STATUS_PASSED -> CallerVerification.PASSED
            Connection.VERIFICATION_STATUS_FAILED -> CallerVerification.FAILED
            else -> CallerVerification.NOT_VERIFIED
        }
    } else {
        CallerVerification.NOT_VERIFIED
    }
