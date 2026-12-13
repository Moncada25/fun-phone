package com.bookverse.contacts.settings

enum class FontCategory { RECOMMENDED, SANS, SERIF, MONOSPACE, EXPRESSIVE }

object FontCatalog {
    val recommended = listOf("default", "inter", "manrope", "noto_sans", "atkinson_hyperlegible")

    fun category(key: String): FontCategory = when (key) {
        in recommended -> FontCategory.RECOMMENDED
        "serif", "playfair", "noto_serif" -> FontCategory.SERIF
        "monospace", "jetbrains_mono", "doto", "pixelify_sans" -> FontCategory.MONOSPACE
        "lato", "roboto_condensed", "rubik", "urbanist", "nunito" -> FontCategory.SANS
        else -> FontCategory.EXPRESSIVE
    }

    fun orderedKeys(): List<String> = recommended +
        Fonts.getAvailableFonts().filterNot(recommended::contains).sortedBy { category(it).ordinal }
}
