package com.bookverse.contacts.data.model

import com.google.gson.Gson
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
    val favoritesColumns: Int,
    val favoritesSortOrder: String,
    val favoritesCustomOrder: List<String>,
    val accentBarStyle: String,
    val appLanguage: String,
    val expenseCurrency: String,
    val toolsOrder: ToolsOrderConfig,
    val startupScreen: String,
    val callAnswerStyle: String = CALL_ANSWER_STYLE_DEFAULT,
    val dtmfTonesEnabled: String = "disabled",
    val immersiveIncomingCalls: Boolean = false,
    val budgetAlertsEnabled: Boolean? = null,
    val answerWithVolumeUp: Boolean = false,
    val declineWithVolumeDown: Boolean = false,
    val fontScale: Float = 1.0f,
    val listDensity: String = "NORMAL",
    val favoritesCardShape: String = "SQUARE",
    val navigationLabelMode: String = "ALWAYS",
    val darkModeStyle: String = "AMOLED",
    val customAccentColor: String? = null,
    val dynamicColor: Boolean = false,
    val themeScheduleStart: Int? = null,
    val themeScheduleEnd: Int? = null,
    val backupVersion: Int = 4,
    val backupDate: Long = System.currentTimeMillis()
) {
    companion object {
        fun fromJson(json: String): AppSettingsBackup? {
            return try {
                val jsonObject = JsonParser.parseString(json).asJsonObject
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
                )
            } catch (_: Exception) {
                null
            }
        }
    }

    fun toJson(): String {
        return Gson().toJson(this)
    }
}
