# Corregir los bugs y las mejoras que encontró la auditoría completa de la app

Auditoría del 2026-12-18 sobre `src/main` de todos los módulos, en siete frentes: llamadas,
seguridad y bóveda, notas y recordatorios, contactos y widgets, herramientas/QR/juegos/ajustes,
persistencia y gastos, y calidad transversal (accesibilidad, rendimiento, localización, build).
Cada hallazgo se leyó en el código de principio a fin; nada se ejecutó en dispositivo. Ninguna fase
cambia el esquema Room (versión 33) ni añade permisos, rutas de red o dependencias.

El PR #112 (`feat(expenses): quick capture, share target, calculator and alerts`) sigue abierto.
Ninguno de los hallazgos de gastos está corregido allí. Las correcciones que tocan sus archivos
están agrupadas en la fase 10.

## Hallazgos

Gravedad: C crítico, A alto, M medio, B bajo. «Sin confirmar» marca lo que depende de un
comportamiento de plataforma o de un build release que no se pudo comprobar aquí.

### Seguridad y bóveda

| # | G | Hallazgo | Dónde |
| --- | --- | --- | --- |
| S1 | C | Con un PIN ya configurado, apagar «Contraseñas» (sin autenticación) hace que bloquear o abrir una nota bloqueada lance el flujo de configuración, que sobrescribe el PIN. Al reactivar la bóveda, el PIN nuevo la abre | `NoteListScreen.kt:348-367`, `PasswordAuthState.kt:113-123`, `SettingsScreen.kt:663-665` |
| S2 | A | El bloqueo de la app no se rearma tras un `startActivity` normal (WhatsApp, navegador, Ajustes): se trata como «lanzado para resultado» y nunca llega el resultado. Conviene confirmarlo en dispositivo | `MainActivity.kt:173-183`, `ContactDetailActivity.kt:189-199`, `AppLock.kt:91-128` |
| S3 | A | El backup completo exporta notas bloqueadas, gastos y ciclo sin autenticar cuando la bóveda está apagada, aunque haya PIN | `ProtectionBackupHost.kt:71-77` |
| S4 | M | Backup y restore pierden `isLocked` (y la carpeta) de recordatorios y grabaciones: al restaurar quedan legibles sin autenticación | `BackupPayload.kt:73-105`, `AppBackupManager.kt:377-432` |
| S5 | M | La exportación plana de la bóveda informa «guardado» si el proveedor devuelve un stream nulo | `PasswordJsonUtils.kt:115-131` |
| S6 | B | Importar o restaurar la bóveda pone «creado/modificado = ahora» en todas las entradas | `PasswordRepository.kt:146-175` |
| S7 | B | En Android 10–12L la miniatura de Recientes muestra el contenido con el bloqueo activo (`setRecentsScreenshotEnabled` es API 33) | `AppLockGate.kt:136-140` |
| S8 | B | Un error transitorio del Keystore ofrece «eliminar entradas ilegibles», que borra toda la bóveda. Frecuencia sin confirmar | `CryptoManager.kt:45-110`, `PasswordRepository.kt:77-94` |
| S9 | B | Los archivos descifrados del restore quedan en `cacheDir` si el proceso muere a mitad | `AppBackupManager.kt:166-168`, `NotesBackupUtils.kt:188`, `App.kt:48-49` |

### Llamadas y marcador

| # | G | Hallazgo | Dónde |
| --- | --- | --- | --- |
| T1 | C | Llamada entrante de número privado: el nombre de la notificación `CallStyle` queda vacío, lo que lanza excepción en `onStartCommand`. Sin confirmar la comprobación de AndroidX; el servicio de llamada en curso ya cubre el caso | `IncomingCallService.kt:113-118, 240-269` |
| T2 | A | Con dos llamadas, la «principal» es la primera por orden de inserción: la pantalla muestra la llamada en espera y Colgar corta a la persona equivocada | `CallConferencePolicy.kt:13-14, 35-36`, `CallController.kt:44-46` |
| T3 | M | Enlaces `tel:` con pausa, espera o extensión concatenan los dígitos y marcan un número inexistente | `DialerLaunchRequest.kt:12` |
| T4 | M | Las acciones de la notificación de llamada perdida colisionan entre números que difieren en el último dígito: «Mensaje» de uno llama al otro | `CallNotificationManager.kt:199-273` |
| T5 | M | El wake lock de proximidad caduca a los 10 minutos y la pantalla se enciende contra la oreja | `ProximitySensorManager.kt:123-134` |
| T6 | M | El timbre propio trata cualquier modo No molestar como silencio: los contactos destacados permitidos no suenan. Sin confirmar en dispositivo | `CallRinger.kt:23-38, 80-87` |
| T7 | M | El historial no se actualiza tras llamadas ocurridas fuera de la pantalla (no hay observer del registro) | `ContactsViewModel.kt:632-675`, `HistoryScreen.kt:168-184` |
| T8 | M | Un número de emergencia se descarta si la app no es el marcador predeterminado y se rechaza el rol | `PhoneActions.kt:83-139` |
| T9 | B | La notificación de llamada perdida de número privado sale con el texto vacío | `CallNotificationManager.kt:162-164` |
| T10 | B | `loadContacts()` se llama en composición en la pantalla de llamada entrante | `IncomingCallActivity.kt:100-106` |
| T11 | B | Las notificaciones de llamada entrante y en curso ignoran el idioma elegido en la app | `OngoingCallService.kt:167, 237-243`, `IncomingCallService.kt:262` |
| T12 | B | Estado muerto `answeredFromNotification`; `DTMFTonePlayer` no libera su `ToneGenerator`; `handlePhoneAccountSelection` no revalida el estado tras leer DataStore | `FunPhoneInCallService.kt`, `DTMFTonePlayer.kt` |

### Contactos y widgets

| # | G | Hallazgo | Dónde |
| --- | --- | --- | --- |
| C1 | C | Un cumpleaños 29 de febrero sin año lanza `DateTimeException` en años no bisiestos y tumba toda la carga de contactos. Sin confirmar que la librería entregue `year == null` para `--02-29` | `ContactUtils.kt:45-53`, `ContactRepository.kt:141, 920` |
| C2 | A | Editar cualquier contacto reescribe datos: añade año a cumpleaños sin año, convierte el primer evento (p. ej. aniversario) en cumpleaños, fuerza el tipo del primer correo a «trabajo», pierde etiquetas de teléfono; no se puede quitar un cumpleaños | `ContactEntityEditor.kt:29-62` |
| C3 | A | La importación JSON recarga la agenda completa por cada contacto, cuenta intentos como éxitos, no deduplica y puede generar ids repetidos | `JsonUtils.kt:74-103`, `ContactsViewModel.kt:388-405` |
| C4 | M | Un contacto bloqueado deja de mostrarse como bloqueado si su número está en formato local | `ContactRepository.kt:134-150, 969-973` |
| C5 | M | Las etiquetas se recargan con una consulta y una emisión por contacto en cada cambio de la lista | `ContactTagViewModel.kt:90-96`, `ContactListScreen.kt:160-162` |
| C6 | M | El buscador de duplicados no empareja «+34 612…» con «612…» y compila regex dentro de un bucle cuadrático | `DuplicateDetector.kt:122-185` |
| C7 | M | La búsqueda ignora acentos y formato de número, y la lista se ordena dos veces en el hilo de UI | `ContactSearchPolicy.kt:13-37`, `ContactListScreen.kt:166-200` |
| C8 | M | El historial recorre todos los contactos parseando números por cada número desconocido | `ContactsViewModel.kt:1432-1470`, `ContactRepository.kt:696-888` |
| C9 | M | Borrar 1.000 o más contactos falla en Android 10/11 por el límite de 999 variables SQL, después de haberlos borrado | `RecentOperationDao.kt:25-29` |
| C10 | B | Fusionar duplicados puede dejar el nombre del contacto que no se eligió y carga toda la agenda | `AndroidContactMergeGateway.kt:17-88` |
| C11 | B | El widget de favoritos carga la agenda completa con todos los campos | `FavoritesWidgetDataSource.kt:23-27` |
| C12 | B | Compartir tarjeta consulta el proveedor en el hilo principal y usa `!!`; el widget de recientes trunca códigos USSD (`*123#`); el estado «contacto no encontrado» es inalcanzable | `ContactsViewModel.kt:1314-1343`, `RecentCallsWidget.kt:166-174`, `ContactDetailActivity.kt:68-121` |

### Notas y recordatorios

| # | G | Hallazgo | Dónde |
| --- | --- | --- | --- |
| N1 | A | Un recordatorio que se dispara reinicia la tarea de la app (`CLEAR_TASK` como full-screen intent) y se pierde lo que se estaba editando | `ReminderDeliveryCoordinator.kt:221-238, 294-305` |
| N2 | A | Las notificaciones de recordatorio, Pomodoro y llamada en curso comparten un `PendingIntent` y se pisan los extras | `ReminderDeliveryCoordinator.kt:294-305`, `PomodoroService.kt:197-206`, `OngoingCallService.kt:170-172` |
| N3 | A | Los editores solo guardan al pulsar Atrás: una llamada, un toque en un widget o Inicio descartan los cambios, y el recordatorio de un Lienzo no llega a programarse | `WorkspaceViewModel.kt:86-96, 305-339`, `NavigationViewModel.kt:93-103`, `NotesWidget.kt:59-71` |
| N4 | M | Con el permiso de notificaciones denegado de forma permanente no se puede guardar un recordatorio ni llegar a Ajustes | `ReminderPermissionAction.kt:10-26`, `ReminderScreen.kt`, `WorkspaceReminderSheet.kt` |
| N5 | M | Los editores clásicos de nota y checklist pierden los cambios al rotar | `NoteScreen.kt:98, 252-259`, `ChecklistScreen.kt:120-123` |
| N6 | M | Una alarma de aviso previo que llega tarde cancela la alarma principal | `ReminderDeliveryCoordinator.kt:91-98` |
| N7 | M | La importación de notas no es atómica ni deduplica; la exportación omite elementos sin avisar | `NotesBackupUtils.kt:182-390` |
| N8 | B | Textos fijos «1 min», «10 min», «sec» sin localizar; un recordatorio omitido por notificaciones desactivadas se marca como entregado; `persistDraft` recodifica todo el documento por tecla; `ReminderDeliveryWorker` solo se usa en tests | `ReminderScreen.kt:181-184, 548-552`, `RecycleBinScreen.kt:179-183`, `NoteListScreen.kt:806-811`, `WorkspaceViewModel.kt:141-153` |

### Herramientas, QR y juegos

| # | G | Hallazgo | Dónde |
| --- | --- | --- | --- |
| H1 | A | La cuenta atrás de Pomodoro vive en el ViewModel y el servicio solo suena: al salir de la pantalla no hay aviso de fin, el tic sigue y la notificación no avanza. Contradice PRD GE-004 | `PomodoroViewModel.kt:128-150`, `PomodoroService.kt:85-222`, `PomodoroScreen.kt:87-108` |
| H2 | A | «Reanudar» restaura la fase equivocada desde la segunda sesión; «Saltar» en pausa no hace nada | `PomodoroViewModel.kt:96-126` |
| H3 | A | El puzzle deslizante no tiene solución en la mitad de las partidas (no comprueba la paridad) | `PuzzleScreen.kt:813-818` |
| H4 | A | Un QR `CONTACT_DATA:` manipulado cierra la app (NPE fuera del `try`), y uno válido guarda el contacto sin confirmación | `QRScannerScreen.kt:162-226, 302-365`, `ContactInputPolicy.kt:77` |
| H5 | M | El clasificador de QR trata cualquier texto `palabra:` (vCard, MECARD, «Nota: …») como enlace | `QRContentClassifier.kt:14, 36-40` |
| H6 | M | Los récords de 2048, Snake y Breakout solo se guardan en game over; Reiniciar o Atrás los descartan | `Game2048Screen.kt:117-126`, `SnakeViewModel.kt`, `BreakoutViewModel.kt` |
| H7 | M | Festivos no funciona sin conexión aunque haya caché y muestra los festivos del país anterior si falla el cambio | `HolidaysViewModel.kt:80-84, 202-247`, `HolidaysRepository.kt:33-47` |
| H8 | M | Voz: nombres de voces y errores en español/inglés fijos, español como idioma por defecto, textos de más de 4.000 caracteres fallan, sin estado «motor no disponible» | `SpeechUtils.kt`, `VoiceScreen.kt:201-236` |
| H9 | B | Los eventos de todo el día del mes contiguo se cuelan en la agenda según la zona horaria | `HolidaysViewModel.kt:260-266` |
| H10 | B | Cámara del QR con permiso denegado permanente: bucle sin salida a Ajustes | `QRScannerScreen.kt:122, 254-265, 394-410` |
| H11 | B | El tick de Snake y Breakout pisa la entrada concurrente | `SnakeViewModel.kt`, `BreakoutViewModel.kt` |
| H12 | B | Rotar reinicia Puzzle, Buscaminas, el generador de QR y el resultado escaneado | `PuzzleScreen.kt:118-139`, `MinesweeperScreen.kt:103-106`, `QRGeneratorScreen.kt:109-121` |
| H13 | B | Tres en raya: la comprobación de «pieza segura» lee el tablero equivocado; Buscaminas: el primer toque puede ser mina; Sudoku: el reloj sigue fuera de la pantalla | `TicTacToeScreen.kt`, `MinesweeperScreen.kt:400-420`, `SudokuViewModel.kt` |

### Persistencia, gastos y backup

| # | G | Hallazgo | Dónde |
| --- | --- | --- | --- |
| G1 | A | Categorías por defecto de gastos: el renombre se ignora y luego se revierte, las borradas reaparecen y se siembran en el idioma del sistema en Android 10–12 | `ExpensesRepository.kt:50-85`, `ExpenseCategoriesScreen.kt:480-488` |
| G2 | A | «Restaurar» movimientos fijos reutiliza ids de categoría de otro teléfono y duplica todo al repetirlo | `FixedTransactionsBackupUtils.kt:37, 88-113` |
| G3 | A | El selector de fecha compartido mezcla medianoche local y UTC: al este de UTC (España, Alemania, Francia) confirmar sin tocar guarda el día anterior; en UTC+12 guarda el siguiente. Afecta a gastos, recordatorios, cumpleaños y ciclo | `DatePickerDialog.kt:51-54, 70-84` |
| G4 | A | Las clases del backup completo se serializan con Gson por reflexión sin `@SerializedName` ni regla keep: en release las claves dependen de los nombres ofuscados. Sin confirmar en un build release | `BackupPayload.kt:10-131`, `app/proguard-rules.pro` |
| G5 | M | Los movimientos fijos se aplican a todos los meses, también los anteriores a su creación: añadir, editar o borrar uno reescribe el historial | `ObserveExpenseOverviewUseCase.kt:69-78`, `ExpenseYearlySummary.kt:25-32` |
| G6 | M | Las importaciones (CSV, JSON, backup) escriben fila a fila sin transacción y leen el archivo entero en memoria | `ExpensesRepository.kt:117-260`, `AppBackupManager.kt:290-345` |
| G7 | M | El backup completo corre en el scope de composición: rotar en el selector de archivos deja un archivo de 0 bytes y cancela un restore a medias | `ProtectionBackupHost.kt:54-171` |
| G8 | M | Restaurar un backup con la bóveda apagada (valor por defecto) descarta las contraseñas sin avisar | `ProtectionBackupHost.kt:166, 196-199` |
| G9 | M | Importar ajustes puede dejar la escala de fuente en 0, cerrar la app tras decir «importado» y mandar los contactos nuevos a la cuenta local (**archivos del PR #112**) | `AppSettingsBackup.kt:45-49`, `AppSettingsViewModel.kt:941-1055` |
| G10 | M | Los sheets de editar presupuesto y categoría pierden su destino al rotar: la edición se convierte en alta (**`ExpenseBudgetsScreen` es del PR #112**) | `ExpenseBudgetsScreen.kt:50-53`, `ExpenseCategoriesScreen.kt:83-85` |
| G11 | B | El estado del presupuesto se calcula de dos formas (Float y Double): la pestaña y el widget pueden discrepar; `formatRawAmount` trunca en monedas sin decimales | `ObserveExpenseOverviewUseCase.kt:51-58, 86-93`, `AmountInputUtils.kt:55-58` |
| G12 | B | Editar un movimiento o presupuesto reinicia `createdAt` y lo reordena | `ExpensesRepository.kt:89-101, 152-165` |
| G13 | B | El mes seleccionado se fija al crear el ViewModel y queda viejo en un proceso que vive días (**archivo del PR #112**) | `ExpensesViewModel.kt:37` |
| G14 | B | La importación CSV rechaza `;` y coma decimal, que es lo que producen las hojas de cálculo en cuatro de los cinco idiomas | `ExpenseCsv.kt:30, 156-176` |
| G15 | B | La búsqueda de gastos normaliza la consulta por cada movimiento y tecla | `ExpenseTransactionFilter.kt:44-49` |

### Calidad transversal

| # | G | Hallazgo | Dónde |
| --- | --- | --- | --- |
| Q1 | M | `PhoneActions` guarda los launchers de `MainActivity` para siempre: fuga, botón de llamar muerto desde el detalle del widget en frío y probable excepción con un launcher ya destruido | `PhoneActions.kt:39-134`, `ContactDetailActivity.kt:166` |
| Q2 | M | Cuatro pantallas de reordenar solo funcionan arrastrando, sin alternativa accesible (DESIGN §7) | `FavoritesReorderScreen.kt:191`, `ToolsReorderScreen.kt:194`, `FoldersNotesScreen.kt:196`, `PasswordFoldersScreen.kt:159` |
| Q3 | M | El idioma elegido en la app y el ajuste de idioma por app de Android 13+ divergen; el arranque bloquea el hilo principal leyendo DataStore | `LocaleController.kt:40-56, 112-126`, `App.kt:29` |
| Q4 | M | El Baseline Profile no cubre la UI de llamada y es anterior a su rediseño | `baseline-prof.txt`, `CoreJourneys.kt:73` |
| Q5 | M | IO de archivos y bitmaps en el hilo principal en seis callbacks (export/import de ajustes, guardar QR, recorte del puzzle, avatar) | `SettingsScreen.kt:346-380`, `QRGeneratorScreen.kt:517-571`, `PuzzleScreen.kt:776-797`, `PhotoSelector.kt:782-809` |
| Q6 | B | Objetivos táctiles de menos de 48 dp y texto en contenedores de altura fija | `TagChip.kt:57-59`, `NoteImagesStrip.kt:116`, `DialerNumberEditor.kt:162`, `PeriodNavigator.kt:330-334`, `TopBarSearchField.kt:70-71` |
| Q7 | B | Siete fechas con patrón fijo («Dezember 18», orden de EE. UU. en gastos) en lugar de skeletons de locale | `ContactDetailsScreen.kt:582`, `ProfileScreen.kt:397`, `QRHistoryDialog.kt:200`, `ContactDisplay.kt:88`, `ReminderScreen.kt:160`, `ShortDateLabel.kt:22-23`, `AddTransactionScreen.kt:167` |
| Q8 | B | El tema de splash no hereda de `Theme.SplashScreen` y es blanco también en modo oscuro | `app/src/main/res/values/themes.xml:7-13` |
| Q9 | B | El cursor del marcador se tiñe por reflexión bloqueada aunque la API pública existe desde `minSdk` | `DialerEditText.kt:61-103` |
| Q10 | B | `ContactsViewModel.kt` está exactamente en su techo (1714/1714); cinco techos ya no aprietan; reglas R8 obsoletas (Retrofit) | `scripts/verify-quality-contract.sh:36-42`, `app/proguard-rules.pro` |
| Q11 | B | Deriva de documentación: AGENTS §3 sitúa `NotificationService` entre los servicios Telecom de `:app` (es de notas) y §4 dice que los ViewModels extienden `AndroidViewModel` (17 de 25 no lo hacen) | `AGENTS.md` |

## Decisiones

- **Un solo PR con un commit por fase**: es lo pedido. Cada fase compila y pasa sus checks sola,
  así que se revisa commit a commit. Descartado: un PR por área.
- **La rama nace de `main` y la fase 10 espera al merge del PR #112**: todo lo que toca
  `AppSettingsViewModel`, `AppSettingsBackup`, `ExpensesViewModel`, `ExpenseBudgetsScreen`,
  `ExpenseManagerScreen`, `AddTransactionScreen` y `MainScreen` va junto y al final, tras rebasar.
  Las fases anteriores añaden strings en `core/ui` y `feature/expenses`, que #112 también toca; el
  conflicto ahí es de líneas añadidas y se resuelve en el rebase. Descartado: apilar la rama sobre
  la de #112, que ata este PR a uno sin aprobar.
- **Sin cambios de esquema Room**: lo que exige migración queda como seguimiento (ver abajo).
- **S1 se corrige en tres puntos**: el flujo de configuración delega en autenticación si ya hay
  método, el bloqueo de notas deja de depender del interruptor de la bóveda y apagar la bóveda pide
  autenticación. Un solo punto dejaría abiertas las otras entradas a `startSetupFlow`.
- **S7 usa `FLAG_SECURE` en API 29–32 mientras el bloqueo de app está activo**: es la única forma de
  ocultar la miniatura ahí. Coste: no se pueden hacer capturas en esas versiones con el bloqueo
  activo. *Pendiente de confirmar con el mantenedor.*
- **G5 trata la fecha del movimiento fijo como mes de inicio**: no cuenta en meses anteriores y el
  resumen anual del año en curso se detiene en el mes actual. Cambia lo que los usuarios ven en
  meses pasados. *Pendiente de confirmar con el mantenedor; si no, G5 sale del PR.*
- **G4 añade `@SerializedName` con los nombres actuales del código**: si algún backup hecho con un
  release ya lleva claves ofuscadas, se añaden como `alternate` a partir del `mapping.txt`
  publicado. Requiere la comprobación manual indicada abajo antes de implementarla.
- **H1 hace al servicio dueño de la sesión de Pomodoro**: el tiempo restante se deriva de
  `SystemClock.elapsedRealtime()` y el ViewModel solo refleja el estado. Descartado: mantener el
  temporizador en el ViewModel y solo avisar al servicio, que no sobrevive a la Activity.
- **N3 añade `flush()` en `ON_STOP` y apila las superficies de llamada**: guardar sin cerrar la
  sesión y no reemplazar la pila secundaria. Descartado: autoguardado por tecla, que cambia el
  contrato de «descartar cambios».
- **H4 añade un sheet de confirmación antes de guardar un contacto escaneado**, con
  `ButtonSheetScaffold`, e ignora `isFavorite` del QR.
- **`ContactsViewModel.kt` se reduce antes de tocarlo**: la fase 3 empieza extrayendo el índice de
  teléfonos y la importación JSON, porque el archivo está en su techo.
- **No se actualizan dependencias**: regla 3. Solo se limpian reglas R8 obsoletas.

## Decisiones que cambiaron al implementar

- **S8 sale del PR** (fase 1): distinguir un error transitorio del Keystore de una clave perdida
  exige clasificar `ProviderException`, que cubre ambos casos, y no se puede validar sin
  dispositivo. Equivocarse ofrecería o negaría el borrado de la bóveda. Queda como seguimiento.
- **S4 restaura `isLocked` pero no la carpeta** (fase 1): los ids de carpeta no son portables entre
  instalaciones y el backup de recordatorios y grabaciones no incluye las carpetas.
- **S9 no amplía `purgeStale`** (fase 1): esa purga corre también durante el uso con dos minutos
  de gracia y un restore puede tardar más. La limpieza nueva (`purgeAbandonedStaging`) solo corre
  al arrancar el proceso.
- **S1 se prueba con un test instrumentado** (fase 1): `PasswordAuthState` necesita un `Context`
  real y el módulo no tiene Robolectric. El caso está en `PasswordAuthDialogsTest`; compila, pero
  no se ejecutó por falta de emulador.

- **T1 no envuelve la creación de la notificación** (fase 2): tras `startForegroundService` el
  servicio debe llamar a `startForeground`, así que capturar el fallo solo cambiaría una excepción
  por otra. La corrección es garantizar un nombre no vacío.
- **T7 refresca el historial en `ON_RESUME`** (fase 2) en lugar de un observer del registro: cubre
  el caso de volver a la app tras una llamada y no añade líneas a `ContactsViewModel`, que está en
  su techo.
- **T6 queda fuera** (fase 2): sin comprobación en dispositivo no se toca el timbre.
- **La matriz Telecom no cambia de estado** (fase 2): TEL-M03, M04, M05, M07 y M10 siguen
  pendientes de prueba manual.

- **Fase 3, lo que no entró**: el índice de teléfonos del historial (C8), la fusión con los raw
  contacts del principal (C10), la consulta acotada del widget de favoritos (C11), el estado
  «contacto no encontrado» y la acción «quitar cumpleaños». Los tres primeros reescriben consultas
  al proveedor de contactos y no se pueden validar sin dispositivo; los otros dos añaden UI. C7 no
  quita la doble ordenación con búsqueda vacía por la misma razón. Quedan como seguimiento.
- **C2 decide con el snapshot previo** (fase 3): teléfonos, correo y cumpleaños solo se escriben si
  cambiaron respecto al contacto que abrió el formulario, así un renombre no toca el cumpleaños sin
  año ni las etiquetas de teléfono.
- **C5 añade `reloadContactTags()`** (fase 3) y conserva `loadTagsForContacts` para las pantallas
  que cargan un solo contacto.

- **N3 guarda la sesión abandonada al abrir otra nota** (fase 4) en lugar de `flush()` en
  `ON_STOP`: la sesión de un Lienzo ya sobrevive en el ViewModel y su borrador en el saved state,
  así que la pérdida real era abrir otra nota sin cerrar. Guardar al parar cambiaría el contrato
  de «descartar cambios» y chocaría con el borrador cifrado de las notas bloqueadas. La pila de
  navegación de las superficies de llamada no cambia: es parte del contrato Telecom y no se puede
  probar sin dispositivo.
- **El recordatorio abre su nota** (fase 4) con `open_note`, la misma ruta que el widget, que ya
  pide autenticación en las notas bloqueadas.
- **Fase 4, lo que no entró**: importación de notas atómica y con deduplicación (N7), marcar
  como entregado solo lo publicado, debounce de `persistDraft` y retirar `ReminderDeliveryWorker`
  (N8). Quedan como seguimiento.

- **Q3 queda fuera** (fase 5): leer el idioma de `LocaleManager` en Android 13+ cambia cómo
  arranca la app en cada proceso (llamadas, widgets, boot) y no se puede comprobar sin dispositivo.
  Sí entra mover `cleanupAppCheckStateOnUpdate` al hilo de fondo.
- **Q7 cambia cuatro fechas visibles** (fase 5): cumpleaños en detalle y perfil, historial de QR y
  el día del recordatorio. `ShortDateLabel` es JVM puro (no puede usar `getBestDateTimePattern`) y
  `ContactDisplay.toRelativeDate` no formatea: analiza un texto guardado con ese patrón.
- **H9 filtra por solapamiento** (fase 5): un evento de todo el día se muestra si alguno de sus
  días UTC cae en el mes, para no perder los de varios días.

- **H1 deja el temporizador en el ViewModel de la Activity** (fase 6), en una `PomodoroSession`
  pura que calcula el tiempo con `elapsedRealtime` y avisa al servicio en cada cambio de estado. El
  ViewModel ya sobrevive a salir de la pantalla, así que basta con sacar de la pantalla la
  sincronización con el servicio; la notificación cuenta atrás con cronómetro y el fin de sesión
  suena. Descartado mover el reloj al servicio: exige un holder de proceso y no mejora el caso de
  proceso muerto, que sigue sin cubrirse.
- **H6 guarda el récord al reiniciar** (fase 6) en 2048, Snake y Breakout, y al salir en Snake y
  Breakout. Al salir de 2048 no: su grabador vive en el scope de composición, que se cancela al
  salir y también al rotar.
- **Fase 6, lo que no entró**: savers de rotación para Puzzle y Buscaminas (H12) y los arreglos de
  tres en raya, Buscaminas y Sudoku (H13). Quedan como seguimiento.

- **H7 sirve la caché en memoria sin conexión** (fase 7) y limpia los festivos al cambiar de país
  o de año. La caché en disco y el país persistido no entran: añaden almacenamiento nuevo que
  habría que reflejar en `PRIVACY_DATA_FLOW.md` y probar en dispositivo.
- **H5 usa una lista corta de esquemas opacos** (fase 7): `tel`, `mailto`, `sms`, `geo`, `market`,
  `sip`, `bitcoin`, `ethereum`, `spotify` y `magnet`; cualquier `esquema://` sigue siendo enlace.
- **Fase 7, lo que no entró**: Voz (H8), el estado del generador de QR al rotar (H12) y guardar el
  QR fuera del hilo principal (Q5). Quedan como seguimiento.

- **G4 confirmado con R8** (fase 8): se ejecutó `minifyCommunityBenchmarkWithR8` (el build type
  `benchmark` hereda de `release` y no es publicable). El mapeo muestra que R8 renombra los campos
  de las clases del backup a `a`, `b`, `c`… en orden de declaración y elimina
  `BackupManifest.format`. Los backups hechos con releases desde el 2026-12-11 llevan esas claves.
  La corrección fija el nombre real con `@SerializedName` y añade la letra como `alternate`, así
  los backups nuevos son estables y los antiguos se siguen leyendo. Las letras salen del mapeo de
  `benchmark`: **antes de publicar hay que compararlas con el `mapping.txt` de un release
  publicado** (3.22.5–3.22.7); si alguna difiere, ese campo de un backup antiguo se restauraría
  con su valor por defecto.
- **Fase 8, lo que no entró**: mover el backup completo a un ViewModel para que sobreviva a una
  rotación (G7) y la limpieza de reglas R8 (Q10), que no se puede validar sin un build release
  firmado. Quedan como seguimiento.

- **G5 aprobado e implementado** (fase 9): un movimiento fijo cuenta desde el mes de su fecha, en
  el mes, en el resumen anual y en la búsqueda por rango. El resumen anual no se detiene en el mes
  actual: exigiría pasar la fecha de hoy a un cálculo que hoy es puro por año.
- **G1 siembra solo en una tabla vacía** (fase 9): un valor por defecto borrado ya no vuelve.
  Como contrapartida, un preset nuevo añadido en una versión futura no llegará a quien ya tenga
  categorías.
- **G6 inserta la importación en un solo lote** (fase 9) con un `@Insert` de lista, sin cambio de
  esquema. Renombrar o borrar una categoría sigue siendo dos sentencias: hacerlas atómicas pide un
  método `@Transaction` en un DAO que es una interfaz, y no se pudo validar con tests de Room.
- **G2 restaura por nombre de categoría** (fase 9): el `categoryId` del archivo se ignora.

- **Fase 11 se queda en lo comprobable** (fase 11): la accesibilidad de reordenar, los objetivos
  táctiles y el splash cambian lo que se ve o lo que anuncia TalkBack; sin dispositivo no hay forma
  de validarlos, así que pasan a seguimiento.
- **La fase 10 se hizo sobre la rama con #112 fusionado** (2026-12-19): el mantenedor pidió
  unir #112 a esta rama, así que ya no hubo que esperar a su merge.
- **G9 rechaza un backup de ajustes al que le falta un campo obligatorio** (fase 10) en lugar de
  inventar valores, y acota los opcionales. La cuenta de contactos por defecto solo se importa si
  el archivo trae su tipo; un backup antiguo deja la cuenta actual como está.
- **Fase 10, lo que no entró**: el recuento de filas omitidas en la importación CSV, que añade un
  plural nuevo a un resumen que hoy solo cuenta importadas y duplicadas.

## Fuera de alcance (seguimiento)

- Contactos: índice de teléfonos para el historial (C8), nombre del principal al fusionar (C10),
  consulta acotada del widget de favoritos (C11), estado «contacto no encontrado» y acción para
  quitar un cumpleaños.
- Notas: importación atómica y sin duplicados (N7), reconciliación solo de lo publicado, debounce
  del borrador del Lienzo y retirada de `ReminderDeliveryWorker` (N8); apilar las superficies de
  llamada sobre el editor abierto.
- Q3: idioma por app de Android 13+ como fuente de verdad y arranque sin lectura bloqueante.
- Juegos: estado de Puzzle y Buscaminas al rotar (H12); IA de tres en raya, primera casilla de
  Buscaminas y reloj de Sudoku (H13); récord de 2048 al salir de la pantalla.
- Herramientas: Voz localizada, con troceo de textos largos y estado «motor no disponible» (H8);
  caché de festivos en disco y país recordado (H7); estado del generador de QR al rotar y guardado
  del QR en segundo plano.
- Backup: ViewModel propio para exportar y restaurar sin depender de la composición (G7);
  limpieza de reglas R8 obsoletas.
- Gastos: renombrado y borrado de categoría atómicos; resumen anual hasta el mes en curso.
- Accesibilidad y aspecto: reordenar con acciones personalizadas (Q2), objetivos de 48 dp (Q6),
  `Theme.SplashScreen` con fondo nocturno (Q8).
- S8: ofrecer el borrado de entradas ilegibles solo cuando la clave se perdió de forma permanente.

- Fecha de fin para movimientos fijos, cumpleaños como mes/día en lugar de instante y dinero en
  unidades menores: los tres necesitan migración Room.
- Atar la clave de la bóveda al PIN/biometría (`setUserAuthenticationRequired`, `CryptoObject`):
  decisión de arquitectura con migración de claves.
- T6 (timbre con No molestar): se implementa solo si la comprobación en dispositivo lo confirma.
- Q4 (Baseline Profile): necesita emulador para regenerar el perfil.
- Reducir el baseline de ktlint (64 archivos con comentarios, 13 con `fontSize` fijo, 9 de acento)
  y ampliar `no-fixed-font-size` a `core` y `app`.
- Mostrar contactos sin teléfono, papelera con snapshot vCard, «+» en el teclado, marcado
  post-dial, revisión manual del catálogo de versiones (Coil en dos versiones, biometric alpha).

## Verificación manual pendiente

Antes de implementar (cambia el alcance):

- T1: llamada de número privado en emulador; confirmar la excepción.
- T6: No molestar «solo prioridad» con un contacto destacado; confirmar que no suena.
- G4: abrir `expenses.json` de un backup hecho con un release, o buscar
  `data.backup.ExpenseTransactionBackup` en `mapping.txt`.
- S2: con bloqueo inmediato, abrir WhatsApp desde un contacto, volver al cabo de un rato.

Después de implementar (no automatizable):

- TEL-M03, M04, M05, M07 y M10 de `TELECOM_REGRESSION_MATRIX.md`; llamada de 11 minutos en la oreja.
- Rotación en editores, sheets de gastos, generador de QR y backup completo.
- Zona horaria Madrid y Auckland en el selector de fecha.
- TalkBack en las cuatro pantallas de reordenar.
- Arranque en frío claro/oscuro en API 30 y 34; miniatura de Recientes en API 31.
- Pomodoro: iniciar, salir a Inicio y esperar el final.

## Fases

### Fase 1: el PIN, el bloqueo de la app y el backup no se pueden saltar

- [x] Contratos: `PasswordAuthState.startSetupFlow` autentica si ya hay método (S1);
  `requestAuth` de notas decide por `passwordAuthMethod`; apagar «Contraseñas» pide autenticación;
  política pura `requiresBackupAuth(authMethod)` (S3); `AppLockResultTracker` ignora
  `requestCode < 0`, caduca un lanzamiento pendiente y bloquea en `onStarted` tras la gracia (S2);
  `isLocked` y `folderId` en `ReminderBackup`/`RecordingBackup` con valor por defecto (S4);
  `FLAG_SECURE` bajo API 33 con bloqueo activo (S7); `VaultKeyUnavailableException.permanent` (S8);
  purga de `restore_*` y `notes_import*.tmp` al arrancar (S9); export plano con stream nulo falla
  y usa modo `wt` (S5); `importCredential` conserva fechas (S6).
- [x] Files: `core/ui/.../auth/PasswordAuthState.kt`, `AppLockGate.kt`, `ProtectedScreenHost.kt`;
  `core/security/.../AppLock.kt`, `CryptoManager.kt`; `feature/notes/.../NoteListScreen.kt`;
  `feature/settings/.../SettingsScreen.kt`, `ProtectionBackupHost.kt`, `BackupPayload.kt`,
  `AppBackupManager.kt`; `feature/vault/.../PasswordJsonUtils.kt`, `PasswordRepository.kt`;
  `app/.../MainActivity.kt`, `ContactDetailActivity.kt`, `App.kt`.
- [x] Tests: `PasswordAuthStateTest` (setup con PIN existente abre autenticación);
  `AppLockPolicyTest` (lanzado sin resultado → bloquea; pendiente viejo no se traga un stop);
  `BackupPayloadTest` (ida y vuelta de `isLocked`, JSON antiguo → false); política de backup;
  `PasswordRepository` conserva fechas; `DekRecoveryPolicy` con fallo transitorio; purga con
  directorio temporal.
- [x] Validation: Kotlin + seguridad (`./scripts/check.sh`, tests de `:core:security`,
  `:core:ui`, `:feature:vault`, `:feature:settings`, `:feature:notes`), `verify-zero-collection.sh`.

### Fase 2: las llamadas privadas, dobles y largas se comportan bien

Con la skill `telecom-change`.

- [x] Contratos: `incomingCallDisplayName(prefilledName, number, unknownLabel)` y creación de la
  notificación protegida (T1, T9); `foregroundCall` por prioridad ACTIVE/DIALING > RINGING >
  ON_HOLD y `controlTargetId = foreground?.id ?: screenCallId` (T2); corte de `tel:` en `,`, `;`,
  `p`, `w` (T3); identidad única por intent de llamada perdida (T4); wake lock de proximidad sin
  timeout, adquirido en `enable()` y liberado en `cleanup()` (T5); `resolveCallRoute(isDefaultDialer,
  isEmergency)` con traspaso a `ACTION_DIAL` (T8); observer del registro de llamadas con debounce
  (T7); `loadContacts()` en `LaunchedEffect` (T10); servicios de llamada con
  `LocaleController.localizedContext` (T11); acciones distintas para los `PendingIntent` de llamada
  en curso (parte de N2); limpieza de T12; launchers de `PhoneActions` por Activity y `launch`
  protegido (Q1). T6 solo si se confirma.
- [x] Files: `app/.../service/IncomingCallService.kt`, `OngoingCallService.kt`,
  `CallNotificationManager.kt`, `FunPhoneInCallService.kt`, `CallController.kt`,
  `TelecomCallActions.kt`, `CallRinger.kt`; `app/.../utils/ProximitySensorManager.kt`,
  `PhoneActions.kt`; `app/.../ui/navigation/DialerLaunchRequest.kt`;
  `app/.../ui/activities/IncomingCallActivity.kt`; `core/ui/.../domain/call/CallConferencePolicy.kt`;
  `feature/dialer/.../DTMFTonePlayer.kt`, `HistoryScreen.kt`; `TELECOM_REGRESSION_MATRIX.md`.
- [x] Tests: `CallConferencePolicyTest` (actualizar el caso que fija el orden de inserción;
  `[held, dialing]`, `[held, active]`, `[active, ringing]`); `InCallViewModelTest` (colgar con
  espera + activa corta la activa); `DialerLaunchRequestTest`; `MissedCallDisplayNameTest` con
  número vacío; identidad de intents de llamada perdida; `resolveCallRoute`.
- [x] Validation: Telecom (`./scripts/verify-telecom-contract.sh`, unit tests, matriz) y
  `./gradlew assembleCommunityDebug`.

### Fase 3: editar, importar y buscar contactos no pierde ni inventa datos

- [x] Contratos: extraer de `ContactsViewModel` el índice de teléfonos y la importación JSON para
  bajar del techo (Q10); `eventDateToLong` seguro con `YearMonth` y guarda por contacto en
  `getContacts` (C1); política pura de edición de eventos: apunta al evento BIRTHDAY, no escribe si
  no cambió, lo elimina si es nulo, no toca el tipo del correo (C2) y acción «quitar cumpleaños»
  en el formulario (strings en 5 idiomas); importación JSON con `ContactDuplicatePolicy`,
  inserción secuencial, recuento real y una sola recarga (C3); `isBlocked` y `unblockNumber` con
  `BlockedNumberMatchPolicy.isSameSubscriber` (C4); `loadTagsForContacts` con una lectura (C5);
  duplicados por sufijo + `isSameSubscriber`, regex fuera del bucle (C6); búsqueda plegando
  acentos, teléfonos por dígitos, correo y empresa, sin doble ordenación y con `rememberSaveable`
  (C7); `ContactPhoneIndex` para el historial (C8); borrado en trozos de 500 (C9); fusión con los
  raw contacts del principal (C10); `getFavoriteContacts()` y miniatura en el widget (C11);
  compartir en IO sin `!!`, `Uri.fromParts("tel", …)` en el widget, estado «no encontrado» (C12).
- [x] Files: `feature/contacts/.../utils/ContactUtils.kt`, `ContactEntityEditor.kt`, `JsonUtils.kt`,
  `DuplicateDetector.kt`; `.../data/repository/ContactRepository.kt`;
  `.../domain/contacts/ContactSearchPolicy.kt`; `.../ui/viewmodel/ContactsViewModel.kt`,
  `ContactTagViewModel.kt`; `.../ui/screens/contacts/ContactListScreen.kt`, `ContactFormScreen.kt`;
  `core/database/.../RecentOperationDao.kt` y su repositorio; `app/.../AndroidContactMergeGateway.kt`,
  `ContactDetailActivity.kt`; `feature/widgets/.../FavoritesWidgetDataSource.kt`,
  `RecentCallsWidget.kt`; strings de `feature/contacts` en 5 idiomas.
- [x] Tests: `eventDateToLong(EventDate(null, 1, 29))` en año no bisiesto; política de eventos
  (aniversario primero, sin año con edición ajena, cumpleaños borrado); planner de importación
  JSON; coincidencia de bloqueados local vs E.164; `ContactTagViewModelTest` con contador de
  lecturas; `DuplicateDetectorTest` nuevo; `ContactSearchPolicyTest` («jose» → «José»,
  «5551234» → «(555) 123-4567»); `ContactPhoneIndex`; repositorio con trozos ≤ 500.
- [x] Validation: Kotlin + UI (`./scripts/check.sh`, `./gradlew assembleCommunityDebug`),
  `verify-localization.sh`.

### Fase 4: un recordatorio o una llamada no borran lo que se estaba escribiendo

- [x] Contratos: notificación de recordatorio sin full-screen intent, con
  `NEW_TASK | CLEAR_TOP | SINGLE_TOP`, que abre la nota (`open_note` + `note_id`) y acción propia por
  nota (N1, N2); acción propia para Pomodoro (N2); `WorkspaceViewModel.flush()` en `ON_STOP` y
  antes de abrir otra nota; `NavigationViewModel.open` apila superficies de llamada y
  `closeSecondary` solo las retira; `SINGLE_TOP` en los intents de widgets (N3);
  `OPEN_NOTIFICATION_SETTINGS` cuando el permiso está denegado de forma permanente (N4); carga
  inicial protegida en `NoteScreen` y `rememberSaveable` con `listSaver` en `ChecklistScreen` (N5);
  aviso previo tardío → `IGNORE` (N6); importación de notas en una transacción con deduplicación y
  línea «N elementos no incluidos» en la exportación (N7); plurales para minutos y segundos,
  reconciliar solo lo publicado, `persistDraft` con debounce, retirar `ReminderDeliveryWorker` (N8).
- [x] Files: `feature/notes/.../service/ReminderDeliveryCoordinator.kt`, `NotificationService.kt`,
  `ReminderDeliveryWorker.kt`; `.../ui/viewmodel/WorkspaceViewModel.kt`;
  `.../workspace/WorkspaceScreen.kt`, `WorkspaceReminderSheet.kt`; `.../notes/NoteScreen.kt`,
  `ChecklistScreen.kt`, `ReminderScreen.kt`, `ReminderPermissionAction.kt`, `RecycleBinScreen.kt`,
  `NoteListScreen.kt`; `.../utils/NotesBackupUtils.kt`; `app/.../NavigationViewModel.kt`;
  `feature/tools/.../PomodoroService.kt`; `feature/widgets/.../NotesWidget.kt`; strings de
  `feature/notes` en 5 idiomas.
- [x] Tests: flags del intent de recordatorio sin `CLEAR_TASK`; `WorkspaceViewModel` (`flush()`
  persiste y mantiene la sesión; `open(otra)` persiste antes); `NavigationViewModel`
  (`[NOTES, WORKSPACE]` + `IN_CALL` + cerrar → pila intacta); `ReminderPermissionActionTest`;
  `ReminderDeliveryActionTest` (aviso tardío → `IGNORE`); `StateRestorationTester` en nota y
  checklist; importación instrumentada doble junto a `WorkspaceBackupRoundTripTest`.
- [x] Validation: Kotlin + UI, `verify-localization.sh`; tests instrumentados de notas quedan como
  verificación manual si no hay emulador.

### Fase 5: las fechas se guardan y se muestran bien en cualquier zona e idioma

- [x] Contratos: dos conversores puros local ↔ UTC dentro de `DatePickerDialog`, sin cambios en
  quienes lo llaman, también para `maxSelectableDate` (G3); skeletons con
  `getBestDateTimePattern` en las seis fechas que no son del PR #112 (Q7); eventos de todo el día
  filtrados por mes en `HolidayAgendaPolicy` (H9); en API 33+ el idioma sale de
  `LocaleManager.applicationLocales` sin `runBlocking`, DataStore sigue en API 29–32 (Q3);
  `cleanupAppCheckStateOnUpdate` al hilo de fondo.
- [x] Files: `core/ui/.../components/DatePickerDialog.kt`, `.../settings/LocaleController.kt`,
  `.../utils/ContactDisplay.kt`; `core/common/.../ShortDateLabel.kt`;
  `feature/contacts/.../ContactDetailsScreen.kt`, `ProfileScreen.kt`;
  `feature/qr/.../QRHistoryDialog.kt`; `feature/notes/.../ReminderScreen.kt`;
  `feature/tools/.../HolidaysViewModel.kt`, `HolidayAgendaPolicy.kt`; `app/.../App.kt`.
- [x] Tests: conversores en `Europe/Madrid`, `Pacific/Auckland`, `America/Bogota` y un día de
  cambio de hora; `HolidayAgendaPolicyTest` (evento `2027-01-01T00:00Z` fuera de diciembre);
  `resolveStartupLanguage(sdk, systemTags, stored)`.
- [x] Validation: Kotlin + UI.

### Fase 6: Pomodoro termina solo, el puzzle siempre se puede resolver y los récords se guardan

- [x] Contratos: estado de sesión de Pomodoro en un holder de proceso, servicio dueño del tiempo
  con cronómetro en la notificación, sonido de fin, `onTaskRemoved` y wake lock a la medida;
  fase recordada al pausar y Saltar en pausa (H1, H2); `generatePuzzle` puro con paridad en
  `domain/games` (H3); `complete()` antes de reiniciar o salir en 2048, Snake y Breakout (H6);
  `updateAndGet` en los bucles (H11); savers para Puzzle y Buscaminas (H12); IA de tres en raya
  con el tablero correcto, minas tras el primer toque, reloj de Sudoku ligado a la pantalla (H13).
- [x] Files: `feature/tools/.../PomodoroViewModel.kt`, `PomodoroService.kt`, `PomodoroScreen.kt`;
  `feature/games/.../PuzzleScreen.kt`, `Game2048Screen.kt`, `GameSessionRecorder.kt`,
  `SnakeViewModel.kt`, `BreakoutViewModel.kt`, `MinesweeperScreen.kt`, `TicTacToeScreen.kt`,
  `SudokuViewModel.kt`, `GameStateSavers.kt`; `app/.../AppContainer.kt` si el holder vive ahí.
- [x] Tests: política de Pomodoro (fin a t0+1500 s, pausa/reanudar) y `PomodoroViewModelTest`
  nuevo; 1.000 tableros sembrados con inversiones pares y sin resolver; `SnakeViewModelTest` y
  `BreakoutViewModelTest` (puntuación 3 + Reiniciar → `completeSession(3)`); IA de tres en raya;
  `GameStateSaversTest`.
- [x] Validation: Kotlin + UI.

### Fase 7: el escáner QR, Festivos y Voz manejan bien lo inesperado

- [x] Contratos: `parseSharedContact(raw): Contact?` único para cámara y galería, sin nulos, con
  topes y sin `isFavorite`, más sheet de confirmación (H4); clasificador con `scheme://` o lista
  corta de esquemas opacos, vCard/MECARD como texto (H5); permiso de cámara inicializado con
  `checkSelfPermission` y salida a Ajustes (H10); `rememberSaveable` en el generador con `Saver`
  que excluye la contraseña wifi, y en el resultado escaneado (H12); guardado de QR en IO con
  `IS_PENDING` (Q5); festivos: caché antes que conectividad, caché en `filesDir`, limpiar al cambiar
  país o año, país persistido (H7); voz: etiquetas con `getDisplayName` y strings, idioma por
  defecto del dispositivo, troceo a `getMaxSpeechInputLength()`, estado «motor no disponible»,
  `onStop` reanuda (H8).
- [x] Files: `feature/qr/.../QRScannerScreen.kt`, `QRGeneratorScreen.kt`, `QRTemplateForms.kt`;
  `core/common/.../QRContentClassifier.kt`; `feature/tools/.../HolidaysViewModel.kt`,
  `SpeechUtils.kt`, `VoiceScreen.kt`; `app/.../HolidaysRepository.kt`; strings de `feature/qr` y
  `feature/tools` en 5 idiomas; `PRIVACY_DATA_FLOW.md` (caché local de festivos).
- [x] Tests: parser (`phones:[{}]`, `[null]`, sin nombre, nombre de 10.000 caracteres, válido);
  `QRContentClassifierTest` ampliado; `HolidaysViewModelTest` (cambio de país con fallo → lista
  vacía; sin conexión con caché → festivos); caché persistida; `chunkForSpeech(text, max)` y
  política de etiquetas de voz.
- [x] Validation: Kotlin + UI, privacidad (`verify-zero-collection.sh`), `verify-localization.sh`.

### Fase 8: el backup completo es estable entre versiones y sobrevive a una rotación

Tras la comprobación manual de G4.

- [x] Contratos: `@SerializedName` en todos los campos de las clases `*Backup` (y `alternate` si
  hay claves ofuscadas publicadas) (G4); ViewModel de backup con factory manual, selector de
  archivo antes que la frase y borrado del documento si falla (G7); `vaultSkipped` en
  `AppBackupSummary` con mensaje en 5 idiomas (G8); export/import de ajustes en IO con tope de
  tamaño (Q5); limpieza de reglas R8 de Retrofit y bloques duplicados (Q10).
- [x] Files: `feature/settings/.../BackupPayload.kt`, `AppBackupManager.kt`,
  `ProtectionBackupHost.kt`, `SettingsScreen.kt`, ViewModel nuevo; `app/proguard-rules.pro`;
  strings de `feature/settings`.
- [x] Tests: test dorado de claves JSON (`"categories"`, `"transactions"`, `"epochDay"`…) y un
  fixture `expenses.json` decodificado; ViewModel de backup con manager falso; decisión de
  `vaultSkipped`; tope de tamaño de la importación.
- [x] Validation: Kotlin + UI, release (`lintCommunityDebug`; un `assembleRelease` queda como
  verificación del mantenedor porque exige firma).

### Fase 9: gastos conserva categorías, importaciones y orden

Solo archivos que el PR #112 no modifica.

- [x] Contratos: sembrado de categorías solo la primera vez, con contexto localizado, renombre
  atómico con `updateTransactionsCategoryMeta` y `nameResKey` limpio al renombrar (G1); restore de
  fijos por nombre y tipo, sin duplicados ni tipo por defecto (G2); métodos `@Transaction` en
  `ExpenseDao` (insertar lista, renombrar categoría, borrar categoría con presupuesto) y tope de
  tamaño de archivo (G6); `budgetStateFor(spent, limit)` único en `BigDecimal` y `Math.round` en
  `formatRawAmount` (G11); `createdAt` conservado en el repositorio (G12); delimitador `;` y coma
  decimal en CSV (G14); tokens de búsqueda calculados una vez (G15); sheet de categoría con id
  guardado (parte de G10); mes de inicio de los fijos si se aprueba (G5).
- [x] Files: `feature/expenses/.../ExpensesRepository.kt`, `ExpenseCsv.kt`,
  `FixedTransactionsBackupUtils.kt`, `ExpenseCategoriesScreen.kt`, `ExpenseComponents.kt`,
  `ObserveExpenseOverviewUseCase.kt`, `ExpenseYearlySummary.kt`, `ExpenseTransactionFilter.kt`,
  `AmountInputUtils.kt`; `core/database/.../ExpenseDao.kt` (solo métodos, sin cambio de esquema).
- [x] Tests: repositorio con DAO falso (renombrar y resembrar, borrar y resembrar, cambio de
  idioma); restore doble → 0 la segunda vez; un solo insert para N filas; límite 2,22 con gastos
  0,01 + 2,21 → mismo estado en ambos constructores; `createdAt` intacto; `ExpenseCsvTest` con `;`
  y `12,50`; tests de fijos actualizados si entra G5.
- [x] Validation: Kotlin, Room (build que exporta schemas sin diferencias) y `./scripts/check.sh`.

### Fase 10: lo que comparte archivos con el PR #112

Después del merge de #112 y de rebasar.

- [x] Contratos: `AppSettingsBackup.sanitized()` con valores por defecto y rangos, tipo de cuenta
  exportado, resultado real de la importación y acotado al leer `fontScaleKey` (G9); petición de
  atajo y de nota bloqueada consumida al lanzar la autenticación (cancelar el PIN ya no la deja
  atascada); sheet de presupuesto con id guardado (G10); `onScreenEntered(now)` para el mes (G13);
  skeleton de fecha en `AddTransactionScreen` (Q7); `BudgetAlertPolicy` adopta `budgetStateFor`;
  filas omitidas en el resumen de importación CSV (plural en 5 idiomas).
- [x] Files: `core/ui/.../AppSettingsBackup.kt`, `AppSettingsViewModel.kt`;
  `app/.../NavigationEffects.kt`, `MainActivity.kt`, `MainScreen.kt`;
  `feature/expenses/.../ExpenseBudgetsScreen.kt`, `ExpensesViewModel.kt`,
  `ExpenseManagerScreen.kt`, `AddTransactionScreen.kt`, `BudgetAlertPolicy.kt`.
- [x] Tests: `fromJson` con JSON mínimo antiguo → `fontScale == 1f` y listas no nulas; ida y vuelta
  de una cuenta Google con su tipo; reductor de petición de atajo; `StateRestorationTester` en
  editar presupuesto; ViewModel con «ahora» falso (2026-12 → 2027-01, sin salto tras navegar).
- [x] Validation: Kotlin + UI, `verify-localization.sh`.

### Fase 11: accesibilidad y cierre

- [x] Contracts: setters públicos en `DialerEditText` (Q9); techos de líneas bajados al tamaño
  actual (Q10); AGENTS §3 y §4 corregidos (Q11); `CHANGELOG.md` con todo lo que nota un usuario.
- [x] Files: `DialerEditText.kt`; `scripts/verify-quality-contract.sh`; `AGENTS.md`,
  `.agents/skills/telecom-change/SKILL.md`, `CHANGELOG.md`.
- [x] Validation: `./scripts/check.sh` sobre todos los módulos cambiados.
- [ ] Pendiente como seguimiento: acciones «subir/bajar» en las cuatro pantallas de reordenar
  (Q2), objetivos táctiles de 48 dp y alturas mínimas (Q6), tema de splash (Q8) y los recortes de
  imagen fuera del hilo principal (Q5). Son cambios visuales o de TalkBack que no se pueden
  comprobar sin dispositivo.
