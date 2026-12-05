# Texto visible localizado

`Text`, `BasicText` y `contentDescription` no reciben literales con letras. El texto sale de
`stringResource` y vive en `values/strings.xml` del módulo, con su traducción en `values-es`,
`values-de`, `values-fr` y `values-pt`.

**Why**: la app se publica en cinco idiomas y la accesibilidad lee `contentDescription` en el
idioma del usuario.

Enforced by: ktlint · `funphone:no-hardcoded-ui-text` (solo en `src/main`; los símbolos sin letras,
como `"•"` o `"+"`, están permitidos); `scripts/verify-localization.sh` comprueba que las
traducciones estén sincronizadas.
