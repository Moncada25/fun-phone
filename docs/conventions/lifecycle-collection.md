# Recolección de flujos con lifecycle

El código de producción recoge flujos en Compose con `collectAsStateWithLifecycle()`, nunca con
`collectAsState()`.

**Why**: `collectAsState()` sigue recogiendo con la app en segundo plano; la versión con lifecycle
se detiene por debajo de `STARTED` y ahorra batería y trabajo de repositorios.

Enforced by: ktlint · `funphone:lifecycle-aware-collection` (solo en `src/main`; los tests pueden
usar `collectAsState()`)
