# Desarrollo

[English](DEVELOPMENT.md) · **Español**

Comandos, tests, controles y CI. Para preparar tu equipo, empieza por [SETUP.es.md](../SETUP.es.md). Para la
estructura del código, consulta [ARCHITECTURE.es.md](ARCHITECTURE.es.md).

## El ciclo de cada día

```bash
./gradlew installCommunityDebug
./scripts/check.sh
```

El primer comando compila e instala la app. El segundo ejecuta los mismos controles que los pull requests, solo
para los módulos que cambiaste desde `origin/main`.

| Comando | Qué ejecuta | Cuándo usarlo |
|---|---|---|
| `./scripts/check.sh --guards` | Guardas rápidas, sin Gradle | Documentación, textos y recursos |
| `./scripts/check.sh` | Guardas y los módulos afectados | Antes de abrir un pull request |
| `./scripts/check.sh --full` | Guardas y todos los módulos | Cambios en el build o en código compartido |

## Compilar y probar

| Comando | Para qué sirve |
|---|---|
| `./gradlew assembleCommunityDebug` | Compilar el APK community |
| `./gradlew assemblePlayDebug` | Compilar el APK de Google Play |
| `./gradlew testCommunityDebugUnitTest testDebugUnitTest` | Ejecutar los tests JVM de todos los módulos |
| `./gradlew :feature:notes:testDebugUnitTest` | Ejecutar los tests JVM de una feature |
| `./gradlew connectedCommunityDebugAndroidTest connectedDebugAndroidTest` | Ejecutar los tests instrumentados en un dispositivo |
| `./gradlew ktlintCheck` | Comprobar el estilo y las reglas propias del proyecto |
| `./gradlew lintCommunityDebug` | Ejecutar Android lint |
| `./scripts/smoke-emulator-incoming-call.sh <emulador>` | Simular una llamada entrante |

`./gradlew ktlintFormat` reescribe archivos en todo el proyecto, así que úsalo solo sobre tus propios cambios.

## Qué tests ejecutar

| Si cambias | Comprueba |
|---|---|
| Documentación | `./scripts/check.sh --guards` y los enlaces |
| Lógica | Los tests JVM del módulo |
| Interfaz | Tests JVM, `assembleCommunityDebug` y los tests Compose relacionados |
| Textos | `./scripts/verify-localization.sh` |
| Una entidad Room | Un build que exporte el schema y los tests instrumentados de migración |
| Llamadas | `./scripts/verify-telecom-contract.sh`, tests JVM y la [matriz Telecom](../TELECOM_REGRESSION_MATRIX.md) |
| Permisos, red o dependencias | `./scripts/verify-zero-collection.sh` y [PRIVACY_DATA_FLOW.md](../PRIVACY_DATA_FLOW.md) |

[QUALITY_RELEASE_GATES.md](../QUALITY_RELEASE_GATES.md) (en inglés) tiene los criterios completos de accesibilidad,
rendimiento y pantallas grandes.

## Guardas

Scripts de `scripts/` que fallan cuando se rompe una regla del proyecto. Cada fallo nombra el documento que hay que
seguir.

| Script | Qué protege |
|---|---|
| `verify-localization.sh` | Los cinco idiomas tienen las mismas strings, plurales y placeholders |
| `verify-telecom-contract.sh` | Las declaraciones del manifest que hacen de la app un marcador |
| `verify-feature-boundaries.sh` | Las features no dependen unas de otras sin permiso |
| `verify-zero-collection.sh` | Solo rutas de red aprobadas, sin Firebase, ML Kit, anuncios ni ID de publicidad |
| `verify-quality-contract.sh` | Los tests críticos existen y los archivos grandes no crecen |
| `verify-accent-color-contract.sh` | El color de acento se usa como indica el sistema de diseño |
| `verify-lint-ratchet.sh` | Cero errores de lint y un máximo de avisos |
| `verify-android-only.sh` | Sin targets de Kotlin Multiplatform ni iOS |
| `verify-doc-sources.py` | Los documentos no repiten versiones que tienen otra fuente |
| `verify-play-listing.sh` | Los textos de la tienda coinciden con su fuente y caben en los límites de Google Play |

Las convenciones sobre el propio código son reglas ktlint en `:ktlint-rules`, descritas en
[convenciones](conventions/README.md).

## CI

| Workflow | Cuándo corre | Qué hace |
|---|---|---|
| [`pr-checks.yml`](../.github/workflows/pr-checks.yml) (`validate`) | Pull requests a `main` | Guardas y después ktlint, build, tests y lint de los módulos afectados |
| [`secrets.yml`](../.github/workflows/secrets.yml) (`gitleaks`) | Pushes y pull requests a `main` | Busca secretos filtrados |
| [`instrumented.yml`](../.github/workflows/instrumented.yml) | Pushes a `main`, y pull requests que tocan llamadas, la base de datos o tests instrumentados | Tests instrumentados en emuladores |
| [`android.yml`](../.github/workflows/android.yml) | Pushes a `main` | Build community completo, tests, lint y metadatos de release |

`main` está protegida: cada cambio llega por pull request, `validate` y `gitleaks` deben pasar, y los pull requests se
integran con squash.

Para ver qué módulos elegirá CI en tu rama:

```bash
./scripts/ci-affected-modules.py --base origin/main
```

Un cambio en los archivos de build compartidos, `build-logic/`, `gradle/` o `release.properties` ejecuta todo. Uno que
solo toca documentación, imágenes o textos de la tienda ejecuta las guardas y omite Gradle.

## Rendimiento

El build `communityBenchmark` está optimizado como un release y se instala junto a los demás. Solo sirve para
mediciones locales y nunca se publica.

```bash
./gradlew installCommunityBenchmark
RELEASE_LIKE=true DEVICE_STABILIZED=true \
  ./scripts/measure-core-performance.sh com.bookverse.contacts.community.benchmark
```

Usa `DEVICE_STABILIZED=true` solo después de reiniciar el teléfono y dejar que se enfríe. Usa datos vacíos o ficticios.

## Releases

Cada versión sale en Google Play y GitHub Releases desde el mismo tag. Los mantenedores siguen
[RELEASING.md](../RELEASING.md) (en inglés).
