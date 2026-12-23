package com.bookverse.contacts.ui.navigation

import com.bookverse.contacts.data.model.ToolAction
import com.bookverse.contacts.utils.SecondaryScreen

internal val ToolAction.destination: SecondaryScreen
    get() = when (this) {
        ToolAction.NavigateToNotes -> SecondaryScreen.NOTES
        ToolAction.NavigateToExpenseManager -> SecondaryScreen.EXPENSES
        ToolAction.NavigateToVoiceRecognition -> SecondaryScreen.VOICE_RECOGNITION
        ToolAction.NavigateToPublicHolidays -> SecondaryScreen.HOLIDAYS
        ToolAction.NavigateToGames -> SecondaryScreen.GAMES
        ToolAction.NavigateToPaint -> SecondaryScreen.PAINT
        ToolAction.NavigateToPasswords -> SecondaryScreen.PASSWORD_LIST
        ToolAction.NavigateToMenstrualCalendar -> SecondaryScreen.MENSTRUAL_CALENDAR
        ToolAction.NavigateToQRScanner -> SecondaryScreen.QR_SCANNER
        ToolAction.NavigateToQRGenerator -> SecondaryScreen.QR_GENERATOR
        ToolAction.NavigateToPomodoro -> SecondaryScreen.POMODORO
    }
