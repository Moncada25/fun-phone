# DI manual

Las dependencias se crean en `AppContainer` y llegan a los ViewModels por factories de
`ViewModelProvider.Factory`. No se importan Dagger, Hilt, `javax.inject`, `jakarta.inject` ni Koin.

**Why**: la composition root manual mantiene el arranque rápido y el grafo explícito. Un contenedor
DI exige una decisión de arquitectura (AGENTS.md, regla 5).

Enforced by: ktlint · `funphone:manual-dependency-injection`; hook
`scripts/agent-hooks/guard-files.sh` (dependencias en el catálogo y los `*.gradle.kts`)
