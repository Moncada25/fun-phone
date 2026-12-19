package com.bookverse.contacts.domain.expenses

data class SeededCategory(val id: Long, val name: String, val resKey: String?)

data class DefaultCategoryPreset(val resKey: String, val localizedName: String)

sealed interface DefaultCategorySeedAction {
    data class Insert(val preset: DefaultCategoryPreset) : DefaultCategorySeedAction
    data class Rename(val id: Long, val name: String) : DefaultCategorySeedAction
}

object DefaultCategorySeedPolicy {
    fun plan(
        existing: List<SeededCategory>,
        presets: List<DefaultCategoryPreset>,
    ): List<DefaultCategorySeedAction> {
        val firstRun = existing.isEmpty()
        val byResKey = existing.filter { it.resKey != null }.associateBy { it.resKey }
        val takenNames = existing.map { ExpenseCategoryNamePolicy.key(it.name) }.toMutableSet()
        val actions = mutableListOf<DefaultCategorySeedAction>()
        presets.forEach { preset ->
            val nameKey = ExpenseCategoryNamePolicy.key(preset.localizedName)
            val match = byResKey[preset.resKey]
            when {
                match != null -> {
                    val renames = match.name != preset.localizedName
                    val keepsOwnKey = ExpenseCategoryNamePolicy.key(match.name) == nameKey
                    if (renames && (keepsOwnKey || nameKey !in takenNames)) {
                        actions += DefaultCategorySeedAction.Rename(match.id, preset.localizedName)
                        takenNames += nameKey
                    }
                }
                firstRun && nameKey !in takenNames -> {
                    actions += DefaultCategorySeedAction.Insert(preset)
                    takenNames += nameKey
                }
            }
        }
        return actions
    }
}
