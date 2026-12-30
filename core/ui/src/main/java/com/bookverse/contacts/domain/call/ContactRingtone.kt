package com.bookverse.contacts.domain.call

import androidx.compose.runtime.Immutable

@Immutable
sealed interface ContactRingtone {
    data object Default : ContactRingtone

    data object Silent : ContactRingtone

    data class Included(val ringtone: IncludedRingtone, val packageName: String) : ContactRingtone

    data class Custom(val uri: String) : ContactRingtone

    fun toStoredValue(): String? = when (this) {
        Default -> null
        Silent -> ""
        is Included -> ringtone.storedUri(packageName)
        is Custom -> uri
    }

    companion object {
        private const val UNSET_PROVIDER_VALUE = "null"
        private const val SYSTEM_DEFAULT_URI = "content://settings/system/ringtone"

        fun fromStoredValue(value: String?): ContactRingtone = when {
            value == null || value == UNSET_PROVIDER_VALUE -> Default
            value.isBlank() -> Silent
            value.substringBefore('?') == SYSTEM_DEFAULT_URI -> Default
            else -> included(value) ?: Custom(value)
        }

        private fun included(uri: String): ContactRingtone? = IncludedRingtone.fromStoredUri(uri)?.let { ringtone ->
            Included(ringtone, uri.substringAfter("://").substringBefore('/'))
        }

        fun fromPickerResult(uri: String?): ContactRingtone = if (uri == null) Silent else fromStoredValue(uri)
    }
}
