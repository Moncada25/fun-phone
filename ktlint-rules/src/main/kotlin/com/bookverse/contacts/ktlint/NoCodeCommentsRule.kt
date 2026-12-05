package com.bookverse.contacts.ktlint

import com.pinterest.ktlint.rule.engine.core.api.ElementType.BLOCK_COMMENT
import com.pinterest.ktlint.rule.engine.core.api.ElementType.EOL_COMMENT
import com.pinterest.ktlint.rule.engine.core.api.ElementType.KDOC
import org.jetbrains.kotlin.com.intellij.lang.ASTNode

class NoCodeCommentsRule : FunPhoneRule("no-code-comments") {
    private val commentTypes = setOf(EOL_COMMENT, BLOCK_COMMENT, KDOC)

    override fun beforeVisitChildNodes(
        node: ASTNode,
        autoCorrect: Boolean,
        emit: (offset: Int, errorMessage: String, canBeAutoCorrected: Boolean) -> Unit,
    ) {
        if (node.elementType !in commentTypes || node.isScript()) return
        emit(
            node.startOffset,
            "Kotlin code carries no comments unless the user asks for one (AGENTS.md rule 11). " +
                "Put the reason in a name, a test or the commit message. ${convention("no-code-comments.md")}",
            false,
        )
    }
}
