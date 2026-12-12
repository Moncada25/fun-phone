# Ampliar la personalización: tema, llamadas, navegación, notas, QR, Pomodoro y widgets

Investigación del 2026-12-11 sobre `src/main`. Ninguna fase cambia el esquema Room (congelado en
la versión 33) ni añade permisos, red o dependencias.

## Hallazgos

- `ContactsAppTheme` acepta `dynamicColor`, pero nadie lo activa y `withAccentPalette` sobrescribe
  los roles de acento: hoy solo cambiaría fondo y superficie, no el acento.
- El acento libre sigue cableado (`accent_color_name = "custom"`, export e import) aunque la UI ya
  no lo ofrece. `createAccentPalette` corrige `primary`, `onPrimary` y `onPrimaryContainer` a
  4.5:1 con cualquier semilla. Lo único sin corregir es la **semilla cruda**, que se pinta en la
  barra Retro, la barra de estado Retro y las píldoras de `MainTopBar`/`SecondaryTopBar`: una
  semilla parecida al fondo hace desaparecer esas piezas. Ese es el fallo que motivó quitarlo.
- El bloqueo global bloquea **de inmediato** al salir de la app. Los 3 minutos de
  `DEFAULT_GRACE_MILLIS` solo cubren pantallas externas abiertas por la app para obtener un
  resultado.
- `PomodoroSettings` vive en memoria; el ViewModel es dueño del temporizador.
- Las respuestas rápidas son 4 strings fijas en `RejectWithMessageSheet`; ninguna otra superficie
  las ofrece.
- Las pestañas se construyen en `MainScreen` con orden fijo y `MainTabsScaffold` usa
  `when (page) { 0 -> … }`. Extras ya se puede ocultar con `toolsMenuHidden`. Ajustes solo es
  alcanzable desde Extras o desde la barra de Contactos. La notificación de llamada perdida y el
  widget de recientes abren Recientes.
- `CallBackdrop` es el único punto que dibuja el fondo de llamada; sin imagen usa un degradado
  neutro del tema. Los números desconocidos nunca tienen fondo.
- Los widgets son Glance, sin estado por widget ni `android:configure`. En Android 12+ usan los
  colores del sistema y nunca leen el acento de la app.
- La lista de notas ordena por `isPinned DESC, timestamp DESC` en el DAO. `Note` no tiene campo
  de color. `NoteListScreen.kt` está a 62 líneas de su techo (1372).
- `generateQRCode` pinta la `BitMatrix` ya escalada en negro sobre blanco con ECC H.

## Decisiones

- **Un solo PR con un commit por fase**: es lo pedido; cada fase compila y pasa sus checks sola,
  así que se puede revisar commit a commit o partir después. Descartado: 9 PR encadenados.
- **Material You toma la semilla de `dynamicColorScheme().primary`** y conserva los estilos
  oscuros propios (AMOLED, gris, dim) y la corrección de contraste. Descartado: usar el esquema
  dinámico completo, que rompería AMOLED y el contrato neutral-first. Solo Android 12+; mientras
  está activo el selector de acento queda deshabilitado.
- **Acento libre con semilla segura**: `AccentPalette` expone la semilla ya corregida a un mínimo
  de 3:1 contra fondo y superficie (umbral WCAG para componentes no textuales), y todo lo que
  pinta la semilla cruda pasa a usar esa. Así ninguna semilla, elegida o importada, puede dejar
  una barra invisible. Descartado: rechazar colores en el selector, que no protege los backups
  importados ni el cambio de modo claro a oscuro.
- **Tema programado como cuarto modo** (`ThemeMode.SCHEDULED`) con hora de inicio y fin del modo
  oscuro (por defecto 19:00–07:00). Una política pura decide y un único composable resuelve el
  modo efectivo para los cinco puntos que llaman a `ContactsAppTheme`. Descartado: amanecer y
  atardecer, que exigirían ubicación.
- **"Bloquear después de"**: inmediato (por defecto, igual que hoy), 1, 5 o 15 minutos en segundo
  plano. Solo afecta al bloqueo global; la bóveda y las secciones sensibles no cambian. El reloj
  es `elapsedRealtime`, que no se puede adelantar cambiando la hora del sistema.
- **Respuestas rápidas**: hasta 6, de 160 caracteres como máximo (`RejectMessagePolicy`),
  guardadas en DataStore. Mientras el usuario no las edite se muestran las 4 localizadas.
- **Navegación**: las cuatro pestañas se reordenan; Favoritos y Extras se pueden ocultar;
  Contactos y Recientes son fijas, porque Ajustes vive en Contactos y la notificación de llamada
  perdida y el widget aterrizan en Recientes. Extras sigue usando `toolsMenuHidden` como única
  fuente. La pantalla de inicio solo ofrece pestañas visibles y cae en la primera visible.
- **Fondo de llamada global**: un solo ajuste para llamada entrante y en curso, con degradados
  dibujados en Compose (sin assets) y una imagen propia. El fondo del contacto siempre gana; el
  global también cubre números desconocidos. Se modela como tipo sellado en `CallBackdrop`.
- **Widgets**: una actividad de configuración en `:app` (junto a `ContactDetailActivity`) con la
  pantalla en `:feature:widgets`, estado por widget con `PreferencesGlanceStateDefinition` y
  `reconfigurable|configuration_optional`. Opciones: opacidad del fondo y colores (sistema o
  acento de la app) en todos; carpeta y cantidad en Notas; mostrar nombres en Favoritos; solo
  perdidas en Recientes. No se renombra ningún receiver.
- **Notas**: vista lista o cuadrícula y orden por modificación, creación o título, siempre con
  fijadas primero. El orden se aplica en memoria (sin tocar el DAO). No hay orden por color
  porque `Note` no tiene ese campo. El control nuevo va en un archivo aparte por el techo de
  líneas.
- **QR**: color del código desde una paleta segura más color libre que exige 4.5:1 contra el
  fondo blanco, y módulos cuadrados, redondeados o puntos. El fondo siempre es blanco y se
  mantiene ECC H para que siga siendo legible por cualquier lector.
- **Ajustes nuevos en el backup JSON** (`AppSettingsBackup`) con valor por defecto, para no
  romper backups antiguos.

## Decisiones que cambiaron al implementar

- **Fase 1, sin corrección 3:1 de la semilla**: la semilla cruda solo se usa como contenedor con
  contenido `onSeed`, así que nunca deja texto ilegible, y corregirla volvía oliva los amarillos.
  El único caso invisible era `primaryContainer` (selección) cuando la semilla coincide con la
  superficie; ahora cae al tinte del `primary` ya corregido. Material You es la primera opción de
  la hoja de acento ("Colores del fondo de pantalla") y "Color personalizado" abre el selector.
- **Fase 4 y 8, preferencias locales a la feature**: Pomodoro y vista/orden de notas viven en un
  store de su módulo sobre el DataStore único, no en `AppSettingsViewModel` ni en el backup JSON.
  La cuadrícula de notas es `LazyVerticalGrid` de dos columnas.
- **Fase 5 y 7, ajustes de llamadas en `CallPreferences`**: igual que el resto de ajustes de
  llamadas, no entran en el backup JSON. El fondo global ofrece seis degradados y una imagen
  propia copiada a `filesDir/call_background`; el avatar solo se oculta con imagen.
- **Fase 6, hoja en lugar de pantalla**: el orden se cambia con flechas arriba/abajo en una hoja
  de Ajustes (accesible sin arrastre). Extras se sigue ocultando con el ajuste existente
  `toolsMenuHidden`; `MainTabsConfig.hidden` solo cubre Favoritos. `NavigationViewModel` no cambia:
  la pestaña inicial y el destino de Atrás se resuelven con `MainTabsConfig.startupRoute` y
  `homeRoute`.
- **Fase 9, solo paleta fija**: ocho colores validados, sin color libre, porque
  `QRGeneratorScreen` no recibe los ajustes de la app. Rasterizador en Kotlin puro, salida 1024 px.
- **Fase 10, catálogo de acentos compartido**: `AccentColorCatalog` en `:core:ui` es ahora la
  fuente de `AppSettingsViewModel.availableColors` y de los widgets.

- **Fase 10, segundo refresco tras guardar**: en el emulador, cuando Glance no tenía una sesión
  viva el primer `update` pintaba el estado anterior. `WidgetUpdateHelper.refreshAfterSessionStart`
  repite el refresco un segundo después; validado con y sin sesión viva.

## Verificación manual pendiente

- Envío real del SMS al rechazar con una respuesta propia (depende del operador).
- Widgets en launchers de terceros y en API 29–30, donde la configuración se abre al añadirlos.
- Pantalla de llamada sobre el bloqueo en dispositivos OEM.

## Fases

### Fase 1: el acento puede seguir el fondo de pantalla o ser un color libre sin romper la UI
- [x] Contratos: `AccentPalette.seed` corregida a 3:1 (se conserva `MIN_CONTENT_CONTRAST`);
      `dynamic_color` en `AppSettingsViewModel` y `AppSettingsBackup`; `ContactsAppTheme` deriva
      la semilla dinámica; fila "Colores del fondo de pantalla" (Android 12+) y opción
      "Personalizado" con `ColorPickerDialog` en la hoja de acento.
- [x] Archivos: `core/designsystem/.../theme/{AccentPalette,ContactsAppTheme}.kt`,
      `AppSettingsViewModel.kt`, `AppSettingsBackup.kt`, `SettingsAppearanceSheets.kt`,
      `SettingsSections.kt`, `SettingsScreen.kt`, los cinco puntos de entrada del tema, strings
      de `feature/settings` en 5 idiomas.
- [x] Tests: `AccentPaletteTest` con semillas extremas (blanco en claro, negro en AMOLED, gris
      del fondo dim) que exigen 3:1 en la semilla y 4.5:1 en contenido; `AppearanceBackupTest`.
- [x] Validación: unit tests, `verify-accent-color-contract.sh`, `verify-localization.sh`,
      `assembleCommunityDebug`; en emulador, acento blanco en claro y negro en AMOLED con los
      tres estilos de barra.

### Fase 2: el modo oscuro se activa solo por horario
- [x] Contratos: `ThemeMode.SCHEDULED`; `ThemeSchedule(startMinutes, endMinutes)` y
      `ThemeSchedulePolicy.isDark(nowMinutes, schedule)`; `rememberEffectiveThemeMode` en
      `:core:ui`; claves `theme_schedule_start`/`theme_schedule_end`; hoja de tema con las dos
      horas.
- [x] Archivos: `ThemeOptions.kt`, política nueva en `:core:designsystem`, `AppSettingsViewModel`,
      `AppSettingsBackup`, hoja de tema en `feature/settings`, puntos de entrada del tema,
      `GradientUtils.kt`.
- [x] Tests: política JVM (rango que cruza medianoche, inicio igual a fin, bordes exactos).
- [x] Validación: unit tests, localización, build; en emulador, cambiar la hora del sistema.

### Fase 3: el bloqueo de la app espera el tiempo que elija el usuario
- [x] Contratos: `AppLockTimeout { IMMEDIATE, ONE_MINUTE, FIVE_MINUTES, FIFTEEN_MINUTES }`,
      clave `app_lock_timeout`; `AppLockSession` recuerda el instante de `onStopped` y decide al
      volver; fila "Bloquear después de" visible con el bloqueo activo.
- [x] Archivos: `core/security/.../AppLock.kt`, `AppLockGate.kt`, `AppLockToggle.kt`,
      `SettingsSections.kt`, `SettingsScreen.kt`, strings.
- [x] Tests: `AppLockPolicyTest` (inmediato igual que hoy, dentro y fuera del plazo, proceso
      recreado bloquea siempre).
- [x] Validación: unit tests de `:core:security`, localización; en emulador, salir y volver antes
      y después del plazo.

### Fase 4: Pomodoro recuerda su configuración
- [x] Contratos: los cuatro valores de `PomodoroSettings` en DataStore mediante `AppDataStore`
      (mismo patrón que `MenstrualCalendarViewModel`); se cargan al crear el ViewModel.
- [x] Archivos: `PomodoroViewModel.kt`, un store pequeño en `feature/tools`.
- [x] Tests: JVM del mapeo y de los límites (valores fuera de rango vuelven al defecto);
      `PomodoroScreenTest` existente.
- [x] Validación: unit tests de `:feature:tools`; en emulador, cambiar, cerrar la app y reabrir.

### Fase 5: las respuestas rápidas al rechazar una llamada son editables
- [x] Contratos: `QuickReplyPolicy` (máximo 6, sanea con `RejectMessagePolicy`, sin duplicados ni
      vacíos); clave `reject_quick_replies` en `CallPreferences`; `RejectWithMessageSheet` recibe
      la lista; hoja "Respuestas rápidas" en Llamadas con añadir, editar, borrar y restablecer.
- [x] Archivos: `RejectWithMessageSheet.kt`, `IncomingCallScreen.kt`, `StorePreviewActivity.kt`,
      `CallPreferences.kt`, `CallSettingsViewModel.kt`, `CallSettingsSheets.kt`,
      `SettingsSections.kt`, `SettingsScreen.kt`, strings.
- [x] Tests: política JVM; `CallSheetsTest` y `CallSettingsSheetsTest`.
- [x] Validación: unit tests, `verify-telecom-contract.sh`, fila TEL-M04 de
      `TELECOM_REGRESSION_MATRIX.md` en emulador (llamada entrante simulada). El envío real del
      SMS depende del operador y queda como verificación manual en dispositivo.

### Fase 6: las pestañas principales se reordenan y se ocultan
- [x] Contratos: `MainTabsConfig(order, hidden)` con `normalized()` (Contactos y Recientes nunca
      ocultas, rutas desconocidas descartadas, faltantes añadidas); clave `main_tabs`;
      `MainTabsScaffold` resuelve la página por ruta; `NavigationViewModel` valida contra las
      visibles; inicio y Back caen en la primera visible; fila "Pestañas" en General con la UI
      de reordenar de herramientas.
- [x] Archivos: `MainScreen.kt`, `MainTabsScaffold.kt`, `NavigationViewModel.kt`,
      `NavigationEffects.kt`, `MainActivity.kt`, `SettingsPreferenceSheets.kt`, pantalla nueva de
      reordenar, `AppSettingsViewModel`, `AppSettingsBackup`, strings.
- [x] Tests: `MainTabsConfig` JVM; `NavigationViewModelTest`; `MainTabNavigationBarTest`.
- [x] Validación: unit tests, `verify-quality-contract.sh`, build; en emulador, reordenar,
      ocultar Favoritos, reiniciar, y abrir el widget de favoritos con la pestaña oculta.

### Fase 7: todas las llamadas pueden tener un fondo por defecto
- [x] Contratos: `CallBackground { None, Preset(id), Image(uri) }` en `CallBackdrop` y los dos
      layouts; `CallBackgroundPreset` con sus degradados; `GlobalCallBackgroundStore` en
      `:core:ui` (misma validación que los stores por contacto); clave `call_background`;
      fila "Fondo de llamada" en Llamadas con vista previa.
- [x] Archivos: `CallComponents.kt`, `IncomingCallLayout.kt`, `InCallLayout.kt`,
      `IncomingCallScreen.kt`, `InCallScreen.kt`, las dos vistas previas del formulario de
      contacto, store nuevo, `SettingsSections.kt`, `SettingsScreen.kt`, strings.
- [x] Tests: JVM de la resolución (contacto gana, global cubre desconocidos, imagen ausente cae
      en ninguno); Compose test del backdrop con preset.
- [x] Validación: unit tests, `verify-telecom-contract.sh`, `verify-feature-boundaries.sh`,
      filas TEL-M02, TEL-M03 y TEL-M08 en emulador con contacto con fondo, sin fondo y número
      desconocido. La pantalla de bloqueo en dispositivos OEM queda como verificación manual.

### Fase 8: la lista de notas cambia de vista y de orden
- [x] Contratos: `NotesViewMode { LIST, GRID }`, `NotesSortOrder { MODIFIED, CREATED, TITLE }`,
      `sortNotes()` puro con fijadas primero; claves `notes_view_mode` y `notes_sort_order`;
      opción "Vista y orden" en el menú de la barra; secciones por fecha del scroller solo con
      orden por fecha.
- [x] Archivos: archivo nuevo para la hoja y la cuadrícula, `NoteListScreen.kt` (cambio mínimo),
      `AppSettingsViewModel`, `AppSettingsBackup`, strings de `feature/notes`.
- [x] Tests: `sortNotes` JVM (fijadas, títulos sin distinguir mayúsculas ni acentos, `createdAt`
      en cero cae en `timestamp`).
- [x] Validación: unit tests, `verify-quality-contract.sh` (techo de líneas), localización; en
      emulador, ambas vistas con texto grande.

### Fase 9: el código QR se genera con color y forma propios
- [x] Contratos: `QrStyle(color, moduleShape)`, `QrModuleShape { SQUARE, ROUNDED, DOTS }`,
      `renderQr(content, style, size)` sobre la matriz de módulos; validación de contraste con
      `contrastRatio`; selector entre el formulario y el botón de generar.
- [x] Archivos: renderizador nuevo en `feature/qr`, `QRGeneratorScreen.kt`, strings.
- [x] Tests: ida y vuelta con `ZxingQrReader` para cada forma y cada color de la paleta (flavor
      community); JVM de la validación de contraste.
- [x] Validación: unit tests, localización; en emulador, generar y escanear con el lector propio.

### Fase 10: cada widget se configura al añadirlo y después
- [x] Contratos: `WidgetOptions` por tipo con claves Glance; `WidgetConfigActivity` con filtro
      `APPWIDGET_CONFIGURE`; `android:configure` y `widgetFeatures` en los cuatro
      `*_widget_info.xml`; los widgets leen sus opciones en `provideGlance`.
- [x] Archivos: `feature/widgets/.../{WidgetOptions,WidgetConfigScreen}.kt`, los cuatro widgets,
      `WidgetChrome.kt`, actividad en `app/.../widget/`, `AndroidManifest.xml`, los `xml/` de
      widgets, lista de `verify-accent-color-contract.sh`, strings.
- [x] Tests: JVM del mapeo de opciones y sus límites; `FavoritesWidgetRenderingPerformanceTest`
      y `WidgetLaunchRecreationTest` existentes.
- [x] Validación: unit tests, `lintCommunityDebug`, `verify-telecom-contract.sh` (guard del
      manifest), `verify-feature-boundaries.sh`; en emulador, añadir y reconfigurar cada widget.
      El comportamiento en launchers de terceros queda como verificación manual.

### Fase 11: cierre
- [x] `./scripts/check.sh` completo.
- [x] Recorrido en el emulador `Test_Automation` con capturas de cada fase.
- [x] PR en inglés con la evidencia.
