# Unificar los componentes de UI para que toda la app se sienta como una sola

Auditoría del 2026-12-06 sobre `src/main` de todos los módulos. El estilo objetivo es el de los
sheets de Ajustes (`ButtonSheetScaffold`): cabecera neutra, esquinas de 16 dp en acciones y filas,
acciones de 52 dp con `titleSmall` y jerarquía neutral-first del acento.

## Hallazgos

| Familia | Estado actual | Componente compartido hoy |
| --- | --- | --- |
| Botones | ~160 llamadas; formas píldora (33), 16, 18, 14, 20, 12 dp y default; ~30 con `containerColor = accentColor`; 5 estilos destructivos distintos | `ButtonClick` (2 usos, píldora, 20 sp) |
| Campos de texto | 14 `OutlinedTextField` sueltos con formas 4/12/14/16 dp y colores copiados con `accentColor` | `TextField` (~40 usos, sin placeholder, supportingText, trailingIcon, minLines ni keyboardOptions) |
| Diálogos y sheets | 32 `AlertDialog`/`Dialog` propios; ~9 formularios con 3 estilos; 4 avisos de permiso casi iguales; radios 16–32 dp | `ButtonSheetScaffold`, `ConfirmDialog`, `MessageDialog`, `OptionsDialog`, `SelectBottomSheet` y `SettingsSelectionSheet` (estos dos duplicados) |
| Estados | ~15 estados vacíos propios (6 copiados con 24/16 sp fijos), iconos de 28 a 120 dp; loading y error solo en Festivos | `FolderEmptyState` en `core/ui` |
| Cards | 5 sistemas de radio (16, 20, 24, 28 de `ExpenseCardShape`, `shapes.large`) y tintes de acento con alpha 0.06–0.2 | `AppChrome.groupCorner`, `OutlinedListCard` (1 uso) |
| Filas y cabeceras | ~15 filas icono+título+subtítulo privadas; 9 cabeceras de sección con 5 estilos | `GroupItem` (1 uso), `InfoGroupItem`, `SettingsChoiceRow` |
| Selección | 2 switches compartidos con colores distintos; 6 switches con acento; 4 esquemas de `FilterChip`; ~12 chips hechos a mano; color de etiqueta por defecto repetido 3 veces | `SettingSwitch`, `IconSegmentedRow` |
| Top bars | barra de modo selección copiada en contactos e historial; solo 1 pantalla usa `AppScreenScaffold` | `SecondaryTopBar`, `MainTopBar` |
| Feedback | 54 `Toast` aunque existe snackbar; `ConfirmDialog.toastMessage` con un solo uso real | `AppSnackbar` |
| Acento | ~156 parámetros `accentColor` en 60 archivos; la regla `funphone:accent-hierarchy` no ve el alias `accentColor = primary` | regla ktlint |

Bugs de contraste encontrados: Confirmar de `PinInputDialog` y Aplicar de `BrushStyleDialog`
(texto `onBackground` sobre acento) y los dos botones de `QRScannerScreen` con
`contentColor = accentColor` sobre `containerColor = accentColor`.

## Decisiones

- **Estilo objetivo = sheets de Ajustes**: botones de 52 dp con `titleSmall` y jerarquía
  neutral-first. La forma empezó en 16 dp y el 2026-12-07 pasó a píldora (`CircleShape`): con
  16 dp los botones se confundían con filas, tarjetas internas y campos, que usan 12–16 dp.
- **Componentes en `:core:designsystem` sin strings**; los que necesitan strings (Cancelar,
  avisos de permiso) en `:core:ui`. Sigue AGENTS.md §4.
- **Migrar por familia, no por módulo**: cada fase crea o amplía un componente y migra todos sus
  usos, para que el resultado se vea coherente en cuanto la fase se mezcla.
- **Quitar `accentColor` solo en los archivos que cada fase toca**: un renombrado masivo de 156
  parámetros mezclaría ruido con cambios visuales y es difícil de revisar.
- **Fuera de alcance**: las hojas de la pantalla en llamada (`InCallScreen`) van por
  `telecom-change` con validación en dispositivo; los colores de arte de juegos, marcas sociales
  y la escala de fuerza de contraseñas son contenido, no chrome.
- **Cada fase termina con una regla** cuando la convención es comprobable (skill `create-rule`),
  para que la incoherencia no vuelva.

- **Juegos conservan su identidad arcade**: diálogos, cabeceras y chips arcade quedan como
  excepción documentada en `DESIGN.md`; dentro de juegos solo se unifican botones, campos y el uso
  del acento.
- **Retro no cambia sheets ni confirmaciones**: `ConfirmDialog` pierde su cabecera Retro y todos
  los sheets son iguales; Retro sigue aplicando a las barras superiores.
- **Selectores de fecha, hora, PIN y frase de paso siguen como diálogos centrados** (son
  decisiones bloqueantes, DESIGN.md §4) con un marco común `AppDialogSurface`: misma forma,
  cabecera, tipografía del tema y `SheetActionRow`.

## Fases

### Fase 1: todas las acciones de la app tienen la misma forma, altura y jerarquía
- [x] Contratos: `AppButton` con variantes `Primary`, `Secondary` (tonal neutro
      `surfaceContainerHighest`), `Destructive` (texto `error`) y `Danger` (relleno `error`);
      `SheetActionRow` para pares cancelar/confirmar. Forma 16 dp, `heightIn(min = 52.dp)`,
      `titleSmall`, icono opcional de 20 dp.
- [x] Archivos: nuevo `core/designsystem/.../components/AppButton.kt`; migrar los botones de los
      sheets ya unificados (`ContactQrShareSheet`, `MenstrualCalendarScreen`, `ChecklistItemEditSheet`,
      `HolidayCalendarSelection`, `WorkspaceReminderSheet`, `HistoryScreen`), de `core/ui`
      (`MessageDialog`, `ColorPickerDialog`, `TimePickerDialog`, `DatePickerDialog`,
      `PinInputDialog`, `TagAssignmentDialog`, `FolderComponents`) y los ~30 con
      `containerColor = accentColor` en expenses, tools, qr, notes, contacts, settings y vault.
      Borrar `ButtonClick`, `actionShape` y `neutralTonalColors`. `SheetCardShape` se queda
      para las cards del calendario menstrual hasta la fase 6.
- [x] Tests: Compose test de `AppButton` (rol, habilitado, altura mínima); JVM no aplica.
- [x] Validación: `./scripts/check.sh`, `assembleCommunityDebug`; revisión visual en claro y
      oscuro de los tres bugs de contraste.
- Notas de implementación:
  - `AppButton` ganó `loading` (formulario de contacto, collage) e `iconContentDescription`
    (fecha y hora de recordatorios, Paint, desbloquear número) y la variante `Text` para acciones
    neutras como Cancelar.
  - También se borró `SetupActionColors` y se quitaron los strings que quedaron sin uso
    (`qr_share_code`, `qr_save_code`, `password_generate_new`).
  - Se quedan como están a propósito: las acciones del snackbar, el enlace "N cuentas" del
    detalle de contacto, los controles compactos de la barra de Paint, `ToolsPresetSelector`
    (selector tipo chip), `AboutSocialButton` (icono de marca `Painter`), la maqueta
    `InCallBackgroundPreview`, `ConfirmDialog` (fase 3) y los controles arcade de juegos.

### Fase 2: un solo campo de texto para toda la app
- [x] Contratos: ampliar `TextField` con `placeholder`, `supportingText`, `trailingIcon`,
      `minLines`/`maxLines`, `readOnly`, `enabled`, `textStyle`, `keyboardOptions` completo
      (sin forzar `Sentences`) y `keyboardActions`; mover `modifier` a su posición convencional.
- [x] Archivos: `core/ui/.../components/TextField.kt`; migrar `RejectWithMessageSheet`,
      `PassphraseDialog`, `ChecklistItemEditSheet`, `ChecklistScreen`, `BlockedNumbersDialogs`,
      `PaintScreen`, `HangmanScreen`, `PasswordEditScreen` (`editorFieldColors`),
      `PasswordTotpComponents`, `PasswordServicePicker`, `PhoneNumbersField` y
      `VaultAutofillActivity`. `BasicTextField` de búsqueda y editores inline se quedan.
- [x] Tests: Compose test del campo (error anunciado, placeholder, teclado de contraseña sin
      mayúscula); los existentes de checklist y vault deben seguir pasando.
- [x] Validación: `./scripts/check.sh`; prueba manual de autofill del vault en dispositivo.
- Notas de implementación:
  - `TextField` ganó `placeholder`, `supportingText` (anunciado con live region cuando es error),
    `trailingIcon`, `minLines`/`maxLines`, `readOnly`, `enabled`, `textStyle`, `capitalization`,
    `autoCorrectEnabled` y `keyboardActions`, y `label` pasó a ser opcional.
  - `AppTextFieldDefaults` centraliza forma (12 dp), colores y selección (`primaryContainer`); la
    capitalización por defecto solo es `Sentences` con teclado de texto libre.
  - El compositor inline sin borde de `ChecklistScreen` sigue con `OutlinedTextField` propio
    pero usa la selección compartida; se quitó `editorFieldColors` del vault.

### Fase 3: confirmaciones, avisos y permisos con un solo aspecto
- [x] Contratos: `ConfirmDialog` reconstruido sobre `ButtonSheetScaffold` con `subtitle`,
      `dismissLabel` y `SheetActionRow`, sin `toastMessage` ni cabecera Retro propia;
      `MessageDialog` con un solo `message` y tipografía del tema; `AppDialogSurface` común para
      `DatePickerDialog`, `TimePickerDialog`, `PinInputDialog`, `PassphraseDialog`,
      `ColorPickerDialog` y `LoaderDialog`; nuevo
      `PermissionRationaleSheet` en `:core:ui`; `OptionsDialog` con el mismo comportamiento de
      cierre en sus dos overloads; `SelectBottomSheet` absorbido por `SettingsSelectionSheet`.
- [x] Archivos: `core/ui/.../components/{ConfirmDialog,MessageDialog,OptionsDialog,SelectBottomSheet}.kt`,
      los ~32 llamadores de `ConfirmDialog`, `ProfileScreen` (snackbar en lugar del toast) y los
      4 avisos de permiso (`QRScannerScreen`, `IncomingCallBackgroundSelector`, `PhotoSelector`,
      `HolidayCalendarSelection`).
- [x] Tests: actualizar `OptionsDialogTest`; Compose test de `ConfirmDialog` (cancelar y
      confirmar) y de `PermissionRationaleSheet`.
- [x] Validación: `./scripts/check.sh`, `verify-localization.sh` si cambian strings.
- Notas de implementación:
  - `ConfirmDialog` usa `ButtonSheetScaffold` con `AppActionRow` (Cancelar en texto neutro y
    confirmar en `Danger` o `Primary`); ganó `subtitle` y `dismissLabel` y perdió
    `toastMessage` y la cabecera Retro. No existe `SheetActionRow`: el par de acciones es
    `AppActionRow` de la fase 1.
  - `AppDialogSurface` vive en `:core:designsystem` con `AppDialogHeader` (la misma cabecera
    neutra de los sheets), esquinas de 28 dp, acciones en `AppActionRow` y
    `AppDialogDefaults.properties(secure = ...)`. Lo usan `MessageDialog`, `LoaderDialog`,
    `DatePickerDialog`, `TimePickerDialog`, `PinInputDialog`, `PassphraseDialog` y
    `ColorPickerDialog`. `PassphraseDialog` pasa a `FLAG_SECURE` como el PIN.
  - `MessageDialog` tiene un solo `message`; los dos llamadores con segundo párrafo (resumen de
    copia de seguridad y aviso de red de Festivos) lo unen con un salto de párrafo.
  - El toast de perfil borrado no pasa a snackbar: la pantalla se cierra al borrar y aún no hay
    snackbar que sobreviva a la navegación. Se mueve a `ProfileScreen` y ahora solo aparece si el
    borrado terminó; el puente `UiMessage` de la fase 8 lo convertirá.
  - `OptionsDialog` cierra antes de ejecutar la opción en sus dos overloads; se quitó
    `dismissOnOptionClick` (todos los llamadores ya cerraban en su callback).
  - `SettingsSelectionSheet` absorbió `SelectBottomSheet` (12 llamadores) con
    `SELECTION_SHEET_LIST_TAG` y filas de 48 dp mínimos; su test pasó a
    `SettingsSelectionSheetTest`.
  - Se corrigieron de paso el contenido del dial de `TimePickerDialog` (`onPrimary` sobre el
    selector) y las teclas del PIN, que pasan de tinte de acento a `surfaceContainerHighest`.

### Fase 4: formularios e información en sheets en lugar de diálogos sueltos
- [x] Contratos: `FormSheet` sobre `ButtonSheetScaffold` con `confirmDismiss` para no perder lo
      escrito y `SheetActionRow` al pie.
- [x] Archivos: formularios `NoteScreen` (enlace), `PaintScreen` (texto), `HangmanScreen`
      (palabra), `FoldersNotesScreen.NoteFolderFormDialog` (se fusiona con `FolderFormDialog`),
      `FolderComponents`, `TagFormDialog`, `TagAssignmentDialog`, `ExpenseBudgetsScreen`,
      `ExpenseCategoriesScreen`; información `QRScannerScreen.QRContentDialog`,
      `QRHistoryDialog.QRViewDialog`, `ExpenseCharts.CategoryBreakdownDialog`,
      `ContactDetailsScreen` (recientes); selectores de Paint (`ShapeStyleDialog`,
      `BrushStyleDialog`, `CollageStyleDialog`, `BrushSizeDialog`), `DuplicateContactsScreen.MergeDialog`
      y los diálogos de juegos no arcade. `LoaderDialog` sustituye los overlays de
      `DuplicateContactsScreen` y `PaintScreen`.
- [x] Tests: Compose tests existentes de notas, gastos y QR; uno nuevo de `FormSheet`
      (descartar con cambios pide confirmación).
- [x] Validación: `./scripts/check.sh`, `verify-localization.sh`.
- Notas de implementación:
  - `FormSheet` vive en `:core:ui` (necesita Cancelar, Guardar y el aviso de descarte): usa
    `ButtonSheetScaffold.confirmDismiss` y, con `hasUnsavedChanges`, pide confirmación antes de
    cerrar por Cancelar, atrás, deslizar o tocar fuera. Strings nuevas `form_discard_*` y
    `form_keep_editing`. El mismo archivo aporta `ColorChoiceRow` para etiquetas y carpetas.
  - `TagAssignmentDialog` pasó a sheet con el campo compartido y filas `toggleable` con casilla.
  - `NoteFolderFormDialog` se borró: notas usa `FolderFormDialog`, igual que la bóveda.
  - El formulario de categorías conserva su rejilla de 12 colores en lugar de `ColorChoiceRow`
    porque no abre un selector de color.
  - Las cuadrículas de Paint pasan de `LazyVerticalGrid` a filas fijas porque una lista lazy no
    puede vivir dentro del scroll de `FormSheet`. `ShapeStyleDialog`, `BrushStyleDialog` y
    `BrushSizeDialog` no tienen llamadores: se migraron pero son candidatos a borrarse.
  - `LoaderDialog` sustituye los overlays de carga de Paint y de combinar duplicados.
  - Se quedan como diálogo a propósito: `TotpScannerDialog` (escáner de cámara a pantalla
    completa), `AppLockGate`, `SearchableSelectionDialog`, las maquetas de llamada entrante y
    los diálogos arcade de juegos (`RetroGame*`, `GameSetupDialog`).

### Fase 5: estados vacío, carga y error iguales en todos los módulos
- [x] Contratos: `EmptyState(icon, title, description, primaryAction?, secondaryAction?, size)`
      con tamaños `Full`, `Compact` e `Inline`; `LoadingState` y `ErrorState` a partir de los de
      Festivos.
- [x] Archivos: `core/designsystem/.../components/StateViews.kt`; migrar `FolderEmptyState` (core y
      notes), `NoteListScreen`, `RecycleBinScreen`, `ContactListScreen`, `FavoritesScreen`,
      `ContactRecycleBinScreen`, `DuplicateContactsScreen`, `TagManagerScreen`,
      `FavoritesReorderScreen`, `HistoryScreen`, `HistorySearchUi`, `PasswordListScreen`,
      `PasswordRecycleBinScreen`, `QRGeneratorScreen`, `BlockedNumbersDialogs`,
      `ExpenseComponents`, `DialerScreenLayout`, `ContactDetailActivity`, `HolidaysScreen` y
      `MenstrualCalendarScreen`.
- [x] Tests: Compose test de `EmptyState` (acciones y semántica de cabecera).
- [x] Validación: `./scripts/check.sh`; revisión con fuente al 200 %.
- Notas de implementación:
  - `StateViews.kt` en `:core:designsystem`: `EmptyState`, `LoadingState` y `ErrorState` con
    `StateViewSize` (`Full`, `Compact`, `Inline`) y `StateAction`. El título es cabecera, los
    mensajes de carga y error usan live region, el icono es decorativo y neutro
    (`onSurfaceVariant`, 72/48 dp) y el contenido no pasa de 420 dp. `Full` solo donde el padre
    da altura acotada; en listas, sheets y scrolls se usa `Compact` o `Inline`.
  - Los `Inline` de carga y error son el diseño de Festivos; se borraron `LoadingCard` e
    `InlineErrorCard`.
  - `FolderEmptyState` (core y notas) delega en `EmptyState` y perdió `accentColor`.
  - Además de la lista se migraron: carpetas de notas, carga de workspace, selector de servicio
    del vault, estados del historial QR, perfil, añadir favoritos, selector de calendarios,
    búsqueda de Ajustes, marcación rápida y el gráfico vacío de gastos.
  - Se borraron las strings de descripción de iconos decorativos `qr_empty_state_icon`,
    `passwords_empty_icon` y `settings_blocked_empty_icon`.
  - Se quedan como están: la tarjeta sin resultados del checklist (su acción lleva icono y
    `StateAction` no lo admite), el pie "cargando más" del historial, el loader sobre el
    WebView de redes sociales y las indicaciones dentro de formularios.

### Fase 6: cards, cabeceras de sección y filas compartidas
- [x] Contratos: `AppCard` sobre `AppChrome.groupCorner` con color `surface` y variante tonal;
      `SectionHeader(text, style = Label | Title)` con semántica `heading()`; `IconTile`;
      `GroupItem`/`OutlinedListRow` con tile inicial y slot final (chevron, switch o texto).
- [x] Archivos: borrar `ExpenseCardShape` y radios literales 16/18/20/28 en cards; cabeceras
      privadas (`SectionLabel` ×2, `OptionLabel`, `CountrySectionHeader`, `DetailSectionHeader`,
      `FilterSectionTitle`, `DialerSectionHeading`, cabeceras de gastos); filas de Ajustes
      (`SettingsItemRow`, `SettingsIconContainer`), `AboutLinkRow`, `ShortcutOptionRow`,
      `OnboardingContent`, `CallScreeningRuleRow`, `BlockedNumberRow`, `ServiceRow`,
      `SocialResultRow`, `QRHistoryItem`, `CalendarChoiceRow`; `DialerGroupedSurfaceItem` pasa a
      `GroupedCardList`.
- [x] Tests: Compose tests de las pantallas de Ajustes y Herramientas existentes.
- [x] Validación: `./scripts/check.sh`; claro/oscuro y tamaños compact/medium/expanded.
- Notas de implementación:
  - `ListComponents.kt` en `:core:designsystem`: `AppCard` (`Surface`, `Tonal`, `Outlined`; 24 dp
    de `AppChrome.groupCorner`), `GroupedCard` con divisores `outlineVariant`, `SectionHeader`
    (`Label`/`Title`, con `heading()`), `IconTile` neutro, `ListRow` (botón, mínimo 56 dp, texto
    secundario simple o `AnnotatedString`), `SwitchListRow` (toda la fila con rol Switch),
    `ListRowChevron` y `ListRowValue` (pastilla `primaryContainer`). `AppCardDefaults.InnerShape`
    (16 dp) es la forma de las cards anidadas dentro de sheets y cards.
  - `GroupItem`, `InfoGroupItem` y `OutlinedListCard` se reconstruyeron sobre `ListRow` y
    `GroupedCard`. El guard de acento comprueba la pastilla en `ListRowValue`.
  - Se borraron `ExpenseCardShape`, `SheetCardShape`, `SettingsIconContainer`,
    `SettingsValueBadge`, `SettingsSwitch`, `DialerSectionHeading` y `DialerGroupedSurfaceItem`
    (el marcador usa `GroupedCard` y conserva el resaltado de dígitos).
  - Ajustes, Acerca de, onboarding, estado del teléfono y marcación rápida perdieron los tintes
    `accentColor.copy(alpha)`; se quitaron de `.editorconfig` las excepciones de
    `accent-hierarchy` de `AboutScreen.kt` y `SettingsComponents.kt`.
  - `SettingsItemContent` mantiene su layout propio porque coloca la pastilla de valor debajo del
    texto cuando el ancho es menor de 340 dp o la fuente es del 130 %; usa las piezas y medidas
    compartidas.
  - Se quedan como están: `OptionLabel` del lienzo de Paint (etiqueta de control, no cabecera),
    los botones sociales de Acerca de y las pastillas de 999 dp, que son chips.
  - No se ejecutaron tests instrumentados (sin dispositivo); compilan. La revisión visual en
    claro/oscuro y en tamaños compact/medium/expanded queda en la verificación manual.

### Fase 7: selección e interruptores coherentes
- [x] Contratos: un solo `SettingSwitch` (se elimina el privado `SettingsSwitch`); `SwitchRow`,
      `CheckboxRow` y `RadioRow`; `AppFilterChip` con `primaryContainer` al seleccionar;
      `DefaultTagColor` como constante del tema.
- [x] Archivos: `FavoritesScreen`, `ShapeStyleDialog`, `PaintScreen`, `VoiceScreen`,
      `SimSelectionSheet`, `CallSettingsSheets`, `SettingsComponents`, `DuplicateContactsScreen`,
      `GameSetupDialog`; FilterChips de `QRTemplateForms`, `TagFilterBar`, `PhotoSelector`,
      `ReminderScreen`, `ExpenseSearchScreen`, `SettingsAdjustSheets`; chips propios
      (`FloatingOptionChip`, `TodayChip`, `ToolsPresetSelector`, `TagAssignmentDialog`).
- [x] Tests: Compose test de `SwitchRow` (toggleable, rol) y de `AppFilterChip`.
- [x] Validación: `./scripts/check.sh`.
- Notas de implementación:
  - `SettingSwitch` es el único switch y usa los colores por defecto de Material 3;
    `SwitchListRow` lo usa. Las filas se llaman `SwitchListRow`, `CheckboxListRow` y
    `RadioListRow` (en `ListComponents.kt`, junto a `ListRow`) y se activan desde toda la fila.
  - `AppFilterChip` (`AppFilterChip.kt`): `primaryContainer` al seleccionar y borde
    `outlineVariant`. Muestra una marca al inicio, o al final si el chip ya lleva icono, para que
    la selección no dependa solo del color.
  - `DefaultTagColor` y `tagColorOrDefault()` en el tema sustituyen el azul repetido en
    `TagChip` y `TagFilterBar`. Los valores por defecto de Room (`"#2196F3"`) se quedan en
    `:core:database`, que no depende del tema.
  - Migrados: favoritos (switches y orden), fusión de duplicados, categorías de avatar, redes
    sociales, filtro y asignación de etiquetas, recordar SIM, presets de Ajustes, interruptores de
    Paint y Voz, presets de herramientas (ahora filas de radio), calendarios de festivos,
    recordatorios de notas y del workspace, plantillas y seguridad Wi-Fi de QR, filtros de
    búsqueda de gastos y filtros del historial de llamadas (`IconToggleButton` con
    `primaryContainer`).
  - `FloatingOptionChip` y `TodayChip` son acciones, no selección: siguen siendo propios, sin
    tintes de acento.
  - Se borró la string `favorites_shape_section_title`: la fila de forma de favoritos se titula
    con su propia opción.
  - Se quedan como están: `GameSetupDialog` (identidad arcade), `NoteRoundCheckbox` (diseño
    propio con semántica correcta), los diálogos de Paint sin uso (pendientes de decisión), el
    chip de estado de `PhoneStatusScreen` y la etiqueta de coincidencia de duplicados (son
    indicadores de solo lectura).

### Fase 8: barras superiores y feedback
- [x] Contratos: `SelectionTopBar` en `:core:ui`; puente de eventos `UiMessage` de ViewModel a
      snackbar.
- [x] Archivos: `ContactListScreen` y `HistoryScreen` (barra de selección); toasts de pantallas
      con snackbar (`QRScannerScreen`, `QRHistoryDialog`, `NoteListScreen`, `ProfileScreen`,
      `ExpenseManagerScreen`, `PasswordBackupActions`) y de ViewModels/utils
      (`ContactsViewModel`, `JsonUtils`, `PasswordJsonUtils`, `EncryptedDraftViewModel`). Se
      quedan como toast `PhoneActions`, `VaultAutofillActivity` y el "atrás otra vez" de
      `MainScreen`.
- [x] Tests: JVM del ViewModel que emite `UiMessage`; Compose de `SelectionTopBar`.
- [x] Validación: `./scripts/check.sh`, `./scripts/verify-quality-contract.sh`.
- Notas de implementación:
  - `SelectionTopBar` (`:core:ui`) sustituye las dos barras de selección copiadas en contactos e
    historial: título en plural `selection_count` anunciado como live region, icono Cerrar,
    seleccionar todo y borrar, con los estilos Minimal, Retro y Modern.
  - `UiMessage`, `UiMessageChannel` y `UiMessageEffect` (`ui/feedback/UiMessage.kt`): el
    ViewModel envía recursos de string o plural y la pantalla los muestra en su snackbar mientras
    está STARTED. En el pager de pestañas solo recoge la página visible
    (`LocalUiMessagesActive`), para que un mensaje no se consuma en una pestaña vecina.
  - `ContactsViewModel`, `EncryptedDraftViewModel` y las copias de seguridad del vault usan el
    canal. "Contacto eliminado" y "Perfil eliminado" aparecen en la pantalla a la que vuelve el
    usuario; el de perfil solo si el borrado funcionó.
  - `JsonUtils` y `PasswordJsonUtils` ya no muestran toasts: devuelven un resultado y la pantalla
    elige el mensaje.
  - Pasaron a snackbar: escáner y historial QR (este dentro de su sheet, que sigue abierto),
    gastos (exportar e importar), notas, perfil, ajustes (exportar contactos) y las 7 pantallas
    con borrador protegido.
  - El nombre de etiqueta repetido se valida dentro del formulario (`tag_name_exists`, error en
    el campo y guardar deshabilitado) en notas y en la asignación de etiquetas, en lugar de un
    aviso que quedaba detrás del sheet. Las etiquetas de contactos no se validan porque su
    almacén admite nombres repetidos.
  - Se quedan como toast: `PhoneActions`, `VaultAutofillActivity`, el "atrás otra vez" de
    `MainScreen` y los helpers de `core/ui/utils` (`UrlUtils`, `PermissionUtils`,
    `ClipboardUtils`), que no tienen una pantalla con snackbar.

### Fase 9: reglas para que no vuelva
- [x] Contratos: con `create-rule`: ampliar `funphone:accent-hierarchy` para detectar el alias
      `accentColor` de `primary`; nueva regla que prohíba `AlertDialog`/`ModalBottomSheet` y
      `RoundedCornerShape(999.dp)` en botones fuera de `core/*`; nueva regla contra
      `fontSize = N.sp` en `feature/*` (excepto widgets Glance). Cada una con baseline en
      `.editorconfig` para lo que quede.
- [x] Archivos: `ktlint-rules/`, `docs/conventions/`, `.editorconfig`, `AGENTS.md` (línea
      `Enforced by`) y un catálogo de componentes en `DESIGN.md`.
- [x] Tests: caso rojo y verde de cada regla en `ktlint-rules/src/test`; `BaselineTest`.
- [x] Validación: `./gradlew ktlintCheck :ktlint-rules:test`, `./scripts/check.sh --full`.
- Notas de implementación:
  - `funphone:accent-hierarchy` detecta además `x.copy(alpha = ...)` cuando `x` es un alias local
    de `colorScheme.primary`.
  - `funphone:shared-components` prohíbe `AlertDialog`, `BasicAlertDialog`, `ModalBottomSheet` y
    los botones Material 3 en `feature/*` y `app`, solo cuando vienen de
    `androidx.compose.material3`. Sustituye a la idea de prohibir `RoundedCornerShape(999.dp)` en
    botones: saber si una forma es de un botón exigiría adivinar, y las pastillas de 999 dp son
    legítimas en chips y badges. Prohibir el botón propio cubre lo mismo de forma exacta.
  - `funphone:no-fixed-font-size` prohíbe `fontSize = <literal>.sp` en `feature/*`.
  - `:feature:games` queda fuera de las dos reglas nuevas por la decisión de identidad arcade, y
    `:feature:widgets` fuera de la de fuentes (Glance).
  - Baseline nuevo en `.editorconfig`: 5 archivos de `shared-components` (pantallas en llamada,
    vista previa en llamada, enlace de cuentas en detalle, botones sociales de Acerca de y barra
    compacta de Paint, las excepciones de la fase 1), 13 de `no-fixed-font-size` y 9 de
    `accent-hierarchy`.
  - Documentos: `docs/conventions/shared-components.md`, `docs/conventions/typography.md`, la
    ampliación de `accent-hierarchy.md`, el catálogo de componentes en DESIGN.md §4 y la línea
    `Enforced by` en AGENTS.md.

## Verificación manual pendiente en todas las fases

Claro y oscuro, fuente al 200 %, TalkBack en los componentes nuevos y una pasada por cada
módulo tocado en un dispositivo. Las fases no tocan Room, Telecom ni seguridad.
