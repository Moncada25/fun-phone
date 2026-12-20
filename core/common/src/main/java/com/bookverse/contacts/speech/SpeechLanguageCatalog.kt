package com.bookverse.contacts.speech

import java.util.Locale

data class SpeechLanguage(val code: String, val displayName: String)

object SpeechLanguageCatalog {
    val languages: List<SpeechLanguage> = listOf(
        SpeechLanguage("es-ES", "Español (España)"),
        SpeechLanguage("es-MX", "Español (México)"),
        SpeechLanguage("es-AR", "Español (Argentina)"),
        SpeechLanguage("es-CO", "Español (Colombia)"),
        SpeechLanguage("en-US", "English (US)"),
        SpeechLanguage("en-GB", "English (UK)"),
        SpeechLanguage("pt-BR", "Português (Brasil)"),
        SpeechLanguage("fr-FR", "Français"),
        SpeechLanguage("de-DE", "Deutsch"),
        SpeechLanguage("it-IT", "Italiano"),
        SpeechLanguage("zh-CN", "中文"),
        SpeechLanguage("ja-JP", "日本語"),
        SpeechLanguage("ko-KR", "한국어"),
    )

    fun codeFor(locale: Locale): String {
        val country = locale.country.uppercase(Locale.ROOT)
        return when (locale.language) {
            "es" -> if (country in setOf("ES", "MX", "AR", "CO", "CL", "PE", "VE")) "es-$country" else "es-ES"
            "en" -> if (country in setOf("US", "GB", "AU", "CA")) "en-$country" else "en-US"
            "pt" -> if (country == "PT") "pt-PT" else "pt-BR"
            "fr" -> "fr-FR"
            "de" -> "de-DE"
            "it" -> "it-IT"
            "zh" -> "zh-CN"
            "ja" -> "ja-JP"
            "ko" -> "ko-KR"
            else -> "es-ES"
        }
    }

    fun languageFor(locale: Locale): SpeechLanguage {
        val code = codeFor(locale)
        return languages.firstOrNull { it.code == code }
            ?: languages.first { it.code.substringBefore('-') == code.substringBefore('-') }
    }
}
