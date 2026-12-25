package com.bookverse.contacts.service

import android.Manifest
import android.app.Notification
import android.app.NotificationManager
import android.os.Build
import android.os.SystemClock
import androidx.test.platform.app.InstrumentationRegistry
import com.bookverse.contacts.domain.call.CallState
import com.bookverse.contacts.domain.call.UiCall
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

class IncomingCallAlertTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext
    private val notifications = context.getSystemService(NotificationManager::class.java)

    @Before
    fun ring() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            instrumentation.uiAutomation.grantRuntimePermission(
                context.packageName,
                Manifest.permission.POST_NOTIFICATIONS,
            )
        }
        DefaultCallRepository.upsert(CALL_ID, UiCall(id = CALL_ID, number = NUMBER, state = CallState.RINGING))
    }

    @After
    fun hangUp() {
        DefaultCallRepository.remove(CALL_ID)
        IncomingCallService.stop(context)
    }

    @Test
    fun theFullScreenNoticeIsQuietAndCanBecomeAPopUpAndBack() {
        CallNotificationManager.showIncoming(context, CALL_ID, NUMBER, "Ada Lovelace", quiet = true)
        val quiet = awaitNotice(CallNotificationChannels.INCOMING_QUIET_CHANNEL_ID)
        assertNull(quiet.fullScreenIntent)

        CallNotificationManager.popUpIncoming(context, CALL_ID)
        val popUp = awaitNotice(CallNotificationChannels.INCOMING_CHANNEL_ID)
        assertNotNull(popUp.fullScreenIntent)

        CallNotificationManager.quietIncoming(CALL_ID)
        awaitNotice(CallNotificationChannels.INCOMING_QUIET_CHANNEL_ID)
    }

    @Test
    fun theQuietChannelCannotPopUp() {
        CallNotificationChannels.ensureCreated(context)

        assertEquals(
            NotificationManager.IMPORTANCE_LOW,
            notifications.getNotificationChannel(CallNotificationChannels.INCOMING_QUIET_CHANNEL_ID).importance,
        )
    }

    private fun awaitNotice(channelId: String): Notification {
        val deadline = SystemClock.elapsedRealtime() + TIMEOUT_MILLIS
        while (SystemClock.elapsedRealtime() < deadline) {
            notifications.activeNotifications.map { it.notification }
                .firstOrNull { it.channelId == channelId }
                ?.let { return it }
            SystemClock.sleep(POLL_MILLIS)
        }
        val channels = notifications.activeNotifications.map { it.notification.channelId }
        throw AssertionError("No notification on $channelId, active channels: $channels")
    }

    private companion object {
        const val CALL_ID = "incoming-call-alert-test"
        const val NUMBER = "5550100"
        const val TIMEOUT_MILLIS = 10_000L
        const val POLL_MILLIS = 50L
    }
}
