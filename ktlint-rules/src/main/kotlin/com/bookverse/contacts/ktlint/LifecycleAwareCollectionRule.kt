package com.bookverse.contacts.ktlint

import com.pinterest.ktlint.rule.engine.core.api.ElementType.CALL_EXPRESSION
import org.jetbrains.kotlin.com.intellij.lang.ASTNode
import org.jetbrains.kotlin.psi.KtCallExpression

class LifecycleAwareCollectionRule : FunPhoneRule("lifecycle-aware-collection") {
    override fun beforeVisitChildNodes(
        node: ASTNode,
        autoCorrect: Boolean,
        emit: (offset: Int, errorMessage: String, canBeAutoCorrected: Boolean) -> Unit,
    ) {
        if (node.elementType != CALL_EXPRESSION || !node.isMainSource()) return
        val call = node.psi as? KtCallExpression ?: return
        if (call.calleeExpression?.text != "collectAsState") return
        emit(
            node.startOffset,
            "Collect flows in Compose with collectAsStateWithLifecycle() so collection stops " +
                "when the screen is not visible. ${convention("lifecycle-collection.md")}",
            false,
        )
    }
}
