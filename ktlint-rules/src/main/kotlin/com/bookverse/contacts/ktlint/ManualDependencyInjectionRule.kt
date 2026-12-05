package com.bookverse.contacts.ktlint

import com.pinterest.ktlint.rule.engine.core.api.ElementType.IMPORT_DIRECTIVE
import org.jetbrains.kotlin.com.intellij.lang.ASTNode
import org.jetbrains.kotlin.psi.KtImportDirective

class ManualDependencyInjectionRule : FunPhoneRule("manual-dependency-injection") {
    private val containerPackages = listOf("dagger.", "javax.inject.", "jakarta.inject.", "org.koin.")

    override fun beforeVisitChildNodes(
        node: ASTNode,
        autoCorrect: Boolean,
        emit: (offset: Int, errorMessage: String, canBeAutoCorrected: Boolean) -> Unit,
    ) {
        if (node.elementType != IMPORT_DIRECTIVE) return
        val import = node.psi as? KtImportDirective ?: return
        val path = import.importPath?.pathStr ?: return
        if (containerPackages.none { path.startsWith(it) }) return
        emit(
            node.startOffset,
            "Fun Phone wires dependencies by hand through AppContainer and ViewModelProvider.Factory. " +
                "Do not import $path. ${convention("manual-dependency-injection.md")}",
            false,
        )
    }
}
