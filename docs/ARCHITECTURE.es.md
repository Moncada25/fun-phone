# Arquitectura

[English](ARCHITECTURE.md) · **Español**

Cómo se organiza el código y por qué. Léelo antes de tu primer cambio. Los comandos están en
[DEVELOPMENT.es.md](DEVELOPMENT.es.md), y las reglas detalladas en [AGENTS.md](../AGENTS.md).

## Principios

- **Solo Android.** Ser la app de teléfono predeterminada es el centro del producto, así que el código usa las
  API de Android directamente, sin una capa multiplataforma.
- **Los datos se quedan en el teléfono.** No hay backend. Dos funciones opcionales se conectan a internet, y un
  script falla si el código abre otra conexión.
- **Límites que comprueba una máquina.** Las dependencias entre módulos, los componentes de llamadas, las
  traducciones y las convenciones de código tienen controles automáticos.

## Módulos

Las flechas apuntan a lo que usa cada módulo. Todas las features dependen de `:core:ui`. `:feature:settings` usa
además las features que configura.

```mermaid
flowchart TD
    app[":app"]
    subgraph features[":feature:*"]
        settings --> widgets
        settings --> tools & games & vault
        widgets --> notes & expenses & contacts
        vault --> qr
        calls --> contacts & dialer
    end
    ui[":core:ui"]
    subgraph core[":core:*"]
        security --> datastore & common
        database
        designsystem
    end
    app --> features
    features --> ui
    ui --> core
```

```text
fun-phone/
├── app/                # navegación, AppContainer, autocompletado, entrada de widgets y manifest
├── core/
│   ├── common/         # diagnósticos, identificadores de pantalla y entradas entre módulos
│   ├── database/       # Room: AppDatabase, DAOs, entidades y schemas exportados
│   ├── datastore/      # la única instancia del DataStore de ajustes
│   ├── designsystem/   # tema, tokens de color y componentes Compose sin strings
│   ├── security/       # cifrado con Tink y Android Keystore, PIN y bloqueo de la app
│   └── ui/             # strings, imágenes, fuentes, estado de ajustes y componentes compartidos
├── feature/
│   ├── calls/          # servicios Telecom, estado, notificaciones y pantallas de llamada
│   ├── contacts/       # contactos, favoritos, etiquetas, duplicados, SIM y papelera
│   ├── dialer/         # teclado e historial de llamadas
│   ├── expenses/       # movimientos, presupuestos e informes
│   ├── games/          # los 10 minijuegos y sus récords
│   ├── notes/          # notas, listas, recordatorios y grabaciones
│   ├── qr/             # lector y generador de QR
│   ├── settings/       # ajustes, primer uso, Estado del Dispositivo y respaldos
│   ├── tools/          # menú de herramientas, voz, festivos, Pomodoro, ciclo y pintura
│   ├── vault/          # contraseñas y códigos de dos pasos
│   └── widgets/        # widgets de la pantalla de inicio
├── baselineprofile/    # generador de Baseline Profile y macrobenchmarks
├── build-logic/        # convention plugins de Gradle compartidos por todos los módulos
├── ktlint-rules/       # reglas ktlint propias del proyecto
├── scripts/            # guardas y herramientas de publicación y pruebas
└── docs/               # esta documentación
```

Cada feature es dueña de sus pantallas, ViewModels, datos y strings. La excepción son las entidades de la base de
datos: viven juntas en `:core:database` porque Room necesita un solo schema.

`:feature:calls` nunca importa clases de `:app`. Recibe lo que necesita por `CallDependencies`, que implementa la
app, y vuelve a ella por `AppEntryPoints`.

## Capas

```text
UI en Compose
  -> ViewModel, controlador o política
    -> interfaz de dominio o de repositorio
      -> repositorio o adaptador de Android
        -> Room, DataStore, proveedor del sistema, servicio o HTTPS acotado
```

- **Interfaz:** Jetpack Compose y Material 3, sin layouts XML ni fragments.
- **Estado:** los ViewModels exponen un `UiState` inmutable como `StateFlow`. Las pantallas lo recogen con
  `collectAsStateWithLifecycle()`.
- **Políticas:** decisiones como qué llamadas filtrar o qué tono reproducir son funciones puras con tests JVM,
  separadas de los servicios de Android.
- **Inyección de dependencias:** manual, en `AppContainer`. Mantiene el arranque rápido y el grafo fácil de seguir.
- **Navegación:** `NavigationViewModel` guarda el estado, con cuatro pestañas principales y el enum
  `SecondaryScreen` para el resto.

## Una llamada entrante

```mermaid
sequenceDiagram
    participant A as Android Telecom
    participant F as FunPhoneInCallService
    participant R as CallRepository
    participant S as IncomingCallService
    participant U as IncomingCallActivity
    A->>F: onCallAdded
    F->>F: Comprueba bloqueos y filtros
    F->>R: Actualiza la llamada
    F->>S: Muestra la notificación o ventana
    F->>U: Abre la llamada, con Pantalla completa
    R-->>U: StateFlow
    U->>F: Contestar o rechazar
    F->>A: answer / reject
```

Android también puede consultar a `FunPhoneCallScreeningService` antes de que suene una llamada. Al contestarla,
`OngoingCallService` la mantiene visible en una notificación.

El emulador no puede demostrar el audio, el Bluetooth, la doble SIM ni la pantalla bloqueada. Los cambios aquí
siguen la [matriz de regresión Telecom](../TELECOM_REGRESSION_MATRIX.md) (en inglés).

## Datos y seguridad

| Datos | Dónde viven |
|---|---|
| Contactos e historial de llamadas | Proveedores de Android, con una caché local en Room |
| Notas, gastos, historial de QR, etiquetas | Room. Los cambios usan migraciones y nunca borran datos |
| Ajustes y récords de los juegos | DataStore |
| Contraseñas | Room, cifradas con Tink. Android Keystore protege la clave |
| Fondos de llamada, tonos y grabaciones | Archivos privados de la app |
| Respaldo completo | Un archivo cifrado con la frase de la persona, guardado donde elija. El automático conserva esa frase cifrada con la misma clave que las contraseñas |

El respaldo en la nube está desactivado. [PRIVACY_DATA_FLOW.md](../PRIVACY_DATA_FLOW.md) (en inglés) enumera todos
los flujos de datos.

## Trabajo en segundo plano

- **WorkManager** ejecuta trabajo duradero, como actualizar los contactos en caché y la copia automática.
- **AlarmManager** entrega los recordatorios a su hora, y un receiver los programa de nuevo tras un reinicio.
- **Los servicios en primer plano** mantienen activas las llamadas y el Pomodoro.

## Distribuciones

| | `community` | `play` |
|---|---|---|
| Reseña dentro de la app | No | Google Play In-App Review |
| Se publica en | GitHub Releases | Google Play |

Las diferencias están en los source sets `community` y `play` de `:app`. El resto del código es el mismo,
incluido el lector QR, que usa ZXing.

## Sigue leyendo

- [DESIGN.md](../DESIGN.md): componentes de la interfaz y accesibilidad.
- [Convenciones](conventions/README.md): cada regla, su porqué y la herramienta que la comprueba.
- [Planes](plans/): el análisis detrás de los cambios grandes.
