# Sin `android.util.Log`

El código de producción no llama a `android.util.Log`. Los diagnósticos emiten un
`DiagnosticEvent` sin contenido a través de `DiagnosticLog`, el único archivo autorizado a usar
`Log`.

**Why**: Logcat lo pueden leer otras herramientas y los bug reports. Un log con números,
contactos, notas o contraseñas filtra datos personales (AGENTS.md, regla 7).

Enforced by: ktlint · `funphone:no-android-log` (solo en `src/main`; la excepción de
`core/common/.../diagnostics/DiagnosticLog.kt` está codificada en la regla)
