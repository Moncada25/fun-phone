# Manual para agentes de desarrollo

Este es el único archivo de instrucciones para agentes del repositorio (Claude Code, Codex, Copilot
y demás lo leen como `AGENTS.md`). Recoge lo que es propio de Fun Phone: sus límites, sus fuentes
de verdad y sus convenciones. Lo que un desarrollador Android con experiencia ya hace bien no se
repite aquí, y lo que el código puede comprobar vive en una regla que falla sola (§8). No dupliques
aquí inventarios de producto ni versiones que ya tienen una fuente de verdad ejecutable.

## 1. Reglas

1. **Commits y pushes solo cuando el usuario los pide.** El mantenedor revisa cada entrega antes de
   que llegue al historial.
2. **Preservar el trabajo existente.** El checkout puede tener trabajo en curso del usuario: no
   revertir, formatear ni sobrescribir cambios ajenos.
3. **Mantener el alcance.** Una corrección puntual no se convierte en una migración arquitectónica
   ni en una actualización masiva de dependencias.
4. **Compose es la UI.** Sin layouts XML, Fragments ni Views clásicas, salvo que una API del sistema
   o una librería existente lo exija y el proyecto ya use ese bridge.
5. **La inyección es manual**, con `AppContainer` y las factories existentes: mantiene el arranque
   rápido y el grafo explícito. Hilt, Dagger u otro contenedor exigen una decisión de arquitectura.
   Enforced by: ktlint · `funphone:manual-dependency-injection`; hook `guard-files.sh`.
6. **Privacidad local-first.** La app promete que los datos no salen del teléfono: Firebase,
   analítica, publicidad, tracking, Crashlytics, backup cloud o rutas de red nuevas necesitan
   aprobación explícita y revisión de privacidad.
7. **Proteger datos sensibles.** Sin secretos en el código y sin registrar contactos, números,
   contraseñas, notas, audio, tokens ni contenido personal: Logcat y los bug reports los leen otras
   herramientas.
   Enforced by: ktlint · `funphone:no-android-log` (solo el registro en Logcat).
8. **No debilitar seguridad ni persistencia.** Se mantienen Tink/Keystore, las puertas
   biométricas/PIN y las migraciones Room: una migración destructiva borra los datos de quien
   actualiza.
   Enforced by: ktlint · `funphone:no-destructive-migration`; hook `guard-files.sh`.
9. **Localizar toda UI** en inglés (baseline), español, alemán, francés y portugués, los idiomas en
   que se publica la app.
   Enforced by: ktlint · `funphone:no-hardcoded-ui-text`; `scripts/verify-localization.sh`.
10. **Validar en proporción al riesgo** (§6) y decir con claridad qué validación se omitió.
11. **Sin comentarios en el código** salvo que el usuario los pida: envejecen sin que nada lo
    detecte, y el porqué cabe en un nombre, un test o el mensaje del commit.
    Enforced by: ktlint · `funphone:no-code-comments`.
12. **Títulos y descripciones de pull requests en inglés**, al crearlos y al actualizarlos, sea cual
    sea el idioma de la conversación.
13. **Sin enlaces de sesión de agentes** (por ejemplo `claude.ai/code/session_…` o una línea
    `Claude-Session:`) en mensajes de commit, títulos ni descripciones de pull requests.

## 2. Fuentes de verdad

Cuando dos documentos difieran, usa la fuente más cercana al comportamiento ejecutable y corrige
la inconsistencia si está dentro del alcance. El PRD y la especificación de releases remiten a
`release.properties` y a Room en lugar de repetir su valor actual.
Enforced by: `scripts/verify-doc-sources.py`.

| Tema | Fuente canónica |
| --- | --- |
| versión, `minSdk` y `targetSdk` | `release.properties` |
| `compileSdk`, JVM, lint y dependencias Compose compartidos | convention plugins en `build-logic/convention/` |
| flavors, build types, signing y tareas de release | `app/build.gradle.kts` |
| versiones de dependencias y plugins | `gradle/libs.versions.toml` (sin Dependabot; las actualizaciones se revisan a mano) |
| módulos y repositorios Gradle | `settings.gradle.kts` y convention plugins en `build-logic/` |
| permisos, components y entry points Android | `app/src/main/AndroidManifest.xml` |
| esquema Room y migraciones activas | `AppDatabase.kt` y `core/database/schemas/` (`:core:database`) |
| navegación principal y secundaria | `NavigationItem`, `SecondaryScreen` y `MainTabsScaffold` |
| UI/UX, componentes y accesibilidad | [DESIGN.md](DESIGN.md) |
| contratos de calidad y evidencia | [QUALITY_RELEASE_GATES.md](QUALITY_RELEASE_GATES.md) |
| secuencia de releases | [FUN_PHONE_PROGRESSIVE_RELEASE_SPEC.md](FUN_PHONE_PROGRESSIVE_RELEASE_SPEC.md) |
| producto y comportamiento esperado | [PRD.md](PRD.md) |
| setup, signing y comandos operativos | [SETUP.md](SETUP.md), [docs/DEVELOPMENT.md](docs/DEVELOPMENT.md) y [CHEATSHEET.md](CHEATSHEET.md) |
| mapa de la documentación y su idioma | [docs/README.md](docs/README.md) |
| privacidad y límites de datos | [PRIVACY_DATA_FLOW.md](PRIVACY_DATA_FLOW.md) y [TELEMETRY.md](TELEMETRY.md) |
| convenciones deterministas, su porqué y su baseline | [docs/conventions/](docs/conventions/README.md), reglas en `:ktlint-rules` y baseline al final de `.editorconfig` |

No iniciar una release progresiva nueva hasta que la validación Play de su predecesora esté marcada
como completa en la especificación de releases.

## 3. Contexto técnico

Fun Phone es una aplicación Android con package `com.bookverse.contacts`: marcador predeterminado,
contactos, llamadas, notas, bóveda de contraseñas cifrada, QR, utilidades de voz, gastos,
herramientas y juegos, todo local-first. Solo Android: no hay KMP ni iOS.

Módulos Gradle:

- `:app`: navegación, la composition root `AppContainer`, las activities de detalle de contacto y
  autofill, y el manifest, que declara también los componentes de `:feature:calls`.
- `:core:designsystem`: tema (`ContactsAppTheme`, `ThemeMode`, `DarkModeStyle`, `AccentBarStyle`,
  tokens semánticos como `CallAcceptColor`, `CallRejectColor`, `BadgeColor`, `BudgetOkColor`) y
  componentes Compose genéricos sin strings.
- `:core:database`: Room (`AppDatabase`, DAOs, converters y entidades de todas las features).
- `:core:datastore`: la única instancia del DataStore de ajustes `app_settings_datastore`.
- `:core:security`: `CryptoManager` (Tink + Android Keystore), PIN y bloqueo de la app.
- `:core:ui`: strings, drawables, avatares y fuentes compartidos, `AppSettingsViewModel`,
  componentes compartidos y la UI de autenticación de acciones protegidas.
- `:core:common`: diagnósticos, `SecondaryScreen`, `AppEntryPoints` y utilidades genéricas.
- `:feature:calls`: todo Telecom. Los servicios (`FunPhoneInCallService`, `IncomingCallService`,
  `OngoingCallService`, `FunPhoneCallScreeningService`, `CallNotificationManager`), el estado y
  las acciones (`CallRepository`, `CallController`, `TelecomCallActions`, `CallRinger`),
  `IncomingCallActivity` y las pantallas en llamada. Depende de `:feature:contacts` y
  `:feature:dialer`. No importa `App`, `MainActivity` ni `integration`: vuelve a la app por
  `AppEntryPoints` y recibe lo que el contenedor le da por `CallDependencies`, que `App`
  implementa.
  Enforced by: `scripts/verify-feature-boundaries.sh`.
- `:feature:notes` incluye los recordatorios y su `NotificationService`.
- `:feature:contacts`, `:feature:dialer` (teclado e historial de llamadas), `:feature:settings`,
  `:feature:widgets`, `:feature:games`, `:feature:expenses`, `:feature:notes`, `:feature:qr`,
  `:feature:vault` y `:feature:tools`: pantallas, ViewModels, dominio y datos de cada feature;
  dependen de `:core:ui`.
- `:baselineprofile`: generador de Baseline Profile y macrobenchmarks.
- `:ktlint-rules`: reglas ktlint propias (`funphone:*`) que se ejecutan dentro de `ktlintCheck`.

La configuración Gradle compartida vive en los convention plugins de `build-logic`:
`funphone.android.application.compose` para `:app`, `funphone.android.library`,
`funphone.android.library.compose` y `funphone.android.room`.

No renombrar packages ni clases que Android guarda por nombre (workers, receivers, services,
widget providers, `InCallService`, Parcelables, activities): romperían a quienes actualizan. Los
componentes que se abren desde otro módulo usan `AppEntryPoints`.

Límites del stack:

- Room con schemas exportados, DataStore para preferencias y SharedPreferences solo en
  integraciones o áreas legacy que ya lo usan.
- WorkManager persiste y reconcilia trabajo durable; AlarmManager entrega eventos temporales. No
  intercambiar sus responsabilidades sin revisar recordatorios y boot recovery.
- Contacts Provider, Telecom, CalendarContract, CameraX, ML Kit, ZXing y servicios de voz como
  integraciones de plataforma.
- Dos rutas de red directas y opcionales: festivos públicos mediante HTTPS hacia Nager.Date y el
  preview social/web que pide el usuario.
- Flavors `community` (sin librerías de Google) y `play`; build types `debug`, `release` y
  `benchmark`.

## 4. Arquitectura y convenciones del proyecto

```text
Compose UI -> ViewModel / controller / policy -> domain interface o repository contract
  -> repository / Android adapter -> Room, DataStore, Provider, service o API acotada
```

Estructura y estado:

- Las pantallas viven en `ui/screens/<feature>/` del módulo de su feature. Los componentes
  genéricos sin strings van en `:core:designsystem`; los compartidos que usan strings o ajustes, en
  `:core:ui`; los de una sola feature se quedan en ella.
- La navegación secundaria usa el enum `SecondaryScreen` y `SecondaryScreenContent`;
  `NavigationViewModel` expone `NavigationUiState`.
- Los ViewModels reciben sus dependencias por constructor y extienden `ViewModel`; solo usan
  `AndroidViewModel` los que necesitan el `Application`. Exponen `StateFlow` con
  `MutableStateFlow` + `.asStateFlow()` y se crean con factories manuales (`provideFactory()` en
  el companion o las factories de `AppContainer`).
- Una ruta con datos asíncronos expone un `*UiState` inmutable. Los modelos y data classes que
  recibe Compose llevan `@Immutable`.
- Recoger flujos en Compose con `collectAsStateWithLifecycle()`.
  Enforced by: ktlint · `funphone:lifecycle-aware-collection`.
- Sin `runBlocking` ni `coroutineScope.launch` en composables; `LaunchedEffect` lleva como key el
  valor del que depende.
  Enforced by: ktlint · `funphone:no-run-blocking-in-composable` (solo `runBlocking`).
- La lógica determinista va a políticas o funciones puras con tests JVM. No crear una capa o un use
  case que solo reenvíe una llamada.
- Un archivo DataStore tiene una sola instancia en todo el proceso: reutilizar la de
  `:core:datastore` o la del `AppContainer` (por ejemplo `DataStoreGameStatsRepository`). Las
  preferencias reactivas (tema, fuentes, transiciones) pasan por `AppSettingsViewModel`.
- Antes de crear helpers, revisar `ContactUtils`, `NoteShareUtils`, `NotesBackupUtils`,
  `PermissionUtils`, `SpeechUtils`, `VibrationUtils` y `CryptoManager`.

Diseño:

- Seguir [DESIGN.md](DESIGN.md). Diálogos, sheets y botones salen de los componentes compartidos
  (catálogo en DESIGN.md §4) y el texto usa `MaterialTheme.typography`, no `fontSize` fijo.
  Enforced by: ktlint · `funphone:shared-components`, `funphone:no-fixed-font-size`.
- El acento es neutral-first: `primary`/`onPrimary` solo para acciones principales, foco y anclajes
  pequeños; `primaryContainer`/`onPrimaryContainer` para selección y estados activos; roles neutros
  de superficie para el resto. Las pantallas no recolectan ni propagan `accentColor`, no crean
  containers con `primary.copy(alpha = ...)` ni usan `secondary`/`tertiary`: `ContactsAppTheme`
  deriva todos los roles de una sola semilla, reservada para el selector y la barra Retro.
  Enforced by: ktlint · `funphone:accent-hierarchy`; `scripts/verify-accent-color-contract.sh`.

Recursos:

- Cada string visible va al `values/strings.xml` del módulo que la usa (`core/ui/src/main/res` si
  la comparten varios) y a `values-es`, `values-de`, `values-fr` y `values-pt` de ese mismo módulo,
  con nombres, placeholders y plurales alineados. Un nombre de string vive en un solo módulo.
- Las strings propias se leen con `com.bookverse.contacts.feature.<nombre>.R`; las compartidas, con
  `com.bookverse.contacts.core.ui.R` importado como `CoreUiR`. `:app` solo conserva recursos del
  manifest (tema, ícono, previews de widgets y configs `xml/`).
- No ampliar allowlists de localización para ocultar traducciones ausentes.

## 5. Playbooks

Los cambios de UI, Room y Telecom tienen su skill: `localized-ui`, `room-migration` y
`telecom-change` (§8). Para el resto:

- **Navegación, shortcut o widget.** Cambiar juntos `NavigationViewModel`, `NavigationItem` o
  `SecondaryScreen` y `MainTabsScaffold` o su renderer. Si la entrada es externa, revisar los extras
  de `MainActivity`, el manifest, los PendingIntents y Back. Probar la selección, el deep link o el
  dispatch que cambió.
- **Permisos e integración Android.** Pedir permisos en contexto con `PermissionUtils` o el patrón
  existente; modelar granted, denied, rationale, permanently denied y capability unavailable, y
  probar el retorno desde Settings. Un permiso nuevo en el manifest exige revisar la política de
  Play y `PLAY_DATA_SAFETY.md`.
- **Seguridad, vault o contenido protegido.** No exponer contenido antes de autenticar ni dejarlo
  en logs, screenshots o estado global. Respetar `passwordManagerEnabled` y la cancelación o el
  lockout del prompt. Probar éxito, fallo, cancelación, datos corruptos y migración.
- **Worker, reminder o receiver.** Los workers son idempotentes, usan unique work y toleran
  reintentos, reinicio y cambios de hora o zona. La decisión determinista se separa del scheduling
  para probarla en JVM.
- **Release o build logic.** Leer `SETUP.md`, la especificación progresiva y las guardas de
  signing. No usar ni modificar keystores reales en el repositorio; las credenciales se resuelven en
  este orden: variables de entorno, `keystore.properties`, `local.properties` y
  `gradle.properties`, y las tareas release fallan si el signing está incompleto. Mantener
  separadas las distribuciones `community` y `play` y el benchmark no publicable. No relajar lint,
  privacidad, metadata ni budgets para hacer pasar una release.

## 6. Validación

`./scripts/check.sh` es el comando único: corre las guardas de `scripts/`, los casos de los hooks y
las tareas Gradle de los módulos cambiados desde `origin/main`, igual que
`.github/workflows/pr-checks.yml`. `--guards` omite Gradle (segundos) y `--full` corre todos los
módulos. Cada fallo nombra la convención o el documento que hay que seguir.

| Cambio | Validación mínima |
| --- | --- |
| documentación o harness | `./scripts/check.sh --guards` y revisión de enlaces/rutas |
| Kotlin o lógica de dominio | `./scripts/check.sh` o los unit tests del módulo afectado |
| UI/Compose | unit tests aplicables, `./gradlew assembleCommunityDebug` y Compose tests relevantes |
| formato Kotlin y convenciones `funphone:*` | `./gradlew ktlintCheck :ktlint-rules:test` |
| Android/manifest/feature boundaries | guards específicos de `scripts/` y `./gradlew lintCommunityDebug` (`verify-lint-ratchet.sh` exige cero errores y un techo de warnings) |
| Room | build que exporte schemas + tests de migración instrumentados |
| Telecom | `./scripts/verify-telecom-contract.sh`, unit tests y `TELECOM_REGRESSION_MATRIX.md` |
| privacidad o dependencias | `./scripts/verify-zero-collection.sh` y revisión de `PRIVACY_DATA_FLOW.md` |
| release Play | gates de la especificación progresiva y tareas release guardadas (`assembleRelease` requiere credenciales de signing) |

`ktlintFormat`, los formatters globales, `clean` y la suite instrumentada completa pueden alterar
o bloquear trabajo ajeno: usa la validación más enfocada que demuestre el cambio.

## 7. Terminado

Resuelve los hechos leyendo el repositorio y pregunta solo por intención o tradeoffs reales. Un
cambio está terminado cuando:

- hace lo pedido sin ampliar el alcance;
- incluye pruebas proporcionales a la lógica o los flujos que cambió, primero JVM;
- deja schemas, recursos y documentación sincronizados con el código; un documento con versión
  `.es.md` cambia en los dos idiomas, con las mismas secciones en el mismo orden;
- pasa la validación de §6, o dice por qué no pudo ejecutarse;
- no trae secretos, artefactos, archivos temporales ni cambios ajenos.

La respuesta final resume qué cambió y dónde, qué se validó y con qué resultado, qué no se ejecutó
y por qué, y los riesgos o la verificación manual pendiente.

## 8. Harness del agente

El harness vive versionado en el repositorio y tiene una sola fuente por pieza:

| Pieza | Dónde vive |
| --- | --- |
| reglas para agentes | este `AGENTS.md`; `.github/instructions/copilot-instructions.md` y `.github/agents/FunPhoneDev.agent.md` solo remiten aquí |
| skills | `.agents/skills/`; `./scripts/link-agent-harness.sh` las enlaza en `.claude/skills`, `.github/skills` y `.opencode/skills`, que no se versionan |
| hooks de Claude Code | `.claude/settings.json` y `scripts/agent-hooks/`, con sus casos en `scripts/agent-hooks/test-hooks.sh` |

Los hooks de Claude Code:

- **Bloquean** imprimir o exportar el entorno, leer archivos de firma o credenciales locales,
  `--force`, push directo a `main`, `--no-verify` y `fallbackToDestructiveMigration`, y que una
  edición añada al catálogo o a un `*.gradle.kts` dependencias de DI, analítica, crash reporting o
  tracking.
- **Piden confirmación** para commit, push, `gh pr create|merge`, `reset --hard`, `clean -f`,
  `./gradlew clean` y `ktlintFormat` (reglas 1 y 2).
- **Informan después de editar** con los guards rápidos de `scripts/` que corresponden al archivo
  tocado. No bloquean: un cambio a medias, como una string que aún no está en todos los idiomas,
  puede seguir.
- **Comprueban al terminar**: si el checkout tiene cambios, el hook Stop corre
  `./scripts/check.sh --guards` y, si falla, devuelve los errores una sola vez para corregirlos o
  explicarlos en la respuesta.
- Al iniciar sesión enlazan las skills con `link-agent-harness.sh`.

Cuando un hook te bloquee, sigue el documento que nombra el mensaje en lugar de buscar un comando
equivalente.

- Una convención que el código puede comprobar es una regla, no un párrafo: vive en `:ktlint-rules`
  o en un guard de `scripts/`, nombra su documento de `docs/conventions/` y la línea que la define
  en este manual lleva `Enforced by: <herramienta> · <regla>`.
- Skills: `create-rule` (convertir una convención en regla), `git-commit`, `create-pull-request`,
  `create-plan` e `implement-plan-phase` (planes por fases en `docs/plans/`), y los playbooks
  `room-migration`, `telecom-change` y `localized-ui`.
- Cuando el usuario te corrija una convención, propón `create-rule` para que no vuelva a pasar.
- Las skills de `.agents/skills/` son específicas de Fun Phone. Una skill genérica que contradiga
  este manual (DI con Hilt, Retrofit, estándares de Java) no entra.
