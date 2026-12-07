package com.bookverse.contacts.ktlint

import com.pinterest.ktlint.rule.engine.core.api.ElementType.VALUE_ARGUMENT
import org.jetbrains.kotlin.com.intellij.lang.ASTNode
import org.jetbrains.kotlin.psi.KtConstantExpression
import org.jetbrains.kotlin.psi.KtDotQualifiedExpression
import org.jetbrains.kotlin.psi.KtValueArgument

class NoFixedFontSizeRule : FunPhoneRule("no-fixed-font-size") {
    override fun beforeVisitChildNodes(
        node: ASTNode,
        autoCorrect: Boolean,
        emit: (offset: Int, errorMessage: String, canBeAutoCorrected: Boolean) -> Unit,
    ) {
        if (node.elementType != VALUE_ARGUMENT || !node.isMainSource() || !node.isScopedFeature()) return
        val argument = node.psi as? KtValueArgument ?: return
        if (argument.getArgumentName()?.asName?.asString() != "fontSize") return
        val value = argument.getArgumentExpression() as? KtDotQualifiedExpression ?: return
        if (value.receiverExpression !is KtConstantExpression || value.selectorExpression?.text != "sp") return
        emit(
            node.startOffset,
            "Do not fix text size with fontSize = ${value.text}: pick a MaterialTheme.typography style so " +
                "text follows the theme fonts and the user's font scale. ${convention("typography.md")}",
            false,
        )
    }

    private fun ASTNode.isScopedFeature(): Boolean {
        val path = sourcePath()
        return "/feature/" in path && "/feature/widgets/" !in path && "/feature/games/" !in path
    }
}
