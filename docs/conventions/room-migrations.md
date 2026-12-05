# Room sin migración destructiva

`AppDatabase` nunca usa `fallbackToDestructiveMigration*`. Cada cambio de esquema sube la versión y
añade una auto-migration o una `Migration` manual con su test de migración.

**Why**: una migración destructiva borra contactos en caché, notas, gastos y la bóveda de
contraseñas de quien actualiza la app.

Enforced by: ktlint · `funphone:no-destructive-migration`; hook `scripts/agent-hooks/guard-files.sh`
