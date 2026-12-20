package com.bookverse.contacts.ui.screens.calls

import androidx.compose.runtime.Immutable

@Immutable
data class IncomingCallAppearance(
    val goldRing: Boolean = false,
    val nameAtTop: Boolean = false,
)
