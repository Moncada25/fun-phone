package com.bookverse.contacts.ktlint

import com.pinterest.ktlint.rule.engine.core.api.ElementType.CALL_EXPRESSION
import org.jetbrains.kotlin.com.intellij.lang.ASTNode
import org.jetbrains.kotlin.psi.KtCallExpression

class NoDestructiveMigrationRule : FunPhoneRule("no-destructive-migration") {
    override fun beforeVisitChildNodes(
        node: ASTNode,
        autoCorrect: Boolean,
        emit: (offset: Int, errorMessage: String, canBeAutoCorrected: Boolean) -> Unit,
    ) {
        if (node.elementType != CALL_EXPRESSION) return
        val call = node.psi as? KtCallExpression ?: return
        val callee = call.calleeExpression?.text ?: return
        if (!callee.startsWith("fallbackToDestructiveMigration")) return
        emit(
            node.startOffset,
            "Room never falls back to a destructive migration: it deletes user data. Add an " +
                "auto-migration or a manual Migration with a migration test. ${convention("room-migrations.md")}",
            false,
        )
    }
}
