package com.bookverse.contacts.ktlint

import com.pinterest.ktlint.rule.engine.core.api.ElementType.CALL_EXPRESSION
import com.pinterest.ktlint.rule.engine.core.api.ElementType.VALUE_ARGUMENT
import org.jetbrains.kotlin.com.intellij.lang.ASTNode
import org.jetbrains.kotlin.psi.KtCallExpression
import org.jetbrains.kotlin.psi.KtLiteralStringTemplateEntry
import org.jetbrains.kotlin.psi.KtStringTemplateExpression
import org.jetbrains.kotlin.psi.KtValueArgument

class NoHardcodedUiTextRule : FunPhoneRule("no-hardcoded-ui-text") {
    private val textComposables = setOf("Text", "BasicText")
    private val textArguments = setOf("text", "contentDescription")

    override fun beforeVisitChildNodes(
        node: ASTNode,
        autoCorrect: Boolean,
        emit: (offset: Int, errorMessage: String, canBeAutoCorrected: Boolean) -> Unit,
    ) {
        if (node.elementType != VALUE_ARGUMENT || !node.isMainSource()) return
        val argument = node.psi as? KtValueArgument ?: return
        val literal = argument.getArgumentExpression() as? KtStringTemplateExpression ?: return
        if (!literal.isVisibleCopy()) return
        val call = node.treeParent?.treeParent?.takeIf { it.elementType == CALL_EXPRESSION }?.psi as? KtCallExpression
        val callee = call?.calleeExpression?.text ?: return
        val name = argument.getArgumentName()?.asName?.asString()
        val isTextSlot =
            when {
                name != null -> name in textArguments && (name != "text" || callee in textComposables)
                else -> callee in textComposables && call.valueArguments.firstOrNull() == argument
            }
        if (!isTextSlot) return
        emit(
            node.startOffset,
            "Visible text comes from string resources, with its translations in values-es, values-de, " +
                "values-fr and values-pt. Use stringResource(R.string...). ${convention("localized-ui-text.md")}",
            false,
        )
    }

    private fun KtStringTemplateExpression.isVisibleCopy(): Boolean {
        if (entries.any { it !is KtLiteralStringTemplateEntry }) return false
        return entries.joinToString("") { it.text }.any { it.isLetter() }
    }
}
