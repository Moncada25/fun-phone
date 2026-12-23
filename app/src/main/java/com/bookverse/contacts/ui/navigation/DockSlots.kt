package com.bookverse.contacts.ui.navigation

internal fun dockToolSlot(tabCount: Int): Int = (tabCount + 1) / 2

internal fun dockSlotPosition(progress: Float, toolSlot: Int?): Float =
    if (toolSlot == null) progress else progress + (progress - (toolSlot - 1)).coerceIn(0f, 1f)
