# Llevar el núcleo de teléfono de Fun Phone a nivel world class: evidencia real, CI con emulador, Telecom modular y escala

Revisión del 2026-12-20 sobre `main` (3.22.9, build 289, Room 33), hecha por lectura del código,
el manifest, los documentos y los workflows. Nada se ejecutó en dispositivo. El plan ordena las
recomendaciones de esa revisión: primero probar lo que ya existe, después automatizar esa prueba,
después reordenar el código para que cambie con menos riesgo, y solo al final añadir funciones.

## Estado al 2026-12-30

El código del plan está terminado en el PR #128, al día con `main` (3.22.20 más lo pendiente de
publicar). Nada de esto ha salido en una versión: el mantenedor decidió publicarlo cuando todas las
fases estén implementadas y validadas en dispositivo.

| Fase | Código | Qué falta |
| --- | --- | --- |
| 1. Evidencia de llamadas reales | Cuatro arreglos en el PR | Hoja completa en el Moto el 2026-12-30: pasan UPG, M01 a M10 y APP |
| 2. Emulador en CI | En `main` (#126); el de API 29, en el PR y en verde | Nada |
| 3. Documentos con una sola fuente | En el PR | Nada |
| 4 y 5. Telecom en `:feature:calls` | En el PR | Nada |
| 6 y 7. Historial, bloqueo e importación con su ViewModel | En el PR | Nada |
| 8. Lista de contactos rápida | En el PR | La cifra en un teléfono |
| 9 y 10. Notas por llamada | Descartadas | Nada |
| 11. Tablets y plegables | En el PR | Revisión en un plegable real, si hay acceso |
| 12. Buzón de voz visual | Investigación cerrada: no seguir | Nada; comprobar OMTP con la SIM propia es opcional |

Orden propuesto para cerrar: CI en verde en el PR, pasar la hoja en el Moto con la build del PR y
corregir lo que falle (las tres cosas, hechas el 2026-12-30); quedan fusionar y preparar la versión. El PR no se fusiona antes de la pasada
manual porque las versiones salen de `main` casi a diario y se llevarían el traslado de Telecom sin
probar. Los seguimientos no bloquean la versión. Mientras el PR siga abierto,
cada cambio de `main` en llamadas o contactos obliga a repetir la fusión y a revisar la hoja.

## Punto de partida

| Tema | Hecho comprobado en el repositorio |
| --- | --- |
| Matriz Telecom | `TELECOM_REGRESSION_MATRIX.md` se revisó por última vez el 2026-07-24; TEL-M01–M10 están en `PLANNED` en todas las filas de dispositivo y Samsung está `BLOCKED` |
| CI | `pr-checks.yml` y `android.yml` no arrancan un emulador: los 86 archivos de `androidTest` y `scripts/smoke-emulator-incoming-call.sh` solo corren en local |
| Telecom | 19 archivos en `app/.../service/`, más `ui/screens/calls/`, `ui/viewmodel/calls/`, `IncomingCallActivity`, `PhoneActions`, `InCallNavigator` y `ProximitySensorManager`, todos en `:app`; `domain.call` está repartido entre `:core:ui` (21 archivos) y `:app` (8) |
| `ContactsViewModel` | 1.702 líneas, exactamente en su techo; mezcla contactos, perfil, selección, importación, bloqueo, compartir y el historial de llamadas (20 usos de `CallLog.Calls`) |
| Historial | El registro de llamadas ya se pagina de 150 en 150 (`CALL_LOG_PAGE_SIZE`). `RecentOperationDao.getLocalOperations()` no tiene límite |
| Contactos | `ContactRepository.getContacts()` lee la agenda completa con todos los campos y resuelve la foto de cada contacto antes de mostrar la lista |
| Pantallas grandes | No hay ninguna decisión de layout por ancho de ventana en `:app`; el PRD declara soporte de pantallas grandes |
| Documentos | El PRD dice 3.21.1 / 270 y la especificación de releases 3.20.2 / 262 con Room 30 |

## Decisiones

- **Las fases 1 y 2 van antes que cualquier refactor**: mover Telecom de módulo sin una matriz
  pasada ni tests instrumentados en CI no deja forma de saber si algo se rompió. Descartado:
  empezar por la modularización, que es lo más cómodo de hacer sin dispositivo.
- **La fase 1 la ejecuta el mantenedor**: exige llamadas reales con SIM, Bluetooth y pantalla
  bloqueada. El agente prepara la hoja de registro y corrige lo que falle; no marca filas.
- **El emulador en CI corre en `push` a `main`, en ramas `release/*` y a demanda, no en cada PR**:
  son 15–25 minutos por ejecución y `main` exige el check `validate`, que debe seguir siendo
  rápido. Descartado: añadirlo como check obligatorio de PR desde el primer día; se reconsidera
  cuando lleve dos semanas estable.
- **Un nivel de API al principio (35) y el 29 después**: Android 15 es el entorno de referencia de
  `QUALITY_RELEASE_GATES.md`; el 29 cubre la ruta `CallAudioState` y se añade cuando el job sea
  estable. Descartado: matriz completa de entrada, que multiplica los fallos intermitentes.
- **Telecom pasa a `:feature:calls` sin cambiar ningún package ni nombre de clase**: Android guarda
  por nombre `FunPhoneInCallService`, `IncomingCallService`, `OngoingCallService`,
  `FunPhoneCallScreeningService`, `CallActionReceiver`, `MissedCallsNotificationReceiver` e
  `IncomingCallActivity`. Solo cambia el módulo Gradle; el manifest sigue en `:app` con los mismos
  nombres. Descartado: aprovechar para renombrar a `com.bookverse.contacts.feature.calls`.
- **La extracción va en dos fases**: primero lo que no tiene UI ni componentes Android registrados
  (repositorio, controlador, políticas, acciones), luego servicios, activity y pantallas. Cada una
  compila y se valida sola.
- **`:feature:calls` no depende de `:app` ni de `:feature:contacts`**: lo que hoy importa de `App`,
  `MainActivity`, `ContactsViewModel` y `ContactRepository` entra por `AppEntryPoints` y por las
  interfaces de `domain.call` que ya existen (`CallContactLookup`). Justificación: encapsulación,
  tests JVM del módulo sin arrastrar `:app` y builds incrementales más cortos.
- **El historial sale de `ContactsViewModel` a un `CallHistoryViewModel` en `:feature:dialer`**:
  la pantalla ya vive allí y ese módulo no depende de `:feature:contacts`. El nombre del contacto
  llega por una interfaz de dominio. Descartado: seguir extrayendo coordinadores dentro del mismo
  ViewModel, que baja líneas pero no responsabilidades.
- **Escala de contactos: medir, y después una proyección ligera, no Paging 3**: el índice
  alfabético, la búsqueda y el T9 necesitan el conjunto completo en memoria; paginar el proveedor
  los rompería y añade una dependencia. La lista carga solo id, nombre, foto, teléfono principal y
  favorito; el detalle carga el contacto completo. Descartado: `androidx.paging`.
- **Notas por llamada antes que buzón de voz visual**: las notas son locales, se prueban en JVM y
  emulador y encajan con la promesa local-first. El buzón visual depende de que el operador soporte
  OMTP, pide `READ_VOICEMAIL`/`ADD_VOICEMAIL` y revisión de la política de Play, y no se puede
  validar sin SIM. Queda como investigación con decisión de seguir o no (fase 12).
- **La nota se asocia al número normalizado y a la fecha de la llamada, no al id de `CallLog`**: los
  ids del registro del sistema cambian al restaurar el teléfono y no existen para las operaciones
  locales.
- **Layouts adaptativos sin dependencia nueva**: una política pura clasifica el ancho en compacto,
  medio y expandido a partir de `LocalWindowInfo`. Descartado: `material3-adaptive`, por la regla 3.
- **Las versiones salen de los documentos que las duplican**: AGENTS.md pide no repetir lo que ya
  tiene fuente ejecutable. El PRD y la especificación remiten a `release.properties`.
- **Sin funciones nuevas hasta cerrar la fase 2**: es el ciclo de estabilización que recomienda la
  revisión. Las correcciones de errores siguen entrando.

## Fases

### Fase 1: hay evidencia de llamadas reales en dos teléfonos

- [ ] Contratos: hoja de ejecución de TEL-M01–M10 con el resultado esperado por fila, lista para
  rellenar (hecha y revisada el 2026-12-30); fila nueva en «Evidence record» por dispositivo; estado de «Required OS/OEM release
  rows» actualizado; el seguimiento T6 de la auditoría (timbre con No molestar y contactos
  destacados) se añade como observación de TEL-M03.
- [ ] Files: `TELECOM_REGRESSION_MATRIX.md`; correcciones en `app/.../service/` solo si una fila
  falla, cada una con su test.
- [ ] Tests: los de cada corrección que salga de un `FAIL`; ninguno si todo pasa.
- [x] Validation: Telecom (`./scripts/verify-telecom-contract.sh`, unit tests de `:app`) y
  `./scripts/check.sh --guards`.
- [ ] Manual (mantenedor): TEL-M01–M10 en el Moto g34 5G con Android 15 y en un Pixel o AOSP
  actual, con SIM real, auriculares Bluetooth y pantalla bloqueada. Samsung sigue `BLOCKED` hasta
  tener acceso. Sin números, nombres ni capturas con datos personales en el registro.

Estado (2026-12-21): la hoja está en `TELECOM_REGRESSION_MATRIX.md`, con TEL-M01 y M02 en `PASS`
sobre `main`. El resto de las filas, la fila de «Evidence record» y el estado de «Required OS/OEM
release rows» se rellenan en la pasada manual final (ver «Decisiones que cambiaron al
implementar»). No hay Pixel: esa fila sigue `PLANNED`.

### Fase 2: cada cambio en `main` pasa por un emulador

- [x] Contratos: workflow `instrumented.yml` con disparadores `push` a `main`, `pull_request` por
  rutas y `workflow_dispatch`; arranca un emulador API 35 con KVM, corre
  `connectedCommunityDebugAndroidTest connectedDebugAndroidTest`, instala `communityDebug` y corre
  `scripts/smoke-emulator-incoming-call.sh`; sube el informe de tests solo si falla. Las filas
  TEL-A01 y TEL-A08 de la matriz nombran el workflow.
- [x] Files: `.github/workflows/instrumented.yml`, `scripts/smoke-emulator-incoming-call.sh`,
  `TELECOM_REGRESSION_MATRIX.md`, `QUALITY_RELEASE_GATES.md`, `CHEATSHEET.md`,
  `docs/DEVELOPMENT.md`.
- [x] Tests: el propio job; un test instrumentado que hoy sea inestable se corrige, no se desactiva.
- [x] Validation: documentación y harness (`./scripts/check.sh --guards`).
- [x] Validation: tres ejecuciones verdes seguidas del workflow antes de dar la fase por terminada.
- [x] Seguimiento dentro de la fase, cuando el job sea estable: segundo emulador API 29
  (2026-12-30: en verde en `438a13bf`, con 374 tests y el smoke de llamada).

### Fase 3: los documentos dicen lo mismo que el código

- [x] Contratos: el PRD y `FUN_PHONE_PROGRESSIVE_RELEASE_SPEC.md` dejan de fijar versión, build y
  versión de Room y remiten a `release.properties` y a `AppDatabase.kt`;
  `scripts/verify-doc-sources.py` falla si una línea de estado actual vuelve a fijar un valor o si
  los niveles de SDK del PRD difieren de `release.properties`.
- [x] Contratos: el PRD corrige «pantallas grandes» según lo que la fase 11 entregue (se hace en
  esa fase). Hecho el 2026-12-21: §4.5 nombra las tres clases de ancho, la barra lateral, los dos
  paneles y el ancho máximo en llamada, y dice que no hay soporte de posturas ni de bisagra.
- [x] Files: `PRD.md`, `FUN_PHONE_PROGRESSIVE_RELEASE_SPEC.md`, `QUALITY_RELEASE_GATES.md`,
  `scripts/verify-doc-sources.py`, `scripts/check.sh`, `.github/workflows/android.yml`,
  `docs/conventions/single-source-versions.md`, `docs/conventions/README.md`, AGENTS.md §2.
- [x] Tests: el guard corre siete casos propios (rojos y verdes) antes de revisar el repositorio, y
  falla con siete líneas sobre los documentos anteriores.
- [x] Validation: documentación (`./scripts/check.sh --guards`, revisión de enlaces y rutas).

### Fase 4: el estado y las reglas de llamada viven en `:feature:calls`

- [x] Contratos: módulo `:feature:calls` con `funphone.android.library.compose`, dependiente de
  `:core:ui`; se mueven, con su package intacto, `CallRepository`/`DefaultCallRepository`,
  `CallController`, `TelecomCallActions`, `AudioRouteRequestPolicy`, `CallRinger`,
  `MissedCallContactLookup` e `IncomingCallKeyPolicy`; `CallEndpointSource` es la interfaz por la
  que `CallController` lee los endpoints de audio del servicio; `AppContainer` sigue creando las
  instancias.
- [x] Files: `settings.gradle.kts`, `feature/calls/build.gradle.kts`, `app/build.gradle.kts`,
  `app/.../service/FunPhoneInCallService.kt`, `scripts/verify-feature-boundaries.sh`,
  `scripts/verify-quality-contract.sh`, AGENTS.md §3. `scripts/ci-affected-modules.py` lee los
  módulos de `settings.gradle.kts` y no cambia.
- [x] Tests: `TelecomCallActionsTest`, `CallControllerMuteTest`, `AudioRouteRequestPolicyTest`,
  `CallRingerTest` e `IncomingCallKeyPolicyTest` se mueven con sus clases; un caso nuevo en
  `verify-feature-boundaries.sh` impide a `:feature:calls` importar `App`, `MainActivity`,
  `integration`, `data.repository` o `ContactsViewModel`.
- [x] Validation: Kotlin (`./scripts/check.sh`), Telecom (`verify-telecom-contract.sh`), build
  `./gradlew assembleCommunityDebug`, y el workflow de la fase 2 en verde (2026-12-21, entre otras
  en `4811748f`).

### Fase 5: los servicios y las pantallas de llamada viven en `:feature:calls`

- [x] Contratos: se mueven `FunPhoneInCallService`, `IncomingCallService`, `OngoingCallService`,
  `FunPhoneCallScreeningService`, `CallActionReceiver`, `MissedCallsNotificationReceiver`,
  `CallNotificationManager`, `IncomingCallActivity`, `ui/screens/calls/`, `ui/viewmodel/calls/`,
  `InCallNavigator`, `ProximitySensorManager`, `WakeUpHelper`, `CallDisplayNameHelper`,
  `GradientUtils` y los cinco auxiliares `internal` que quedaron en la fase 4, sin cambiar package
  ni nombre; el manifest de `:app` no cambia; el retorno a `MainActivity` pasa por `AppEntryPoints`
  y lo que da el contenedor entra por `CallDependencies`, que `App` implementa; las strings de
  llamada se quedan en `core/ui`.
- [x] Files: `feature/calls/src/...`, `feature/calls/build.gradle.kts`,
  `feature/calls/.../service/CallDependencies.kt`, `.../ui/navigation/CallEntryContract.kt`,
  `app/.../App.kt`, `app/.../integration/AppCallDependencies.kt`,
  `app/.../navigation/LaunchIntentTrustPolicy.kt`, `core/ui/.../ui/system/SystemBars.kt`,
  `core/ui/.../ui/activities/LocalizedAppCompatActivity.kt`, `scripts/verify-telecom-contract.sh`,
  `scripts/verify-accent-color-contract.sh`, `scripts/verify-feature-boundaries.sh`,
  `.editorconfig` (rutas del baseline), `.github/workflows/instrumented.yml`, AGENTS.md §3.
- [x] Tests: 14 archivos de test JVM de llamadas pasan a `:feature:calls` (121 tests en el módulo);
  `CallSheetsTest` pasa a su `androidTest`; `InCallControlGridTest` y `TelecomManifestContractTest`
  siguen en `:app`.
- [x] Validation: Telecom completo, `./gradlew lintCommunityDebug`, workflow de la fase 2
  (2026-12-21: guards de Telecom, lint dentro del ratchet y `instrumented.yml` con el smoke de
  llamada entrante en verde en `4811748f`).
- [ ] Manual (mantenedor): TEL-M02, M03, M04, M08 y M09 en un dispositivo físico, y una
  actualización sobre la versión publicada para confirmar que el marcador predeterminado y el
  screening siguen activos sin volver a concederlos.

### Fase 6: el historial tiene su propio ViewModel

- [x] Contratos: `CallHistoryViewModel` en `:feature:dialer` con `CallHistoryUiState` inmutable
  (operaciones locales, registro paginado, selección, cargando, hay más) y efectos por
  `SharedFlow`; `CallLogSource` como interfaz sobre `CallLog.Calls` y `HistoryContactNames` como
  interfaz de dominio que `:app` implementa con `ContactRepository`; `RecentOperationDao` gana una
  consulta con límite y desplazamiento; `ContactsViewModel` pierde `_callLogs`,
  `_localOperations`, `_selectedRecentOperations`, la carga paginada y `deleteCallLogs`; su techo en
  `verify-quality-contract.sh` baja al tamaño resultante.
- [x] Files: `feature/dialer/.../history/CallHistoryViewModel.kt`, `HistoryScreen.kt`,
  `feature/contacts/.../ContactsViewModel.kt`, `core/database/.../RecentOperationDao.kt`,
  `app/.../integration/AppContainer.kt`, `app/.../navigation/` donde se cablea la pantalla,
  `feature/widgets/.../RecentCallsWidget.kt` si comparte la fuente, `scripts/verify-quality-contract.sh`.
- [x] Tests: `CallHistoryViewModelTest` (primera página, cargar más, fin de datos, borrar de las dos
  fuentes, refresco en `ON_RESUME`) con fuentes falsas; los tests de `HistoryProjection` no cambian.
- [x] Validation: Kotlin (`./scripts/check.sh`), UI (`assembleCommunityDebug`, Compose tests de
  historial), sin cambio de esquema Room (solo una consulta nueva).

### Fase 7: bloqueo e importación salen de `ContactsViewModel`

- [x] Contratos: `BlockedNumbersViewModel` (lista, bloquear, desbloquear, deshacer) y
  `ContactImportViewModel` (importación JSON y su resultado) en `:feature:contacts`, con sus
  factories en `AppContainer`; `ContactsViewModel` queda con lista, perfil, selección, favoritos y
  edición; techo nuevo en el guard.
- [x] Files: `feature/contacts/.../viewmodel/`, las pantallas de ajustes y contactos que consumen
  esos flujos, `AppContainer.kt`, `scripts/verify-quality-contract.sh`,
  `QUALITY_RELEASE_GATES.md` (tabla FP-201).
- [x] Tests: un test JVM por ViewModel nuevo; `BlockedNumberMatchPolicyTest` y
  `ContactImportPolicyTest` no cambian.
- [x] Validation: Kotlin (`./scripts/check.sh`), `assembleCommunityDebug`.

### Fase 8: la lista de contactos abre rápido con 10.000 contactos

- [x] Contratos: macrobenchmark de arranque y de scroll de la lista con una agenda sintética de
  10.000 contactos en el emulador, con la cifra de partida registrada antes de optimizar;
  `ContactRepository.getContactSummaries()` devuelve una proyección `ContactSummary` (`@Immutable`:
  id, lookup key, nombre, foto, teléfono principal, favorito, bloqueado); el detalle y la edición
  cargan el contacto completo por id; la búsqueda por campos secundarios (correo, nota, etiqueta)
  consulta el proveedor en lugar de la lista en memoria; el widget de favoritos usa la proyección
  (seguimiento C11 de la auditoría).
- [x] Files: `feature/contacts/.../ContactRepository.kt`, `ContactsViewModel.kt`,
  `ContactListScreen.kt`, `ContactSearchPolicy.kt`, `feature/widgets/.../FavoritesWidgetDataSource.kt`,
  `baselineprofile/.../CoreBenchmarks.kt`, `scripts/measure-core-performance.sh`,
  `QUALITY_RELEASE_GATES.md` (presupuesto nuevo).
- [x] Tests: `ContactSearchPolicyTest` ampliado (mismo ranking con la proyección);
  test instrumentado del proveedor que crea y limpia contactos propios; el macrobenchmark.
- [x] Validation: Kotlin, UI, y la comparación antes/después del benchmark en el mismo emulador.
- [ ] Manual (mantenedor): la lista, la búsqueda y el T9 en el teléfono propio.

### Fase 9: las notas por llamada se guardan (Room 34) — descartada

Descartada por el mantenedor el 2026-12-21 junto con la fase 10 (ver «Decisiones que cambiaron al
implementar»). Room sigue en 33.


- [ ] Contratos: entidad `CallNote` (id, número normalizado, fecha de la llamada, texto, creada,
  modificada) con índice por número; `CallNoteDao` (observar por número, por llamada, upsert,
  borrar); migración 33→34 que solo crea la tabla; schema `34.json` exportado; el backup completo
  incluye las notas con `@SerializedName` y un JSON antiguo sin ellas restaura bien.
- [ ] Files: `core/database/.../CallNote.kt`, `CallNoteDao.kt`, `AppDatabase.kt`,
  `core/database/schemas/.../34.json`, `feature/settings/.../BackupPayload.kt`,
  `AppBackupManager.kt`, `QUALITY_RELEASE_GATES.md` (DOM-07).
- [ ] Tests: `AppDatabaseMigrationTest` 33→34 conservando filas de las demás tablas;
  `BackupPayloadTest` de ida y vuelta y con JSON antiguo.
- [ ] Validation: Room (build que exporta el schema y tests de migración instrumentados, que ya
  corren en el workflow de la fase 2), skill `room-migration`.

### Fase 10: se puede escribir y leer una nota de cada llamada — descartada

Descartada por el mantenedor el 2026-12-21 (ver «Decisiones que cambiaron al implementar»).


- [ ] Contratos: `CallNotesRepository` y su interfaz de dominio; acción «Añadir nota» en el
  elemento del historial y en el detalle del contacto; al terminar una llamada, la notificación de
  llamada finalizada ofrece «Añadir nota» (ajuste para desactivarlo, apagado si el usuario no usa
  notas); el historial marca las llamadas con nota y la búsqueda las encuentra; el texto no se
  registra en `DiagnosticLog`; strings en los cinco idiomas; sheet con `ButtonSheetScaffold`.
- [ ] Files: `feature/dialer/.../history/`, `feature/calls/.../CallNotificationManager.kt`,
  `feature/contacts/.../ContactDetailsScreen.kt`, `feature/settings/.../SettingsSections.kt`,
  `core/ui/src/main/res/values*/strings.xml`, `PRD.md` (CD-011), `PRIVACY_DATA_FLOW.md`.
- [ ] Tests: `CallHistoryViewModelTest` (nota visible y buscable); política pura de a qué llamada
  se asocia una nota; Compose test del sheet a 200 % de fuente.
- [ ] Validation: UI (skill `localized-ui`, `verify-localization.sh`, `assembleCommunityDebug`),
  privacidad (`verify-zero-collection.sh`), Telecom por el cambio en la notificación.
- [ ] Manual (mantenedor): TEL-M09 y la nota tras una llamada real.

### Fase 11: tablets y plegables muestran dos paneles

- [x] Contratos: política pura `WindowWidthClass.from(widthDp)`; con ancho medio o expandido
  `MainTabsScaffold` usa una barra lateral en lugar del dock inferior; con ancho expandido
  Contactos e Historial muestran lista y detalle a la vez; la pantalla de llamada centra los
  controles con ancho máximo; `android:enableOnBackInvokedCallback` si los `BackHandler` existentes
  lo permiten sin cambios de comportamiento.
- [x] Files: `core/designsystem/.../WindowWidthClass.kt`, `app/.../navigation/MainTabsScaffold.kt`,
  `MainScreen.kt`, `feature/contacts/.../ContactListScreen.kt`, `feature/dialer/.../HistoryScreen.kt`,
  `feature/calls/.../InCallScreen.kt`, `scripts/run-adaptive-ui-matrix.sh`, `DESIGN.md`.
- [x] Tests: test JVM de la política; Compose tests de `MainTabsScaffold` en los tres anchos.
- [x] Validation: UI, `./gradlew lintCommunityDebug`, `run-adaptive-ui-matrix.sh` en emulador de
  tablet y de plegable.
- [ ] Manual (mantenedor): rotación y plegado en un dispositivo real si hay acceso.

### Fase 12: se decide con datos si hay buzón de voz visual

- [x] Contratos: documento de investigación con lo que exige la plataforma
  (`VisualVoicemailService`, `VoicemailContract`, permisos, política de Play para el marcador
  predeterminado), qué operadores de los usuarios actuales soportan OMTP, el impacto en
  `PLAY_DATA_SAFETY.md` y `PRIVACY_DATA_FLOW.md`, y una recomendación de seguir o no. Sin código de
  producto ni permisos nuevos en esta fase.
- [x] Files: `docs/plans/2026-12-21-visual-voicemail-research.md`.
- [x] Tests: ninguno.
- [x] Validation: documentación (`./scripts/check.sh --guards`).
- [ ] Manual (mantenedor): comprobar con la SIM propia si el operador entrega mensajes OMTP.

Resultado (2026-12-21): no seguir con un cliente de buzón visual. Ser cliente desplaza al del
sistema y obliga a implementar OMTP entero, con `SEND_SMS` (restringido en Play) y una conexión IMAP
en segundo plano que rompe la promesa local-first; no se puede validar en emulador, y ninguna
fuente pública muestra buzón visual en operadores de Colombia. En el Moto del mantenedor,
`dumpsys carrier_config` muestra `vvm_type_string` vacío y ningún paquete VVM del operador. Queda
como seguimiento fuera del plan que el historial muestre las filas `VOICEMAIL_TYPE` del registro
con un tipo propio en lugar de «desconocido»: es local, sin permisos nuevos y con test JVM.

## Decisiones que cambiaron al implementar

- **El workflow corre dos tareas, no una** (fase 2): `connectedCommunityDebugAndroidTest` solo
  existe en `:app` y `:feature:qr`, que tienen flavors; los 42 archivos de `androidTest` de los
  demás módulos corren con `connectedDebugAndroidTest`.
- **En pull requests se dispara por rutas, no por rama `release/*`** (fase 2): un filtro de rutas
  cubre el propio workflow (así el PR que lo añade se valida solo), el smoke, el código de llamada,
  el manifest, `core/database` y `release.properties`, que todo PR de release toca. Descartado:
  filtrar por nombre de rama, que no deja probar el workflow antes de fusionarlo.
- **El smoke espera con sondeo en lugar de `sleep` fijo** (fase 2): hasta 30 segundos
  (`SMOKE_WAIT_SECONDS`) a que aparezca la notificación y a que Telecom limpie la llamada, porque un
  emulador de CI sin aceleración gráfica es más lento que uno local.
- **La imagen es `google_apis`** (fase 2): trae el marcador de Google como titular previo del rol,
  que es el caso que el smoke restaura al terminar.
- **Un script corre la suite completa** (fase 2): `scripts/run-instrumented-suite.sh` usa
  `--continue` y ejecuta el smoke aunque fallen tests. En la primera ejecución Gradle se detuvo en
  el primer módulo con fallos y ni los módulos `feature` ni el smoke llegaron a correr.
- **La primera ejecución falló con 24 tests y se corrigieron los tests, no la app** (fase 2):
  - `AboutScreenTest` (6): el título de la sección y el botón comparten el texto «Support the
    project»; los tests los distinguen por si son clicables.
  - `ModernPagerTest` (7) y `WidgetLaunchRecreationTest` (3): buscaban las pestañas por texto y el
    dock Modern ya no muestra etiquetas por defecto (`NavigationLabelMode.DEFAULT = NEVER`).
  - `BackdropLifecycleTest` (2) y `SecondaryGlassScreensTest` (3): con `GlassEffects.AUTO` el
    cristal se apaga en dispositivos de menos de 5 GB de RAM, como el emulador de CI; los tests
    fijan `GlassEffects.ON`.
  - `ContactCrudFlowTest` (1): comprobaba el callback de guardado sin esperarlo.
  - `PasswordAuthDialogsTest` (1): 5 segundos no alcanzan para derivar el PIN (PBKDF2 con 600.000
    iteraciones) en un emulador de CI; la espera sube a 30.
  - `ModernChromeTest` (1, háptica al abrir la búsqueda): el test reutilizaba el estado de scroll
    de la barra Modern, que nace colapsada, al cambiar a Minimal, y la barra quedaba oculta. En la
    app cada estilo tiene su estado (`AppBarStateRegistry`); el test usa `key(style)`.
- **La segunda ejecución dejó 5 fallos y el smoke en verde** (fase 2). Los tres nuevos salieron al
  correr por primera vez los módulos `feature`:
  - `DialerModernLayoutTest` (2): esperaba 4 nodos clicables y hay 16, porque las 12 teclas del
    teclado exponen ahora la acción de clic para accesibilidad.
  - `ChecklistItemEditSheetTest` (1): el toque en «Copiar» llega mientras el teclado mueve el
    sheet; el test invoca la acción de clic por semántica. Confirmado en el emulador Test_Automation
    el 2026-12-21 con la suite local completa (313 tests, junto con los 7 de
    `PasswordAuthDialogsTest` y su espera de 30 segundos para el PIN).
  - `ModernPagerTest.selectedLabelKeepsContrastOnUniformGlass` (1): el test suponía que la etiqueta
    seleccionada lleva el acento y tomaba como fondo el píxel neutro más oscuro. Hoy la etiqueta
    seleccionada es `onSurface` (#161618) y solo el icono lleva el acento, así que el «fondo» que
    medía era la propia etiqueta (1,75:1). Los colores medidos en CI lo confirmaron: icono #224265,
    etiqueta #161618, cristal claro. El test muestrea ahora el cristal de la lente y exige 4,5:1
    tanto al icono como a la etiqueta. No hay problema de contraste en la app.
- **Cada ejecución deja evidencia** (fase 2, pedido por el mantenedor): un resumen en la página de
  la ejecución (`scripts/summarize-instrumented-results.py`: tests por módulo, tests fallidos,
  build del emulador y resultado del smoke) y el artefacto `instrumented-evidence` con los informes,
  siempre y con 7 días de retención. Si el smoke falla se añaden los volcados de Telecom,
  notificaciones y logcat, que solo contienen la llamada sintética. Sustituye a «sube el informe
  solo si falla».
- **Primera ejecución verde** (fase 2, 2026-12-21, commit `fef1370`): 313 tests instrumentados en
  12 módulos sin fallos y el smoke de llamada entrante en verde, en unos 26 minutos sobre un
  emulador Android 15. Es la quinta ejecución del workflow y la primera de las tres seguidas que
  cierran la fase. Las ejecuciones siguientes llegan solas con cada push que toque sus rutas.
- **El guard es un script nuevo, no parte de `verify-release-metadata.sh`** (fase 3): ese script
  necesita el manifest que genera Gradle y no corre en `check.sh --guards`.
  `scripts/verify-doc-sources.py` corre en los guards y en `android.yml`.
- **Los registros fechados conservan su número** (fase 3): las secciones de un release concreto,
  las filas de evidencia y las auditorías con fecha describen lo que pasó ese día. El guard solo
  mira las líneas que afirman el estado actual.
- **El contrato congelado de Room en la especificación cambió de redacción** (fase 3): decía «Room
  remains at version 31», que ya no era cierto (va en 33). Ahora remite a `AppDatabase.kt` y admite
  un cambio cuando el paquete trae su migración y su test, que es lo que hace la fase 9.
  Confirmado por el mantenedor el 2026-12-21.
- **Quedan fuera** (fase 3): `PRIVACY_DATA_FLOW.md` («Audited target … 3.19.6», «Room stays at 30»)
  es una auditoría fechada y `play-listing/README.md` nombra las notas de 3.20.6. No están en la
  lista de archivos de la fase.
- **La ejecución en `main` tras fusionar la fase 2 falló por un test intermitente** (fase 2,
  2026-12-21, commit `ece4950`): 312 de 313 tests y el smoke en verde;
  `SettingsSheetsTest.backRemainsAValidDismissAction` falló con `RootViewWithoutFocusException`
  después de pasar en las dos ejecuciones anteriores. El test pulsaba Atrás sin esperar a que el
  sheet estuviera visible; ahora lo espera, como ya hacía el otro test del archivo que pulsa Atrás.
  Hipótesis sin confirmar en dispositivo. La cuenta de tres ejecuciones verdes seguidas empieza de
  nuevo.
- **La fase 4 mueve menos archivos de los previstos** (fase 4): `OngoingCallNotificationPolicy`,
  `TelecomCallerNamePolicy`, `CallerLookupDeadline`, `IncomingCallBlockCheck` y `SilencedCalls` se
  quedan en `:app` hasta la fase 5. Son `internal` y solo los usan los servicios que aún viven en
  `:app`; moverlos antes obligaría a hacerlos públicos durante una fase. `SilencedCalls` además usa
  `BlockedNumberMatchPolicy`, de `:feature:contacts`.
- **`CallRinger` se mueve ya** (fase 4): `CallController` lo usa y no depende de nada de `:app`.
- **`CallController` deja de conocer a `FunPhoneInCallService`** (fase 4): lee los endpoints por la
  interfaz `CallEndpointSource`, que el servicio implementa. `audioRouteFromPlatform` pasa de
  `internal` a público porque el servicio lo usa desde `:app`; vuelve a `internal` en la fase 5.
- **`UiCallEqualityTest` y los demás tests de `domain.call` que están en `:app` no se mueven**
  (fase 4): prueban clases de `:core:ui` y reubicarlos es otro cambio.
- **`:feature:calls` depende de `:feature:contacts` y `:feature:dialer`** (fase 5): cambia la
  decisión inicial de no depender de contactos. Los servicios usan `ContactRepository`,
  `BlockedNumberLookup`, `RecentOperationsRepository` y `ContactUtils` en el camino de cada
  llamada, y sustituirlos por interfaces cambiaría cómo se resuelve el nombre de quien llama, sin
  poder probarlo en un dispositivo. Mover sin cambiar comportamiento es el paso seguro; el mismo
  patrón ya existe en `:feature:widgets`. El guard de límites prohíbe ahora `App`, `MainActivity`,
  `integration`, `widget` y `security.autofill`, y ya no `data.repository` ni `ContactsViewModel`.
  Desacoplar contactos queda como seguimiento.
- **`CallDependencies` en lugar de leer `App.container`** (fase 5): las pantallas, la activity y las
  notificaciones obtenían el contenedor con un cast a `App`. Ahora piden una interfaz que `App`
  implementa con `AppCallDependencies`: repositorio de llamadas, búsqueda de nombre para perdidas,
  factories de ViewModel, llamada con SIM y registro de llamada conectada para la reseña.
- **Tres piezas compartidas bajan a `:core:ui`** (fase 5): `LocalizedAppCompatActivity` y
  `SystemBars.kt`, que usan también las activities de `:app`. Las constantes de entrada de
  notificación y `isCallSurfaceRequestFresh` pasan a `:feature:calls`, y `:app` las sigue usando.
- **El guard de Telecom fallaba en silencio con rutas viejas** (fase 5): la comprobación de
  `requestDismissKeyguard` hacía `grep` sobre archivos que ya no existían y pasaba. Ahora falla si
  falta alguno de los archivos que vigila.
- **No se comparó el manifest fusionado de release** (fase 5): el manifest de `:app` no cambia ni
  una línea y `:feature:calls` no declara componentes, así que los nombres son los mismos. Lint
  (`MissingClass`) y `TelecomManifestContractTest` en el emulador cubren que las clases existan.
- **El baseline de `no-code-comments` baja en dos entradas** (fase 5): `LocalizedAppCompatActivity`
  y `SystemBars.kt` llevaban un comentario de una línea; al moverlos se quitó el comentario y su
  entrada de `.editorconfig`, en lugar de trasladar la excepción.
- **`RejectWithMessageSheet` y `updateStatusBarContrast` pasan a públicos** (fase 5): `:app` los usa
  desde otro módulo (la activity de capturas de tienda y `MainActivity`).
- **Los módulos de test instrumentado corren de uno en uno** (fase 2, 2026-12-21): la ejecución del
  commit de la fase 4 falló diez tests de `:app` y `:feature:settings`, todos los que lanzan la
  `MainActivity` real, pulsan Atrás con Espresso o leen el portapapeles. El log muestra a Gradle
  ejecutando las tareas `connected…AndroidTest` de varios módulos a la vez sobre el único emulador,
  así que la activity de un módulo se ponía delante mientras el test de otro esperaba el foco de
  ventana. Es también la causa del fallo intermitente de `SettingsSheetsTest` en `main`, y no la
  espera que se le añadió entonces. `run-instrumented-suite.sh` pasa `--max-workers=1`.
- **`SettingsSheetsTest` pulsa Atrás por instrumentación** (fase 2, 2026-12-21): con los módulos ya
  en serie y la fase 5 dentro, la ejecución dio 312 de 313 y el smoke en verde;
  `backRemainsAValidDismissAction` volvió a fallar con `RootViewWithoutFocusException`. Correr en
  serie arregló los otros nueve fallos pero no este, así que tiene causa propia:
  `Espresso.pressBack()` busca una ventana raíz con foco y sin layout pendiente durante 10 segundos
  y no la encuentra con el sheet modal abierto. Los dos tests del archivo que pulsan Atrás envían
  ahora la tecla con `Instrumentation.sendKeyDownUpSync`, que no pasa por el selector de raíz de
  Espresso. Por qué la raíz no se estabiliza sigue sin determinar.
- **La fase 2 se cierra con tres ejecuciones verdes seguidas** (2026-12-21): desde el arreglo de
  `--max-workers=1`, `instrumented.yml` pasó en `965ee509`, `2a0d561a` y `319f0af8` (las ejecuciones
  canceladas por un push posterior no cuentan), y después en `main` con `ea611c46`. Entre medias
  falló una vez en la rama `release/3.22.11` (`0008203c`):
  `ExpenseQuickEntryTest.quickCaptureFillsTheFormAndSaves` con `saved` nulo, es decir, el clic en
  Guardar no llegó. El formulario es un `LazyColumn` con `imePadding()`: tras escribir en la captura
  rápida, el teclado se cierra con una animación que la sincronización de Compose no espera, y
  mientras tanto Guardar queda fuera de la parte visible y el clic se pierde. Los dos tests del
  archivo desplazan ahora hasta Guardar antes de pulsarlo (`performScrollTo`); la clase pasó 10 de
  10 veces seguidas en el emulador. Queda abierto el segundo emulador API 29.
- **El historial tiene tres pantallas, no una** (fase 6): además de `HistoryScreen`, el marcador
  (sugerencias) y el detalle del contacto (sus llamadas) leían `callLogs` y `localOperations` de
  `ContactsViewModel`, y el detalle vive en `:feature:contacts`, que no depende de
  `:feature:dialer`. El contrato `CallHistoryStore` y `CallHistoryUiState` viven en `:core:ui`;
  `CallHistoryViewModel` en `:feature:dialer` lo implementa y `:app` pasa la misma instancia a las
  tres pantallas y a la de perfil. `ContactDetailActivity` crea la suya. `DialerDirectory` y
  `CallHistoryDirectory` pierden los miembros de historial.
- **Tres fuentes, no dos** (fase 6): `CallLogSource` (con `AndroidCallLogSource` en
  `:feature:dialer`, que solo usa `ContentResolver`), `LocalHistorySource` y `HistoryContactNames`.
  Las dos últimas las implementa `:app` (`integration/CallHistorySources.kt`) porque
  `RecentOperationsRepository`, `ContactRepository` y la caché de contactos están en
  `:feature:contacts`. Los nombres se resuelven por lotes con la misma instantánea (perfil y
  contactos en caché) y las mismas claves de número que antes.
- **El historial local se pagina con un límite creciente, no con desplazamiento** (fase 6):
  `RecentOperationDao.observeLatestOperations(limit)` es un `Flow` y «cargar más» suma una página
  al límite, así una operación nueva aparece sin recargar. Con `LIMIT/OFFSET` cada página sería una
  consulta suelta y habría que recombinarlas a mano. Sin cambio de esquema.
- **Cambio de comportamiento acotado** (fase 6): las operaciones locales antes se cargaban todas; el
  detalle del contacto ve ahora las de las páginas cargadas (150 la primera), como ya pasaba con el
  registro de llamadas.
- **Sin efectos por `SharedFlow`** (fase 6): ninguna acción del historial produce hoy un evento de
  una sola vez; los avisos de borrado los muestra la pantalla al confirmar. Bloquear y desbloquear
  siguen en `ContactsViewModel` (fase 7).
- **`RecentCallsWidget` no cambia** (fase 6): hace su propia consulta al registro de llamadas.
- **`ContactsViewModel` baja de 1.702 a 1.393 líneas** (fase 6) y el techo del guard con él. Al
  editar un contacto actualiza sus operaciones locales leyéndolas del repositorio.
- **El bloqueo comparte estado con la lista de contactos** (fase 7): bloquear marca `isBlocked`
  en los contactos en memoria, con cambio optimista y vuelta atrás si falla. Para no hacer que un
  ViewModel dependa de otro, el estado vive en `BlockedNumbersStore`, una clase de datos única en
  `AppContainer` con la lista del sistema y los cambios pendientes. `BlockedNumbersViewModel` hace
  las acciones y sus avisos; `ContactsViewModel` solo escucha el store para marcar sus contactos.
  Descartado: escribir el estado en la caché de contactos, que pisaría los cambios optimistas que
  `ContactsViewModel` aún no ha guardado (favoritos, ediciones).
- **Sin «deshacer»** (fase 7): la app no tiene hoy deshacer al bloquear, y la fase no añade funciones.
- **Los avisos de bloqueo salen donde se hizo la acción** (fase 7): antes iban por el canal común de
  `ContactsViewModel`, que Ajustes no escuchaba. Ahora Historial, Detalle y Ajustes escuchan
  `BlockedNumbersViewModel.events`. Cambio visible: bloquear un número desde Ajustes muestra su aviso
  en Ajustes.
- **La importación JSON no recarga contactos a mano** (fase 7): `ContactImportViewModel` no conoce a
  `ContactsViewModel`; la recarga llega por `ContactsProviderObserver`, que ya refresca la lista
  cuando cambia el proveedor. `isImporting` de vCard sigue en `ContactsViewModel` y las pantallas lo
  combinan con el de JSON. La lista de contactos existentes para deduplicar sale de la caché.
- **`ContactsViewModel` baja de 1.393 a 1.233 líneas** (fase 7). Para no subir techos, la hoja de
  números bloqueados ligada al ViewModel pasa a `BlockedNumbersDialogs.kt`.

- **La fase 8 mide la carga del proveedor, no un macrobenchmark** (fase 8): `CoreBenchmarks` siembra
  la caché en modo limitado y nunca lee el proveedor de contactos, que es lo que la fase optimiza.
  `ContactRepositoryProviderTest` crea sus propios contactos en el proveedor y los borra al
  terminar. Siempre comprueba los campos de la lista con 20 contactos, y con
  `-e contactScale 10000` mide `getContacts()` tres veces. En el emulador Test_Automation (Android
  15, 10.014 contactos): mediana de 3.249 ms antes y 1.649 ms después (corridas 2.086, 1.649 y 1.413
  ms). Queda como PERF-07 en `QUALITY_RELEASE_GATES.md`; falta la cifra en un teléfono.
- **Sin `ContactSummary`: la consulta pide solo los campos que se leen** (fase 8): el plan pedía una
  proyección con teléfono principal, pero el T9 y la búsqueda del nombre de quien llama
  (`ContactsCallContactLookup`) usan todos los teléfonos, el pastel de cumpleaños de la lista usa la
  fecha, y la búsqueda usa correo, notas y empresa. Quitar esos campos cambiaría lo que la app
  encuentra. En su lugar, `getContacts()` pasa a la librería `include(CONTACT_LIST_FIELDS)`, los
  quince campos que `toAppContact` ya leía, y deja de traer direcciones, mensajería, relaciones,
  apodos, SIP, grupos y fotos. El `Contact` resultante es el mismo, así que el detalle, la edición y
  la búsqueda no cambian y `ContactSearchPolicyTest` no necesita casos nuevos.
- **Dos ahorros más, sin cambiar el resultado** (fase 8): el nombre del archivo de foto local se
  calcula sin `String.format` (`toLowerHex`, con un test que lo compara con el formato anterior) y la
  carpeta de fotos se lista una vez por carga en lugar de consultar dos archivos por contacto
  (`contactPhotoResolver`).
- **El widget de favoritos pide solo los destacados** (fase 8, seguimiento C11):
  `getFavoriteContacts()` usa la misma proyección con `where(Starred = true)` en vez de leer toda la
  agenda y filtrar.
- **Las notas por llamada se descartan** (fases 9 y 10, 2026-12-21): el mantenedor las probó
  sobre el papel y no les ve utilidad propia: lo que se anotaría de una llamada cabe en las notas
  que la app ya tiene. Los commits `96e0eecb` (tabla `call_notes`, Room 34, backup) y `319f0af8`
  (hoja, marca en el historial, búsqueda) se revirtieron en el PR #128 antes de cualquier release,
  así que Room vuelve a 33 sin que ninguna instalación publicada haya tenido la versión 34. Una
  instalación de prueba que abrió la base en 34 hay que desinstalarla o borrarle los datos. La
  fase 12 sigue siendo independiente: el buzón de voz visual no dependía de las notas.
- **Una sola pasada manual, sobre el plan terminado** (fase 1, 2026-12-21, pedido por el
  mantenedor): en lugar de una columna para `main` y otra para cada fase, la hoja tiene una columna
  para la build final del PR #128, más la prueba de actualización (UPG) y una fila APP para lo que
  cambiaron las fases 6 a 8 fuera de la llamada. TEL-M01 y M02 quedan como base en `main`. Al
  instalar para un test, una build anterior del PR se instaló también en el Moto sin desinstalar
  (Gradle instala en todos los dispositivos conectados); el rol de marcador siguió en Fun Phone,
  pero la UPG que cuenta es la de la build final.
- **El marco adaptativo es un composable aparte** (fase 11): `MainTabsScaffold` necesita una
  docena de ViewModels, así que el cambio de ancho vive en `AdaptiveTabsFrame` (barra lateral o
  dock, FAB y contenido) y se prueba en los tres anchos con `AdaptiveTabsFrameTest`, con la barra
  lateral y `ListDetailLayout` reales. `MainTabsScaffold` recibe `widthClass` y un `detailPane`.
- **Dos paneles sin nuevo destino de navegación** (fase 11): en ancho expandido, tocar un contacto
  en Contactos o Historial asigna `selectedContact` sin abrir `SecondaryScreen.DETAIL`, y
  `ContactDetailPane` reutiliza `ContactDetailsScreen` con su propia ruta de barra
  (`contact_detail_pane`) para no compartir el estado de scroll con la lista. Atrás cierra el
  detalle antes que la pestaña. Editar sigue abriendo la pantalla completa. Favoritos y el detalle
  abierto desde otras pantallas no cambian. El elemento elegido no se resalta en la lista: queda
  como mejora.
- **La barra lateral sigue las reglas de labels del dock** (fase 11): Minimal y Retro siempre
  muestran labels; Moderno, según `NavigationLabelMode`. El FAB de marcar pasa a su cabecera.
- **`enableOnBackInvokedCallback` se activa** (fase 11): ninguna activity sobrescribe
  `onBackPressed` ni maneja `KEYCODE_BACK` (`IncomingCallKeyPolicy` solo reacciona a volumen), y
  con `targetSdk` 37 ya es el comportamiento por defecto en Android 16. Solo cambia Android 13–15,
  donde aparece la animación de Atrás predictivo.
- **La pantalla de llamada ya limitaba sus controles** (fase 11): la cuadrícula tenía 420 dp y la
  tarjeta en espera 480 dp; ahora todo el contenido se centra con 560 dp en vertical y 960 dp en
  horizontal.
- **Validación en emulador de tablet; el plegable, por tamaño** (fase 11, 2026-12-21): se creó el
  AVD `FunPhone_Tablet` (Android 15, 2560×1600 a 320 dpi, 1280×800 dp). El AVD de plegable no
  arrancó (quedaba `offline`), así que los anchos de un plegable abierto se probaron en la tablet
  con `wm size` y `wm density`: 701 dp en vertical da barra lateral y una lista, 841 dp en
  horizontal da dos paneles. No se simula la bisagra ni el cambio de postura. En la tablet, la lista
  con el panel vacío, el detalle al tocar un contacto y Atrás que cierra el detalle se revisaron a
  ojo. `run-adaptive-ui-matrix.sh` pasó los escenarios medio (alemán) y expandido (fuente al 200 %)
  en la tablet; en una primera corrida el escenario medio falló una vez en los tests de `:app` y
  pasó al repetirlo. El escenario horizontal compacto falla en `BlockedNumbersDialogsTest`
  (`addingNumberReturnsItsSanitizedValue` y el de errores: el título y el error no quedan visibles
  a 360 dp de alto con fuente al 130 %), también en Test_Automation, con la hoja y el test iguales
  que en `main`: no lo trae este plan y queda como seguimiento.
- **La hoja de números bloqueados no cabía en horizontal compacto** (seguimiento de la fase 11,
  2026-12-21): a 360 dp de alto con fuente al 130 %, el contenido de la hoja superaba su altura
  máxima y la columna no se desplazaba, así que el botón «Añadir número» quedaba con 0 px de alto;
  el toque caía en el fondo y cerraba la hoja. Era un fallo real: en un teléfono en horizontal no se
  podía añadir un número. El estado vacío, el formulario y la confirmación viven ahora en una
  columna desplazable (`BlockedNumberSheetBody`); la lista ya tenía su `LazyColumn`. El test se
  desplaza hasta el botón antes de pulsarlo y cierra el teclado antes de comprobar cada error: con
  el teclado abierto en horizontal la hoja deja unos 45 dp de contenido bajo la cabecera, como
  cualquier hoja de la app. `run-adaptive-ui-matrix.sh` pasa sus cuatro escenarios en la tablet.
- **El PR #128 incorpora `main` hasta 3.22.17** (2026-12-26): veinte commits, varios de ellos en las
  pantallas de llamada (#131, #140, #143, #144 y #146). `CallScreenPolicy`, `CallScreenHost`,
  `CallScreenViewModel` e `IncomingCallAlertPolicy`, que nacieron en `:app`, pasan a
  `:feature:calls` con sus tests y sin cambiar de package. `EXTRA_ADD_CALL` vive en
  `CallEntryContract`; `IncomingCallScreenVisibility` pasa a público porque lo lee `MainActivity`. El
  abanico de favoritos (#147) registra WhatsApp en `CallHistoryStore`, porque la fase 6 quitó
  `addRecentOperation` de `ContactsViewModel`. La hoja de TEL-M03, M04 y M08 sigue los ajustes
  actuales (ventana emergente o pantalla completa, mantener pulsado). El fallo de `instrumented.yml`
  en `3c9ebb20` tiene el patrón de foco perdido que #132 corrige ocultando los diálogos de error del
  emulador; lo confirmó la ejecución siguiente, en verde en `8a844c0e`.
- **El PR #128 incorpora `main` hasta 3.22.20 y lo pendiente de publicar** (2026-12-30): trece
  commits, casi todos en llamadas y contactos (#151 a #163). Lo que hubo que adaptar:
  - `IncomingCallTurn` y su test, que nacieron en `:app`, pasan a `:feature:calls`; son públicos el
    enum y `rememberIncomingCallTurn`, que usa `MainScreen`.
  - `CallDependencies` gana `contactRepository` y `refreshSimContacts()`: `main` hizo que los
    servicios de llamada usaran el repositorio del contenedor para ver los contactos de la SIM.
  - `InCallNavigator` pregunta por `AppEntryPoints.isMainActivity(context)` en lugar de importar
    `MainActivity`.
  - **El historial conserva los nombres de la SIM** (#162): `main` los resolvía en
    `ContactsViewModel`, que ya no lleva el historial. `CachedHistoryContactNames` une los contactos
    en caché con los de la SIM, y `HistoryContactNames.changes` recarga los nombres cuando cambian,
    con un test nuevo en `CallHistoryViewModelTest`.
  - **El panel de detalle en tablet recibe las acciones de SIM** (#162): sin pasarlas,
    «Guardar en el teléfono» no hacía nada y «Copiar a la SIM» no aparecía. No lo detecta ningún
    test: los parámetros tienen valor por defecto.
  - `ContactsViewModel` queda en 1.208 líneas y el techo del guard baja con él; en `main` son 1.684.
  - La hoja manual incluye en M02, M03, M04, M10 y APP lo que cambió `main`: pantalla de llamada
    saliente, fondo fijo al contestar, tonos y contactos de la SIM.
- **La pasada manual en el Moto encontró cuatro fallos, ya corregidos** (fase 1, 2026-12-30). Los cuatro
  estaban también en `main`:
  - El seguimiento T6 se confirma: con No molestar, `AudioManager.ringerMode` dice silencio aunque el
    timbre siga en normal, y Fun Phone callaba también a los contactos permitidos. `DoNotDisturbAccess`
    pregunta a Android con `matchesCallFilter` si deja pasar la llamada y entonces usa el modo real
    del timbre. La API existe desde Android 13; en Android 10 a 12 no cambia nada.
  - Con una perdida sin ver, Motorola agrupaba los avisos y escondía «Colgar» y «Silenciar». Las
    notificaciones de llamada entrante y en curso tienen ahora su propio grupo.
  - El teclado solo comparaba números, aunque este plan y la ficha de la tienda daban por hecha la
    búsqueda T9 por nombre. Corregido el mismo día en el PR.
  - Al colgar aparecía «Conectando…». `InCallUiState.callSeen` recuerda que la llamada existió y la
    pantalla dice «Llamada finalizada».

## Fuera de alcance (seguimiento)

- Videollamada, RTT/TTY, indicadores HD y Wi-Fi, y códigos MMI/USSD dentro de la app: dependen del
  operador y se priorizan con la evidencia de la fase 1.
- Etiquetas de spam locales y ubicación del número sin conexión.
- Actualización de dependencias (Lifecycle, WorkManager, DataStore, Coil, `biometric`): la regla 3
  pide revisarlas a mano y por separado.
- Informe de diagnóstico local que el usuario exporta: necesita revisión de privacidad propia.
- Pasada con TalkBack de FP-204: es manual y la hace una persona usuaria de lector de pantalla.
- Wear OS y Android Auto más allá de lo que ya cubre TEL-M07.
- Seguimientos abiertos de la auditoría del 2026-12-18 que no aparecen arriba (S8, C8, C10, Q2).
- Desacoplar `:feature:calls` de `:feature:contacts` con interfaces de búsqueda de contacto, bloqueo
  y registro de operaciones.
- `verify-quality-contract.sh` hace `grep` sobre `core/ui/.../SelectBottomSheet.kt`, que no existe:
  imprime un error y sigue. Es anterior a este plan.
- Mostrar en el historial las filas `VOICEMAIL_TYPE` con un tipo propio en lugar de «desconocido»
  (resultado de la fase 12).
- Llamar desde Contactos de Google abre el teclado con el número puesto en lugar de llamar: esa app
  manda `ACTION_CALL` directamente a Fun Phone. Ya pasaba en `main`.
- Resaltar en la lista el contacto abierto en el panel de detalle (fase 11).
- «Actividad reciente» en la ficha del contacto solo relee las llamadas cuando no hay ninguna
  cargada, así que no muestra las últimas hasta abrir Historial. Ya pasaba en `main`.
