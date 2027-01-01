package com.bookverse.contacts.ui.screens.calls

import android.content.res.Resources
import com.bookverse.contacts.core.ui.R
import com.bookverse.contacts.domain.call.CallerContextPolicy
import com.bookverse.contacts.domain.call.CallerFact
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

fun CallerFact.text(resources: Resources): String = when (this) {
    CallerFact.VerificationFailed -> resources.getString(R.string.caller_context_verification_failed)
    CallerFact.Verified -> resources.getString(R.string.caller_context_verified)
    CallerFact.NoPreviousCalls -> resources.getString(R.string.caller_context_no_previous_calls)
    is CallerFact.RecentCalls -> resources.getQuantityString(
        R.plurals.caller_context_recent_calls,
        count,
        count,
        CallerContextPolicy.RECENT_DAYS,
    )
    is CallerFact.LastDialed -> when (daysAgo) {
        0L -> resources.getString(R.string.caller_context_dialed_today)
        1L -> resources.getString(R.string.caller_context_dialed_yesterday)
        else -> resources.getString(
            R.string.caller_context_dialed_on,
            DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)
                .withLocale(resources.configuration.locales[0])
                .format(date),
        )
    }
}
