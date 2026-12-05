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
}
