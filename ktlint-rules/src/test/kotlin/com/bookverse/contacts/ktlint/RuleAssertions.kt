package com.bookverse.contacts.ktlint

import com.pinterest.ktlint.rule.engine.api.Code
import com.pinterest.ktlint.rule.engine.api.KtLintRuleEngine
import com.pinterest.ktlint.rule.engine.api.LintError
import com.pinterest.ktlint.rule.engine.core.api.Rule
import com.pinterest.ktlint.rule.engine.core.api.RuleProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import java.nio.file.Path

const val MAIN_SOURCE = "/fixture/feature/demo/src/main/java/com/bookverse/contacts/Demo.kt"
const val TEST_SOURCE = "/fixture/feature/demo/src/test/java/com/bookverse/contacts/DemoTest.kt"

fun lint(
    rule: () -> Rule,
    code: String,
    path: String = MAIN_SOURCE,
): List<LintError> {
    val errors = mutableListOf<LintError>()
    KtLintRuleEngine(ruleProviders = setOf(RuleProvider(rule)))
        .lint(Code.fromSnippetWithPath(code.trimIndent(), Path.of(path))) { errors += it }
    return errors
}

fun assertViolations(
    expected: Int,
    rule: () -> Rule,
    code: String,
    path: String = MAIN_SOURCE,
) {
    val errors = lint(rule, code, path)
    assertEquals("Violations: $errors", expected, errors.size)
    errors.forEach { assertTrue(it.detail, it.detail.contains("Convention: docs/conventions/")) }
}
