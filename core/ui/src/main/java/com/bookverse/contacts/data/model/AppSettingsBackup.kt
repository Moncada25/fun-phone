package com.bookverse.contacts.data.model

import com.bookverse.contacts.settings.FONT_SCALE_MAX_PERCENT
import com.bookverse.contacts.settings.FONT_SCALE_MIN_PERCENT
import com.bookverse.contacts.settings.SurpriseEffect
import com.google.gson.Gson
import com.bookverse.contacts.domain.call.IncomingCallDisplay
import com.bookverse.contacts.ui.screens.calls.CALL_ANSWER_STYLE_DEFAULT
import com.google.gson.JsonParser

data class AppSettingsBackup(
    val accentColorName: String,
    val fontType: String,
    val animationSpeed: String,
    val vibrationDuration: Int,
    val vibrationPattern: String,
    val themeMode: String,
    val transitionType: String,
    val defaultDialerConsent: Boolean,
    val passwordManagerEnabled: Boolean,
    val sensitiveSectionsLockEnabled: Boolean,
    val defaultContactAccount: String,
    val defaultContactAccountType: String? = null,
    val favoritesColumns: Int,
    val favoritesSortOrder: String,
    val favoritesCustomOrder: List<String>,
    val accentBarStyle: String,
    val appLanguage: String,
    val expenseCurrency: String,
    val toolsOrder: ToolsOrderConfig,
    val startupScreen: String,
    val callAnswerStyle: String = CALL_ANSWER_STYLE_DEFAULT,
    val incomingGoldRing: Boolean = false,
    val incomingNameAtTop: Boolean = false,
    val dtmfTonesEnabled: String = "disabled",
    val immersiveIncomingCalls: Boolean = false,
    val incomingCallDisplay: String? = null,
    val budgetAlertsEnabled: Boolean? = null,
    val answerWithVolumeUp: Boolean = false,
    val declineWithVolumeDown: Boolean = false,
    val fontScale: Float = 1.0f,
    val listDensity: String = "NORMAL",
    val toolsViewMode: String = ToolsViewMode.LIST.name,
    val surpriseEffect: String = SurpriseEffect.DEFAULT.name,
    val favoritesCardShape: String = "SQUARE",
    val navigationLabelMode: String = "ALWAYS",
    val dockIconAnimations: Boolean = false,
    val dockTapFeedback: Boolean = true,
    val darkModeStyle: String = "AMOLED",
    val customAccentColor: String? = null,
    val dynamicColor: Boolean = false,
    val themeScheduleStart: Int? = null,
    val themeScheduleEnd: Int? = null,
    val backupVersion: Int = 4,
    val backupDate: Long = System.currentTimeMillis()
) {
    companion object {
        private const val MIN_FAVORITES_COLUMNS = 2
        private const val MAX_FAVORITES_COLUMNS = 3
        private const val MAX_VIBRATION_MILLIS = 1_000
        private val REQUIRED_KEYS = listOf(
            "accentColorName", "fontType", "animationSpeed", "vibrationDuration", "vibrationPattern",
            "themeMode", "transitionType", "defaultContactAccount", "favoritesColumns",
            "favoritesSortOrder", "favoritesCustomOrder", "accentBarStyle", "appLanguage",
            "expenseCurrency", "toolsOrder", "startupScreen",
        )

        fun clampFontScale(scale: Float): Float {
            val lowest = FONT_SCALE_MIN_PERCENT / 100f
            val highest = FONT_SCALE_MAX_PERCENT / 100f
            return if (scale.isNaN() || scale <= 0f) 1f else scale.coerceIn(lowest, highest)
        }

        private fun com.google.gson.JsonObject.text(key: String): String? =
            get(key)?.takeIf { it.isJsonPrimitive }?.asString

        private fun com.google.gson.JsonObject.flag(key: String): Boolean =
            get(key)?.takeIf { it.isJsonPrimitive }?.let { runCatching { it.asBoolean }.getOrNull() } ?: false

        fun fromJson(json: String): AppSettingsBackup? {
            return try {
                val jsonObject = JsonParser.parseString(json).asJsonObject
                if (REQUIRED_KEYS.any { key -> jsonObject.get(key)?.isJsonNull != false }) return null
                val backup = Gson().fromJson(json, AppSettingsBackup::class.java)

                val dtmfValue = if (jsonObject.has("dtmfTonesEnabled")) {
                    val element = jsonObject.get("dtmfTonesEnabled")
                    if (element.isJsonPrimitive && element.asJsonPrimitive.isBoolean) {
                        if (element.asBoolean) "enabled" else "disabled"
                    } else {
                        element.asString
                    }
                } else {
                    "disabled"
                }

                val answerWithVolumeUp = if (jsonObject.has("answerWithVolumeUp")) {
                    runCatching { jsonObject.get("answerWithVolumeUp").asBoolean }.getOrDefault(false)
                } else {
                    false
                }

                val declineWithVolumeDown = jsonObject.get("declineWithVolumeDown")
                    ?.let { runCatching { it.asBoolean }.getOrNull() }
                    ?: false

                val favoritesCardShape = jsonObject.get("favoritesCardShape")
                    ?.takeIf { it.isJsonPrimitive }
                    ?.asString
                    ?: "SQUARE"

                backup.copy(
                    dtmfTonesEnabled = dtmfValue,
                    answerWithVolumeUp = answerWithVolumeUp,
                    declineWithVolumeDown = declineWithVolumeDown,
                    favoritesCardShape = favoritesCardShape,
                    darkModeStyle = jsonObject.get("darkModeStyle")?.asString ?: "AMOLED",
                    navigationLabelMode = jsonObject.get("navigationLabelMode")
                        ?.takeIf { it.isJsonPrimitive }
                        ?.asString
                        ?: "ALWAYS",
                    callAnswerStyle = jsonObject.text("callAnswerStyle") ?: CALL_ANSWER_STYLE_DEFAULT,
                    dockTapFeedback = !jsonObject.has("dockTapFeedback") || jsonObject.flag("dockTapFeedback"),
                    incomingGoldRing = jsonObject.flag("incomingGoldRing"),
                    incomingNameAtTop = jsonObject.flag("incomingNameAtTop"),
                    listDensity = jsonObject.text("listDensity") ?: "NORMAL",
                    toolsViewMode = ToolsViewMode.fromName(jsonObject.text("toolsViewMode")).name,
                    surpriseEffect = SurpriseEffect.fromName(jsonObject.text("surpriseEffect")).name,
                    fontScale = clampFontScale(backup.fontScale),
                    favoritesColumns = backup.favoritesColumns.coerceIn(MIN_FAVORITES_COLUMNS, MAX_FAVORITES_COLUMNS),
                    vibrationDuration = backup.vibrationDuration.coerceIn(0, MAX_VIBRATION_MILLIS),
                )
            } catch (_: Exception) {
                null
            }
        }
    }

    fun resolvedIncomingCallDisplay(): IncomingCallDisplay = IncomingCallDisplay.resolve(
        storedChoice = incomingCallDisplay,
        immersive = immersiveIncomingCalls,
        volumeKeys = answerWithVolumeUp || declineWithVolumeDown,
    )

    fun toJson(): String {
        return Gson().toJson(this)
    }
}
