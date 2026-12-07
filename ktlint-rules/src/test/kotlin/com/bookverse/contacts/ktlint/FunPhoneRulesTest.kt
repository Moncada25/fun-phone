package com.bookverse.contacts.ktlint

import org.junit.Test

class FunPhoneRulesTest {
    @Test
    fun runBlockingInsideComposableFails() =
        assertViolations(
            1,
            ::NoRunBlockingInComposableRule,
            """
            @Composable
            fun Screen() {
                val value = runBlocking { load() }
            }
            """,
        )

    @Test
    fun runBlockingOutsideComposablePasses() =
        assertViolations(
            0,
            ::NoRunBlockingInComposableRule,
            """
            fun applyLocale() = runBlocking { load() }

            @Composable
            fun Screen() {
                LaunchedEffect(key) { load() }
            }
            """,
        )

    @Test
    fun collectAsStateInMainSourceFails() =
        assertViolations(
            1,
            ::LifecycleAwareCollectionRule,
            """
            @Composable
            fun Screen(viewModel: DemoViewModel) {
                val state by viewModel.uiState.collectAsState()
            }
            """,
        )

    @Test
    fun lifecycleAwareCollectionAndTestSourcesPass() {
        assertViolations(
            0,
            ::LifecycleAwareCollectionRule,
            """
            @Composable
            fun Screen(viewModel: DemoViewModel) {
                val state by viewModel.uiState.collectAsStateWithLifecycle()
            }
            """,
        )
        assertViolations(0, ::LifecycleAwareCollectionRule, "val state by flow.collectAsState()", TEST_SOURCE)
    }

    @Test
    fun destructiveMigrationFails() =
        assertViolations(
            2,
            ::NoDestructiveMigrationRule,
            """
            val db = Room.databaseBuilder(context, AppDatabase::class.java, "app")
                .fallbackToDestructiveMigration()
                .fallbackToDestructiveMigrationOnDowngrade()
                .build()
            """,
        )

    @Test
    fun explicitMigrationPasses() =
        assertViolations(
            0,
            ::NoDestructiveMigrationRule,
            """
            val db = Room.databaseBuilder(context, AppDatabase::class.java, "app")
                .addMigrations(MIGRATION_41_42)
                .build()
            """,
        )

    @Test
    fun dependencyInjectionContainersFail() =
        assertViolations(
            3,
            ::ManualDependencyInjectionRule,
            """
            import dagger.hilt.android.AndroidEntryPoint
            import javax.inject.Inject
            import org.koin.core.context.startKoin
            """,
        )

    @Test
    fun manualWiringPasses() =
        assertViolations(
            0,
            ::ManualDependencyInjectionRule,
            """
            import androidx.lifecycle.ViewModelProvider
            import com.bookverse.contacts.AppContainer
            """,
        )

    @Test
    fun androidLogFails() =
        assertViolations(
            2,
            ::NoAndroidLogRule,
            """
            import android.util.Log

            fun save(number: String) {
                Log.d("Demo", number)
                android.util.Log.w("Demo", number)
            }
            """,
        )

    @Test
    fun diagnosticLogAndTestsPass() {
        val code = "import android.util.Log"
        assertViolations(
            0,
            ::NoAndroidLogRule,
            code,
            "/fixture/core/common/src/main/java/com/bookverse/contacts/diagnostics/DiagnosticLog.kt",
        )
        assertViolations(0, ::NoAndroidLogRule, code, TEST_SOURCE)
        assertViolations(0, ::NoAndroidLogRule, "fun save() = DiagnosticLog.event(DiagnosticEvent.APP_DIALER_OPENED)")
    }

    @Test
    fun primaryAlphaContainersAndAccentRolesFail() =
        assertViolations(
            3,
            ::AccentHierarchyRule,
            """
            val selected = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
            val badge = MaterialTheme.colorScheme.tertiary
            val chip = colorScheme.secondaryContainer
            """,
        )

    @Test
    fun derivedAndNeutralRolesPass() =
        assertViolations(
            0,
            ::AccentHierarchyRule,
            """
            val selected = MaterialTheme.colorScheme.primaryContainer
            val outline = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
            val action = MaterialTheme.colorScheme.primary
            """,
        )

    @Test
    fun literalUiTextFails() =
        assertViolations(
            3,
            ::NoHardcodedUiTextRule,
            """
            @Composable
            fun Screen() {
                Text("Contacts")
                Text(text = "Save")
                Icon(Icons.Default.Call, contentDescription = "Call")
            }
            """,
        )

    @Test
    fun resourcesSymbolsAndNonUiStringsPass() {
        assertViolations(
            0,
            ::NoHardcodedUiTextRule,
            """
            @Composable
            fun Screen(count: Int) {
                Text(stringResource(R.string.contacts))
                Text("•")
                Text("${'$'}count")
                Icon(Icons.Default.Call, contentDescription = null)
                Log(text = "debug")
                val alpha by animateFloatAsState(target, label = "fadeAlpha")
            }
            """,
        )
        assertViolations(0, ::NoHardcodedUiTextRule, "fun t() = Text(\"Contacts\")", TEST_SOURCE)
    }

    @Test
    fun commentsFail() =
        assertViolations(
            3,
            ::NoCodeCommentsRule,
            """
            /** Explains the type. */
            class Demo {
                // explains a line
                fun run() { /* noop */ }
            }
            """,
        )

    @Test
    fun commentRequestedByTheUserIsSuppressedExplicitly() =
        assertViolations(
            0,
            ::NoCodeCommentsRule,
            """
            @Suppress("ktlint:funphone:no-code-comments")
            fun run() {
                // the user asked for this note
            }
            """,
        )

    @Test
    fun codeWithoutCommentsPasses() =
        assertViolations(
            0,
            ::NoCodeCommentsRule,
            """
            class Demo {
                fun run() = Unit
            }
            """,
        )

    @Test
    fun copyingAnAliasOfPrimaryWithAlphaFails() =
        assertViolations(
            1,
            ::AccentHierarchyRule,
            """
            @Composable
            fun Badge() {
                val accentColor = MaterialTheme.colorScheme.primary
                Surface(color = accentColor.copy(alpha = 0.2f)) {}
            }
            """,
        )

    @Test
    fun aliasOfPrimaryWithoutAlphaAndOtherCopiesPass() =
        assertViolations(
            0,
            ::AccentHierarchyRule,
            """
            @Composable
            fun Badge(tagColor: Color) {
                val accentColor = MaterialTheme.colorScheme.primary
                Icon(tint = accentColor)
                Surface(color = tagColor.copy(alpha = 0.2f)) {}
            }
            """,
        )

    @Test
    fun material3DialogsSheetsAndButtonsInAFeatureFail() =
        assertViolations(
            3,
            ::SharedComponentsRule,
            """
            import androidx.compose.material3.AlertDialog
            import androidx.compose.material3.ModalBottomSheet
            import androidx.compose.material3.TextButton

            @Composable
            fun Screen() {
                AlertDialog(onDismissRequest = {}, confirmButton = {})
                ModalBottomSheet(onDismissRequest = {}) {}
                TextButton(onClick = {}) {}
            }
            """,
        )

    @Test
    fun sharedComponentsCoreGamesAndLocalNamesPass() {
        val material3Dialog =
            """
            import androidx.compose.material3.AlertDialog

            @Composable
            fun Screen() {
                AlertDialog(onDismissRequest = {}, confirmButton = {})
            }
            """
        assertViolations(
            0,
            ::SharedComponentsRule,
            """
            @Composable
            fun Screen() {
                ConfirmDialog(title = title, message = message, onConfirm = {}, onDismiss = {})
                AppButton(text = label, onClick = {})
                Button(onClick = {})
            }
            """,
        )
        assertViolations(
            0,
            ::SharedComponentsRule,
            material3Dialog,
            "/fixture/core/ui/src/main/java/com/bookverse/contacts/ui/components/ConfirmDialog.kt",
        )
        assertViolations(
            0,
            ::SharedComponentsRule,
            material3Dialog,
            "/fixture/feature/games/src/main/java/com/bookverse/contacts/ui/screens/games/Arcade.kt",
        )
    }

    @Test
    fun literalFontSizeInAFeatureFails() =
        assertViolations(
            2,
            ::NoFixedFontSizeRule,
            """
            @Composable
            fun Title() {
                Text(text = title, fontSize = 18.sp)
                val style = TextStyle(fontSize = 12.5.sp)
            }
            """,
        )

    @Test
    fun typographyWidgetsGamesAndDerivedSizesPass() {
        assertViolations(
            0,
            ::NoFixedFontSizeRule,
            """
            @Composable
            fun Title() {
                Text(text = title, style = MaterialTheme.typography.titleMedium)
                Text(text = title, fontSize = size.sp)
            }
            """,
        )
        val fixed = "fun Title() = Text(text = title, fontSize = 18.sp)"
        assertViolations(0, ::NoFixedFontSizeRule, fixed, "/fixture/feature/widgets/src/main/java/com/bookverse/contacts/Widget.kt")
        assertViolations(0, ::NoFixedFontSizeRule, fixed, "/fixture/feature/games/src/main/java/com/bookverse/contacts/Game.kt")
        assertViolations(0, ::NoFixedFontSizeRule, fixed, "/fixture/core/ui/src/main/java/com/bookverse/contacts/Shared.kt")
        assertViolations(0, ::NoFixedFontSizeRule, fixed, TEST_SOURCE)
    }
}
