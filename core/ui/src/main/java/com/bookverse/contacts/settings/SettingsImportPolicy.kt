package com.bookverse.contacts.settings

object SettingsImportPolicy {
    fun sensitiveSectionsLock(current: Boolean, imported: Boolean, authConfigured: Boolean): Boolean =
        current || (imported && authConfigured)

    fun passwordManagerEnabled(current: Boolean, imported: Boolean): Boolean = current && imported
}
