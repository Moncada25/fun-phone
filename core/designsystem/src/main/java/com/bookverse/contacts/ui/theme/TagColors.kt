package com.bookverse.contacts.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.core.graphics.toColorInt

fun tagColorOrDefault(colorHex: String): Color = try {
    Color(colorHex.toColorInt())
} catch (_: IllegalArgumentException) {
    DefaultTagColor
}
