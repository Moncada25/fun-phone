package com.bookverse.contacts.ktlint

import com.pinterest.ktlint.rule.engine.core.api.Rule
import com.pinterest.ktlint.rule.engine.core.api.RuleId
import org.jetbrains.kotlin.com.intellij.lang.ASTNode
import org.jetbrains.kotlin.psi.KtFile

const val FUN_PHONE_RULE_SET_ID = "funphone"

abstract class FunPhoneRule(
    id: String,
) : Rule(
        ruleId = RuleId("$FUN_PHONE_RULE_SET_ID:$id"),
        about =
            About(
                maintainer = "Fun Phone",
                repositoryUrl = "https://github.com/Moncada25/fun-phone",
                issueTrackerUrl = "https://github.com/Moncada25/fun-phone/issues",
            ),
    )

internal fun ASTNode.sourcePath(): String {
    val file = psi?.containingFile as? KtFile ?: return ""
    return file.virtualFilePath.replace('\\', '/')
}

internal fun ASTNode.isMainSource(): Boolean = "/src/main/" in sourcePath()

internal fun ASTNode.isScript(): Boolean = (psi?.containingFile as? KtFile)?.isScript() == true

internal fun convention(document: String): String = "Convention: docs/conventions/$document"
