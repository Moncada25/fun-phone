package com.bookverse.contacts.ui.screens.history

import android.provider.CallLog
import com.bookverse.contacts.data.model.RecentOperation
import com.bookverse.contacts.domain.call.CallScreeningVerdict

internal data class AllowableCall(val number: String, val needsSpoofingWarning: Boolean)

internal fun allowableCall(operations: List<RecentOperation>): AllowableCall? {
    val allowable = operations.mapNotNull { operation ->
        val verdict = operation.screening
            ?.takeIf { it.recordedByApp }
            ?.let { CallScreeningVerdict.fromStoredReason(it.reason) }
        operation.target.takeIf { verdict != null && verdict.canBeAllowed }?.let { it to verdict }
    }
    val number = allowable.firstOrNull()?.first ?: return null
    return AllowableCall(
        number = number,
        needsSpoofingWarning = allowable.any { (_, verdict) ->
            verdict == CallScreeningVerdict.BLOCK_FAILED_VERIFICATION
        },
    )
}

private val CallScreeningVerdict.canBeAllowed: Boolean
    get() = when (this) {
        CallScreeningVerdict.ALLOW,
        CallScreeningVerdict.BLOCK_LISTED,
        CallScreeningVerdict.BLOCK_HIDDEN,
        -> false
        else -> true
    }

internal fun systemScreeningReason(blockReason: Int): CallScreeningVerdict? = when (blockReason) {
    CallLog.Calls.BLOCK_REASON_BLOCKED_NUMBER -> CallScreeningVerdict.BLOCK_LISTED
    CallLog.Calls.BLOCK_REASON_UNKNOWN_NUMBER,
    CallLog.Calls.BLOCK_REASON_RESTRICTED_NUMBER,
    CallLog.Calls.BLOCK_REASON_PAY_PHONE,
    -> CallScreeningVerdict.BLOCK_HIDDEN
    CallLog.Calls.BLOCK_REASON_NOT_IN_CONTACTS -> CallScreeningVerdict.BLOCK_NOT_IN_CONTACTS
    else -> null
}
