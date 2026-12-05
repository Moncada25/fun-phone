package com.bookverse.contacts.ktlint

import com.pinterest.ktlint.rule.engine.core.api.ElementType.DOT_QUALIFIED_EXPRESSION
import com.pinterest.ktlint.rule.engine.core.api.ElementType.IMPORT_DIRECTIVE
import org.jetbrains.kotlin.com.intellij.lang.ASTNode
import org.jetbrains.kotlin.psi.KtDotQualifiedExpression
import org.jetbrains.kotlin.psi.KtImportDirective

class NoAndroidLogRule : FunPhoneRule("no-android-log") {
    private val sanctionedWrapper = "core/common/src/main/java/com/bookverse/contacts/diagnostics/DiagnosticLog.kt"

    override fun beforeVisitChildNodes(
        node: ASTNode,
        autoCorrect: Boolean,
        emit: (offset: Int, errorMessage: String, canBeAutoCorrected: Boolean) -> Unit,
    ) {
        if (!node.isMainSource() || node.sourcePath().endsWith(sanctionedWrapper)) return
        val usesLog =
            when (node.elementType) {
                IMPORT_DIRECTIVE -> {
                    val path = (node.psi as? KtImportDirective)?.importPath?.pathStr
                    path == "android.util.Log" || path?.startsWith("android.util.Log.") == true
                }
                DOT_QUALIFIED_EXPRESSION -> {
                    val expression = node.psi as? KtDotQualifiedExpression
                    expression?.receiverExpression?.text == "android.util.Log"
                }
                else -> false
            }
        if (!usesLog) return
        emit(
            node.startOffset,
            "Do not call android.util.Log: it can leak contacts, numbers or other personal data. " +
                "Emit a content-free DiagnosticEvent through DiagnosticLog. ${convention("logging.md")}",
            false,
        )
    }
}
