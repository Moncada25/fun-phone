# Versiones con una sola fuente

La versión, el build y los niveles de SDK viven en `release.properties`; la versión de Room, en
`AppDatabase.kt` y `core/database/schemas/`. El PRD y la especificación de releases remiten a esas
fuentes y no repiten el valor actual. Los registros fechados de un release concreto sí conservan su
número: describen lo que se preparó ese día.

**Why**: el PRD decía 3.21.1 y la especificación 3.20.2 con Room 30 cuando el código iba en 3.22.9
con Room 33. Un número copiado en un documento envejece en el siguiente release sin que nada falle.

Enforced by: `scripts/verify-doc-sources.py`
