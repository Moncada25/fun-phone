<p align="center">
  <img src="app/src/main/ic_launcher-playstore.png" width="112" alt="Ícono de Fun Phone">
</p>

<h1 align="center">Fun Phone</h1>

<p align="center">
  <b>Un marcador privado y personalizable para Android.</b><br>
  Llamadas y contactos primero, con notas, una bóveda de contraseñas cifrada, gastos, herramientas QR y 10 minijuegos opcionales.
</p>

<p align="center">
  <a href="README.md">English</a> · <b>Español</b>
</p>

<p align="center">
  <a href="https://github.com/Moncada25/fun-phone/actions/workflows/android.yml"><img src="https://github.com/Moncada25/fun-phone/actions/workflows/android.yml/badge.svg" alt="Android CI"></a>
  <a href="https://github.com/Moncada25/fun-phone/releases/latest"><img src="https://img.shields.io/github/v/release/Moncada25/fun-phone?label=versi%C3%B3n" alt="Última versión"></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/licencia-GPL--3.0--or--later-blue" alt="Licencia: GPL-3.0-or-later"></a>
  <img src="https://img.shields.io/badge/Android-10%2B-3DDC84?logo=android&logoColor=white" alt="Android 10+">
  <img src="https://img.shields.io/badge/Kotlin-2.3-7F52FF?logo=kotlin&logoColor=white" alt="Kotlin 2.3">
  <img src="https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white" alt="Jetpack Compose y Material 3">
  <img src="https://img.shields.io/badge/anuncios%20y%20anal%C3%ADtica-ninguno-6f42c1" alt="Sin anuncios ni analítica">
</p>

<p align="center">
  <a href="https://play.google.com/store/apps/details?id=com.bookverse.contacts"><img src="docs/media/badges/google-play-es.png" height="56" alt="Descargar en Google Play"></a>
  <a href="https://apps.obtainium.imranr.dev/redirect?r=obtainium://add/https://github.com/Moncada25/fun-phone"><img src="docs/media/badges/obtainium.png" height="56" alt="Disponible en Obtainium"></a>
  <a href="https://github.com/Moncada25/fun-phone/releases/latest"><img src="docs/media/badges/github-es.png" height="56" alt="Descargar en GitHub"></a>
</p>

<p align="center">
  <a href="https://origintech.live/products/fun-phone" target="_blank"><img src="https://origintech.live/badge.svg" alt="Fun Phone — featured on Origin Tech" width="200" height="44"></a>
</p>

<p align="center">
  <img src="docs/media/dialer-es.gif" width="200" alt="Al marcar unos dígitos aparece Emma Wilson y la llamada activa el altavoz">
  <img src="docs/media/vault-es.gif" width="200" alt="La bóveda de contraseñas se abre con el PIN y muestra un código de dos pasos">
  <img src="docs/media/styles-es.gif" width="200" alt="Favoritos en el estilo Moderno, claro y oscuro, y después en los estilos Minimalista y Retro">
  <img src="docs/media/games-es.gif" width="200" alt="Recorrido por los 10 minijuegos">
</p>

---

## Por qué Fun Phone

- **Privada por diseño.** Sin anuncios, sin analítica, sin cuenta y sin nube del desarrollador. Tus contactos, notas y contraseñas se quedan en tu teléfono.
- **Una app de teléfono de verdad.** Puede reemplazar el marcador del sistema: búsqueda T9, favoritos, recientes, filtro de llamadas y controles durante la llamada.
- **Solo lo que quieras.** Cada herramienta extra se puede mostrar u ocultar, para que la app sea tan simple como prefieras.
- **A tu manera.** Tres estilos visuales, colores de acento, más de 25 fuentes, tamaño de texto, modo oscuro y efectos de cristal adaptativos.
- **Software libre.** GPL-3.0-or-later, con una versión community sin librerías de Google y con build reproducible.

## Capturas

<p align="center">
  <a href="https://moncada25.github.io/fun-phone-web/#video"><img src="docs/media/promo-es.jpg" width="560" alt="Video promocional de Fun Phone: un marcador privado para Android"></a><br>
  <a href="https://moncada25.github.io/fun-phone-web/#video">▶ Mira el recorrido de 38 segundos</a>
</p>

| Llamadas | Fondos | Personalización | Favoritos |
|:---:|:---:|:---:|:---:|
| <img src="screenshots/store/es/01-call.jpg" width="180" alt="Llamada entrante con fondo"> | <img src="screenshots/store/es/02-backgrounds.jpg" width="180" alt="Fondos de llamada"> | <img src="screenshots/store/es/03-personalization.jpg" width="180" alt="Personalización"> | <img src="screenshots/store/es/04-favorites.jpg" width="180" alt="Favoritos"> |
| **Marcador** | **Filtro de spam** | **Privacidad** | **Herramientas** |
| <img src="screenshots/store/es/05-dialer.jpg" width="180" alt="Marcador"> | <img src="screenshots/store/es/06-spam-filter.jpg" width="180" alt="Filtro de spam"> | <img src="screenshots/store/es/07-privacy.jpg" width="180" alt="Privacidad y bloqueo"> | <img src="screenshots/store/es/08-tools.jpg" width="180" alt="Bóveda, notas y juegos"> |

Todas las capturas usan datos de demostración ficticios; las fotos de contactos son [retratos de Unsplash](screenshots/store/CREDITS.md).

## Funciones

<details open>
<summary><b>Llamadas y contactos</b></summary>

- Marcador predeterminado con búsqueda T9, favoritos, recientes y llamadas perdidas.
- Filtro de llamadas y spam en el dispositivo, números bloqueados y respuesta con mensaje.
- Elección de SIM, llamadas en conferencia, espera, tonos del teclado y audio por altavoz o Bluetooth.
- Contactos de tus cuentas de Android, con índice alfabético, etiquetas y favoritos.
- Importación y exportación vCard y JSON, detector de duplicados, papelera y códigos QR de contacto.

</details>

<details>
<summary><b>Herramientas opcionales</b></summary>

- **Notas:** texto enriquecido, listas, etiquetas, imágenes, búsqueda global, recordatorios repetidos, grabaciones de voz y widget en la pantalla de inicio.
- **Bóveda de contraseñas:** cifrada con Tink y el Android Keystore, se desbloquea con PIN o biometría, con generador, códigos de dos pasos (TOTP), aviso de contraseñas repetidas y autocompletado del sistema.
- **Gastos:** movimientos, presupuestos, vistas mensual y anual, filtros y exportación a CSV.
- **QR:** escáner y generador, con códigos Wi-Fi y lectura desde la galería.
- **Voz:** dictado y lectura en voz alta con las voces de tu Android.
- **Calendario:** festivos (opcional, a pedido), cumpleaños de contactos y eventos de los calendarios de tu dispositivo.
- **Además:** Pomodoro, seguimiento del ciclo, estudio de dibujo y 10 minijuegos (Fun Bird, Serpiente, Buscaminas, 2048, Rompecabezas, Tres en Línea, Ahorcadito, Romper Bloques, Sudoku y Cartas de Memoria).

</details>

<details>
<summary><b>Personalización y accesibilidad</b></summary>

- Estilos Moderno, Minimalista y Retro, en claro y oscuro.
- Colores de acento, más de 25 fuentes, tamaño de texto, animaciones y patrones de vibración.
- Efectos de cristal adaptativos según el rendimiento de tu teléfono.
- Etiquetas y navegación pensadas para TalkBack y otros servicios de accesibilidad.
- Disponible en español, inglés, alemán, francés y portugués.

</details>

<details>
<summary><b>Tus datos</b></summary>

- Copia de seguridad completa y cifrada que exportas y guardas tú, y bloqueo de la app.
- Widgets en la pantalla de inicio para favoritos, llamadas recientes, notas y gastos.
- Accesos directos a favoritos, recientes y el marcador.

</details>

## Descarga

| | Google Play | GitHub Releases | F-Droid |
|---|---|---|---|
| Paquete | `com.bookverse.contacts` | `com.bookverse.contacts.community` | `com.bookverse.contacts.community` |
| Librerías de Google | ML Kit (QR) e In-App Review | Ninguna | Ninguna |
| Escáner QR | ML Kit | ZXing | ZXing |
| Actualizaciones | Google Play | [Obtainium](https://github.com/ImranR98/Obtainium) o manual | Cliente de F-Droid |
| Estado | Disponible | Disponible | Previsto para inicios de 2027 |

Las versiones de Google Play y community se instalan una al lado de la otra y no comparten datos.
Usa la copia de seguridad de la app para pasar tus datos de una a otra.

### Si Android bloquea Fun Phone como app de teléfono

En Android 15 y versiones posteriores, incluido GrapheneOS, Android puede negar el rol de app de
teléfono a las apps instaladas fuera de una tienda. Para permitirlo:

1. Intenta una vez poner Fun Phone como app de teléfono. La opción del paso 3 solo aparece después de
   que Android muestre "A la app se le negó el acceso".
2. Abre Ajustes de Android → Apps → Fun Phone.
3. Abre el menú ⋮ de arriba a la derecha, elige **Permitir configuración restringida** (o **Permitir
   ajustes restringidos**) y confirma con tu bloqueo de pantalla.
4. Vuelve a Fun Phone y elígela otra vez como app de teléfono.

### Verifica el APK community

El APK community de GitHub Releases está firmado con este certificado (SHA-256):

```
caf15843b5efc692ff6dec15e989d2fb32946dfc089453dfc6d31edf242b7151
```

Puedes comprobarlo con [AppVerifier](https://github.com/soupslurpr/AppVerifier) o con `apksigner verify --print-certs`.
El build es reproducible: compilar el tag de la versión da el mismo APK, byte a byte, una vez
aplicada la firma. Consulta [RELEASING.md](RELEASING.md).

## Privacidad

Fun Phone no tiene anuncios, analítica, telemetría, cuenta ni nube del desarrollador. Solo hace dos
conexiones de red, y únicamente cuando tú las pides:

1. **Festivos** desde [Nager.Date](https://date.nager.at), para el país y el año que elijas, después de que lo apruebes.
2. **Vistas previas** de un sitio web o un perfil social que abras.

Más detalles en [PRIVACY.md](PRIVACY.md), [PRIVACY_DATA_FLOW.md](PRIVACY_DATA_FLOW.md) y [TELEMETRY.md](TELEMETRY.md).

## Compilar desde el código

Necesitas JDK 25 y el Android SDK (API 37).

```bash
git clone https://github.com/Moncada25/fun-phone.git
cd fun-phone
./gradlew assembleCommunityDebug
```

El proyecto está dividido en módulos de Gradle:

| Módulo | Contenido |
|---|---|
| `:app` | La aplicación: navegación, `AppContainer` (inyección de dependencias manual), pantallas de llamada, servicios de Telecom, autocompletado y el manifest. |
| `:core:*` | `common`, `database` (Room), `datastore`, `designsystem` (tema y componentes genéricos), `security` (Tink, PIN y bloqueo de la app) y `ui` (strings y componentes compartidos). |
| `:feature:*` | `contacts`, `dialer`, `notes`, `vault`, `expenses`, `qr`, `tools`, `games`, `settings` y `widgets`, cada uno con sus pantallas, ViewModels y strings traducidos. |
| `:baselineprofile` | Generador del Baseline Profile y macrobenchmarks. |

La configuración compartida de Gradle está en los convention plugins de `build-logic/`. La
arquitectura, las tareas de Gradle, los controles de calidad y el CI están en
[docs/DEVELOPMENT.md](docs/DEVELOPMENT.md). La firma de versiones release está en [SETUP.md](SETUP.md).

## Contribuir

Los reportes de bugs, las ideas, las traducciones y los pull requests son bienvenidos.

- Lee [CONTRIBUTING.md](CONTRIBUTING.md), incluida su política sobre contribuciones hechas con IA.
- Reporta bugs y pide funciones con las [plantillas de issues](https://github.com/Moncada25/fun-phone/issues/new/choose).
- Haz preguntas y comparte ideas en [Discussions](https://github.com/Moncada25/fun-phone/discussions).
- Sigue el [Código de conducta](CODE_OF_CONDUCT.md).

## Seguridad

Reporta las vulnerabilidades de forma privada, como se explica en [SECURITY.md](SECURITY.md). No
abras un issue público para eso.

## Licencia y marca

Fun Phone es software libre bajo la [GNU General Public License v3.0 o posterior](LICENSE)
(`GPL-3.0-or-later`). Copyright © 2026 Bookverse.

La licencia no da derechos sobre el nombre "Fun Phone", su logotipo ni su ícono. Las versiones
modificadas deben usar otro nombre, otro ícono y otro `applicationId`. Las redistribuciones sin
modificar, como F-Droid u Obtainium, pueden mantener el nombre original. Consulta
[TRADEMARK.md](TRADEMARK.md).

## Agradecimientos

Fun Phone lo desarrolla Santiago Moncada (Bookverse) sobre un gran trabajo open source, que incluye
Jetpack Compose, Room, DataStore, CameraX, ZXing, Tink, Coil y
[Contacts, Reborn](https://github.com/vestrel00/contacts-android).
