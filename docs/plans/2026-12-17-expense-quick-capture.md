# Registrar un gasto sin llenar el formulario: captura rápida, voz, sugerencias, compartir, widget, calculadora y alertas

Investigación del 2026-12-17 sobre `src/main`. Ninguna fase cambia el esquema Room, añade
permisos, dependencias ni rutas de red.

## Hallazgos

- El formulario (`AddTransactionScreen`) pide tipo, categoría, fecha, monto y nota, y guarda con
  `onSave(type, amount, category, date, note, isFixed)`. El borrador se guarda con
  `rememberSaveable` o, con el bloqueo de secciones sensibles, con `encryptedDraft`.
- `ExpenseManagerScreen` decide la sección con `currentSection` (`ExpenseSection.ADD` es el
  formulario) y no recibe ningún argumento de entrada: hoy no se puede abrir directo en "nuevo".
- `ExpensesViewModel(store)` ya expone `transactions` y `categories` completos en memoria: las
  sugerencias por historial no necesitan consultas nuevas ni tocar el DAO.
- El monto usa el teclado del sistema con `sanitizeAmountInput`, `parseAmountInput` y
  `AmountVisualTransformation`; el valor crudo es un decimal con punto.
- `SpeechUtils` vive en `:feature:tools` y `:feature:expenses` solo depende de `:core:ui`. El
  manifest ya declara `<queries>` para `android.speech.action.RECOGNIZE_SPEECH`.
- Las entradas externas pasan por `HomeShortcutDestination` y `DynamicShortcuts.launchIntent`;
  `MainScreen` trata `NEW_NOTE` como caso especial y `EXPENSES` exige la autenticación de
  secciones sensibles. `MainActivity` no tiene ningún filtro `ACTION_SEND`.
- `ExpensesWidget` solo abre Gastos; `NotesWidget` ya tiene una acción "nueva nota" en el header.
- El estado por presupuesto ya existe (`buildBudgetStatuses`, `BudgetState` con aviso al 75 %).
  Los gastos solo cambian por una acción del usuario (guardar, borrar, importar), y los fijos se
  proyectan en memoria cada mes: no hay ningún proceso en segundo plano que mueva un presupuesto.
- Los canales de notificación existentes están en `NotificationService` de `:feature:notes`.
  `POST_NOTIFICATIONS` ya está en el manifest.

## Decisiones

- **Un solo parser puro para texto, voz y compartir** (`ExpenseCaptureParser`, JVM): devuelve un
  `ExpenseCaptureDraft` con tipo, monto, fecha y nota, cada uno opcional. Descartado: un parser
  por superficie, que triplica reglas y tests.
- **La captura nunca guarda sola**: siempre rellena el formulario y el usuario confirma. Un
  monto mal leído que se guarda en silencio es peor que un toque de más.
- **Gramática de la captura rápida**: un monto (con separadores del locale, sufijo `k` o
  `mil`/`thousand`/`tausend`/`mille`), `+` inicial para ingreso, fecha con hoy/ayer/anteayer en
  los cinco idiomas o `dd/MM`, y el resto es la nota. Las palabras clave son constantes del
  parser, no strings de UI. Descartado: números escritos con letras ("veinticinco mil"); los
  reconocedores de voz ya entregan dígitos.
- **Texto compartido**: se toma el monto pegado a un símbolo o código de moneda; si no hay, el
  mayor número que no sea fecha, hora ni una secuencia larga sin separadores (cuentas y
  referencias). La nota es la primera línea, recortada. Descartado: patrones por banco, que
  habría que mantener y probar uno por uno.
- **Sugerencias por historial como función pura** (`ExpenseCategorySuggester`): normaliza la
  nota, puntúa las categorías del mismo tipo por coincidencia de palabras y prefiere lo más
  reciente. Solo preselecciona si el usuario no eligió categoría a mano. También alimenta chips
  de notas frecuentes bajo el campo de nota. Descartado: una tabla Room de reglas aprendidas,
  que exige migración para algo que se deriva del historial.
- **Voz con `RecognizerIntent.ACTION_RECOGNIZE_SPEECH`** por `ActivityResult`, con
  `EXTRA_PREFER_OFFLINE` y el idioma de `LocaleController`. No pide `RECORD_AUDIO` ni depende de
  `:feature:tools`; el botón se oculta si ningún reconocedor resuelve el intent. Descartado:
  mover `SpeechUtils` a `:core:ui`, una migración que este cambio no necesita. El audio lo
  procesa el reconocedor del sistema, igual que en la herramienta de voz actual.
- **Calculadora como teclado propio en una sheet**: dígitos, separador decimal según la moneda,
  `+ − × ÷`, borrar y aplicar. `AmountExpressionEvaluator` evalúa con `BigDecimal` y precedencia
  normal; división entre cero o resultado negativo no se aplican. Solo en el formulario de
  transacción; los presupuestos siguen con su campo actual.
- **Entrada "nuevo gasto"**: `HomeShortcutDestination.NEW_EXPENSE` apunta a
  `SecondaryScreen.EXPENSES` con `requiresSensitiveSectionAuth`, y `ExpenseManagerScreen` recibe
  una petición de un solo uso (`ExpenseLaunchRequest`: nuevo vacío o con borrador). La usan el
  widget, un shortcut dinámico y el texto compartido. Descartado: una activity propia para el
  formulario, que duplicaría bloqueo, tema y navegación.
- **Compartir con un `activity-alias` nuevo** (`.AddExpenseShareTarget` → `MainActivity`,
  `ACTION_SEND` de `text/plain`, etiqueta "Añadir gasto"). El nombre queda fijo para siempre. El
  texto compartido vive solo en memoria, se consume una vez, se recorta a un máximo y no se
  registra ni se guarda en el estado de la activity. Con el bloqueo activo se autentica antes de
  mostrarlo.
- **Alertas al guardar, no con un worker**: como un presupuesto solo cambia cuando el usuario
  guarda o importa, `BudgetAlertPolicy` compara los estados antes y después y avisa de los que
  subieron a aviso o excedido. Se muestra un mensaje en la app y, si hay permiso, una
  notificación en un canal propio que abre Gastos. Sin repetir: se recuerda mes + presupuesto +
  estado en DataStore y se limpia al cambiar de mes. Con el bloqueo de secciones sensibles la
  notificación no lleva categoría ni montos. Ajuste activado por defecto, incluido en
  `AppSettingsBackup`; el permiso se pide en contexto desde Presupuestos.
- **`ExpensesViewModel` recibe un `BudgetAlertSink` con implementación vacía por defecto**: los
  tests y previews que hoy crean `ExpensesViewModel(store)` no cambian; `AppContainer` conecta
  el real.

## Decisiones que cambiaron al implementar

- **Fase 1, "hier" solo es "ayer" en francés**: en alemán significa "aquí" y aparecía en notas
  normales. El resto de palabras de fecha se aceptan en cualquier idioma de la app.
- **Fase 1, `3.5.` sin año solo es fecha en alemán**: en los demás idiomas un punto final tras
  un decimal ("café 3.5.") se leía como el 3 de mayo. Con año (`03.05.2025`) vale en todos.
- **Fase 1, sin monto no se aplica nada**: el campo avisa y deja el formulario como estaba, en
  lugar de rellenar solo la nota o la fecha.
- **Fase 2, los chips solo rellenan el monto si está vacío**: así un chip no pisa un importe ya
  escrito. Solo se ofrecen notas repetidas al menos dos veces y mientras la nota está vacía.
- **Fase 4, el test de Compose va en un archivo nuevo** (`ExpenseQuickEntryTest`) en lugar de
  `ExpenseRevampScreensTest`, y cubre también la captura rápida. Compila, pero no se ha
  ejecutado: necesita emulador.
- **Fase 5, la petición vive en `ExpensesViewModel`, no en `NavigationViewModel`**:
  `MainScreen` ya comparte ese ViewModel con `ExpenseManagerScreen`, así que no hay que pasar
  un parámetro por `MainTabsScaffold` y `SecondaryScreenContent`. La petición caduca a los dos
  minutos para que una autenticación cancelada no abra el formulario más tarde.
- **Fase 5, sin shortcut dinámico**: ya hay cuatro y los launchers muestran cuatro; añadir
  "Nuevo gasto" habría escondido uno de los actuales. Queda la acción del widget.
- **Fase 6, una activity puente en vez de un `activity-alias`**: `MainActivity` usa el modo de
  lanzamiento estándar, así que un alias habría creado una segunda `MainActivity` dentro de la
  tarea de la app que comparte. `AddExpenseShareActivity` no dibuja nada: lee el texto, lo deja
  en `PendingSharedExpense` (memoria) y abre la app con `NEW_EXPENSE` como hace el widget. Su
  nombre de clase queda fijo.
- **Fase 6, el texto compartido rellena lo que encuentre** aunque no haya monto (nota y fecha),
  porque el usuario lo envió a propósito; el tipo no se toca.
- **Fase 6, los códigos ISO en mayúsculas (`USD`, `COP`) marcan el monto** igual que un símbolo,
  también en la captura rápida.
- **Fase 7, el notificador vive en `ExpensesViewModelFactory`**, que es donde ya se construye
  el `ExpensesViewModel`; `AppContainer` no interviene. La lista de alertas ya enviadas y el
  ajuste se leen del DataStore compartido de ajustes.
- **Fase 7, el backup guarda el ajuste como opcional**: un backup antiguo no trae el campo y se
  restaura como activado, igual que una instalación nueva.
- **Fase 7, los textos no dicen "75 %" en la descripción**: lint lee ese `%` como formato. La
  alerta sí lo dice, escapado.

## Fases

### Fase 1: escribir "almuerzo 25000 ayer" y que el formulario quede lleno
- [x] Contracts: `ExpenseCaptureDraft` y `ExpenseCaptureParser.parse(text, locale, today,
      fractionDigits)`; campo de captura rápida arriba del formulario (solo al crear, no al
      editar ni en modo fijo) que aplica el borrador a tipo, monto, fecha y nota; strings del
      campo y su ayuda en los cinco idiomas.
- [x] Files: `feature/expenses/.../domain/expenses/ExpenseCaptureParser.kt`,
      `.../ui/screens/expenses/QuickCaptureField.kt`, `AddTransactionScreen.kt`,
      `feature/expenses/src/main/res/values*/strings.xml`.
- [x] Tests: `ExpenseCaptureParserTest` (separadores por locale, `k`/`mil`, `+` ingreso, fechas
      relativas en cinco idiomas, `dd/MM`, texto sin monto, monedas sin decimales).
- [x] Validation: `./scripts/check.sh`, `./gradlew assembleCommunityDebug`.

### Fase 2: la categoría se elige sola según lo que ya registré
- [x] Contracts: `ExpenseCategorySuggester.suggest(note, type, transactions, categories)` y
      `frequentNotes(type, transactions)`; el formulario preselecciona la sugerencia mientras la
      categoría no se haya tocado a mano y muestra chips de notas frecuentes que rellenan nota,
      categoría y último monto.
- [x] Files: `.../domain/expenses/ExpenseCategorySuggester.kt`, `AddTransactionScreen.kt`,
      `ExpenseManagerScreen.kt` (pasar `transactions`), strings.
- [x] Tests: `ExpenseCategorySuggesterTest` (coincidencia exacta y parcial, acentos y
      mayúsculas, desempate por recencia, categoría borrada, tipo distinto, historial vacío).
- [x] Validation: `./scripts/check.sh`, `./gradlew assembleCommunityDebug`.

### Fase 3: dictar el gasto
- [x] Contracts: botón de micrófono en el campo de captura rápida; lanza el reconocedor del
      sistema y pasa el resultado por el parser de la fase 1; oculto si no hay reconocedor;
      strings y `contentDescription`.
- [x] Files: `QuickCaptureField.kt`, `.../ui/screens/expenses/ExpenseVoiceCapture.kt`, strings,
      `PRIVACY_DATA_FLOW.md` (la captura de gastos usa el reconocedor del sistema).
- [x] Tests: casos de transcripción típica añadidos a `ExpenseCaptureParserTest`.
- [x] Validation: `./scripts/check.sh`, `./gradlew assembleCommunityDebug`,
      `./scripts/verify-zero-collection.sh`.
- [ ] Manual: dictar en español e inglés en un dispositivo con y sin reconocedor de Google;
      cancelar el diálogo; flavor `community` en un dispositivo sin servicios de Google.

### Fase 4: sumar varios importes sin salir del campo de monto
- [x] Contracts: `AmountExpressionEvaluator.evaluate(expression, fractionDigits)`;
      `AmountCalculatorSheet` construida con los componentes compartidos de DESIGN.md §4; el
      campo de monto abre la sheet en lugar del teclado del sistema y recibe el resultado.
- [x] Files: `.../domain/expenses/AmountExpressionEvaluator.kt`,
      `.../ui/screens/expenses/AmountCalculatorSheet.kt`, `AddTransactionScreen.kt`, strings.
- [x] Tests: `AmountExpressionEvaluatorTest` (precedencia, decimales y redondeo por moneda,
      operador final colgante, división entre cero, resultado negativo, expresión vacía).
- [x] Validation: `./scripts/check.sh`, `./gradlew assembleCommunityDebug`, Compose test del
      formulario en `ExpenseRevampScreensTest`.
- [ ] Manual: TalkBack sobre las teclas, pantalla pequeña y tablet, fuente grande.

### Fase 5: añadir un gasto desde el widget o un shortcut
- [x] Contracts: `HomeShortcutDestination.NEW_EXPENSE`; `ExpenseLaunchRequest` de un solo uso
      desde `NavigationViewModel` hasta `ExpenseManagerScreen`; acción "+" en el header de
      `ExpensesWidget` (también en estado bloqueado, donde abre la autenticación); shortcut
      dinámico "Nuevo gasto".
- [x] Files: `HomeShortcutDestination.kt`, `DynamicShortcuts.kt`, `MainScreen.kt`,
      `NavigationViewModel`, `SecondaryScreenContent.kt`, `ExpenseManagerScreen.kt`,
      `ExpensesWidget.kt`, strings e ícono del shortcut en `:core:ui`.
- [x] Tests: test JVM de `NavigationViewModel` para la petición de un solo uso; test existente
      de `DynamicShortcuts.specs`.
- [x] Validation: `./scripts/check.sh`, `./gradlew assembleCommunityDebug lintCommunityDebug`.
- [ ] Manual: widget con y sin bloqueo de secciones sensibles, app cerrada y app abierta en otra
      pantalla, Back desde el formulario.

### Fase 6: compartir el comprobante del banco y confirmar el gasto
- [x] Contracts: `activity-alias` `.AddExpenseShareTarget`; función pura
      `resolveSharedExpenseText(action, mimeType, text)` en `MainActivity`; modo de texto largo
      en `ExpenseCaptureParser`; el borrador llega por `ExpenseLaunchRequest`.
- [x] Files: `app/src/main/AndroidManifest.xml`, `MainActivity.kt`, `ExpenseCaptureParser.kt`,
      `NavigationViewModel`, strings, `PRIVACY_DATA_FLOW.md`.
- [x] Tests: `resolveSharedExpenseText` (acción o tipo ajenos, texto vacío, recorte);
      `ExpenseCaptureParserTest` con comprobantes de ejemplo inventados (símbolo y código de
      moneda, varias cifras, número de cuenta, fecha y hora en el texto).
- [x] Validation: `./scripts/check.sh`, `./gradlew assembleCommunityDebug lintCommunityDebug`,
      `./scripts/verify-zero-collection.sh`.
- [ ] Manual: compartir desde dos apps reales con la app cerrada y abierta, con el bloqueo
      activo y cancelando la autenticación.

### Fase 7: enterarme cuando un presupuesto llega al aviso o se excede
- [x] Contracts: `BudgetAlertPolicy.newAlerts(before, after, alreadySent, month)`;
      `BudgetAlertSink` en `ExpensesViewModel`; `BudgetAlertNotifier` con canal propio; ajuste
      `budgetAlertsEnabled` en `AppSettingsViewModel` y `AppSettingsBackup`; fila en
      Presupuestos con el interruptor y la petición del permiso; mensaje en la app al guardar.
- [x] Files: `.../domain/expenses/BudgetAlertPolicy.kt`,
      `.../data/expenses/BudgetAlertNotifier.kt`, `ExpensesViewModel.kt`, `AppContainer`,
      `AppSettingsViewModel.kt`, `AppSettingsBackup.kt`, `ExpenseBudgetsScreen.kt`,
      `ExpenseManagerScreen.kt`, strings.
- [x] Tests: `BudgetAlertPolicyTest` (cruce a aviso, cruce a excedido, sin repetir, baja y
      vuelve a subir, cambio de mes, presupuesto sin límite, ingreso que no cuenta);
      `ExpensesViewModelTest` con un sink falso para guardar e importar.
- [x] Validation: `./scripts/check.sh`, `./gradlew assembleCommunityDebug lintCommunityDebug`.
- [ ] Manual: permiso concedido, denegado y denegado permanente; notificación con el bloqueo de
      secciones sensibles activo; tocar la notificación con la app cerrada.
