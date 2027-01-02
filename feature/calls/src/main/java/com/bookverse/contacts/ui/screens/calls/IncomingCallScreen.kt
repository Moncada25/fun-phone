package com.bookverse.contacts.ui.screens.calls

import com.bookverse.contacts.service.callDependencies
import com.bookverse.contacts.settings.CallPreferences
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bookverse.contacts.core.ui.R
import com.bookverse.contacts.domain.call.CallContactLookup
import com.bookverse.contacts.domain.call.CallPresentationPolicy
import com.bookverse.contacts.domain.call.CallState
import com.bookverse.contacts.domain.call.ResolvedCallBackground
import com.bookverse.contacts.service.CallController
import com.bookverse.contacts.ui.viewmodel.AppSettingsViewModel
import com.bookverse.contacts.ui.viewmodel.calls.IncomingCallViewModel

@Composable
fun IncomingCallScreen(
    callId: String?,
    onAnswer: () -> Unit,
    onDismiss: () -> Unit,
    onAutoMissed: () -> Unit,
    callContactLookup: CallContactLookup,
    appSettingsViewModel: AppSettingsViewModel,
    background: ResolvedCallBackground<Uri>? = null,
) {
    val context = LocalContext.current
    val callRepository = context.callDependencies.callRepository
    val vm: IncomingCallViewModel = viewModel(
        key = "incoming-call-${callId ?: "ringing"}",
        factory = IncomingCallViewModel.provideFactory(
            callId = callId,
            callRepository = callRepository,
        ),
    )
    val call by vm.call.collectAsStateWithLifecycle()
    val presentedCall by vm.presentedCall.collectAsStateWithLifecycle()
    val number = presentedCall?.number.orEmpty()
    val callAnswerStyle by appSettingsViewModel.callAnswerStyle.collectAsStateWithLifecycle()
    val incomingCallAppearance by appSettingsViewModel.incomingCallAppearance.collectAsStateWithLifecycle()
    var userAction by remember { mutableStateOf(false) }
    var hasNavigatedToInCall by remember { mutableStateOf(false) }
    var dragOffset by remember { mutableFloatStateOf(0f) }
    var isDragging by remember { mutableStateOf(false) }

    LaunchedEffect(call?.id) {
        userAction = false
        hasNavigatedToInCall = false
        dragOffset = 0f
        isDragging = false
    }

    val callMissing = call == null
    LaunchedEffect(callMissing) {
        if (callMissing) {
            if (!userAction) onAutoMissed() else onDismiss()
        }
    }

    val callState = call?.state

    fun answerCall() {
        if (userAction) return
        userAction = true
        hasNavigatedToInCall = true
        CallController.answer(callId)
        onAnswer()
        dragOffset = 0f
    }

    fun rejectCall() {
        if (userAction) return
        userAction = true
        CallController.reject(callId)
        onDismiss()
        dragOffset = 0f
    }

    val quickRepliesFlow = remember(context) { CallPreferences.quickReplies(context) }
    val quickReplies by quickRepliesFlow.collectAsStateWithLifecycle(initialValue = null)
    var showReplySheet by remember(call?.id) { mutableStateOf(false) }
    val canReplyWithMessage = call?.canRespondViaText == true && callState == CallState.RINGING

    fun rejectWithMessage(message: String) {
        if (userAction) return
        userAction = true
        showReplySheet = false
        CallController.rejectWithMessage(call?.id ?: callId, message)
        onDismiss()
        dragOffset = 0f
    }

    LaunchedEffect(callState) {
        if (callState == CallState.ACTIVE || callState == CallState.DIALING || callState == CallState.ON_HOLD) {
            if (!hasNavigatedToInCall) {
                hasNavigatedToInCall = true
                userAction = true
                onAnswer()
            }
            dragOffset = 0f
            isDragging = false
        }
    }

    LaunchedEffect(number) {
        vm.resolveContact(number, callContactLookup)
    }
    val contact by vm.contact.collectAsStateWithLifecycle()
    val contactSettled by vm.contactSettled.collectAsStateWithLifecycle()
    val contactBitmap by vm.contactPhoto.collectAsStateWithLifecycle()
    val prefilledAvatarBytes = presentedCall?.avatarBytes
    val prefilledBitmap = remember(prefilledAvatarBytes) {
        prefilledAvatarBytes?.let { bytes ->
            runCatching { BitmapFactory.decodeByteArray(bytes, 0, bytes.size) }.getOrNull()
        }
    }
    val photoBitmap = contactBitmap ?: prefilledBitmap
    val photo = remember(photoBitmap) { photoBitmap?.asImageBitmap() }

    val unknown = stringResource(R.string.unknown)
    val contactSnapshot = contact
    val displayName = presentedCall?.displayName?.takeIf { it.isNotBlank() }
        ?: contactSnapshot?.name
        ?: number.ifBlank { unknown }
    val phoneLabel = when {
        CallPresentationPolicy.numberBelowName(displayName, number) == null -> null
        contactSnapshot != null -> CallPresentationPolicy.matchingPhone(contactSnapshot.phones, number)
            ?.let { phone -> "${stringResource(callPhoneTypeLabel(phone.type))} · ${phone.number}" }
            ?: number
        else -> number
    }

    Box(modifier = Modifier.fillMaxSize()) {
        val layout: @Composable (ResolvedCallBackground<Uri>) -> Unit = { shownBackground ->
            IncomingCallLayout(
                displayName = displayName,
                contactName = contactSnapshot?.name,
                phoneLabel = phoneLabel,
                photo = photo,
                backgroundUri = shownBackground.image,
                backgroundPreset = shownBackground.preset,
                drawBackdrop = false,
                callAnswerStyle = callAnswerStyle,
                canReplyWithMessage = canReplyWithMessage,
                onReplyWithMessage = { showReplySheet = true },
                onAnswer = ::answerCall,
                onReject = ::rejectCall,
                dragOffset = dragOffset,
                isDragging = isDragging,
                onDragOffsetChange = { dragOffset = it },
                onDraggingChange = { isDragging = it },
                appearance = incomingCallAppearance,
                simLabel = presentedCall?.simLabel,
                callerFacts = if (contactSnapshot == null) presentedCall?.callerFacts.orEmpty() else emptyList(),
            )
        }
        if (background != null) {
            layout(background)
        } else {
            CallBackdropHost(
                background = rememberLoadedCallBackground(contact?.incomingCallBackground),
                callerSettled = contactSettled,
                content = layout,
            )
        }

        if (showReplySheet && canReplyWithMessage) {
            RejectWithMessageSheet(
                replies = quickReplies,
                onSend = ::rejectWithMessage,
                onDismiss = { showReplySheet = false },
            )
        }
    }
}
