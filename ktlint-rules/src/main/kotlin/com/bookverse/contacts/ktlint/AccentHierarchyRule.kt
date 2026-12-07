package com.bookverse.contacts.ktlint

import com.pinterest.ktlint.rule.engine.core.api.ElementType.CALL_EXPRESSION
import com.pinterest.ktlint.rule.engine.core.api.ElementType.DOT_QUALIFIED_EXPRESSION
import com.pinterest.ktlint.rule.engine.core.api.ElementType.FILE
import org.jetbrains.kotlin.com.intellij.lang.ASTNode
import org.jetbrains.kotlin.psi.KtCallExpression
import org.jetbrains.kotlin.psi.KtDotQualifiedExpression
import org.jetbrains.kotlin.psi.KtFile
import org.jetbrains.kotlin.psi.KtProperty
import org.jetbrains.kotlin.psi.psiUtil.collectDescendantsOfType

class AccentHierarchyRule : FunPhoneRule("accent-hierarchy") {
    private var primaryAliases: Set<String> = emptySet()

    private val accentRoles =
        setOf(
            "secondary",
            "onSecondary",
            "secondaryContainer",
            "onSecondaryContainer",
            "tertiary",
            "onTertiary",
            "tertiaryContainer",
            "onTertiaryContainer",
        )

    override fun beforeVisitChildNodes(
        node: ASTNode,
        autoCorrect: Boolean,
        emit: (offset: Int, errorMessage: String, canBeAutoCorrected: Boolean) -> Unit,
    ) {
        if (node.elementType == FILE) {
            primaryAliases = node.primaryAliases()
            return
        }
        if (node.elementType != DOT_QUALIFIED_EXPRESSION || !node.isMainSource()) return
        val expression = node.psi as? KtDotQualifiedExpression ?: return
        val receiver = expression.receiverExpression.text.filterNot { it.isWhitespace() }
        val selector = expression.selectorExpression ?: return

        if (selector.node.elementType == CALL_EXPRESSION && (receiver.endsWith("colorScheme.primary") || receiver in primaryAliases)) {
            val call = selector as KtCallExpression
            val setsAlpha = call.valueArguments.any { it.getArgumentName()?.asName?.asString() == "alpha" }
            if (call.calleeExpression?.text == "copy" && setsAlpha) {
                emit(
                    node.startOffset,
                    "Do not build containers from primary.copy(alpha). Use primaryContainer for selection " +
                        "and active states, or a neutral surface role. ${convention("accent-hierarchy.md")}",
                    false,
                )
            }
            return
        }

        if (receiver.endsWith("colorScheme") && selector.text in accentRoles) {
            emit(
                node.startOffset,
                "Do not depend on the ${selector.text} role: ContactsAppTheme derives roles from one seed " +
                    "and keeps secondary and tertiary unused. Use primary, primaryContainer or a neutral " +
                    "surface role. ${convention("accent-hierarchy.md")}",
                false,
            )
        }
    }

    private fun ASTNode.primaryAliases(): Set<String> {
        val file = psi as? KtFile ?: return emptySet()
        return file
            .collectDescendantsOfType<KtProperty>()
            .filter { property ->
                val initializer = property.initializer?.text?.filterNot { it.isWhitespace() }.orEmpty()
                initializer.endsWith("colorScheme.primary")
            }.mapNotNull { it.name }
            .toSet()
    }
}
