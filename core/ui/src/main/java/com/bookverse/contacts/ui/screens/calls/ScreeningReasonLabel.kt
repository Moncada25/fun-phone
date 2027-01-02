package com.bookverse.contacts.ui.screens.calls

import androidx.annotation.StringRes
import com.bookverse.contacts.core.ui.R
import com.bookverse.contacts.data.model.ScreeningNote
import com.bookverse.contacts.domain.call.CallScreeningVerdict

@StringRes
fun ScreeningNote.labelRes(): Int? = when (CallScreeningVerdict.fromStoredReason(reason)) {
    CallScreeningVerdict.BLOCK_LISTED -> R.string.screening_reason_blocked_list
    CallScreeningVerdict.BLOCK_HIDDEN -> R.string.screening_reason_hidden_number
    CallScreeningVerdict.BLOCK_PREFIX -> R.string.screening_reason_prefix
    CallScreeningVerdict.BLOCK_FAILED_VERIFICATION -> R.string.screening_reason_failed_verification
    CallScreeningVerdict.BLOCK_NEIGHBOR_NUMBER -> R.string.screening_reason_neighbor_number
    CallScreeningVerdict.BLOCK_NOT_IN_CONTACTS -> R.string.screening_reason_not_in_contacts
    CallScreeningVerdict.SILENCE_NOT_IN_CONTACTS -> R.string.screening_reason_silenced_not_in_contacts
    CallScreeningVerdict.ALLOW, null -> null
}
