package com.bookverse.contacts.service

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.Person
import androidx.core.app.ServiceCompat
import androidx.core.graphics.drawable.IconCompat
import com.bookverse.contacts.core.ui.R
import com.bookverse.contacts.settings.LocaleController
import com.bookverse.contacts.diagnostics.DiagnosticEvent
import com.bookverse.contacts.diagnostics.DiagnosticLog
import com.bookverse.contacts.domain.call.CallState
import com.bookverse.contacts.domain.call.CallerFact
import com.bookverse.contacts.ui.activities.IncomingCallActivity
import com.bookverse.contacts.ui.screens.calls.text
import com.bookverse.contacts.utils.ContactUtils
import com.bookverse.contacts.utils.ContactUtils.asCircular
import com.bookverse.contacts.utils.GradientUtils
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class IncomingCallService : Service() {

    companion object {
        private const val NOTIFICATION_ID = 5002
        private const val ACTION_START_CALL = "com.bookverse.contacts.action.START_INCOMING_CALL"
        private val startGate = OngoingCallStartGate()

        private data class Alert(val callId: String, val quiet: Boolean)

        private val requestedAlert = MutableStateFlow<Alert?>(null)

        fun start(
            context: Context,
            callId: String,
            number: String,
            displayName: String? = null,
            avatarBytes: ByteArray? = null,
            quiet: Boolean = false,
        ): Boolean {
            if (callId.isBlank() || !isRinging(callId)) return false

            val startToken = startGate.onStartRequested()
            val intent = Intent(context, IncomingCallService::class.java).apply {
                action = ACTION_START_CALL
                putExtra("call_id", callId)
                putExtra("number", number)
                putExtra("start_token", startToken)
                displayName?.let { putExtra("display_name", it) }
                avatarBytes?.let { putExtra("avatar_bytes", it) }
            }
            requestedAlert.value = Alert(callId, quiet)
            try {
                context.startForegroundService(intent)
                return true
            } catch (exception: Exception) {
                forgetAlert(callId)
                startGate.onStartFailed(startToken)
                val exceptionName = exception.javaClass.name
                if (exceptionName == "android.app.ForegroundServiceStartNotAllowedException") {
                    DiagnosticLog.warning(DiagnosticEvent.CALL_SURFACE_START_BLOCKED)
                    return false
                }
                DiagnosticLog.error(DiagnosticEvent.CALL_SURFACE_START_FAILED)
                return false
            }
        }

        fun quiet(callId: String) {
            requestedAlert.update { alert -> alert?.takeIf { it.callId == callId }?.copy(quiet = true) ?: alert }
        }

        fun popUp(context: Context, callId: String): Boolean {
            if (requestedAlert.value?.callId == callId) {
                requestedAlert.update { alert -> alert?.takeIf { it.callId == callId }?.copy(quiet = false) ?: alert }
                return true
            }
            val call = DefaultCallRepository.calls.value.firstOrNull { it.id == callId } ?: return false
            return start(context, callId, call.number, call.displayName, call.avatarBytes)
        }

        private fun forgetAlert(callId: String) {
            requestedAlert.update { alert -> alert?.takeUnless { it.callId == callId } }
        }

        fun stop(context: Context) {
            if (!startGate.shouldStopImmediately()) return
            context.stopService(Intent(context, IncomingCallService::class.java))
        }

        fun cancelNotification(context: Context) {
            val nm = context.getSystemService(NotificationManager::class.java)
            nm?.cancel(NOTIFICATION_ID)
        }

        private fun isRinging(callId: String): Boolean =
            DefaultCallRepository.calls.value.any { it.id == callId && it.state == CallState.RINGING }
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val foregroundLock = Any()
    private var foregroundCallId: String? = null
    private var isDestroyed = false
    private var caller: Caller? = null
    private var postedQuiet: Boolean? = null
    private var postedDetails = CallDetails()

    private class Caller(val callId: String, val number: String, val displayName: String, val avatar: Bitmap?)

    private data class CallDetails(val simLabel: String? = null, val facts: List<CallerFact> = emptyList())

    override fun onCreate() {
        super.onCreate()
        CallNotificationChannels.ensureCreated(this)
        serviceScope.launch { requestedAlert.collect { refreshNotification() } }
        serviceScope.launch { DefaultCallRepository.calls.collect { refreshNotification() } }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val callId = intent?.getStringExtra("call_id")
        val startToken = intent?.getLongExtra("start_token", 0L) ?: 0L
        if (intent?.action != ACTION_START_CALL || callId.isNullOrBlank()) {
            stopSelf(startId)
            return START_NOT_STICKY
        }

        val number = intent.getStringExtra("number").orEmpty()
        val prefilledName = intent.getStringExtra("display_name")
        val prefilledAvatarBytes = intent.getByteArrayExtra("avatar_bytes")
        val prefilledAvatar = prefilledAvatarBytes?.let { bytes ->
            runCatching { BitmapFactory.decodeByteArray(bytes, 0, bytes.size) }.getOrNull()
        }

        val initialCaller = Caller(
            callId = callId,
            number = number,
            displayName = incomingCallDisplayName(prefilledName, null, number, unknownCaller()),
            avatar = prefilledAvatar,
        )
        if (!promoteToForeground(initialCaller)) {
            forgetAlert(callId)
            startGate.onStartFailed(startToken)
            stopSelf(startId)
            return START_NOT_STICKY
        }
        if (startGate.onForegroundStarted(startToken) || !isRinging(callId)) {
            stopSelf()
            return START_NOT_STICKY
        }

        if (prefilledAvatar == null || prefilledName == null) {
            serviceScope.launch {
                try {
                    val contact = callDependencies.contactRepository.findContactByPhoneNumber(number)
                    if (contact == null && prefilledName == null) return@launch
                    val avatarBitmap = prefilledAvatar ?: contact?.photoUri?.let {
                        ContactUtils.uriToThumbnail(it, applicationContext)
                    }
                    updateCaller(
                        Caller(
                            callId = callId,
                            number = number,
                            displayName = incomingCallDisplayName(prefilledName, contact?.name, number, unknownCaller()),
                            avatar = avatarBitmap,
                        ),
                    )
                    DiagnosticLog.debug(DiagnosticEvent.CALL_NOTIFICATION_CONTACT_LOADED)
                } catch (cancellation: CancellationException) {
                    throw cancellation
                } catch (_: Exception) {
                    DiagnosticLog.warning(DiagnosticEvent.CALL_NOTIFICATION_REFRESH_FAILED)
                }
            }
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        synchronized(foregroundLock) {
            isDestroyed = true
            foregroundCallId?.let(::forgetAlert)
            foregroundCallId = null
            runCatching { stopForeground(STOP_FOREGROUND_REMOVE) }
        }
        startGate.onDestroyed()
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun unknownCaller(): String =
        LocaleController.localizedContext(this).getString(R.string.unknown)

    private fun promoteToForeground(newCaller: Caller): Boolean = synchronized(foregroundLock) {
        if (isDestroyed) return@synchronized false
        try {
            postedQuiet = null
            post(newCaller)
            foregroundCallId = newCaller.callId
            true
        } catch (_: IllegalStateException) {
            DiagnosticLog.warning(DiagnosticEvent.CALL_SURFACE_START_BLOCKED)
            false
        } catch (_: SecurityException) {
            DiagnosticLog.error(DiagnosticEvent.CALL_NOTIFICATION_POST_FAILED)
            false
        }
    }

    private fun updateCaller(newCaller: Caller) = synchronized(foregroundLock) {
        if (canUpdate(newCaller.callId)) runCatching { post(newCaller) }
    }

    private fun refreshNotification() = synchronized(foregroundLock) {
        val current = caller ?: return@synchronized
        val changed = isQuietRequested(current.callId) != postedQuiet || callDetails(current.callId) != postedDetails
        if (canUpdate(current.callId) && changed) {
            runCatching { post(current) }
        }
    }

    private fun canUpdate(callId: String): Boolean =
        !isDestroyed && foregroundCallId == callId && isRinging(callId)

    private fun isQuietRequested(callId: String): Boolean =
        requestedAlert.value?.let { it.callId == callId && it.quiet } == true

    private fun callDetails(callId: String): CallDetails =
        DefaultCallRepository.calls.value.firstOrNull { it.id == callId }
            ?.let { CallDetails(it.simLabel, it.callerFacts) }
            ?: CallDetails()

    private fun post(newCaller: Caller) {
        val quiet = isQuietRequested(newCaller.callId)
        val details = callDetails(newCaller.callId)
        val notification = createIncomingCallNotification(
            callId = newCaller.callId,
            number = newCaller.number,
            displayName = newCaller.displayName,
            avatarBitmap = newCaller.avatar,
            details = details,
            quiet = quiet,
            alertAgain = postedQuiet == true && !quiet,
        )
        ServiceCompat.startForeground(
            this,
            NOTIFICATION_ID,
            notification,
            ServiceInfo.FOREGROUND_SERVICE_TYPE_PHONE_CALL,
        )
        caller = newCaller
        postedQuiet = quiet
        postedDetails = details
    }

    @SuppressLint("FullScreenIntentPolicy")
    private fun createIncomingCallNotification(
        callId: String,
        number: String,
        displayName: String,
        avatarBitmap: Bitmap?,
        details: CallDetails,
        quiet: Boolean,
        alertAgain: Boolean,
    ): Notification {
        val fullScreenIntent = Intent(this, IncomingCallActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    Intent.FLAG_ACTIVITY_NO_USER_ACTION
            putExtra(IncomingCallActivity.EXTRA_CALL_ID, callId)
            putExtra(IncomingCallActivity.EXTRA_PHONE_NUMBER, number)
        }
        val fullScreenPendingIntent = PendingIntent.getActivity(
            this,
            0,
            fullScreenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val answerIntent = Intent(this, CallActionReceiver::class.java).apply {
            action = CallActionReceiver.ACTION_ANSWER
            putExtra("call_id", callId)
        }
        val answerPendingIntent = PendingIntent.getBroadcast(
            this, 1, answerIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val rejectIntent = Intent(this, CallActionReceiver::class.java).apply {
            action = CallActionReceiver.ACTION_REJECT
            putExtra("call_id", callId)
        }
        val rejectPendingIntent = PendingIntent.getBroadcast(
            this, 2, rejectIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val isDarkTheme = resources.configuration.uiMode and
                android.content.res.Configuration.UI_MODE_NIGHT_MASK ==
                android.content.res.Configuration.UI_MODE_NIGHT_YES

        val person = Person.Builder()
            .setName(displayName)
            .apply {
                avatarBitmap?.let { setIcon(IconCompat.createWithBitmap(it.asCircular())) }
            }
            .build()

        val gradientColors = GradientUtils.getBackgroundGradientColors(isDarkTheme)

        val channelId = if (quiet) {
            CallNotificationChannels.INCOMING_QUIET_CHANNEL_ID
        } else {
            CallNotificationChannels.INCOMING_CHANNEL_ID
        }

        return NotificationCompat.Builder(this, channelId)
            .setSmallIcon(R.drawable.ic_received_call)
            .setGroup(CallNotificationManager.INCOMING_GROUP_KEY)
            .setAutoCancel(false)
            .setOngoing(true)
            .setOnlyAlertOnce(!alertAgain)
            .setCategory(Notification.CATEGORY_CALL)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setPriority(if (quiet) NotificationCompat.PRIORITY_LOW else NotificationCompat.PRIORITY_MAX)
            .setContentIntent(fullScreenPendingIntent)
            .apply { if (!quiet) setFullScreenIntent(fullScreenPendingIntent, true) }
            .setColorized(true)
            .setColor(gradientColors.first())
            .setContentTitle(displayName)
            .setContentText(incomingCallText(details, LocaleController.localizedContext(this).resources))
            .setStyle(
                NotificationCompat.CallStyle.forIncomingCall(
                    person,
                    rejectPendingIntent,
                    answerPendingIntent
                )
            )
            .build()
    }

    private fun incomingCallText(details: CallDetails, resources: Resources): String = incomingCallText(
        simLabel = details.simLabel,
        facts = details.facts.map { it.text(resources) },
        receivedLabel = resources.getString(R.string.recent_type_call_received),
    )
}

internal fun incomingCallText(simLabel: String?, facts: List<String>, receivedLabel: String): String {
    val parts = if (facts.isEmpty()) {
        listOfNotNull(receivedLabel, simLabel)
    } else {
        listOfNotNull(simLabel) + facts.map { it.removeSuffix(".") }
    }
    return parts.joinToString(" · ")
}

internal fun incomingCallDisplayName(
    prefilledName: String?,
    contactName: String?,
    number: String,
    unknownLabel: String,
): String =
    listOf(prefilledName, contactName, number).firstOrNull { !it.isNullOrBlank() } ?: unknownLabel
