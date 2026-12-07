package com.bookverse.contacts.ktlint

import com.pinterest.ktlint.rule.engine.core.api.ElementType.CALL_EXPRESSION
import org.jetbrains.kotlin.com.intellij.lang.ASTNode
import org.jetbrains.kotlin.psi.KtCallExpression
import org.jetbrains.kotlin.psi.KtFile

class SharedComponentsRule : FunPhoneRule("shared-components") {
    private val replacements =
        mapOf(
            "AlertDialog" to "ConfirmDialog, MessageDialog, OptionsDialog or AppDialogSurface",
            "BasicAlertDialog" to "ConfirmDialog, MessageDialog, OptionsDialog or AppDialogSurface",
            "ModalBottomSheet" to "ButtonSheetScaffold, FormSheet or SettingsSelectionSheet",
            "Button" to "AppButton",
            "TextButton" to "AppButton(variant = AppButtonVariant.Text)",
            "OutlinedButton" to "AppButton(variant = AppButtonVariant.Secondary)",
            "FilledTonalButton" to "AppButton(variant = AppButtonVariant.Secondary)",
            "ElevatedButton" to "AppButton",
        )

    override fun beforeVisitChildNodes(
        node: ASTNode,
        autoCorrect: Boolean,
        emit: (offset: Int, errorMessage: String, canBeAutoCorrected: Boolean) -> Unit,
    ) {
        if (node.elementType != CALL_EXPRESSION || !node.isMainSource() || !node.isFeatureOrAppSource()) return
        val call = node.psi as? KtCallExpression ?: return
        val callee = call.calleeExpression?.text ?: return
        val replacement = replacements[callee] ?: return
        if (!node.importsMaterial3(callee)) return
        emit(
            node.startOffset,
            "Do not build $callee from Material 3 in a feature: use the shared $replacement so every " +
                "module looks and behaves the same. ${convention("shared-components.md")}",
            false,
        )
    }

    private fun ASTNode.isFeatureOrAppSource(): Boolean {
        val path = sourcePath()
        if ("/feature/games/" in path) return false
        return "/feature/" in path || "/app/src/" in path
    }

    private fun ASTNode.importsMaterial3(name: String): Boolean {
        val file = psi?.containingFile as? KtFile ?: return false
        return file.importDirectives.any { directive ->
            val imported = directive.importedFqName?.asString() ?: return@any false
            imported == "androidx.compose.material3.$name" ||
                (directive.isAllUnder && imported == "androidx.compose.material3")
        }
    }
}
