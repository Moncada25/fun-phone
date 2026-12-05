package com.bookverse.contacts.ktlint

import com.pinterest.ktlint.rule.engine.core.api.ElementType.CALL_EXPRESSION
import org.jetbrains.kotlin.com.intellij.lang.ASTNode
import org.jetbrains.kotlin.com.intellij.psi.util.PsiTreeUtil
import org.jetbrains.kotlin.psi.KtCallExpression
import org.jetbrains.kotlin.psi.KtNamedFunction

class NoRunBlockingInComposableRule : FunPhoneRule("no-run-blocking-in-composable") {
    override fun beforeVisitChildNodes(
        node: ASTNode,
        autoCorrect: Boolean,
        emit: (offset: Int, errorMessage: String, canBeAutoCorrected: Boolean) -> Unit,
    ) {
        if (node.elementType != CALL_EXPRESSION) return
        val call = node.psi as? KtCallExpression ?: return
        if (call.calleeExpression?.text != "runBlocking") return
        val function = PsiTreeUtil.getParentOfType(call, KtNamedFunction::class.java) ?: return
        if (function.annotationEntries.none { it.shortName?.asString() == "Composable" }) return
        emit(
            node.startOffset,
            "runBlocking blocks the main thread inside a composable. Use LaunchedEffect, " +
                "rememberCoroutineScope in a callback or the ViewModel. ${convention("compose-effects.md")}",
            false,
        )
    }
}
