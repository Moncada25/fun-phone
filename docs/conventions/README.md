# Convenciones deterministas

Cada convención que el código puede comprobar es una regla que falla en segundos y nombra su
documento. El documento guarda el porqué; la regla, el cómo.

| Convención | Documento | Enforced by |
| --- | --- | --- |
| Sin `runBlocking` en composables | [compose-effects.md](compose-effects.md) | ktlint · `funphone:no-run-blocking-in-composable` |
| Recolección de flujos con lifecycle | [lifecycle-collection.md](lifecycle-collection.md) | ktlint · `funphone:lifecycle-aware-collection` |
| Room sin migración destructiva | [room-migrations.md](room-migrations.md) | ktlint · `funphone:no-destructive-migration`; hook `guard-files.sh` |
| DI manual | [manual-dependency-injection.md](manual-dependency-injection.md) | ktlint · `funphone:manual-dependency-injection`; hook `guard-files.sh` |
| Sin `android.util.Log` | [logging.md](logging.md) | ktlint · `funphone:no-android-log` |
| Jerarquía neutral-first del acento | [accent-hierarchy.md](accent-hierarchy.md) | ktlint · `funphone:accent-hierarchy`; `scripts/verify-accent-color-contract.sh` |
| Texto visible localizado | [localized-ui-text.md](localized-ui-text.md) | ktlint · `funphone:no-hardcoded-ui-text`; `scripts/verify-localization.sh` |
| Sin comentarios en el código | [no-code-comments.md](no-code-comments.md) | ktlint · `funphone:no-code-comments` |
| Diálogos, sheets y botones compartidos | [shared-components.md](shared-components.md) | ktlint · `funphone:shared-components` |
| Texto con la tipografía del tema | [typography.md](typography.md) | ktlint · `funphone:no-fixed-font-size` |
| Versiones con una sola fuente | [single-source-versions.md](single-source-versions.md) | `scripts/verify-doc-sources.py` |

## Cómo funcionan

- Las reglas viven en el módulo `:ktlint-rules` y corren dentro de `./gradlew ktlintCheck` en cada
  módulo Android, en local y en CI.
- Cada regla tiene un caso rojo y uno verde en `ktlint-rules/src/test`.
- **Baseline**: los archivos que ya rompían una regla el día que llegó figuran al final de
  `.editorconfig` con `ktlint_funphone_<regla> = disabled`. El baseline solo puede bajar:
  `BaselineTest` falla si una entrada ya cumple la regla o su archivo no existe.
- **Migrar un archivo del baseline**: corrige el código y borra su entrada de `.editorconfig`.
- Una excepción puntual que el usuario pida explícitamente se marca con
  `@Suppress("ktlint:funphone:<regla>")` en la declaración más pequeña posible.

Para añadir una regla nueva, usa la skill `create-rule`.
