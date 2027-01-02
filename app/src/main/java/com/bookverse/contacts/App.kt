package com.bookverse.contacts

import com.bookverse.contacts.integration.AppCallDependencies
import com.bookverse.contacts.service.CallDependencies
import com.bookverse.contacts.service.CallDependenciesProvider
import android.app.Application
import android.os.Build
import android.os.StrictMode
import androidx.core.content.edit
import com.bookverse.contacts.data.backup.AppBackupManager
import com.bookverse.contacts.data.backup.AppBackupManagerProvider
import com.bookverse.contacts.data.backup.AutoBackupScheduler
import com.bookverse.contacts.data.launcher.LauncherIconBackgroundApplier
import com.bookverse.contacts.data.service.ReminderBootWorker
import com.bookverse.contacts.domain.passwords.SharedCredentialFiles
import com.bookverse.contacts.integration.AppContainer
import com.bookverse.contacts.integration.createAppContainer
import com.bookverse.contacts.security.autofill.VaultGate
import com.bookverse.contacts.service.DefaultCallRepository
import com.bookverse.contacts.settings.LocaleController
import com.bookverse.contacts.ui.navigation.DynamicShortcuts
import com.bookverse.contacts.utils.ShareCacheFiles
import com.bookverse.contacts.widget.WidgetSync
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class App : Application(), CallDependenciesProvider, AppBackupManagerProvider {
    lateinit var container: AppContainer
        private set

    override val callDependencies: CallDependencies by lazy { AppCallDependencies(container) }

    override val appBackupManager: AppBackupManager get() = container.appBackupManager

    private val backgroundScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        instance = this
        LocaleController().initializeAtStartup(this)
        container = createAppContainer(this)
        if (BuildConfig.DEBUG) {
            StrictMode.setThreadPolicy(
                StrictMode.ThreadPolicy.Builder()
                    .detectDiskReads()
                    .detectDiskWrites()
                    .detectNetwork()
                    .penaltyLog()
                    .build()
            )
            StrictMode.setVmPolicy(
                StrictMode.VmPolicy.Builder()
                    .detectLeakedClosableObjects()
                    .penaltyLog()
                    .build()
            )
        }
        Thread {
            cleanupAppCheckStateOnUpdate()
            SharedCredentialFiles.purgeStale(cacheDir, System.currentTimeMillis())
            ShareCacheFiles.purgeAbandonedStaging(cacheDir)
        }.start()
        ShareCacheFiles.schedulePurge(this)
        ReminderBootWorker.enqueueReschedule(this)
        backgroundScope.launch { AutoBackupScheduler.ensureScheduled(this@App) }
        container.screenedCallRecorder.pruneOldCalls()
        WidgetSync.start(this)
        LauncherIconBackgroundApplier.register(
            application = this,
            canApply = { DefaultCallRepository.activeCall.value == null },
            onApplied = {
                withContext(Dispatchers.IO) {
                    DynamicShortcuts.publish(this@App, VaultGate.isEnabled(this@App))
                }
            },
        )
    }

    private fun cleanupAppCheckStateOnUpdate() {
        val currentVersionCode = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                packageManager.getPackageInfo(packageName, 0).longVersionCode
            } else {
                @Suppress("DEPRECATION")
                packageManager.getPackageInfo(packageName, 0).versionCode.toLong()
            }
        } catch (e: Exception) {
            return
        }

        val tracker = getSharedPreferences("funphone_version_tracker", MODE_PRIVATE)
        val lastVersionCode = tracker.getLong("last_known_version_code", -1L)
        if (lastVersionCode == currentVersionCode) return
        run {
            val sharedPrefsDir = File(applicationInfo.dataDir, "shared_prefs")
            if (sharedPrefsDir.exists()) {
                sharedPrefsDir.listFiles()?.forEach { file ->
                    val shouldDelete = file.name.startsWith("com.google.firebase.appcheck.store.") ||
                        file.name == "com.google.mlkit.internal.xml" ||
                        file.name.startsWith("com.google.mlkit.") ||
                        file.name.startsWith("com.google.android.gms.internal.mlkit.")
                    if (shouldDelete) {
                        runCatching { file.delete() }
                        runCatching { File(sharedPrefsDir, "${file.name}.bak").delete() }
                    }
                }
            }
        }
        tracker.edit {
            putLong("last_known_version_code", currentVersionCode)
        }
    }

    companion object {
        lateinit var instance: App
            private set
    }
}
