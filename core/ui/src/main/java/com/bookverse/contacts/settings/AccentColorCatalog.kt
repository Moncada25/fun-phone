package com.bookverse.contacts.settings

import androidx.compose.ui.graphics.Color
import com.bookverse.contacts.ui.theme.MonochromeAccentSeed

object AccentColorCatalog {
    const val DEFAULT_NAME = "blue"
    const val CUSTOM_NAME = "custom"
    const val MONOCHROME_NAME = "monochrome"
    const val ACCENT_COLOR_KEY_NAME = "accent_color"
    const val ACCENT_COLOR_NAME_KEY_NAME = "accent_color_name"

    private val fallback = Color(0xFF2196F3)

    val colors: Map<String, Color> = mapOf(
        MONOCHROME_NAME to MonochromeAccentSeed,
        "blue" to Color(0xFF1E88E5),
        "blue_dark" to Color(0xFF1565C0),
        "blue_light" to Color(0xFF90CAF9),
        "green" to Color(0xFF43A047),
        "green_dark" to Color(0xFF2E7D32),
        "green_light" to Color(0xFFA5D6A7),
        "red" to Color(0xFFD32F2F),
        "red_dark" to Color(0xFFB71C1C),
        "red_light" to Color(0xFFEF9A9A),
        "orange" to Color(0xFFFB8C00),
        "orange_dark" to Color(0xFFEF6C00),
        "orange_light" to Color(0xFFFFCC80),
        "amber" to Color(0xFFFFA000),
        "purple" to Color(0xFF7E57C2),
        "purple_dark" to Color(0xFF6A1B9A),
        "purple_light" to Color(0xFFAF89F5),
        "pink" to Color(0xFFD81B60),
        "pink_dark" to Color(0xFFC2185B),
        "pink_light" to Color(0xFFF48FB1),
        "teal" to Color(0xFF009688),
        "teal_dark" to Color(0xFF00695C),
        "teal_light" to Color(0xFF80CBC4),
        "cyan" to Color(0xFF00ACC1),
        "cyan_light" to Color(0xFF80DEEA),
        "indigo" to Color(0xFF3949AB),
        "blue_grey" to Color(0xFF607D8B),
        "yellow" to Color(0xFFFBC02D),
        "sage" to Color(0xFF748873),
        "petrol" to Color(0xFF276C76),
        "terracotta" to Color(0xFFB76E56),
        "mauve" to Color(0xFF9473A6),
        "sand" to Color(0xFFAA8C62),
        "graphite" to Color(0xFF62666D),
    )

    fun resolve(name: String?, customValue: String?): Color {
        val default = colors[DEFAULT_NAME] ?: fallback
        if (name == CUSTOM_NAME && customValue != null) {
            return runCatching { Color(customValue.toULong()) }.getOrDefault(default)
        }
        return colors[name ?: DEFAULT_NAME] ?: default
    }
}
