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
import java.time.LocalDateTime

class AutoBackupRunner(
    context: Context,
    private val manager: AppBackupManager,
    private val store: AutoBackupStore = AutoBackupStore(context),
) {
    private val appContext = context.applicationContext

    suspend fun run(requestedByUser: Boolean): AutoBackupResult? = withContext(Dispatchers.IO) {
        running.withLock {
            val settings = store.current()
            val now = System.currentTimeMillis()
            if (!settings.enabled) return@withLock null
            if (!requestedByUser && !AutoBackupPolicy.isDue(now, settings.lastSuccessAt, settings.frequency)) {
                return@withLock null
            }
            backUp(settings).also { store.recordResult(it, System.currentTimeMillis()) }
        }
    }

    private suspend fun backUp(settings: AutoBackupSettings): AutoBackupResult {
        val folder = settings.folderUri?.let { AutoBackupFolder(appContext, it.toUri()) }
        if (folder == null || !folder.isWritable()) return AutoBackupResult.FOLDER_UNAVAILABLE
        val passphrase = store.readPassphrase() ?: return AutoBackupResult.PASSPHRASE_UNAVAILABLE
        try {
            store.unfinishedDocument()?.let { folder.delete(it.toUri()) }
            val tag = store.installationTag()
            val document = folder.create(AutoBackupPolicy.fileName(tag, LocalDateTime.now()))
            store.setUnfinishedDocument(document.toString())
            try {
                manager.export(document, passphrase, includeVault = settings.includeVault && isVaultEnabled())
            } catch (error: Throwable) {
                withContext(NonCancellable) {
                    folder.delete(document)
                    store.setUnfinishedDocument(null)
                }
                throw error
            }
            store.setUnfinishedDocument(null)
            runCatching {
                AutoBackupPolicy.obsolete(folder.list(), tag, settings.copiesToKeep).forEach(folder::delete)
            }
            return AutoBackupResult.SUCCESS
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
