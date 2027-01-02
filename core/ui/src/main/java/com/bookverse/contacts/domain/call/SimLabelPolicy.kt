package com.bookverse.contacts.domain.call

data class SimLine(
    val accountId: String,
    val slotIndex: Int?,
    val name: String?,
)

object SimLabelPolicy {
    fun labels(lines: List<SimLine>, slotName: (Int) -> String): Map<String, String> {
        if (lines.size < 2) return emptyMap()
        val labels = lines.mapNotNull { line -> label(line, slotName)?.let { line.accountId to it } }.toMap()
        return labels.takeIf { it.values.toSet().size == it.size }.orEmpty()
    }

    private fun label(line: SimLine, slotName: (Int) -> String): String? {
        val slot = line.slotIndex?.takeIf { it >= 0 }?.let { slotName(it + 1) }
        val name = line.name?.trim()?.takeIf { it.isNotEmpty() }
        return when {
            slot == null -> name
            name == null || name.equals(slot, ignoreCase = true) -> slot
            name.startsWith("$slot ", ignoreCase = true) -> name
            else -> "$slot · $name"
        }
    }
}
