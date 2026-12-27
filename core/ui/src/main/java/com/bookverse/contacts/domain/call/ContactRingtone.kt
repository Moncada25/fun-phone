package com.bookverse.contacts.domain.call

sealed interface ContactRingtone {
    data object Default : ContactRingtone

    data object Silent : ContactRingtone

    data class Custom(val uri: String) : ContactRingtone

    fun toStoredValue(): String? = when (this) {
        Default -> null
        Silent -> ""
        is Custom -> uri
    }

    companion object {
        private const val UNSET_PROVIDER_VALUE = "null"
        private const val SYSTEM_DEFAULT_URI = "content://settings/system/ringtone"

        fun fromStoredValue(value: String?): ContactRingtone = when {
            value == null || value == UNSET_PROVIDER_VALUE -> Default
            value.isBlank() -> Silent
            value.substringBefore('?') == SYSTEM_DEFAULT_URI -> Default
            else -> Custom(value)
        }

        fun fromPickerResult(uri: String?): ContactRingtone = if (uri == null) Silent else fromStoredValue(uri)
    }
}
