package com.bookverse.contacts.domain.call

enum class IncludedRingtone(private val resourceName: String) {
    DAWN("ringtone_dawn"),
    FOREST("ringtone_forest"),
    CRYSTAL("ringtone_crystal"),
    NEON("ringtone_neon"),
    BREEZE("ringtone_breeze"),
    CLASSIC("ringtone_classic"),
    PULSE("ringtone_pulse"),
    FIESTA("ringtone_fiesta"),
    ;

    fun storedUri(packageName: String): String = "$URI_SCHEME$packageName$URI_FOLDER$resourceName"

    companion object {
        private const val URI_SCHEME = "android.resource://"
        private const val URI_FOLDER = "/raw/"
        private const val APP_PACKAGE = "com.bookverse.contacts"

        fun fromStoredUri(uri: String): IncludedRingtone? {
            val packageName = uri.removePrefix(URI_SCHEME).substringBefore('/')
            val isFunPhone = packageName == APP_PACKAGE || packageName.startsWith("$APP_PACKAGE.")
            return if (isFunPhone) entries.firstOrNull { it.storedUri(packageName) == uri } else null
        }
    }
}
