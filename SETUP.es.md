# Prepara tu entorno

[English](SETUP.md) · **Español**

De un equipo limpio a Fun Phone funcionando en un dispositivo. Para los comandos de cada día, los tests y CI,
continúa con [docs/DEVELOPMENT.es.md](docs/DEVELOPMENT.es.md).

## Requisitos

| Herramienta | Versión |
|---|---|
| JDK | 25 |
| Android SDK | API 37 |
| Android Studio (opcional) | Una versión estable reciente, compatible con el Android Gradle Plugin de [`gradle/libs.versions.toml`](gradle/libs.versions.toml) |
| Dispositivo o emulador | Android 10 (API 29) o superior |
| Gradle | El wrapper del repositorio (`./gradlew`) |

Si no usas Android Studio, indica a Gradle dónde está el SDK con la variable de entorno `ANDROID_HOME`.

## Compila e instala

```bash
git clone https://github.com/Moncada25/fun-phone.git
cd fun-phone
./gradlew installCommunityDebug
```

Para contribuir, clona tu fork. Para compilar el APK sin instalarlo, usa
`./gradlew assembleCommunityDebug`.

## Elige un build

| Flavor | Paquete | Qué añade |
|---|---|---|
| `community` | `com.bookverse.contacts.community` | Nada: sin librerías de Google. Úsalo para contribuir |
| `play` | `com.bookverse.contacts` | ML Kit para el lector QR y Google Play In-App Review |

Los builds debug añaden `.debug` al paquete, así que se instalan junto a la app publicada y nunca tocan sus
datos. Ningún flavor usa Firebase ni necesita un archivo `google-services.json`.

## Conviértela en la app de teléfono

Para probar llamadas, abre Fun Phone y toca **Usar Fun Phone para llamadas**. También puedes elegirla en los
ajustes de Android, en la app de teléfono predeterminada.

Un emulador puede recibir una llamada simulada:

```bash
./scripts/smoke-emulator-incoming-call.sh emulator-5554
```

El audio real, el Bluetooth, la doble SIM y la pantalla bloqueada necesitan un teléfono físico.
[TELECOM_REGRESSION_MATRIX.md](TELECOM_REGRESSION_MATRIX.md) enumera qué comprobar.

## Firma de release

No la necesitas para contribuir: los builds debug se firman solos.

Los mantenedores firman los builds release con claves guardadas fuera del repositorio. Copia el archivo de
ejemplo y complétalo con rutas absolutas:

```bash
cp gradle.properties.example gradle.properties.private
```

| Distribución | Propiedades |
|---|---|
| `play` | `RELEASE_STORE_FILE`, `RELEASE_KEY_ALIAS`, `RELEASE_STORE_PASSWORD`, `RELEASE_KEY_PASSWORD` |
| `community` | Los mismos nombres, con el prefijo `COMMUNITY_RELEASE_` |

- Git ignora ese archivo. Nunca subas claves ni contraseñas, ni las añadas a `gradle.properties`.
- También sirven las variables de entorno con los mismos nombres, que tienen prioridad.
- Sin las propiedades de community, `assembleCommunityRelease` genera un APK sin firmar, que es lo que necesita
  F-Droid.
- Guarda una copia cifrada de cada clave: todas las actualizaciones deben firmarse con la misma.

[RELEASING.md](RELEASING.md) (en inglés) cubre todo el proceso de publicación.

## Claude Code en la nube

Las sesiones en la nube corren en Ubuntu 24.04 sin el Android SDK. `scripts/cloud-setup.sh` instala el JDK 25 y el
SDK, con checksums fijos. En los ajustes del entorno en claude.ai/code:

1. **Setup script:** pega el contenido de `scripts/cloud-setup.sh`.
2. **Network access:** elige `Limited`, activa "Allow package managers" y permite estos dominios:

   ```text
   dl.google.com
   jitpack.io
   ```

3. **Environment variables:**

   ```text
   JAVA_HOME=/opt/jdk-25
   ANDROID_HOME=/opt/android-sdk
   ```

No hay emulador, así que los tests instrumentados y la comprobación de llamadas siguen siendo locales. Nunca subas
claves de firma a ese entorno. Cuando cambie el JDK o el SDK, actualiza la versión y el checksum en el script y
vuelve a pegarlo.

## Solución de problemas

**"SDK location not found".** Abre el proyecto una vez en Android Studio, o define `ANDROID_HOME`.

**Gradle indica que la versión de Java no es compatible.** Comprueba que `java -version` muestre 25. En Android
Studio, elige ese JDK en los ajustes de Gradle.

**"Release signing not configured".** Ejecutaste una tarea de release. Usa un build debug o configura la
[firma de release](#firma-de-release).

**Room indica que el schema no coincide.** Sube la versión en `AppDatabase`, compila de nuevo para exportar el
schema e incluye el archivo nuevo de `core/database/schemas/`.

**El build se queda sin memoria.** Cierra otros builds de Gradle. El proyecto pide hasta 3 GB para Gradle y 3 GB
para Kotlin.

**Otro problema.** Consulta [SUPPORT.es.md](SUPPORT.es.md).
