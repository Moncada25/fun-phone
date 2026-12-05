# Guía de Contribución / Contributing Guide

¡Gracias por tu interés en contribuir a Fun Phone! 🎉

Thank you for your interest in contributing to Fun Phone! 🎉

---

## 🌐 Idioma / Language

Este proyecto se mantiene en **español** como idioma principal. Los PRs, issues y documentación pueden estar en español o inglés.

This project is maintained in **Spanish** as the primary language. PRs, issues, and documentation can be in Spanish or English.

---

## 🚀 Cómo empezar / Getting Started

### Requisitos previos
- **Android Studio** Ladybug o superior
- **JDK 25**
- **Android SDK 37** (API 37)
- Dispositivo físico o emulador con **API 29+**

### Configuración del proyecto

1. **Fork** el repositorio en GitHub.
2. Clona tu fork:
   ```bash
   git clone https://github.com/TU_USUARIO/fun-phone.git
   cd fun-phone
   ```
3. Mantén el `gradle.properties` tracked libre de credenciales. Para firma local usa
   `keystore.properties`, `local.properties` o variables de entorno.
4. Usa el build `community` para contribuir: no contiene librerías propietarias. El build `play`
   añade ML Kit para el escáner QR e In-App Review de Google Play (ver [SETUP.md](SETUP.md)).
5. Abre el proyecto en Android Studio.
6. Sincroniza Gradle y compila:
   ```bash
   ./gradlew assembleCommunityDebug
   ```

---

## 📋 Proceso de contribución

### 1. Busca o crea un issue
- Revisa los [issues existentes](../../issues) antes de crear uno nuevo.
- Para features nuevas, abre un issue de discusión primero.
- Para bugs, usa la plantilla de bug report.

### 2. Crea una rama
```bash
git checkout -b feature/nombre-descriptivo
# o
git checkout -b fix/descripcion-del-bug
```

Convención de nombres:
- `feature/` — Nueva funcionalidad
- `fix/` — Corrección de bug
- `docs/` — Documentación
- `refactor/` — Refactorización sin cambio funcional

### 3. Haz tus cambios
- Sigue las [convenciones de código](#-convenciones-de-código).
- Añade cada string nueva al baseline inglés (`values/strings.xml`) del módulo que la usa y a sus
  cuatro traducciones: `values-es/strings.xml`, `values-de/strings.xml`, `values-fr/strings.xml` y
  `values-pt/strings.xml`.
- Escribe tests para lógica nueva cuando sea posible.

### 4. Verifica tu trabajo
```bash
./scripts/check.sh                        # Lo mismo que los PR checks de CI, en los módulos cambiados
./gradlew assembleCommunityDebug          # Compilación sin Firebase
./gradlew testCommunityDebugUnitTest testDebugUnitTest  # Tests unitarios de todos los módulos
./gradlew lintCommunityDebug              # Lint
./scripts/verify-lint-ratchet.sh          # Ratchet de deuda conocida
./scripts/verify-android-only.sh           # Guard Android-only
./scripts/verify-localization.sh           # Gate de strings, plurales y arrays
```

### 5. Haz commit
```bash
git commit -m "feat: descripción corta del cambio"
```

Formato de commits (Conventional Commits):
- `feat:` — Nueva funcionalidad
- `fix:` — Corrección de bug
- `docs:` — Documentación
- `refactor:` — Refactorización
- `test:` — Tests
- `chore:` — Mantenimiento

### 6. Envía un Pull Request
- Apunta tu PR a la rama `main`.
- Completa la plantilla del PR.
- Espera la revisión de un maintainer.

### 7. Publicación / Releases
Los maintainers publican cada versión en Google Play y GitHub Releases desde un tag de `main`,
siguiendo [RELEASING.md](RELEASING.md). Fun Phone todavía no está en F-Droid; su inclusión está
prevista para principios de 2027. Los PRs de contribución no cambian `release.properties` ni las
notas de versión.

Maintainers ship every version to Google Play and GitHub Releases from a tag on `main`, following
[RELEASING.md](RELEASING.md). Fun Phone is not on F-Droid yet; the listing is planned for early 2027.
Contribution PRs don't change `release.properties` or the release notes.

---

## 🎨 Convenciones de código

### Kotlin / Compose
- **Indentación**: 4 espacios.
- **Trailing commas** en construcciones multilínea.
- Preferir `val` sobre `var`.
- Funciones Composable en **PascalCase**.
- Operaciones pesadas en `Dispatchers.IO`.
- Usar `collectAsStateWithLifecycle()` (no `collectAsState()`).
- `LazyList` items con parámetro `key`.
- Data classes con `@Immutable` para Compose.
- Usar tokens de color semánticos del tema — no hardcodear `Color(0xFF...)`.

### Localización
- **Todas** las strings visibles al usuario van en el módulo que las usa:
  `feature/<nombre>/src/main/res` si solo las usa esa feature, o `core/ui/src/main/res` si las
  comparten varios módulos o `:app`. En ese directorio:
  - `values/strings.xml` (baseline en inglés)
  - `values-es/strings.xml` (Español)
  - `values-de/strings.xml` (Alemán)
  - `values-fr/strings.xml` (Francés)
  - `values-pt/strings.xml` (Portugués)
- Un mismo nombre de string no puede declararse en dos módulos.
- Nunca hardcodear texto en Kotlin.
- Usar formateadores localizados para fechas, números y monedas.
- Ejecuta `./scripts/verify-localization.sh` antes de abrir el PR. Corrige cada referencia de
  archivo, clave y línea; no ocultes una traducción faltante con una excepción amplia.

### Arquitectura
- **MVVM + Repository Pattern**.
- ViewModels exponen `StateFlow` via `MutableStateFlow` + `.asStateFlow()`.
- Usar `viewModelScope` para coroutines.
- Factories manuales via companion `provideFactory()`.
- No usar Hilt/Dagger — inyección manual.

### Room Database
- Al modificar entidades Room:
  1. Actualizar entity + DAO + `AppDatabase`.
  2. Ejecutar `./gradlew assembleCommunityDebug` para exportar schemas actualizados.
  3. Las auto-migrations manejan la evolución del esquema.

---

## 🔍 Code Review

Los PRs serán revisados considerando:
- ✅ Funcionalidad correcta
- ✅ Adherencia a convenciones de código
- ✅ Localización completa (inglés, español, alemán, francés y portugués)
- ✅ Sin regresiones en funcionalidad existente
- ✅ Uso apropiado de la arquitectura MVVM
- ✅ Componentes Compose reutilizables cuando aplique

---

## 🐛 Reportar bugs

Usa la [plantilla de bug report](../../issues/new?template=bug_report.md) e incluye:
- Versión de Fun Phone
- Versión de Android / dispositivo
- Pasos para reproducir
- Comportamiento esperado vs. actual
- Screenshots o logs si es posible

---

## 💡 Proponer features

Abre un [feature request](../../issues/new?template=feature_request.md) con:
- Descripción clara del feature
- Caso de uso / problema que resuelve
- Mockups o wireframes si aplica

---

## 🤖 Contribuciones con IA / AI-assisted contributions

Puedes usar asistentes de IA (Claude, Copilot, ChatGPT, etc.). El mantenedor también los usa, y
[AGENTS.md](AGENTS.md) describe cómo deben trabajar en este repositorio. Las reglas son las mismas
que para cualquier contribución:

- **Eres responsable del cambio.** Entiende cada línea que envías y sé capaz de explicarla en la
  revisión. "Lo generó la IA" no es una respuesta válida.
- **Pruébalo tú.** Ejecuta las verificaciones de [Verifica tu trabajo](#4-verifica-tu-trabajo) y,
  si el cambio toca la UI o las llamadas, pruébalo en un dispositivo o emulador.
- **Decláralo en el PR.** Marca la casilla de IA de la plantilla e indica qué partes se generaron
  o se asistieron con IA.
- **Cambios pequeños y enfocados.** No envíes refactors masivos, reformateos ni PRs generados en
  lote sin un issue previo.
- **Sin issues ni reportes generados automáticamente.** Los reportes de seguridad o bugs deben estar
  verificados por una persona con pasos reproducibles.
- **Licencia y datos.** No pegues código con licencias incompatibles con GPL v3 ni datos personales
  reales (contactos, números, contraseñas) en código, tests o capturas.

You may use AI assistants. You own the change: understand it, test it, disclose AI use in the PR,
keep it focused, and never include incompatible code or real personal data.

---

## ⚖️ Licencia

Al contribuir, aceptas que tus contribuciones se licenciarán bajo la misma licencia del proyecto:
[GPL v3](LICENSE) o, a tu elección, cualquier versión posterior (`GPL-3.0-or-later`).

---

## 📬 Contacto

- Issues: [GitHub Issues](../../issues)
- Seguridad: Ver [SECURITY.md](SECURITY.md)

¡Gracias por hacer Fun Phone mejor! 🚀
