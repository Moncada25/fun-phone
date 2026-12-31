package com.bookverse.contacts.data.backup

import android.content.Context
import androidx.core.net.toUri
import androidx.datastore.preferences.core.booleanPreferencesKey
import com.bookverse.contacts.domain.backup.AutoBackupPolicy
import com.bookverse.contacts.domain.backup.AutoBackupResult
import com.bookverse.contacts.domain.backup.AutoBackupSettings
import com.bookverse.contacts.settings.AppDataStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.IOException
import java.time.LocalDateTime

data class AutoBackupOutcome(val result: AutoBackupResult, val previous: AutoBackupResult?)

class AutoBackupRunner(
    context: Context,
    private val manager: AppBackupManager,
    private val store: AutoBackupStore = AutoBackupStore(context),
) {
    private val appContext = context.applicationContext

    suspend fun run(requestedByUser: Boolean): AutoBackupOutcome? = withContext(Dispatchers.IO) {
        running.withLock {
            val settings = store.current()
            val now = System.currentTimeMillis()
            if (!settings.enabled) return@withLock null
            if (!requestedByUser && !AutoBackupPolicy.isDue(now, settings.lastCopyAt, settings.frequency)) {
                return@withLock null
            }
            val result = backUp(settings)
            store.recordResult(result, System.currentTimeMillis())
            AutoBackupOutcome(result = result, previous = settings.lastResult)
        }
    }

    private suspend fun backUp(settings: AutoBackupSettings): AutoBackupResult {
        val folder = settings.folderUri?.let { AutoBackupFolder(appContext, it.toUri()) }
        if (folder == null || !folder.isWritable()) return AutoBackupResult.FOLDER_UNAVAILABLE
        val passphrase = store.readPassphrase() ?: return AutoBackupResult.PASSPHRASE_UNAVAILABLE
        try {
            store.unfinishedDocument()?.let { folder.delete(it.toUri()) }
            val tag = store.installationTag()
            val includesContacts = manager.canReadContacts()
            val document = folder.create(AutoBackupPolicy.fileName(tag, LocalDateTime.now(), includesContacts))
            store.setUnfinishedDocument(document.toString())
            try {
                val summary = manager.export(
                    uri = document,
                    passphrase = passphrase,
                    includeVault = settings.includeVault && isVaultEnabled(),
                )
                if (summary.contactsSkipped == includesContacts) throw IOException("Contacts access changed")
            } catch (error: Throwable) {
                withContext(NonCancellable) {
                    folder.delete(document)
                    store.setUnfinishedDocument(null)
                }
                throw error
            }
            store.setUnfinishedDocument(null)
            runCatching {
                AutoBackupPolicy.obsolete(folder.list(), tag, settings.copiesToKeep, includesContacts)
                    .forEach(folder::delete)
            }
            return AutoBackupPolicy.resultFor(includesContacts)
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            return if (folder.isWritable()) AutoBackupResult.FAILED else AutoBackupResult.FOLDER_UNAVAILABLE
        } finally {
            passphrase.fill('\u0000')
        }
    }

    private suspend fun isVaultEnabled(): Boolean =
        AppDataStore.getDataStore(appContext).data.first()[booleanPreferencesKey("password_manager_enabled")] ?: true

    private companion object {
        val running = Mutex()
    }
}
