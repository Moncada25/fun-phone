# Contribuir a Fun Phone

[English](CONTRIBUTING.md) · **Español**

Gracias por ayudar. Puedes contribuir sin escribir código: los reportes de errores, las traducciones, la
documentación y las pruebas en distintos teléfonos son igual de útiles.

Los issues, pull requests y discusiones pueden estar en **español o inglés**. Al participar, aceptas
seguir el [Código de Conducta](CODE_OF_CONDUCT.es.md).

## Elige cómo ayudar

| Quieres | Empieza aquí |
|---|---|
| Reportar un error | Busca en los [issues existentes](https://github.com/Moncada25/fun-phone/issues) y usa el [formulario de errores](https://github.com/Moncada25/fun-phone/issues/new/choose) |
| Proponer una función | [Abre una propuesta](https://github.com/Moncada25/fun-phone/issues/new/choose) antes de escribir código, para acordarla |
| Corregir algo pequeño | Elige un [issue para empezar](https://github.com/Moncada25/fun-phone/labels/good%20first%20issue) o envía el pull request directamente |
| Mejorar una traducción | Edita los archivos `strings.xml`. Consulta [Traducciones](#traducciones) |
| Reportar una vulnerabilidad | Sigue [SECURITY.es.md](SECURITY.es.md). Nunca uses un issue público |

## Qué encaja en el proyecto

Fun Phone es una app de teléfono para Android que mantiene los datos en el teléfono. Abre un issue antes
de trabajar en algo que:

- añada una conexión de red, un permiso o una dependencia;
- cambie la base de datos, el cifrado, los servicios de llamadas o la arquitectura.

No se aceptan anuncios, analítica, rastreo, Firebase ni cuentas remotas. Tampoco versiones para iOS o
Kotlin Multiplatform: el proyecto es solo para Android.

## Prepara tu entorno

[SETUP.es.md](SETUP.es.md) tiene los pasos completos. En resumen, con JDK 25 y el Android SDK (API 37):

```bash
git clone https://github.com/TU_USUARIO/fun-phone.git
cd fun-phone
./gradlew installCommunityDebug
```

Usa el build `community` para contribuir: no necesita cuenta, clave ni librerías de Google. Para
orientarte en el código, lee [docs/ARCHITECTURE.es.md](docs/ARCHITECTURE.es.md).

## Haz un cambio

1. Crea una rama desde `main`, como `feat/nombre-corto`, `fix/nombre-corto` o `docs/nombre-corto`.
2. Trata un solo tema. Deja los refactors, reformateos y actualizaciones de dependencias ajenos para otro
   pull request.
3. Añade tests para la lógica nueva, primero en JVM.
4. Ejecuta los mismos controles que CI:

   ```bash
   ./scripts/check.sh
   ```

   Corre las guardas del repositorio y las tareas Gradle de los módulos que cambiaste. `--guards` omite
   Gradle y tarda segundos: basta para la documentación.
5. Haz commit con [Conventional Commits](https://www.conventionalcommits.org/): `feat:`, `fix:`, `docs:`,
   `refactor:`, `test:` o `chore:`. Por ejemplo, `fix(calls): keep the speaker on after hold`.
6. Abre el pull request contra `main` y completa la plantilla. Para cambios visuales, incluye capturas de
   antes y después con datos ficticios.

Si cambias la interfaz o las llamadas, pruébalo en un dispositivo o emulador e indica cuál usaste.

## Convenciones de código

Muchas convenciones se comprueban automáticamente, y cada fallo nombra el documento que la explica. Están
en [docs/conventions](docs/conventions/README.md). Las primeras que encontrarás:

- Solo Compose y Material 3: sin layouts XML ni fragments.
- Los ViewModels reciben sus dependencias por constructor y exponen `StateFlow`. La inyección es manual,
  sin Hilt ni Dagger.
- Las pantallas recogen el estado con `collectAsStateWithLifecycle()`.
- Los diálogos, sheets y botones salen de los componentes compartidos, y los colores y estilos de texto,
  del tema. Consulta [DESIGN.md](DESIGN.md).
- Los nombres y los tests explican el código, en lugar de los comentarios.
- Un cambio en una entidad Room necesita subir la versión, el schema exportado y un test de migración. No
  se aceptan migraciones destructivas porque borran los datos de las personas.
- Nunca registres en logs contactos, números, notas ni contraseñas.

## Traducciones

La app tiene cinco idiomas: inglés (la base), español, alemán, francés y portugués.

- Cada string vive en el módulo que la usa: `feature/<nombre>/src/main/res/values*/strings.xml`, o
  `core/ui/src/main/res/values*/strings.xml` cuando la comparten varios.
- Una string nueva va en los cinco archivos, con el mismo nombre, placeholders y plurales.
- Compruébalas con `./scripts/verify-localization.sh`.

Si no escribes bien alguno de los idiomas, dilo en el pull request.

## Documentación

Los documentos con versión `.es.md` existen en inglés y español. Cambia ambos en el mismo pull request y
conserva las mismas secciones en el mismo orden. El [índice de documentación](docs/README.es.md) muestra
cuáles tienen las dos versiones.

No copies números de versión en los documentos: su fuente es `release.properties`. Comprueba lo que se
afirma del producto en el código o en el [changelog](CHANGELOG.md).

## Contribuciones con IA

Puedes usar asistentes de IA. El mantenedor también los usa, y [AGENTS.md](AGENTS.md) describe cómo
trabajan en este repositorio. Las reglas son las mismas que para cualquier contribución:

- **El cambio es tuyo.** Entiende cada línea que envías y sé capaz de explicarla en la revisión.
- **Pruébalo tú.** Ejecuta los controles y, si toca la interfaz o las llamadas, pruébalo en un dispositivo
  o emulador.
- **Decláralo.** Marca la casilla de la plantilla del pull request e indica qué se generó o se asistió.
- **Mantenlo enfocado.** Sin refactors masivos ni lotes de pull requests generados sin un issue previo.
- **Una persona verifica cada reporte.** Los reportes de errores y de seguridad necesitan pasos que alguien
  haya reproducido.
- **Respeta las licencias y la privacidad.** Sin código incompatible con la GPL ni datos personales reales.

## Revisión y publicación

El mantenedor revisa en cada pull request el comportamiento, los tests, las traducciones, la privacidad y
la accesibilidad. Los controles `validate` y `gitleaks` deben pasar, y los pull requests se integran con
squash.

Los mantenedores preparan las versiones con [RELEASING.md](RELEASING.md) (en inglés). No cambies
`release.properties` ni las notas de la tienda en una contribución.

## Licencia

Al contribuir, aceptas licenciar tu trabajo bajo [GPL-3.0-or-later](LICENSE), la licencia del proyecto.
