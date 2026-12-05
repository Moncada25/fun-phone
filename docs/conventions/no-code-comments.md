# Sin comentarios en el código

El código Kotlin no lleva comentarios (`//`, `/* */` ni KDoc) salvo que el usuario los pida de
forma explícita. El porqué va en un nombre claro, en un test o en el mensaje del commit.

**Why**: AGENTS.md, regla 11. Los comentarios envejecen sin que nada lo detecte; un nombre o un test
fallan cuando dejan de ser ciertos.

Enforced by: ktlint · `funphone:no-code-comments` (archivos `.kt`; los scripts `.kts` quedan fuera)

Cuando el usuario pida un comentario concreto, añade
`@Suppress("ktlint:funphone:no-code-comments")` en la declaración más pequeña que lo contenga.
