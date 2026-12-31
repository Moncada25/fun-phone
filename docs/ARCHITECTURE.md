# Architecture

**English** · [Español](ARCHITECTURE.es.md)

How the code is organized and why. Read it before your first change. The commands are in
[DEVELOPMENT.md](DEVELOPMENT.md), and the detailed rules in [AGENTS.md](../AGENTS.md) (in Spanish).

## Principles

- **Android only.** Being the default phone app is the core of the product, so the code uses Android APIs
  directly instead of hiding them behind a cross-platform layer.
- **Data stays on the phone.** There is no backend. Two optional features go online, and a script fails if the
  code opens another connection.
- **Boundaries that a machine checks.** Module dependencies, call components, translations and code conventions
  have automatic checks.

## Modules

Arrows point to what each module uses. Every feature depends on `:core:ui`. `:feature:settings` also uses the
features it configures.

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
├── app/                # navigation, AppContainer, autofill, widget entry points and the manifest
├── core/
│   ├── common/         # diagnostics, screen identifiers and entry points between modules
│   ├── database/       # Room: AppDatabase, DAOs, entities and exported schemas
│   ├── datastore/      # the only instance of the settings DataStore
│   ├── designsystem/   # theme, color tokens and Compose components without strings
│   ├── security/       # encryption with Tink and the Android Keystore, PIN and app lock
│   └── ui/             # shared strings, images, fonts, settings state and components
├── feature/
│   ├── calls/          # Telecom services, call state, notifications and call screens
│   ├── contacts/       # contacts, favorites, tags, duplicates, SIM and recycle bin
│   ├── dialer/         # keypad and call history
│   ├── expenses/       # transactions, budgets and reports
│   ├── games/          # the 10 mini games and their records
│   ├── notes/          # notes, checklists, reminders and recordings
│   ├── qr/             # QR scanner and generator
│   ├── settings/       # settings, first run, Device Status and backups
│   ├── tools/          # tools hub, voice, holidays, Pomodoro, cycle and paint
│   ├── vault/          # passwords and two-step codes
│   └── widgets/        # home screen widgets
├── baselineprofile/    # Baseline Profile generator and macrobenchmarks
├── build-logic/        # Gradle convention plugins shared by all modules
├── ktlint-rules/       # the project's own ktlint rules
├── scripts/            # guards, release and test tools
└── docs/               # this documentation
```

Each feature owns its screens, ViewModels, data and strings. The database entities are the exception: they live
together in `:core:database` because Room needs a single schema.

`:feature:calls` never imports classes from `:app`. It receives what it needs through `CallDependencies`, which
the app implements, and returns to the app through `AppEntryPoints`.

## Layers

```text
Compose UI
  -> ViewModel, controller or policy
    -> domain or repository interface
      -> repository or Android adapter
        -> Room, DataStore, system provider, service or limited HTTPS
```

- **Interface:** Jetpack Compose and Material 3, with no XML layouts or fragments.
- **State:** ViewModels expose an immutable `UiState` as a `StateFlow`. Screens collect it with
  `collectAsStateWithLifecycle()`.
- **Policies:** decisions such as which calls to filter or which ringtone to play are pure functions with JVM
  tests, separate from Android services.
- **Dependency injection:** manual, in `AppContainer`. It keeps startup fast and the graph easy to follow.
- **Navigation:** `NavigationViewModel` holds the state, with four main tabs and the `SecondaryScreen` enum for
  everything else.

## An incoming call

```mermaid
sequenceDiagram
    participant A as Android Telecom
    participant F as FunPhoneInCallService
    participant R as CallRepository
    participant S as IncomingCallService
    participant U as IncomingCallActivity
    A->>F: onCallAdded
    F->>F: Check the block and filter rules
    F->>R: Update the call
    F->>S: Show the notification or pop-up
    F->>U: Open the call screen, with Full screen
    R-->>U: StateFlow
    U->>F: Answer or reject
    F->>A: answer / reject
```

Android can also ask `FunPhoneCallScreeningService` about a call before it rings. When the call is answered,
`OngoingCallService` keeps it visible in a notification.

The emulator can't prove audio, Bluetooth, dual SIM or lock screen behavior. Changes here follow the
[Telecom regression matrix](../TELECOM_REGRESSION_MATRIX.md).

## Data and security

| Data | Where it lives |
|---|---|
| Contacts and call history | Android providers, with a local cache in Room |
| Notes, expenses, QR history, tags | Room. Changes use migrations and never delete data |
| Settings and game records | DataStore |
| Passwords | Room, encrypted with Tink. The Android Keystore protects the key |
| Call backgrounds, ringtones and recordings | Private files of the app |
| Full backup | A file encrypted with the user's passphrase, saved where they choose. The automatic one keeps that passphrase encrypted with the same key as the passwords |

Cloud backup is turned off. [PRIVACY_DATA_FLOW.md](../PRIVACY_DATA_FLOW.md) lists every data flow.

## Background work

- **WorkManager** runs lasting work, such as refreshing cached contacts and the automatic backup.
- **AlarmManager** delivers reminders at their time, and a boot receiver schedules them again after a restart.
- **Foreground services** keep calls and the Pomodoro timer active.

## Distributions

| | `community` | `play` |
|---|---|---|
| In-app review | No | Google Play In-App Review |
| Published on | GitHub Releases | Google Play |

The differences live in the `community` and `play` source sets of `:app`. The rest of the code is the same,
including the QR scanner, which uses ZXing.

## Keep reading

- [DESIGN.md](../DESIGN.md): interface components and accessibility (in Spanish).
- [Conventions](conventions/README.md): each rule, its reason and the tool that checks it (in Spanish).
- [Plans](plans/): the analysis behind the larger changes (in Spanish).
