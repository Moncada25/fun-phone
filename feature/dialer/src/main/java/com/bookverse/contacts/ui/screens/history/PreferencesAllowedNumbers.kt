package com.bookverse.contacts.ui.screens.history

import android.content.Context
import com.bookverse.contacts.settings.CallPreferences
import kotlinx.coroutines.flow.Flow

class PreferencesAllowedNumbers(context: Context) : AllowedNumbersSource {
    private val appContext = context.applicationContext

    override val numbers: Flow<List<String>> = CallPreferences.allowedNumbers(appContext)

    override suspend fun add(number: String): Boolean = CallPreferences.addAllowedNumber(appContext, number)

    override suspend fun remove(number: String) =
        CallPreferences.removeAllowedNumbers(appContext) { allowed -> recentNumbersMatch(allowed, number) }
}
