package com.bookverse.contacts.data.expenses

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.bookverse.contacts.core.ui.R as CoreUiR
import com.bookverse.contacts.domain.expenses.BudgetAlert
import com.bookverse.contacts.domain.expenses.BudgetAlertPolicy
import com.bookverse.contacts.domain.expenses.BudgetAlertSink
import com.bookverse.contacts.domain.expenses.BudgetState
import com.bookverse.contacts.domain.expenses.BudgetStatus
import com.bookverse.contacts.feature.expenses.R
import com.bookverse.contacts.settings.AppDataStore
import com.bookverse.contacts.settings.LocaleController
import com.bookverse.contacts.ui.navigation.DynamicShortcuts
import com.bookverse.contacts.ui.navigation.HomeShortcutDestination
import com.bookverse.contacts.ui.viewmodel.AppSettingsViewModel
import com.bookverse.contacts.utils.PermissionUtils
import java.time.YearMonth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

class BudgetAlertNotifier(context: Context) : BudgetAlertSink {
    private val appContext = context.applicationContext

    override suspend fun deliver(
        month: YearMonth,
        before: List<BudgetStatus>,
        after: List<BudgetStatus>,
    ): List<BudgetAlert> = withContext(Dispatchers.IO) {
        val dataStore = AppDataStore.getDataStore(appContext)
        val prefs = dataStore.data.first()
        if (prefs[enabledKey] == false) return@withContext emptyList()
        val sent = prefs[sentKey].orEmpty()
        val alerts = BudgetAlertPolicy.newAlerts(month, before, after, sent)
        if (alerts.isEmpty()) return@withContext emptyList()
        dataStore.edit { it[sentKey] = BudgetAlertPolicy.remember(month, sent, alerts) }
        val redacted = prefs[sensitiveLockKey] == true && prefs[authMethodKey] != null
        notify(alerts, redacted)
        alerts
    }

    private fun notify(alerts: List<BudgetAlert>, redacted: Boolean) {
        if (!PermissionUtils.hasNotificationPermission(appContext)) return
        val strings = LocaleController.localizedContext(appContext)
        val manager = NotificationManagerCompat.from(appContext)
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID,
                strings.getString(R.string.expense_budget_alerts_title),
                NotificationManager.IMPORTANCE_DEFAULT,
            ),
        )
        val openExpenses = PendingIntent.getActivity(
            appContext,
            REQUEST_CODE,
            DynamicShortcuts.launchIntent(appContext, HomeShortcutDestination.EXPENSES),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notifications = if (redacted) {
            listOf(REDACTED_ID to strings.getString(R.string.expense_budget_alert_redacted))
        } else {
            alerts.map { alert -> alert.budgetId.hashCode() to budgetAlertMessage(strings, alert) }
        }
        notifications.forEach { (id, message) ->
            val notification = NotificationCompat.Builder(appContext, CHANNEL_ID)
                .setSmallIcon(CoreUiR.drawable.ic_notification_reminder)
                .setContentTitle(strings.getString(R.string.expense_budget_alerts_title))
                .setContentText(message)
                .setStyle(NotificationCompat.BigTextStyle().bigText(message))
                .setContentIntent(openExpenses)
                .setAutoCancel(true)
                .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
                .build()
            try {
                manager.notify(id, notification)
            } catch (_: SecurityException) {
                return
            }
        }
    }

    companion object {
        private const val CHANNEL_ID = "budget_alerts"
        private const val REQUEST_CODE = 7301
        private const val REDACTED_ID = 7302

        private val enabledKey = booleanPreferencesKey(AppSettingsViewModel.BUDGET_ALERTS_ENABLED_KEY_NAME)
        private val sentKey = stringSetPreferencesKey("budget_alerts_sent")
        private val sensitiveLockKey = booleanPreferencesKey("sensitive_sections_lock")
        private val authMethodKey = stringPreferencesKey("password_auth_method")
    }
}

fun budgetAlertMessage(context: Context, alert: BudgetAlert): String = context.getString(
    if (alert.state == BudgetState.EXCEEDED) {
        R.string.expense_budget_alert_exceeded
    } else {
        R.string.expense_budget_alert_warning
    },
    alert.categoryName,
)
