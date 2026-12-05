package com.bookverse.contacts.ktlint

import com.pinterest.ktlint.rule.engine.core.api.Rule
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.File

class BaselineTest {
    private val repoRoot = File(requireNotNull(System.getProperty("funphone.repoRoot")))
    private val rulesById: Map<String, () -> Rule> =
        funPhoneRuleProviders().associate { provider ->
            val id =
                provider
                    .createNewRuleInstance()
                    .ruleId.value
                    .substringAfter(':')
            id to { provider.createNewRuleInstance() }
        }

    @Test
    fun everyBaselineEntryStillBreaksItsRule() {
        val stale = mutableListOf<String>()
        baselineEntries().forEach { (path, ruleId) ->
            val rule = rulesById[ruleId] ?: return@forEach fail("Unknown Fun Phone rule in .editorconfig: $ruleId")
            val source = File(repoRoot, path)
            if (!source.isFile) {
                stale += "$path ($ruleId): the file no longer exists"
                return@forEach
            }
            if (lint(rule, source.readText(), "/baseline-check/$path").isEmpty()) {
                stale += "$path ($ruleId): it follows the rule now"
            }
        }
        assertTrue(
            "The baseline only shrinks. Remove these entries from .editorconfig:\n" + stale.joinToString("\n"),
            stale.isEmpty(),
        )
    }

    @Test
    fun baselineEntriesNameSingleFiles() {
        baselineEntries().forEach { (path, ruleId) ->
            assertTrue("Baseline entry for $ruleId must name one .kt file: $path", path.endsWith(".kt") && '*' !in path)
        }
    }

    private fun baselineEntries(): List<Pair<String, String>> {
        val entries = mutableListOf<Pair<String, String>>()
        var section: String? = null
        File(repoRoot, ".editorconfig").forEachLine { raw ->
            val line = raw.trim()
            when {
                line.startsWith("[") && line.endsWith("]") -> section = line.removeSurrounding("[", "]")
                line.startsWith("ktlint_${FUN_PHONE_RULE_SET_ID}_") && line.endsWith("disabled") -> {
                    val ruleId = line.substringAfter("ktlint_${FUN_PHONE_RULE_SET_ID}_").substringBefore('=').trim()
                    entries += requireNotNull(section) { "Baseline property outside a section: $line" } to ruleId
                }
            }
        }
        return entries
    }
}
