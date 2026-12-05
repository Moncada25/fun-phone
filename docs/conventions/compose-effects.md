# Sin `runBlocking` en composables

Un `@Composable` no llama a `runBlocking`. El trabajo asíncrono va en `LaunchedEffect` con las keys
correctas, en `rememberCoroutineScope` dentro de un callback o en el ViewModel.

**Why**: la composición corre en el main thread. Bloquearla congela la UI y puede provocar ANR.

Enforced by: ktlint · `funphone:no-run-blocking-in-composable`

**Not enforced**: que `coroutineScope.launch` no corra durante la composición. Distinguirlo de un
`launch` dentro de un callback exige saber qué lambda se ejecuta al componer, y ninguna regla
sintáctica lo sabe con exactitud.
