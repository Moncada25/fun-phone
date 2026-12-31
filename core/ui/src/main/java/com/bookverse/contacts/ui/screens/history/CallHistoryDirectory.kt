package com.bookverse.contacts.ui.screens.history

import android.graphics.Bitmap
import android.net.Uri
import com.bookverse.contacts.ui.feedback.UiMessage
import com.bookverse.contacts.ui.screens.dialer.DialerDirectory
import com.bookverse.contacts.ui.viewmodel.ContactSnackEvent
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharedFlow

interface CallHistoryDirectory : DialerDirectory {
    val snackbarEvents: SharedFlow<ContactSnackEvent>
    val messages: Flow<UiMessage>

    fun uriToBitmap(uri: Uri): Bitmap?
}
