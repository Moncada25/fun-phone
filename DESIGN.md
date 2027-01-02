# Sistema de diseño de Fun Phone

Este documento define el sistema UI/UX de Fun Phone. Es una referencia viva y normativa para
diseñar, implementar y revisar nuevas experiencias en la aplicación. Describe la interfaz actual y
establece los contratos que deben conservar su coherencia, accesibilidad y carácter local-first.

Para requisitos de producto consulta [PRD.md](PRD.md); para gates verificables de accesibilidad,
adaptabilidad y rendimiento consulta [QUALITY_RELEASE_GATES.md](QUALITY_RELEASE_GATES.md).

## 1. Principios de experiencia

### Privacidad visible, no implícita

- Los datos personales permanecen en el dispositivo y la interfaz no debe sugerir sincronización o
  respaldo remoto cuando no existen.
- Las funciones con acceso a contactos, llamadas, calendario, cámara, micrófono o red explican el
  propósito antes de solicitar acceso.
- Las rutas de red de festivos y preview social/web se activan por una acción explícita del usuario;
  sus límites y destinos se documentan en `PRIVACY_DATA_FLOW.md`.
- Ningún estado, texto, captura o log de UI debe revelar contraseñas, notas protegidas, números o
  datos personales innecesarios.

### Claridad antes que densidad

- Cada pantalla debe tener una acción principal reconocible y una jerarquía visual inequívoca.
- Las acciones secundarias se agrupan en barras, menús o superficies consistentes; no compiten con
  la tarea principal.
- Los estados del sistema se expresan con texto y semántica, además de color o iconos.
- La personalización nunca debe reducir legibilidad, contraste, tamaño táctil o comprensión.

### Integración Android predecible

- Los permisos se solicitan en contexto y siempre ofrecen una ruta de recuperación.
- Las acciones de Telecom, Contacts Provider, Calendar y Sharesheet respetan los patrones del
  sistema y no simulan capacidades ausentes.
- Back cierra primero la superficie transitoria o destino secundario actual y solo después abandona
  el flujo principal.

### Accesibilidad como requisito funcional

- TalkBack, texto grande, orientación horizontal y pantallas amplias forman parte del contrato de
  cada flujo, no son mejoras opcionales.
- Toda acción debe seguir siendo comprensible sin color, animación, sonido o vibración.
- Las preferencias de movimiento, fuente, escala y hápticos del usuario se respetan en todas las
  superficies que las consumen.

## 2. Arquitectura de información

La experiencia principal se organiza en cuatro pestañas dentro de un `HorizontalPager`. Los flujos
de detalle y herramientas se abren como destinos secundarios administrados por
`NavigationViewModel` y `SecondaryScreen`.

```mermaid
flowchart TD
    Entry[Inicio / onboarding] --> Main[Superficie principal]
    Main --> Favorites[Favoritos]
    Main --> Contacts[Contactos]
    Main --> History[Historial]
    Main --> Tools[Herramientas]
    Favorites --> Detail[Detalle de contacto]
    Contacts --> Detail
    History --> Detail
    Main --> Dialer[Marcador]
    Tools --> Productivity[Notas · Gastos · Pomodoro]
    Tools --> Protected[Contraseñas · contenido protegido]
    Tools --> Utilities[QR · Voz · Festivos · Paint]
    Tools --> Games[Juegos]
    Protected --> Auth[Biometría / PIN]
    Main --> Settings[Ajustes · Estado del teléfono]
```

Las superficies del sistema pueden entrar sin recorrer la navegación principal. Deben restaurar el
contexto correcto y ofrecer una salida clara.

La bienvenida hace una sola pregunta: para qué se quiere la app. Teléfono y contactos viene elegido y,
como Todo, sigue a una configuración guiada; Notas, contraseñas y otras herramientas entra directo a
Herramientas, sin pedir permisos, y el indicador muestra un solo paso. La respuesta fija las herramientas visibles y la pantalla
inicial al terminar, no al tocarla. Los presets y el modo personalizado se eligen en Ajustes. La configuración pide un solo paso, el rol de teléfono, y explica qué activa y qué lista
de accesos puede mostrar Android; solo enumera los permisos que falten después. Quien no quiera
cambiar su app de teléfono puede usar solo sus contactos. Las alarmas exactas no se piden aquí: los
recordatorios de cumpleaños las ofrecen en la ficha del contacto. Cada acción se inicia con una
pulsación explícita; si se pospone, la misma capacidad se recupera desde Estado del
teléfono sin ocultar los contactos ni mostrar un diálogo automático al entrar en la pantalla
principal.

```mermaid
flowchart LR
    System[Android] -->|tel: / rol de marcador| Dialer[Marcador]
    System -->|llamada entrante o activa| Calls[UI de llamada]
    Widget[Widgets] --> Favorites[Favoritos]
    Widget --> Notes[Notas]
    Shortcuts[Atajos] --> Destination[Destino solicitado]
    Destination --> Main[Estado de navegación compartido]
```

### Contrato de navegación

- `NavigationItem` define exclusivamente las cuatro pestañas principales.
- `SecondaryScreen` representa destinos secundarios y debe actualizarse junto con su renderizado y
  sus pruebas cuando se agregue una ruta.
- Las pestañas conservan su posición de scroll y selección al abrir y cerrar destinos secundarios.
- Los deep links, widgets y atajos convergen en el mismo estado de navegación; no deben crear una
  segunda jerarquía paralela.
- Una pantalla secundaria usa `SecondaryTopBar` o un patrón equivalente con acción Back localizada.
- `NavigationViewModel` conserva una pila ligera de rutas secundarias y la dirección de transición.
  La flecha y Back usan `navigateBack`; guardar reemplaza el editor mediante `replaceSecondary`.
  Telecom conserva su cierre especial al destino principal. Se restauran rutas, identificadores y
  offsets; los datos de contactos o notas se vuelven a resolver, sin guardarlos en el estado de navegación.

## 3. Fundamentos visuales

La implementación canónica vive en
`core/designsystem/src/main/java/com/bookverse/contacts/ui/theme/ContactsAppTheme.kt`. Los nombres y valores de
este documento describen esa implementación; el código sigue siendo la fuente de verdad ejecutable.

### Color

Fun Phone ofrece cuatro esquemas de superficie:

| Esquema | Fondo | Superficie | Uso |
| --- | --- | --- | --- |
| Claro | gris azulado muy claro | blanco | experiencia diurna de alto contraste |
| AMOLED | negro | gris carbón | modo oscuro con fondo negro real |
| Gris oscuro | gris profundo | gris elevado | alternativa oscura con separación tonal |
| Dim | gris medio oscuro | gris aclarado | menor contraste luminoso sin perder legibilidad |

El color de acento es personalizable y funciona como semilla, no como color plano de uso universal.
`ContactsAppTheme` deriva roles contrastados y un container suave para que la preferencia permanezca
visible sin competir con el contenido. `MaterialTheme.colorScheme` es la API predeterminada para
fondos, superficies, contenido, contornos y estados.

La jerarquía es neutral-first: cards, headers, iconos decorativos, listas y acciones secundarias
usan roles de superficie; selección e indicadores usan `primaryContainer`/`onPrimaryContainer`; y
`primary`/`onPrimary` se reservan para la acción principal, foco y anclajes pequeños de identidad.
El color semilla exacto solo se usa en el selector y en barras Retro elegidas explícitamente.

Los colores funcionales existentes —aceptar/rechazar/finalizar llamadas, errores, badges y estados
de presupuesto— son tokens semánticos. Un color específico de dominio solo se añade al tema cuando
su significado es estable y reutilizable.

Reglas:

- No introducir `Color(0x...)` en pantallas o componentes si existe un token semántico equivalente.
- Consumir los roles derivados del tema; no recolectar ni propagar la semilla desde cada pantalla.
- No crear containers con `primary.copy(alpha = ...)`; usar `primaryContainer` para selección y
  superficies teñidas.
- Resolver el color de contenido con el par correspondiente (`onPrimary`, `onPrimaryContainer`) o
  una decisión explícita de contraste.
- Combinar error, éxito, alerta o selección con texto, forma, icono o semántica.
- Verificar estados normal, pressed, disabled, selected y focused en claro y en los tres modos
  oscuros.
- Los scrims deben conservar el foco visual y no ocultar información indispensable.

### Tipografía

`ContactsAppTheme` conserva la escala completa de Material 3 y aplica la familia seleccionada a
todos los roles tipográficos. `Fonts.kt` contiene las familias disponibles y es el catálogo
ejecutable.

- Usar roles de `MaterialTheme.typography`; evitar tamaños aislados salvo componentes de identidad
  ya establecidos.
- Mantener una jerarquía consistente: títulos para contexto, body para contenido y labels para
  controles o metadatos.
- La escala configurada por el usuario multiplica la escala del sistema; ninguna pantalla puede
  asumir `fontScale == 1.0`.
- Las fuentes decorativas no justifican truncar acciones, reducir targets ni forzar una sola línea.
- Números críticos —teléfono, temporizadores, puntuaciones— deben priorizar legibilidad y alineación
  sobre ornamentación.

### Espacio, forma y elevación

- Partir de la escala y shapes de Material 3 y del ritmo ya usado por componentes compartidos.
- Usar espaciado consistente entre elementos equivalentes; evitar offsets negativos o valores
  arbitrarios para corregir una pantalla concreta.
- Las superficies elevadas comunican agrupación, selección o modalidad. No añadir sombra solo como
  decoración.
- Respetar edge-to-edge, `WindowInsets` y áreas del sistema. El contenido primario no puede quedar
  bajo barras, cutouts o navegación gestual.
- Preferir layouts fluidos con `weight`, restricciones o grids adaptables frente a anchos y alturas
  fijos.

### Iconografía

- Reutilizar primero Lucide y Material Icons ya incluidos.
- Un icono accionable requiere descripción localizada o semántica equivalente. Los iconos
  puramente decorativos usan `contentDescription = null`.
- No mezclar estilos visuales dentro del mismo grupo de acciones.
- Las acciones críticas no se representan únicamente con un símbolo ambiguo; deben incluir texto,
  tooltip, diálogo o contexto suficiente.

## 4. Componentes y patrones

Antes de crear una variante, revisar `ui/components/` y las implementaciones de pantallas similares.
La duplicación visual debe resolverse ampliando un componente compartido cuando el comportamiento
sea realmente común.

| Patrón | Referencia | Contrato principal |
| --- | --- | --- |
| Barra principal | `MainTopBar` | título, conteo y acciones coherentes con el estilo de acento |
| Barra secundaria | `SecondaryTopBar` | Back localizado, título por estilo y acciones contextuales |
| Barra de selección | `SelectionTopBar` | conteo en plural anunciado, Cerrar, seleccionar todo y acciones de lote |
| Acciones de barra | `ActionPillScope` y top-bar pills | targets accesibles y contraste sobre acento/superficie |
| Navegación principal | `MainTabNavigationBar` | cuatro destinos, selección visible y labels localizados; en el dock Moderno, según `NavigationLabelMode` (siempre con labels por defecto, o solo iconos), con el icono de 22 a 28 dp cuando no lleva label y el título como `contentDescription`; sin labels el dock mide 56 dp de alto (targets de 48 dp y margen interior de 4 dp); con labels, la lente cubre solo el icono (64 × 38 dp) y el label queda debajo en color neutro (`onSurface`, seminegrita el seleccionado); «Respuesta al tocar» (encendido por defecto) añade una vibración leve al tocar un ítem; con «Animaciones de iconos» activo (apagado por defecto, en Apariencia de la app), el icono pasa de contorno a relleno siguiendo el progreso del pager y reproduce una animación propia al quedar seleccionado o al tocarlo de nuevo (el corazón late, la tarjeta de contactos gira, las manillas del historial retroceden y la estrella da una vuelta); las barras Minimal y Retro siempre muestran labels |
| Acciones | `AppButton` (`Primary`, `Secondary`, `Text`, `Destructive`, `Danger`) y `AppActionRow` | forma de píldora, altura mínima de 52 dp, cancelar a la izquierda y confirmar a la derecha |
| Campos | `TextField` y `AppTextFieldDefaults` | label persistente, error y ayuda en `supportingText`, selección `primaryContainer` |
| Feedback breve | `AppSnackbarHost`, `AppSnackbarState` y `UiMessage`/`UiMessageEffect` | mensaje accionable, no bloqueante y sin datos sensibles; los ViewModels envían recursos, no texto |
| Permisos | `PermissionBanner` / `PermissionRationaleSheet` | propósito, consecuencia y ruta de recuperación |
| Confirmación | `ConfirmDialog` | Cancelar siempre visible, verbo específico y `Danger` para lo destructivo |
| Avisos y diálogos centrados | `MessageDialog`, `LoaderDialog`, `OptionsDialog`, `AppDialogSurface` | marco común de 28 dp con la cabecera de los sheets |
| Sheets y formularios | `ButtonSheetScaffold`, `FormSheet`, `SettingsSelectionSheet` | acciones abajo y confirmación al descartar cambios; en Ajustes, una sola hoja abierta (`SettingsSheet`), y las opciones de un mismo tema van juntas en una hoja con secciones (`SettingsSheetSectionTitle`) en vez de filas separadas |
| Estados | `EmptyState`, `LoadingState`, `ErrorState` (`Full`, `Compact`, `Inline`) | título como cabecera, icono neutro y live region en carga y error |
| Contenido agrupado | `AppCard`, `GroupedCard`, `SectionHeader`, `ListRow`, `IconTile` | esquinas de 24 dp (16 dp anidadas), filas de 56 dp y cabeceras con semántica de heading |
| Reordenar arrastrando | `rememberReorderState`, `Modifier.reorderGestures` y `reorderableItem` (listas y grids) | pulsación larga con vibración, el elemento sigue al dedo con borde `primary`, el resto se atenúa, scroll cerca de los bordes y un solo guardado al soltar |
| Acciones rápidas con pulsación larga | `rememberActionFanState`, `Modifier.actionFanGestures`, `Modifier.actionFanItem` y `ActionFanOverlay` (grids) | al mantener, las acciones salen en abanico a 96 dp del dedo y el resto de la cuadrícula se atenúa; deslizar resalta una y muestra su nombre, soltar encima la ejecuta, soltar fuera cancela y soltar sin deslizar deja el abanico abierto para tocar; el abanico gira en los bordes y pasa a fila si no cabe; un toque cancelado por el sistema nunca ejecuta; máximo cuatro acciones, siempre en el mismo orden y con la destructiva en el extremo; las mismas acciones van como acciones personalizadas de accesibilidad |
| Selección | `SwitchListRow`, `CheckboxListRow`, `RadioListRow`, `SettingSwitch`, `AppFilterChip` | toda la fila conmuta, colores Material 3 y marca visible además del color |
| Resumen de funciones | `FeaturesGroup` (Acerca de) | cuadrícula de fichas con icono y nombre siempre visible; la elegida usa `primaryContainer` y su descripción sale en un panel fijo debajo, anunciado como live region; las columnas salen del ancho y del tamaño de letra (`FeatureGridPolicy`), sin dejar huecos en la última fila cuando el total lo permite |
| Autenticación | diálogos biométricos y PIN | no filtrar contenido antes del éxito ni conservarlo visible |

Las features no construyen `AlertDialog`, `ModalBottomSheet` ni botones Material 3 propios, ni
fijan `fontSize` con literales: lo comprueban `funphone:shared-components` y
`funphone:no-fixed-font-size`. Los juegos conservan su identidad arcade y quedan fuera de ambas
reglas.

### Barras y acciones

- Usar `MainTopBar` en las pestañas y `SecondaryTopBar` en destinos con regreso.
- El estilo Retro usa la semilla como contenedor; el estilo minimal usa fondo y pills de superficie.
- Moderno usa títulos al inicio, sin cápsulas. Las superficies de consulta usan la variante
  expandible; formularios, marcador, juegos y superficies interactivas usan una barra compacta fija.
  La búsqueda y la selección permanecen fijas. La flecha resuelve primero el teclado y después la búsqueda.
- Limitar las acciones visibles a las más frecuentes. El resto va a overflow o a una superficie
  contextual.
- El título no debe desaparecer para acomodar acciones; con texto grande se permite reflujo,
  reducción de densidad o traslado de acciones.

La expansión responde a la tarea de cada destino, no a la mera presencia de scroll:

| Tipo de tarea y destinos | Encabezado Moderno | Motivo |
| --- | --- | --- |
| Explorar: Contactos, Favoritos, Historial, Herramientas, catálogo de Juegos | Compacto inicial, expandible al tirar desde el inicio | Acercar título y acciones sin quitar espacio al recorrer contenido. |
| Consultar: detalle de contacto, perfil, Ajustes, Estado del teléfono, Acerca de, gastos y calendarios | Compacto inicial, expandible | Mantener continuidad con las listas y facilitar el acceso a las acciones de consulta. |
| Administrar listas: notas, contraseñas, carpetas, papeleras, etiquetas y duplicados | Compacto inicial, expandible; fijo durante búsqueda/selección cuando aplique | Recorrer colecciones conservando las acciones contextuales estables. |
| Ordenar herramientas | Compacto inicial, expandible durante scroll; inmóvil durante el arrastre de una herramienta | Es una lista larga con el interruptor de cada herramienta. El arrastre no debe desplazar los destinos de colocación. |
| Crear/editar contacto o perfil, Nota, Checklist, contraseña, recordatorio y grabación | Compacto fijo | Priorizar campos, teclado, selección de texto y acciones de edición sin moverlos al cambiar de dirección. |
| Ordenar favoritos | Compacto fijo | La tarea principal es colocar tarjetas en una cuadrícula; mantener referencias espaciales estables. |
| Marcador, QR, voz, Pomodoro, Paint, collage y partidas | Compacto fijo | Reservar espacio y estabilidad para entrada, cámara, lienzo o controles interactivos. |

Una pantalla expandible conecta su scroll real y su barra al mismo comportamiento y conserva
offsets por destino. Las ventanas bajas mantienen la barra compacta. El detalle de contacto usa
un título genérico localizado; el nombre pertenece al contenido de identidad, no al encabezado.
Su sección de origen solo aparece cuando hay cuentas visibles. Una lista nula, vacía o compuesta
solo por cuentas excluidas no muestra un selector vacío; el contador y la hoja comparten la misma
lista filtrada y sin duplicados.

### Listas, grids y formularios

- Los elementos lazy usan keys estables cuando representan datos durables.
- Empty, loading y error ocupan la región de contenido y mantienen disponible la navegación.
- Los formularios muestran labels persistentes, errores cercanos al campo y una acción de envío
  inequívoca.
- El teclado, selección de texto y autofill no deben romper acciones nativas esperadas.
- La pestaña Herramientas se ve en lista o en cuadrícula (`ToolsViewMode`, lista por defecto). La vista y
  los presets se eligen en `ToolsOptionsSheet`, que se aloja en `MainScreen` porque también se abre desde
  Ajustes y los avisos de permisos. El preset Teléfono esencial oculta la pestaña, igual que el interruptor de
  Ajustes, y sale marcado siempre que esté oculta. El orden vive en su propia
  pantalla, que usa la misma disposición para arrastrar; las columnas salen del ancho y del tamaño de letra
  (`ToolsGridPolicy`), con una sola si la letra es muy grande.
- Los grids deben responder al ancho disponible; el número configurable de columnas nunca puede
  producir targets ilegibles o inaccesibles.

### Diálogos, sheets y feedback

- Un diálogo se reserva para decisiones bloqueantes, autenticación o confirmación de riesgo.
- Un snackbar comunica resultados recuperables o confirmaciones breves.
- No apilar diálogos. Cerrar o resolver la superficie actual antes de presentar la siguiente.
- Los errores explican qué ocurrió y qué puede hacer la persona; evitar códigos internos como copy
  principal.
- Toda acción destructiva nombra el objeto afectado y distingue claramente cancelar de confirmar.

## 5. Estados de experiencia

Las pantallas con datos asíncronos o durables representan explícitamente los estados aplicables:

| Estado | Comportamiento esperado |
| --- | --- |
| Loading | mantiene estructura estable y evita acciones sobre datos incompletos |
| Empty | explica el estado y ofrece la siguiente acción pertinente |
| Content | prioriza la tarea principal y conserva selección/scroll cuando corresponda |
| Recoverable error | informa, permite reintentar o cambiar configuración y conserva datos válidos |
| Limited mode | explica la capacidad ausente sin convertir el permiso en una pantalla bloqueante |
| Locked | oculta datos protegidos hasta completar biometría o PIN |
| Offline | diferencia contenido cacheado, ausencia de red y función no habilitada |

Los eventos transitorios —navegación, mensajes y solicitudes de permiso— no deben persistirse como
estado durable consumible varias veces. Sigue el contrato de estado y efectos descrito en
`QUALITY_RELEASE_GATES.md`.

## 6. Interacción, movimiento y hápticos

- Las transiciones expresan continuidad entre pestañas, destinos y estados; no retrasan una acción
  crítica ni bloquean input.
- Respetar `AnimationSpeed`, `TransitionType` y las preferencias de vibración disponibles en
  `AppSettingsViewModel`.
- La vibración refuerza una acción, nunca sustituye feedback visual o semántico.
- Acciones irreversibles requieren confirmación o una reversión explícita cuando sea viable.
- Deshabilitar un control debe incluir una razón detectable por el usuario cuando no sea obvia.
- Las llamadas entrantes y activas priorizan legibilidad, targets grandes y respuesta inmediata por
  encima de animaciones decorativas.

## 7. Accesibilidad y layouts adaptables

Los gates completos están en `QUALITY_RELEASE_GATES.md`. Como mínimo, toda pantalla nueva o
modificada debe cumplir:

- targets accionables de al menos 48 dp;
- acción principal usable con escala de fuente del 200 %;
- labels localizados, roles y estados correctos para TalkBack;
- orden de foco equivalente al orden de lectura visual;
- contraste verificable en claro y oscuro;
- información de estado expresada por más de un canal;
- soporte de portrait, landscape y split screen sin perder acciones;
- soporte de anchos compactos, medios de 600–839 dp y expandidos de 840 dp o más;
- ausencia de contenido atrapado bajo system bars o fuera del viewport.

`WindowWidthClass` (`:core:designsystem`) clasifica el ancho de la ventana con esos umbrales a
partir de `LocalWindowInfo`, sin dependencias adaptativas externas. Las pestañas principales lo
aplican así:

- **Compacto (< 600 dp):** dock inferior y FAB de marcar, como en un teléfono.
- **Medio (600–839 dp):** `MainTabNavigationRail` en el borde inicial sustituye al dock, con el FAB
  de marcar en su cabecera; el contenido ocupa el resto. La barra lateral sigue las reglas de
  labels del dock: Minimal y Retro siempre los muestran, el estilo Moderno según
  `NavigationLabelMode`, y sin label el título es el `contentDescription`. El destino activo usa
  `primaryContainer` como indicador.
- **Expandido (≥ 840 dp):** además, Contactos e Historial muestran lista y detalle a la vez con
  `ListDetailLayout` (42 % y 58 %, separados por un divisor). Tocar un contacto abre su detalle en
  el panel derecho en vez de a pantalla completa; mientras no hay ninguno elegido,
  `DetailPanePlaceholder` invita a elegir uno. Atrás cierra primero el detalle. Favoritos,
  Herramientas y las pantallas secundarias siguen a pantalla completa.

La pantalla de llamada centra su contenido con un ancho máximo de 560 dp en vertical y 960 dp en
horizontal, para que los controles no se separen en una tablet.

Las capturas de `screenshots/` ilustran la aplicación publicada, pero no son especificaciones
normativas. El código, este sistema de diseño y los gates de calidad prevalecen si una captura queda
desactualizada.

## 8. Localización y contenido

- El baseline de copy es `values/strings.xml` en inglés; español, alemán, francés y portugués deben
  conservar paridad de claves, plurales, arrays y placeholders.
- No hardcodear texto visible en Kotlin.
- Redactar títulos breves, botones con verbos concretos y errores orientados a recuperación.
- Fechas, horas, números, monedas y plurales usan formatters y recursos localizados.
- Diseñar con la traducción más larga: una interfaz válida solo en inglés no está terminada.
- El tono es directo, respetuoso y calmado, especialmente en permisos, fallos, seguridad y llamadas.

## 9. Checklist de contribución UI/UX

### Antes de implementar

- [ ] La necesidad y la acción principal están definidas.
- [ ] Se revisaron componentes y pantallas equivalentes.
- [ ] Se identificaron estados, permisos, contenido protegido y rutas de recuperación.
- [ ] La solución contempla texto grande, TalkBack y anchos compact/medium/expanded.

### Durante la implementación

- [ ] Se usan tokens semánticos, tipografía y componentes compartidos.
- [ ] El estado tiene un único propietario y los efectos transitorios no son durables.
- [ ] Todos los textos y descripciones accionables están localizados.
- [ ] Back, teclado, system bars, selección y rotación mantienen un comportamiento predecible.
- [ ] Los datos sensibles permanecen ocultos antes de autenticar y no aparecen en logs.

### Antes de entregar

- [ ] Se revisaron claro, AMOLED, gris oscuro y dim cuando el cambio usa color o superficies.
- [ ] Se verificaron estados loading, empty, content, error y limited/locked aplicables.
- [ ] La acción principal funciona con TalkBack y texto al 200 %.
- [ ] Se ejecutaron los gates proporcionales de `AGENTS.md` y `QUALITY_RELEASE_GATES.md`.
- [ ] La entrega documenta pruebas realizadas, riesgos y validaciones manuales pendientes.

## 10. Mantenimiento del sistema

- Actualiza este documento en el mismo cambio que introduzca un patrón visual, token o contrato de
  interacción nuevo.
- No registres aquí números de versión de la aplicación o dependencias volátiles; referencia sus
  fuentes ejecutables.
- Una excepción de diseño debe incluir motivo, alcance y criterio para no propagarse como patrón.
- Cuando documentación y comportamiento difieran, verifica primero el código y los gates; corrige
  el documento o la implementación dentro del mismo cambio según cuál represente la decisión
  vigente.

## Upgrade contract — 2026-11-03

Surfaces use neutral container roles across all four themes. AMOLED pairs true black with
`#2C2C2E` cards; dark-gray and Dim preserve increasing luminance without the previous blue cast.
`surfaceContainerLowest/Low/High/Highest`, outlines and content roles are derived together and
covered by contrast checks. User-selected accents and fonts remain intact.

## Contrato Moderno — 2026-11-08

`AccentBarStyle.MODERN` es el valor inicial. `ModernAppearanceMigration` lo activa una sola vez,
en la misma transacción DataStore que su marca local, antes de mostrar la interfaz principal.
La migración conserva las demás preferencias. Elegir un estilo o importar preferencias marca la
migración como aplicada; la elección no se vuelve a sobrescribir. El backup conserva los tres
estilos, las semillas nuevas, el color personalizado y la variante oscura.

`AppChrome` centraliza medidas y `LocalAppChromeStyle` coordina tema, barras, controles y dock.
`AppScreenScaffold` posee el backdrop de cada destino secundario; en las pestañas comparte el estado
de `MainNavigationScaffold` para que encabezado y dock reutilicen una sola captura del contenido.
La fuente de captura contiene únicamente el contenido detrás de las barras. Los controles y
títulos se dibujan fuera del efecto. El contenedor raíz de navegación no captura destinos secundarios.
La fuente incluye el color base del `Scaffold`: el espacio vacío conserva el fondo real al
desenfocarse, sin convertirse en el blanco del material de las barras.
La implementación Haze y Activity se fijan en `gradle/libs.versions.toml`, sin cambiar Kotlin ni BOM.
Android 12+ usa blur de 16 dp con reducción automática de resolución del fondo; el texto y los
iconos mantienen su resolución. Ajustes › Apariencia de la app › Efectos de cristal, visible solo con Moderno, decide cuánto se usa. Automático (por
defecto) da blur y refracción a equipos que declaran clase de rendimiento multimedia 12 o superior;
en gama media (≥ 6 GB de RAM, unos 5 GB reportados) deja solo el blur, porque la refracción añade
otra capa por superficie que no cabe a 120 Hz; por debajo usa la superficie sólida. Activados fuerza
blur y refracción en Android 12+ y Desactivados lo apaga. Android 10–11, ahorro de batería,
dispositivos de poca memoria y editores protegidos/cámara/juegos usan siempre una superficie tonal
sólida. La preferencia es local del dispositivo y no viaja en la copia de ajustes. Notas, la lista de Contraseñas
y Gastos comparten el backdrop real de las pestañas. Los listeners y capas se liberan al abandonar
su composición, y el backdrop se descarta cuando la ventana deja de estar visible. El acceso
autenticado y `FLAG_SECURE` siguen perteneciendo a `ProtectedScreenHost`, no a la política visual.
Las llamadas conservan sus superficies y contratos Telecom.

`rememberAppBarScrollBehavior` inicia Moderno compacto en cada destino nuevo y conecta directamente
el scroll con el título. Solo se amplía al arrastrar hacia abajo desde el principio del contenido;
arrastrar la propia barra no cambia su altura. Cada estilo conserva sus offsets independientemente.
El título, contador, Atrás y acciones comparten una fila que baja al expandirse; no quedan iconos
aislados junto a la barra de estado. La tipografía interpola sus roles sin duplicar el título.
Las pantallas con búsqueda declaran `AppBarSearchAction`: Moderno muestra una barra completa debajo
de esa fila y los otros estilos mantienen la acción de lupa. La barra acompaña directamente el
scroll. Al activarla, el encabezado se compacta con la velocidad elegida y la búsqueda queda fija;
al cerrarla recupera su expansión anterior. El texto y el foco siguen siendo propiedad del destino.
Los campos y sus previews usan roles semánticos y altura adaptable, con targets de al menos 48 dp.
Las búsquedas Modernas comparten `SearchFieldSurface` tanto en reposo como durante la edición:
cristal neutro, reflejos que se desvanecen entre tramos y texto/iconos nítidos. Se aplica a Contactos, Historial,
Notas, Contraseñas, Checklist, Ajustes y los selectores de favoritos, etiquetas y marcación rápida.
Los diálogos conservan el acabado sólido con brillo; no capturan el fondo de otra ventana.
Sobre la superficie clara de un diálogo ese acabado añade un filo de contacto tenue, porque los
reflejos blancos no contrastan con el fondo; en oscuro no cambia.
En ventanas de menos de 480 dp de alto usa la barra compacta para reservar espacio al contenido. La variante compacta
no consume desplazamientos del formulario. `AppBarStateRegistry` conserva solo offsets de barras
y listas por ruta/carpeta; nunca guarda contenido de formularios. Las cuatro pestañas conservan
sus estados al volver desde un detalle. `MainTabPagerSync` coordina el toque y el swipe con el
indicador del dock. Las transiciones conservan sus tipos, invierten la dirección al volver y
respetan la velocidad elegida y la escala de animaciones del sistema. La vista previa de
Ajustes › Animaciones reproduce esas mismas transiciones (`ScreenTransitions` en `:core:ui`).

El dock tiene márgenes de 16 dp, ancho máximo de 560 dp, forma de cápsula y altura según el texto.
`LiquidGlassSurface` reutiliza el backdrop con blur de 10 dp, reflejos direccionales y sombra discreta.
Los reflejos se concentran en dos zonas opuestas y desaparecen entre ellas; nunca dibujan un aro
uniforme ni un segundo círculo interior. Dock, FAB y búsquedas comparten este material. Las topbars
usan su variante de ancho completo, con blur de 16 dp y un reflejo tenue en el borde inferior.
El cristal flotante claro usa `surfaceContainerHigh` con menos tinte y una absorción tonal amplia;
la reflexión y el volumen siguen siendo visibles sobre fondos uniformes, incluso blancos. Ese
acabado se aplica también al fallback sólido y mantiene los controles fuera de la capa óptica.
Las listas de Notas, Contraseñas y el inicio de Gastos desplazan contenido por detrás del encabezado.
Los filtros, progreso de operaciones y secciones permanecen fijos en `topBarFooter`.
En Android 13+ un shader AGSL refracta únicamente el fondo en los bordes; iconos y nombres quedan
fuera de esa capa. Android 12 conserva blur y reflejos. Las condiciones de fallback mantienen una
superficie sólida y desactivan la refracción. El shader se compila una vez por superficie y sus
uniforms solo cambian con el tamaño/densidad; no existe una animación ambiental permanente.
La selección mantiene una cápsula de cristal neutro que se desplaza y estira ligeramente con el
progreso del pager. El icono y el texto seleccionados usan `primary`, derivado del acento elegido;
sobre cristal claro se profundiza hacia `onSurface` para mantener el contraste con la lente y la absorción óptica,
y los inactivos usan `onSurfaceVariant`; el color sigue directamente el progreso del swipe.
El estado seleccionado también se anuncia mediante semántica Tab y texto en negrita. La respuesta
al toque y al foco se recorta a la cápsula de cada opción para evitar contornos rectangulares.
El marcador aparece separado por encima. Su FAB Moderno
es circular de 64 dp, usa cristal neutro con icono nítido y reduce suavemente su escala al pulsarlo.
`ModernFloatingActionButton` también sirve a las acciones de creación compartidas.
Inicio, Notas, Contraseñas y Gastos usan este mismo FAB, con el cristal y reflejos parciales del dock,
sin aro uniforme ni lente circular interior. La lente de selección queda reservada al dock y usa
un relleno tonal sin contorno propio.
El icono permanece nítido fuera de la capa óptica. Los menús flotantes de Notas y Contraseñas se dibujan en `contentOverlay`
de `AppScreenScaffold`, como hermanos del contenido capturado. Nunca forman parte de su propia
fuente de blur. La lista de Contraseñas y los Gastos bloqueados crean esa fuente únicamente dentro
del contenido autenticado; al bloquearse se elimina la composición y su capa óptica. Los editores
protegidos y las demás rutas excluidas conservan la superficie sólida con reflejos, incluso si
heredan una captura de un contenedor superior.
`DialerFloatingActionButton` comparte las tres variantes entre la pantalla principal y el preview:
Moderno conserva el cristal de 64 dp; Minimal usa un círculo de 56 dp, superficie neutra, icono
`onSurface` y borde; Retro conserva el FAB Material con acento. El espacio inferior desplazable se
calcula con la altura real del dock y del inset del sistema; con teclado abierto se reserva el inset IME. Los grupos
Modernos usan esquinas de 24 dp y los controles accionables conservan un mínimo de 48 dp.

Apariencia edita un borrador local con una vista previa conjunta y datos ficticios. Solo Aplicar
escribe sus valores en una transacción; Cancelar descarta el borrador. Se conservan las 27 semillas
y se añaden salvia `#748873`, petróleo `#276C76`, terracota `#B76E56`, malva `#9473A6`, arena
`#AA8C62` y grafito `#62666D`. Los roles y contrastes se siguen derivando en `AccentPalette`.
Las 26 fuentes se agrupan por familia y se destacan Sistema, Inter, Manrope, Noto Sans y Atkinson
Hyperlegible, pensada para baja visión. Inter y Manrope incluyen fuentes variables locales con pesos
400/500/600/700, procedentes de Google Fonts (directorios `ofl/inter` y `ofl/manrope`); Atkinson
Hyperlegible viene de `ofl/atkinsonhyperlegible`; licencias en `assets/font-licenses`. Noto Sans y
Noto Serif se empaquetan como instancias estáticas 400 recortadas a latino, griego y cirílico.
Las claves retiradas se traducen al leerlas o restaurarlas (`Fonts.canonicalFontKey`): Roboto pasa
a Sistema y Roboto Serif a Noto Serif.
La escala tipográfica se aplica una sola vez sobre la de Android, sin recrear la navegación.

La revisión en dispositivo se realiza con Appium MCP o ADB. La evidencia de emulador no sustituye
los gates físicos de fluidez, 60/120 Hz y llamadas. El presupuesto p90 ≤ 24 ms permanece vigente.

Los enlaces telefónicos entregan destino e input en una sola actualización de `NavigationViewModel`,
antes de que termine la carga inicial. Los intents nuevos sustituyen el número incluso si el marcador
ya está abierto. Recrear la Activity no vuelve a aplicar el enlace sobre una edición del usuario.
El número vive solo en memoria del ViewModel; el estado guardado conserva únicamente rutas. Abrir
el FAB o un intent DIAL sin datos abre el marcador vacío. Ningún enlace inicia una llamada por sí solo.
El prefijo internacional `+` se conserva al pegar o editar; un número que ya lo incluye no recibe
un segundo prefijo del selector de país. Actualizar el editor desde un enlace deja el cursor al final.

Main lists, grids and Settings scroll behind the status bar when the Minimal app bar collapses.
A translucent gradient protects the system icons in that state. While the app bar is visible,
its background extends through the status inset. Pinned filters have an opaque background.
Retro fills the status inset with the same accent as the app bar, including when it collapses.
The activity sets the system icon contrast. Font scaling is applied once at the activity theme.

The social modal starts with Facebook home; switching platforms loads their home before a user is
entered. A network home is not a selectable profile. Loading, invalid input, provider failure,
retry and external opening are visible states. Headers stay available while modal content scrolls
at large font scales or in landscape.

Protected destinations use immediate session locking and secure window ownership through animated
transitions. Cancelled authentication cannot execute an old pending action. Restorable vault/note
editor state is encrypted and is exposed only after authenticating again.

## Contrato Arcade de Juegos — 2026-11-18

El catálogo de Juegos usa una metáfora de máquina arcade retro sin salir del sistema: conserva
`AppScreenScaffold`, `SecondaryTopBar` expandible, el acento derivado, la fuente y su escala. En
Moderno la cuadrícula se desplaza por detrás del encabezado de cristal.

- Cada juego es una máquina: marquesina en `primaryContainer`/`onPrimaryContainer` con el título en
  mayúsculas y un filo de acento liso, pantalla CRT con bisel negro, scanlines y reflejo
  (`crtScanlines`), y un panel con el récord del juego. La decoración se limita a ese filo, la
  barra corta bajo los títulos de diálogo y las viñetas de sección; no se usan filas de puntos.
  La máquina completa es un único botón con etiqueta de acción localizada; el título conserva su
  forma original para TalkBack.
- El marcador superior resume partidas, juego favorito y juegos probados, y abre el dashboard.
  Recientes es un carrusel de máquinas horizontales con indicador de nivel decorativo.
- La cuadrícula usa columnas adaptables de 156 dp mínimo; marquesinas de dos líneas mantienen la
  misma altura por fila con texto grande, en landscape compacto y en ventanas divididas.
- Los récords muestran la métrica de cada juego (puntuación, tiempo, movimientos o victorias) con
  números localizados y cifras tabulares.
- Instrucciones, configuración y opciones de los juegos comparten `ArcadeDialogHeader`, un panel de
  pantalla desplazable y `ArcadePlayButton` con `primary`/`onPrimary`. La selección usa
  `primaryContainer`; no se crean containers con `primary.copy(alpha = ...)`.
- El negro del bisel y las scanlines pertenecen al arte de las pantallas CRT, que siempre es oscuro;
  no se propagan como color de superficie a otras pantallas.

## Contrato de partidas — 2026-12-03

Las pantallas de juego comparten un lenguaje plano y tonal, separado de la metáfora arcade del
catálogo. Los tokens viven en `GameSurfaceDefaults` (`:feature:games`).

- Reiniciar es siempre un `IconAction` `RotateCcw` permanente en la barra; se deshabilita cuando
  aún no hay partida, pero no desaparece.
- Pausar/Reanudar es un `GamePauseAction` justo debajo del tablero y solo aparece mientras hay
  partida en curso. Excepción: Snake y Breakout lo llevan como `IconAction` en la barra, junto a
  Reiniciar, para no desplazar los controles de movimiento. Un CTA de resultado dentro del contenido (Buscaminas) se
  mantiene además del reinicio de la barra.
- Los ajustes elegidos al empezar (categoría, estilo, modo) se muestran en un `GameInfoChip`
  sobre el marcador, no como columnas del `ScoreCard`.
- El contenido usa márgenes de 16/12 dp y secciones separadas por 16 dp: marcador, tablero y,
  solo si existen, acciones propias del juego (pista, borrar) como botones píldora tonales.
- `ScoreCard` es una superficie `surfaceContainer` sin borde; las etiquetas usan
  `onSurfaceVariant` y los valores cifras tabulares.
- `GameBoard` agrupa tableros, lienzos y arenas: `surfaceContainerLow`, esquinas de 24 dp, sin
  borde, sombra ni decoración de rejilla; si las celdas tocan el borde, el área de juego se separa
  del contorno para que las esquinas redondeadas no las recorten. Las casillas vacías usan `surfaceContainer` y las fichas
  `surfaceContainerHighest`, con esquinas de 14 dp y 8 dp de separación.
- Selección, acierto o ficha colocada usan `primaryContainer`; la ficha ganadora o el máximo de
  2048 usa `primary`; error y derrota usan `errorContainer`. 2048 deriva su escala del acento y
  elige el color de contenido por contraste.
- Los controles direccionales son círculos tonales que pasan a `primaryContainer` al pulsarse.
- El arte de cada juego (serpiente, ladrillos, pájaro, escenarios) puede conservar su color propio;
  la interfaz que lo rodea no.

## Contrato de formularios y herramientas planas — 2026-11-19

El formulario de contacto/perfil y Pomodoro siguen el lenguaje del detalle de contacto: sin cards
por sección ni containers teñidos. Las secciones se separan con `DetailSectionDivider` y
`DetailSectionHeader`; los campos llevan un icono neutro en el gutter de 24 dp (`DetailRow` y sus
medidas) y las acciones de selección son filas `DetailRow` con título y valor.

- El formulario muestra el avatar con un botón de texto Añadir/Cambiar foto y una barra inferior
  fija con Cancelar (contorno) y Guardar (`primary`/`onPrimary`). El error de nombre aparece tras
  editar el campo, no al abrir un formulario vacío.
- `TextField` usa `outline` y `onSurfaceVariant` sin foco y no rellena el estado de error.
- Pomodoro usa un anillo fino (`primary` sobre `outlineVariant`) con cifras tabulares, un indicador
  del ciclo hasta el descanso largo, métricas separadas por un divisor y controles circulares con
  etiqueta visible: Pausar/Reanudar en `primary` y Reiniciar/Saltar en superficie neutra.

## Contrato de listas con carpetas — 2026-12-05

Las listas de notas y de contraseñas comparten carpetas y filas:

- Las carpetas son pestañas tipo píldora en una fila desplazable (`FolderFilterRow` de `:core:ui`):
  punto con el color de la carpeta (o icono de bandeja para "sin carpeta"), nombre y conteo. La
  seleccionada usa `primaryContainer`/`onPrimaryContainer`; el resto, superficie neutra. Cada
  pestaña mide 48 dp de alto, expone `Role.Tab` y la fila se desplaza sola hasta la seleccionada.
- Cada fila es una card con `AppChrome.groupCorner`: avatar en `primaryContainer`, título
  `titleMedium` de una línea y una segunda línea `bodyMedium` en `onSurfaceVariant` que empieza por
  la fecha corta (`shortDateLabel`: hora si es hoy, día y mes este año, con año si no). En notas le
  sigue un extracto del contenido o el detalle del tipo; una nota bloqueada muestra un candado y
  nunca su contenido. En contraseñas le sigue la fortaleza con su color semántico.
- Las acciones de fila (copiar, más opciones) miden 48 dp y usan `onSurfaceVariant`.

## Contrato del selector segmentado — 2026-12-05

Los selectores de dos o tres opciones excluyentes de Gastos y Herramientas de voz usan
`IconSegmentedRow` de `:core:designsystem`: cada segmento lleva icono y etiqueta, el seleccionado
usa `primaryContainer`/`onPrimaryContainer` y el resto superficie neutra. No muestra el check de
Material: el color y la transición bastan, y el estado seleccionado sigue expuesto a accesibilidad.
No crear `SegmentedButton` sueltos ni colorearlos con la semilla de acento.

## Contrato Lienzo — 2026-12-05

Lienzo (Canvas en inglés; `Workspace` en el código) es un tipo de nota adicional: un documento
vertical de bloques (texto enriquecido, to-do, imagen, audio y un único recordatorio). Vive en
`ui/screens/notes/workspace/` de `:feature:notes`.

Los editores de nota, checklist, recordatorio y grabación comparten su lenguaje visual:

- El título es `NoteTitle`: texto `headlineSmall` sin contenedor, alineado al inicio, con
  placeholder en `onSurfaceVariant`.
- La nota de texto escribe sobre `background` sin caja ni subrayado; el formato vive en
  `NoteFormatBar`, una barra flotante inferior desplazable con la misma superficie que la de
  Lienzo y estados activos en `primaryContainer`.
- El checklist usa `NoteRoundCheckbox` (el mismo control circular que los to-dos de Lienzo), una
  barra de progreso bajo el título y acciones de fila en `onSurfaceVariant`.
- Las opciones excluyentes del recordatorio (intervalo, repetición, aviso anticipado) son
  `FilterChip` de 48 dp en un `FlowRow`, no listas de radio. Fecha y hora son botones tonales que
  muestran el valor elegido.
- La grabación muestra el tiempo en `displayMedium` tabular; grabar es la acción `primary`
  (`error` mientras graba), reproducir usa `primaryContainer` y borrar `errorContainer`.

- El lienzo es `background` plano; el texto y los to-dos no llevan card. Imagen, audio y
  recordatorio son cards `surfaceContainer` con `AppChrome.groupCorner`, separadas por 12 dp, cada
  una con su botón de opciones de 48 dp. Play/pausa y el icono del recordatorio usan
  `primaryContainer`; el resto es neutro.
- Las acciones viven en una barra flotante centrada sobre el teclado: formato, to-do, grabar y
  añadir. Formato despliega encima una segunda píldora (negrita, cursiva, subrayado, H1–H3, lista)
  que solo se habilita con un bloque de texto enfocado; los botones activos usan
  `primaryContainer`. Al grabar, la barra se transforma en descartar, tiempo con punto `error`
  pulsante y confirmar. En Moderno la barra es `LiquidGlassSurface`; como el editor es contenido
  protegible, usa el fallback sólido (sin backdrop), igual que el resto de editores de notas. En
  Minimal y Retro es un `Surface` `surfaceContainerHigh`.
- Un bloque nuevo se inserta debajo del bloque enfocado; nunca parte el texto en el cursor. Dos
  textos adyacentes se fusionan y siempre queda un texto al final.
- Reordenar: pulsación larga sobre una card (o sobre el círculo de un to-do) la levanta (escala
  1.03, sombra 8 dp, háptico) y la arrastra con auto-scroll; al soltar asienta con spring. Las
  mismas acciones (subir, bajar, quitar) existen en el menú del bloque y como acciones
  personalizadas de accesibilidad. Quitar muestra un snackbar con Deshacer.
- Las transiciones (barra, play/pausa, levantar) usan `LocalAnimationSpeed` con tope de 260 ms;
  los elementos de lista usan `animateItem()`.
- Añadir abre una sheet `ButtonSheetScaffold` con tiles; el recordatorio se edita en una sheet con
  mensaje, fecha, hora, repetición y aviso previo, y reutiliza los diálogos de permisos de
  recordatorios. La notificación de un Lienzo muestra solo el mensaje del recordatorio.

## Contrato de pantallas de llamada — 2026-12-09

Los layouts `IncomingCallLayout` e `InCallLayout` viven en `ui/screens/calls/` de `:core:ui` junto
con `CallComponents.kt`: `CallBackdrop`, `CallAvatar`, `CallControlButton`, `CallRoundAction`,
`HeldCallCard` y `AudioRouteSheet`. Los textos y la decisión de estado salen de
`CallPresentationPolicy`. Las pantallas de `:app` solo conectan ViewModel, Telecom y teclado, y las
vistas previas de fondo del formulario de contacto renderizan los mismos layouts con datos de
ejemplo, así que no se mantiene una copia aparte.

- `callPalette` define un solo juego de roles: sobre el tema, los controles son
  `surfaceContainerHighest` y el estado activo `primaryContainer`; sobre la imagen de fondo de un
  contacto, todo pasa a blanco sobre un scrim y el activo se invierte (blanco con icono negro).
- `CallBackdropHost` dibuja el fondo una sola vez, debajo de la pantalla entrante y la activa: al
  contestar solo se funden textos y controles. Un fondo nuevo reemplaza al anterior cuando su imagen
  ya cargó, nunca pasa por el fondo liso. Si un contacto tiene un solo fondo, entrante o en curso, se
  usa en toda la llamada (`CallBackgroundPolicy.forWholeCall`). El fondo de un contacto puede ser una
  imagen o uno de los incluidos, y siempre gana al general.
- Los contactos de la SIM salen en la lista con `SimBadge` y su propia fila en el sheet de cuentas. Usan el
  mismo formulario con solo nombre y un número; lo que la SIM no guarda se ofrece con «Guardar en el teléfono».
  Si el contacto también está en el teléfono, se muestra una sola vez (`SimContactPolicy.merge`).
- El tono de un contacto se elige en `ContactRingtoneSheet`: predeterminado del teléfono, un sonido del
  teléfono, un tono de Fun Phone o silencio, que solo vibra. El formulario lo guarda con el resto; la ficha del contacto lo
  guarda al elegir. Si el sonido ya no puede reproducirse, suena el predeterminado.
- Los tonos incluidos son `IncludedRingtone` con su OGG en `res/raw` de `:core:ui`. Se abren desde su
  propia opción, como los fondos de Fun Phone, y Atrás vuelve a las opciones. Cada fila tiene un botón que
  reproduce una vuelta por el canal multimedia (`RingtonePreview`, compartido con Ajustes). Se guardan como `android.resource` con el nombre del
  recurso; no renombrar esos archivos.
- El tono general se elige en `CallRingtoneSheet`, en Ajustes, con las mismas opciones que un contacto más
  aleatorio. Las dos hojas usan `RingtoneSheet` de `:core:ui`; la de Ajustes sigue abierta al elegir. La
  lista del aleatorio son los tonos de Fun Phone marcados y los del usuario, y solo aparece con esa opción
  activa. El tono o el silencio de un contacto siempre gana al general. No se repite el tono anterior si hay
  otro (`RingtonePlaylistPolicy`); con la lista vacía o un archivo dañado suena el predeterminado. Los errores
  al agregar se muestran dentro de la hoja, porque un snackbar quedaría detrás.
- Los fondos incluidos son datos: `CallBackgroundPreset.art` describe degradado, halos y siluetas en
  coordenadas relativas. `CallBackgroundArtwork` los dibuja en la llamada y `CallBackgroundThumbnail`,
  una sola vez en un bitmap, en `CallBackgroundPresetPicker`, la cuadrícula que comparten Ajustes y el
  formulario de contacto. La luz va arriba y la franja de controles
  queda oscura. `CallBackgroundArtTest` exige 4.5:1 para el texto secundario en toda la pantalla y
  3:1 para los iconos de contestar y rechazar, en vertical, horizontal y tablet; un fondo nuevo se
  ajusta hasta pasarla. Los halos son una sola imagen teñida y estirada, y un degradado lleva como
  máximo 3 colores: con más, Skia genera un shader que lee fuera de rango en el dibujo por software
  y tumba el emulador.
- Los controles son círculos. En llamada, una cuadrícula de 3 × 2: Silenciar, Teclado y
  Audio; Añadir llamada, Espera y Combinar. Silenciar y Espera son `Role.Switch`; Combinar queda
  deshabilitado hasta que Telecom lo permite. Colgar es la excepción: una píldora `CallEndColor`
  más ancha (2,4 veces su alto), centrada y siempre visible, también con el teclado abierto.
- Audio alterna altavoz con un toque y abre `AudioRouteSheet` con pulsación larga, que también se
  anuncia como acción de accesibilidad. Con Bluetooth, auricular con cable o más de dos salidas,
  el toque abre directamente la hoja.
- El teclado DTMF reemplaza la cuadrícula en el mismo sitio; los dígitos marcados se muestran en
  la zona de identidad y no se guardan en el estado restaurable. Back cierra primero el teclado.
- Una segunda llamada en espera aparece como `HeldCallCard` arriba; tocarla intercambia.
- El avatar se dimensiona con el espacio disponible y desaparece antes que los controles. Solo
  pulsa mientras suena o marca. Un número sin contacto muestra el icono de persona, no una inicial.
- El estado usa cifras tabulares, añade la hora a partir de 60 minutos y se anuncia como live
  region salvo el cronómetro.
- Entrante: avatar con pulso, nombre `displaySmall`, número con su tipo solo si coincide con un
  teléfono del contacto. Ajustes › Apariencia de llamadas elige entre cuatro estilos: círculo
  vacío entre los íconos rojo y verde (predeterminado), con gotas que salen hacia cada lado y algo
  más alto que la barra para distinguirse; barra deslizante horizontal; deslizar hacia arriba
  (arriba contesta, abajo rechaza), y botones. Los botones Rechazar y Contestar son círculos de
  76 dp con ripple. Los tres deslizadores deciden con `IncomingSwipePolicy` y solo actúan al
  llegar al extremo, sin umbral corto ni gesto rápido: la barra y deslizar hacia arriba al 90 % del
  recorrido, y el círculo al 100 %, con el ícono centrado en él. Mientras suena, la perilla
  de la barra y la de deslizar hacia arriba laten enteras (círculo e ícono): dos pulsos seguidos,
  el segundo más suave, que crecen hasta un 10 % y descansan hasta completar ciclos de 1,5 s
  (`RingingPulsePolicy`). Dejan de latir al arrastrar. El latido invita al gesto, así que los
  botones, que se tocan, no lo llevan; el círculo ya se anima con sus gotas. Conservan las
  acciones de accesibilidad Contestar y Rechazar, y los horizontales respetan RTL.
- Entrante sin contacto: bajo el número van como máximo dos datos de `CallerContextPolicy`, en
  `bodyMedium` y como live region. Aparecen cuando llegan, sin retrasar el timbre ni mover los botones.
  La verificación fallida es la única que va en `content` y seminegrita.
- Con dos o más SIM activas, `SimLabelPolicy` nombra la de cada llamada («SIM 1 · Claro»): en la entrante va bajo
  el encabezado, con ícono y en `bodyMedium`; en la notificación y en la fila del Historial, dentro del texto
  secundario; en el detalle, en su propia línea. Con una sola SIM no se muestra nada.
- Ajustes › Llamadas reúne todo el aspecto en la hoja Apariencia de llamadas: estilo de respuesta,
  Círculo dorado (solo con el estilo Círculo), Nombre arriba y fondo, sin muestra de color. Dos
  botones fijos al pie abren `IncomingCallPreviewDialog` e `InCallPreviewDialog` con lo elegido,
  los mismos previews que los fondos de llamada del contacto. La búsqueda la encuentra por los
  nombres anteriores y por el de cada interruptor. Opciones de llamada reúne en una sola hoja el
  comportamiento: llamada entrante inmersiva, responder y rechazar con volumen, y tonos de
  marcación; la fila muestra cuántos están activos y la búsqueda la encuentra por el nombre de
  cada interruptor.
- Easter egg (Apariencia) elige el efecto del easter egg escondido de la app. El término no se traduce.
  Ni la fila, ni la hoja, ni la búsqueda dicen dónde está ni cómo se activa.
- Las filas que agrupan opciones (Opciones de llamada, Copia de contactos) abren `SettingsGroupSheet`:
  los interruptores cambian dentro de la hoja y las acciones la cierran antes de ejecutarse, para
  que el selector de archivos o el menú de compartir no queden detrás.
