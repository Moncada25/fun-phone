# Que la bienvenida pregunte para qué quieres Fun Phone y te lleve directo a eso

Investigación del 2026-12-31 sobre 3.23.0, hecha por lectura del código. Nada se ejecutó en un
dispositivo. Ninguna fase cambia el esquema Room, el manifest, los permisos, las dependencias ni las
rutas de red. Estado: las tres fases implementadas; falta la comprobación en un teléfono.

> **Cambio del 2026-12-31, decidido por el mantenedor antes de publicar:** la pantalla inicial vuelve a
> elegir solo entre las pestañas de la barra de navegación. Ofrecer Notas y Contraseñas obligaría a
> ofrecer todas las herramientas, y los accesos directos ya abren cada una. Se retiró lo que la fase 1
> añadió para abrir una herramienta al iniciar; un valor guardado que no es una pestaña abre Contactos.
> Lo que sigue describe el plan original.

## Problema

Quien instala la app para guardar notas o contraseñas ve hoy una bienvenida que solo habla de
teléfono, llega a una pantalla que le pide cambiar su app de llamadas y, al entrar, no encuentra las
herramientas porque vienen ocultas.

## Hallazgos

- `OnboardingStep` tiene dos valores, `WELCOME` y `PHONE_SETUP`. El único camino es pasar por los dos;
  `onNext` lleva siempre a `PHONE_SETUP`.
- La bienvenida ya ofrece los presets de herramientas (`OptionalToolsSection`), pero debajo del título
  y de tres beneficios. `ToolsOrderConfig.default()` equivale a `ESSENTIAL_PHONE`: oculta las 11
  herramientas y su pestaña.
- `PHONE_AND_ORGANIZE` oculta contraseñas y gastos (`phoneAndOrganizeHiddenToolIds`).
- La pantalla inicial es un texto en DataStore (`startup_screen`) y solo admite las cuatro pestañas
  (`STARTUP_SCREEN_OPTIONS`, `NavigationViewModel.validMainTabs`). Notas y Contraseñas son
  `SecondaryScreen`, no pestañas.
- **`MainActivity` aplica la ruta inicial mientras la bienvenida sigue en pantalla.** El efecto depende
  de `isDataLoaded`, no de `hasCompletedOnboarding`, y `setInitialRoute` solo actúa una vez. Si la
  bienvenida guardara "notas" sin cambiar esto, la primera entrada iría igual a Contactos.
- **Una pantalla secundaria inicial puede tapar otras entradas.** El widget de favoritos, por ejemplo,
  usa `navigateTo(Favorites)`, que no vacía la pila: Notas quedaría encima.
- `BackHandler` de `MainScreen` va siempre a Favoritos antes de salir de la app.
- `ProtectedScreenHost` ya protege `PASSWORD_LIST` cuando se abre sin pasar por Herramientas: pide
  autenticación o inicia la configuración del PIN. El bloqueo de la app (`AppLockGate`) se dibuja
  encima, así que con los dos activos podrían aparecer dos solicitudes seguidas.
- `OnboardingFlowController.StateSaver` guarda solo el nombre del paso; un valor desconocido vuelve a
  `WELCOME`.

## Decisions

- **Una pregunta con tres respuestas en la bienvenida**: Teléfono y contactos, Notas y contraseñas, o
  Todo. Reemplaza la lista de presets en ese paso, porque dos preguntas sobre lo mismo confunden.
  Los presets y el modo personalizado siguen en Ajustes. Descartado: un tercer paso solo para la
  pregunta, que alarga el camino de todos.
- **Teléfono y contactos viene elegido**: el producto principal no cambia y quien llega por el teléfono
  conserva el mismo número de toques. Descartado: obligar a elegir.
- **Notas y contraseñas entra directo a la app**, sin el paso de teléfono y sin pedir ningún permiso.
  Queda en modo limitado, que ya existe, y el teléfono se puede configurar después desde Estado del
  teléfono.
- **Ese camino abre en Notas, no en Contraseñas**: la bóveda exige crear un PIN o usar la biometría, y
  eso sería lo primero que vería la persona. Contraseñas queda como opción en Ajustes.
- **La pantalla inicial suma `notes` y `passwords` a la misma clave**: no hace falta migrar DataStore.
  Una versión anterior que reciba esos valores en una copia ignora la ruta y abre Contactos.
- **Notas y Contraseñas siguen siendo pantallas secundarias**, abiertas sobre la pestaña Herramientas.
  Descartado: convertirlas en pestañas u ocultar las del teléfono, que toca el pager, el riel de
  tablets, los widgets y los accesos directos.
- **Lo que abre la app gana a la pantalla inicial**: una llamada, un enlace `tel:`, un widget, un acceso
  directo o una notificación nunca quedan debajo de Notas.
- **Si la herramienta inicial está oculta o la bóveda desactivada, se abre Contactos**, el valor de
  siempre. No se cambia el ajuste guardado: al volver a mostrarla, recupera su lugar.
- **La elección se aplica al terminar, no al tocarla**: así cambiar de opinión o volver atrás no deja
  ajustes a medias.
- **El preset "Teléfono + organizar" muestra contraseñas y gastos**: son organización y hoy
  sorprende que falten. Descartado: crear otro preset casi igual.
- **Quien ya usa la app no ve ningún cambio** en sus herramientas ni en su pantalla inicial. Solo si
  tenía el preset de organizar, Ajustes lo mostrará como "Personalizado", porque su configuración
  guardada se respeta.

## Decisiones que cambiaron al implementar

- **Con la app ya abierta, un widget o un aviso cierra Notas o Contraseñas solo si es lo único
  abierto** (`NavigationViewModel.showMainTab`). El plan cubría el arranque en frío, pero con Notas como
  inicio la pestaña pedida quedaría escondida cada vez. Un editor abierto no se cierra.
- **La bóveda espera a que se quite el bloqueo de la app** (`AppLockPolicy.holdsOtherPrompts`): se
  incluyó en la fase 1 porque Contraseñas como inicio hace que las dos solicitudes coincidan siempre.
- **Ajustes muestra la pantalla que se abrirá de verdad**: si la herramienta guardada está oculta, dice
  Contactos.

## Textos propuestos

| Elemento | Español | English |
| --- | --- | --- |
| Título | Privado y a tu manera | Private, and made your way |
| Pregunta | ¿Para qué quieres Fun Phone? | What do you want Fun Phone for? |
| Opción 1 | Teléfono y contactos | Phone and contacts |
| Detalle 1 | Marcador, contactos y llamadas con tu estilo. | Dialer, contacts and calls in your style. |
| Opción 2 | Notas y contraseñas | Notes and passwords |
| Detalle 2 | Sin cambiar tu app de teléfono ni pedir permisos para empezar. | Keep your phone app. No permissions needed to start. |
| Opción 3 | Todo | Everything |
| Detalle 3 | Teléfono, notas, contraseñas, gastos, juegos y más. | Phone, notes, passwords, expenses, games and more. |

Alemán, francés y portugués se escriben en la fase 3 con la skill `localized-ui`.

## Phases

### Phase 1: cualquiera puede abrir la app en Notas o en Contraseñas desde Ajustes

- [x] Contracts: una política pura `StartupDestinationPolicy` recibe el valor guardado, las herramientas
  visibles y si la bóveda está activa, y devuelve la pestaña y la pantalla secundaria opcional.
  `NavigationViewModel` aplica ese destino una sola vez y no abre la secundaria si ya hay otra pantalla
  o una entrada externa pendiente.
- [x] Contracts: `MainActivity` espera a `hasCompletedOnboarding` para aplicar el destino. Un único
  valor derivado reúne las entradas externas: favoritos, contacto, acceso directo, llamada, añadir
  llamada, recientes, Pomodoro, lista de notas y nota.
- [x] Contracts: con Notas o Contraseñas como inicio, Atrás desde esa pantalla lleva a Herramientas y
  desde ahí ofrece salir. Con cualquier otro inicio, Atrás se comporta como hoy.
- [x] Contracts: `STARTUP_SCREEN_OPTIONS` ofrece Notas y Contraseñas solo si su herramienta está
  visible. Reutiliza `notes_title` y `passwords_title`, ya traducidos.
- [x] Files: `core/ui/.../domain/navigation/StartupDestinationPolicy.kt` (nuevo),
  `app/.../ui/viewmodel/NavigationViewModel.kt`, `app/.../MainActivity.kt`,
  `app/.../ui/screens/MainScreen.kt`, `feature/settings/.../SettingsPreferenceSheets.kt` y
  `SettingsScreen.kt`.
- [x] Tests: JVM de la política (cada valor, herramienta oculta, bóveda desactivada, valor desconocido);
  `NavigationViewModelTest` (se aplica una vez, no tapa el marcador ni una llamada, sobrevive a la
  recreación); `AppearanceBackupTest` o equivalente con `notes` como inicio;
  `SettingsPreferencePolicyTest` para las opciones visibles.
- [x] Validation: `./scripts/check.sh`, `./gradlew assembleCommunityDebug` y
  `./scripts/verify-telecom-contract.sh`, porque cambia la entrada de `MainActivity`.
- [x] Evidencia del 2026-12-31: `./scripts/check.sh --full` en verde; `WidgetLaunchRecreationTest` y
  `BackdropLifecycleTest`, 8 de 8. En el emulador (Android 15): arranque en Notas y en Contraseñas,
  Atrás, widgets de favoritos y recientes, nota nueva, enlace `tel:`, llamada entrante simulada, y
  bóveda con PIN junto al bloqueo de la app. Falta repetirlo en un teléfono con llamadas reales y
  biometría.

### Phase 2: elegir "organizar" muestra también contraseñas y gastos

- [x] Contracts: `ToolsPreset.NOTES_AND_PASSWORDS` muestra solo esas dos herramientas y la pestaña.
  `PHONE_AND_ORGANIZE` deja de ocultar `passwords` y `expense_manager`.
- [x] Contracts: título y descripción del preset nuevo en los cinco idiomas.
- [x] Files: `core/ui/.../data/model/ToolsPreset.kt` y `ToolsOrder.kt`,
  `feature/tools/.../ToolsPresetSelector.kt` y sus `strings.xml`.
- [x] Tests: `ToolsOrderConfigTest` (herramientas visibles de cada preset, orden propio conservado,
  configuración guardada con el preset anterior sin cambios) y `ToolsPresetSelectorTest` al 200 % de
  fuente.
- [x] Validation: `./scripts/check.sh`, que incluye la paridad de idiomas.

### Phase 3: la bienvenida pregunta para qué quieres la app y te lleva ahí

- [x] Contracts: `OnboardingPurpose` (`PHONE`, `NOTES_AND_PASSWORDS`, `EVERYTHING`) en
  `OnboardingUiState`, guardado por `StateSaver`. Un estado guardado por la versión anterior se lee con
  `PHONE`.
- [x] Contracts: una función pura traduce el propósito en preset, pantalla inicial y si requiere el paso
  de teléfono:

  | Propósito | Preset | Pantalla inicial | Paso de teléfono |
  | --- | --- | --- | --- |
  | Teléfono y contactos | `ESSENTIAL_PHONE` | Contactos | Sí |
  | Notas y contraseñas | `NOTES_AND_PASSWORDS` | Notas | No |
  | Todo | `EVERYTHING` | Contactos | Sí |

- [x] Contracts: `OnboardingFlowScreen` aplica preset y pantalla inicial al terminar, antes de
  `onFinish`, para que la primera pantalla ya sea la correcta.
- [x] Contracts: la pregunta va justo después del título y se ve sin desplazar en un teléfono normal con
  fuente normal; los beneficios quedan debajo, en dos filas. Las opciones usan `RadioListRow` dentro de
  `GroupedCard`, como el selector de presets.
- [x] Contracts: con Notas y contraseñas, el indicador dice "1 de 1" y el botón principal es "Entrar a
  Fun Phone".
- [x] Files: `feature/settings/.../OnboardingFlowController.kt`, `OnboardingFlowScreen.kt`,
  `OnboardingContent.kt` y los cinco `strings.xml` de `:feature:settings`. Se retiran las strings y los
  parámetros que solo usaba `OptionalToolsSection`.
- [x] Tests: `OnboardingFlowControllerTest` (propósito, restauración y estado antiguo), JVM de la
  traducción del propósito, `OnboardingFlowScreenTest` (tres caminos, Notas termina sin solicitar nada
  al sistema, 200 % de fuente y horizontal compacto) y `OnboardingRestorationTest`.
- [x] Docs: `PRD.md` §1.3, `DESIGN.md` (párrafo del onboarding), `docs/USER_GUIDE.md` y
  `docs/USER_GUIDE.es.md`, `QUALITY_RELEASE_GATES.md` (UI-01 y UI-06) y `CHANGELOG.md`.
- [x] Validation: `./scripts/check.sh`, `./gradlew assembleCommunityDebug` y los Compose tests de
  onboarding en el emulador de pruebas.

### Añadido a pedido el 2026-12-31: la pestaña Herramientas en cuadrícula

- [x] Contracts: `ToolsViewMode` (lista por defecto) en DataStore y en la copia de ajustes; la vista se
  elige en la pantalla de ordenar y el arrastre funciona también en la cuadrícula, con cabeceras
  (`GridReorderLayout.leadingItems`).
- [x] Contracts: la pantalla de ordenar se llama «Opciones de herramientas», porque ya reúne vista, presets,
  visibilidad y orden.
- [x] Files: `ToolsScreen.kt`, `ToolsReorderScreen.kt`, `ToolGridTile.kt` y `ToolsGridPolicy.kt` en
  `:feature:tools`; `ReorderLayout.kt` y `ReorderState.kt` en `:core:designsystem`.
- [x] Tests: `ToolsGridPolicyTest`, `AppearanceBackupTest` y `ToolsReorderScreenTest`.

### Ajustes tras la prueba del mantenedor (2026-12-31)

Reemplazan lo que digan las secciones anteriores sobre estos puntos.

- **La segunda opción de la bienvenida cubre todas las herramientas**: «Notas, contraseñas y otras
  herramientas» muestra todas, abre en la pestaña Herramientas y sigue sin pedir permisos. Teléfono y
  contactos dice que no trae herramientas extra; Todo suma las dos cosas.
- **Se retira el preset de notas y contraseñas**, que solo existía para esa opción y nunca se publicó.
- **Opciones y orden se separan, como en Favoritos**: `ToolsOptionsSheet` reúne vista y presets;
  «Orden de herramientas» queda para acomodar y mostrar u ocultar.
- **La hoja no lleva interruptor**: el preset «Teléfono esencial» ya oculta la pestaña y sale marcado
  siempre que esté oculta, también si se apagó desde Ajustes.
- **Si la app inicia en Herramientas, Atrás sale desde ahí**, y si esa pestaña está oculta inicia en
  Contactos.

Evidencia del 2026-12-31: `./scripts/check.sh --full` en verde y 40 tests instrumentados (bienvenida,
herramientas, widgets, pantallas protegidas y restauración). En el emulador: el camino de herramientas, la hoja
desde la pestaña y desde Ajustes, el orden en cuadrícula y una llamada entrante con la hoja abierta.

## Comprobación manual

- [ ] Instalación limpia, un recorrido por cada respuesta. En el camino de herramientas no aparece ningún
  diálogo de Android antes de verlas.
- [ ] Desde ese estado: crear una nota, abrir Contraseñas por primera vez y configurar el teléfono
  después desde Estado del teléfono.
- [ ] Actualización desde 3.23.0 con datos: mismas herramientas, misma pantalla inicial y sin
  bienvenida.
- [ ] TalkBack anuncia la pregunta, las opciones y cuál está elegida.

La comprobación con llamadas reales y con instalación limpia la hace el mantenedor en su teléfono.

## Cómo saber si sirvió

La app no mide uso. Se comparan en Play Console los 28 días anteriores y posteriores a la versión:
instalaciones con primera apertura, dispositivos retenidos a 7 días y desinstalaciones. La bienvenida
se muestra después de abrir la app, así que no puede mejorar la primera apertura; el efecto esperado
está en la retención. Conviene no cambiar la ficha principal durante esas semanas.

## Fuera de alcance

- Pedir reseña a quien solo usa herramientas: es otra regla y otro momento.
- Fichas de Play para notas y contraseñas, y sus enlaces desde la web.
- Importar contraseñas de otros gestores y compartir texto hacia Notas.
- Ocultar las pestañas del teléfono o publicar una app aparte.
