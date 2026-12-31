package com.bookverse.contacts.data.backup

import android.content.Context
import android.util.Base64
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.bookverse.contacts.domain.backup.AutoBackupFrequency
import com.bookverse.contacts.domain.backup.AutoBackupPolicy
import com.bookverse.contacts.domain.backup.AutoBackupResult
import com.bookverse.contacts.domain.backup.AutoBackupSettings
import com.bookverse.contacts.security.CryptoManager
import com.bookverse.contacts.settings.AppDataStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.nio.ByteBuffer
import java.nio.CharBuffer
import java.util.UUID

class AutoBackupStore(context: Context) {
    private val appContext = context.applicationContext
    private val dataStore get() = AppDataStore.getDataStore(appContext)

    val settings: Flow<AutoBackupSettings> = dataStore.data.map(::settingsFrom).distinctUntilChanged()

    suspend fun current(): AutoBackupSettings = settings.first()

    suspend fun enable(folderUri: String, passphrase: CharArray) {
        val encrypted = encrypt(passphrase)
        dataStore.edit { applyEnable(it, folderUri, encrypted) }
    }

    suspend fun changeFolder(folderUri: String) {
        dataStore.edit { applyFolder(it, folderUri) }
    }

    suspend fun changePassphrase(passphrase: CharArray) {
        val encrypted = encrypt(passphrase)
        dataStore.edit { applyPassphrase(it, encrypted) }
    }

    suspend fun disable() {
        dataStore.edit(::applyDisable)
    }

    suspend fun setFrequency(frequency: AutoBackupFrequency) {
        dataStore.edit { it[frequencyKey] = frequency.name }
    }

    suspend fun setCopiesToKeep(copies: Int) {
        dataStore.edit { it[copiesKey] = AutoBackupPolicy.copiesOrDefault(copies) }
    }

    suspend fun setIncludeVault(include: Boolean) {
        dataStore.edit { it[includeVaultKey] = include }
    }

    suspend fun recordResult(result: AutoBackupResult, at: Long) {
        dataStore.edit { applyResult(it, result, at) }
    }

    suspend fun installationTag(): String {
        dataStore.data.first()[tagKey]?.let { return it }
        return dataStore.edit { preferences ->
            if (preferences[tagKey] == null) preferences[tagKey] = UUID.randomUUID().toString().take(TAG_LENGTH)
        }[tagKey].orEmpty()
    }

    suspend fun unfinishedDocument(): String? = dataStore.data.first()[unfinishedKey]

    suspend fun setUnfinishedDocument(uri: String?) {
        dataStore.edit { if (uri == null) it.remove(unfinishedKey) else it[unfinishedKey] = uri }
    }

    private suspend fun encrypt(passphrase: CharArray): String = withContext(Dispatchers.IO) {
        val buffer = Charsets.UTF_8.encode(CharBuffer.wrap(passphrase))
        val bytes = ByteArray(buffer.remaining()).also(buffer::get)
        buffer.array().fill(0)
        try {
            Base64.encodeToString(checkNotNull(CryptoManager.encrypt(appContext, bytes)), Base64.NO_WRAP)
        } finally {
            bytes.fill(0)
        }
    }

    suspend fun readPassphrase(): CharArray? = withContext(Dispatchers.IO) {
        val stored = dataStore.data.first()[passphraseKey] ?: return@withContext null
        val bytes = try {
            CryptoManager.decrypt(appContext, Base64.decode(stored, Base64.NO_WRAP))
        } catch (_: Exception) {
            null
        } ?: return@withContext null
        val buffer = Charsets.UTF_8.decode(ByteBuffer.wrap(bytes))
        bytes.fill(0)
        CharArray(buffer.remaining()).also { passphrase ->
            buffer.get(passphrase)
            buffer.array().fill('\u0000')
        }
    }

    internal companion object {
        private const val TAG_LENGTH = 4
        private val enabledKey = booleanPreferencesKey("auto_backup_enabled")
        private val frequencyKey = stringPreferencesKey("auto_backup_frequency")
        private val copiesKey = intPreferencesKey("auto_backup_copies")
        private val folderKey = stringPreferencesKey("auto_backup_folder")
        private val includeVaultKey = booleanPreferencesKey("auto_backup_include_vault")
        private val passphraseKey = stringPreferencesKey("auto_backup_passphrase")
        private val lastRunKey = longPreferencesKey("auto_backup_last_run")
        private val lastResultKey = stringPreferencesKey("auto_backup_last_result")
        private val lastSuccessKey = longPreferencesKey("auto_backup_last_success")
        private val tagKey = stringPreferencesKey("auto_backup_tag")
        private val unfinishedKey = stringPreferencesKey("auto_backup_unfinished")

        fun settingsFrom(preferences: Preferences) = AutoBackupSettings(
            enabled = preferences[enabledKey] ?: false,
            frequency = AutoBackupFrequency.fromName(preferences[frequencyKey]),
            copiesToKeep = AutoBackupPolicy.copiesOrDefault(preferences[copiesKey]),
            folderUri = preferences[folderKey],
            includeVault = preferences[includeVaultKey] ?: false,
            hasPassphrase = preferences[passphraseKey] != null,
            lastRunAt = preferences[lastRunKey],
            lastResult = AutoBackupResult.fromName(preferences[lastResultKey]),
            lastSuccessAt = preferences[lastSuccessKey],
        )

        fun applyEnable(preferences: MutablePreferences, folderUri: String, encryptedPassphrase: String) {
            applyFolder(preferences, folderUri)
            preferences[enabledKey] = true
            preferences[passphraseKey] = encryptedPassphrase
        }

        fun applyPassphrase(preferences: MutablePreferences, encryptedPassphrase: String) {
            if (preferences[enabledKey] == true) preferences[passphraseKey] = encryptedPassphrase
        }

        fun applyFolder(preferences: MutablePreferences, folderUri: String) {
            if (preferences[folderKey] == folderUri) return
            preferences[folderKey] = folderUri
            preferences.remove(lastSuccessKey)
            preferences.remove(lastResultKey)
            preferences.remove(lastRunKey)
        }

        fun applyDisable(preferences: MutablePreferences) {
            preferences[enabledKey] = false
            preferences.remove(includeVaultKey)
            preferences.remove(passphraseKey)
            preferences.remove(folderKey)
            preferences.remove(lastSuccessKey)
            preferences.remove(lastResultKey)
            preferences.remove(lastRunKey)
        }

        fun applyResult(preferences: MutablePreferences, result: AutoBackupResult, at: Long) {
            if (preferences[enabledKey] != true) return
            preferences[lastRunKey] = at
            preferences[lastResultKey] = result.name
            if (result == AutoBackupResult.SUCCESS) preferences[lastSuccessKey] = at
        }
    }
}
