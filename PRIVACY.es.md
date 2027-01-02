# Política de privacidad de Fun Phone

[English](PRIVACY.md) · **Español**

**Fecha de vigencia:** 2026-11-03\
**Última actualización:** 2026-12-31\
**Aplica a:** las versiones de Google Play y community de Fun Phone, desde la 3.18.0

## En resumen

- Fun Phone no tiene anuncios, cuenta, Firebase ni nube del desarrollador.
- El desarrollador no recopila, vende ni recibe tus contactos, llamadas ni contenido personal.
- El código propio de Fun Phone se conecta a internet para dos funciones opcionales, y solo cuando lo pides.
- Los códigos QR se leen en el teléfono. Las versiones de Google Play hasta la 3.23.0 usan para ello una librería de
  Google que envía métricas técnicas a Google. Las posteriores no la incluyen. La versión community no tiene librerías
  de Google.

## Qué se queda en tu teléfono

Los contactos, favoritos, historial de llamadas, ajustes, notas, contraseñas, gastos y el resto de tu contenido se
guardan y procesan en el dispositivo. Esto incluye:

- **Fondos de llamada y tonos.** Las fotos y sonidos que eliges se copian al almacenamiento privado de la app. No
  forman parte de las exportaciones de contactos.
- **Llamadas filtradas.** Cuando el filtro de spam bloquea o silencia una llamada, la app guarda su número, su hora y
  la regla que actuó, para poder explicarlo. Conserva como máximo 500 llamadas de los últimos 90 días, y no forman
  parte de ningún archivo de respaldo. Al borrar una llamada en el Historial se borra su motivo. Los números que permites
  siempre se guardan en los ajustes de la app hasta que los quites.
- **Contactos de la SIM.** Se leen para mostrarlos en la app. La SIM solo cambia cuando guardas, editas o borras un
  contacto en ella.
- **Bóveda y notas protegidas.** Se bloquean al salir de la app o apagar la pantalla. Sus borradores están cifrados y
  solo vuelven después de desbloquear.
- **Respaldos.** El respaldo completo es un archivo cifrado con tu frase e incluye tus contactos. Si activas la copia
  automática, Fun Phone guarda ese archivo en la carpeta que elijas, sin conectarse a internet. Para hacerlo sola,
  conserva tu frase en el teléfono, cifrada con una clave que protege Android Keystore, y la borra cuando apagas la
  opción. Las contraseñas se incluyen solo si lo pides. Si la carpeta es de una app que sincroniza archivos, esa app
  puede subir el archivo cifrado según su propia política.

El respaldo en la nube de Android está desactivado para la app. La transferencia entre dispositivos del propio Android,
que tú autorizas, sigue funcionando.

## Qué se conecta a internet

| Función | Cuándo | Qué se envía | Quién lo recibe |
|---|---|---|---|
| Festivos | Después de aceptar el aviso, al abrir o actualizar la herramienta | El país y el año que elijas | `date.nager.at` |
| Vista previa social y web | Al cargar un perfil, una búsqueda o un sitio | La dirección que pides. El sitio también puede usar cookies | El sitio que elijas, o Google en las búsquedas |

Como en cualquier conexión web, el servicio que responde recibe también tu dirección IP y datos técnicos de la
solicitud, y los trata según su propia política. Fun Phone nunca añade contactos, llamadas ni eventos del calendario.
Ambas conexiones usan HTTPS.

## Software de otros proveedores

- **Google ML Kit, solo en las versiones de Google Play hasta la 3.23.0.** Su lector QR procesa las imágenes en el
  teléfono. Según la [información de Google](https://developers.google.com/ml-kit/android-data-disclosure), ML Kit
  envía a Google datos del dispositivo y de la app, un identificador de la instalación y métricas de rendimiento y uso.
  Las versiones posteriores leen los códigos QR con ZXing, que no envía nada. Actualiza la app para quitar ML Kit.
- **Google Play In-App Review, solo en la versión de Google Play.** Google Play muestra la tarjeta de reseña. Fun Phone
  no sabe si dejaste una reseña ni qué dice.
- **Voz.** El dictado y la lectura en voz alta usan el proveedor de voz configurado en Android, que puede procesar audio
  o texto en internet.
- **Tus cuentas.** Una cuenta que añadas a Android, como la de Google, puede sincronizar contactos y calendarios según
  sus propios ajustes.
- **Enlaces y archivos compartidos.** Cuando abres un enlace o compartes un archivo, lo recibe la app que elijas.

Cada proveedor aplica su propia política.

## Permisos

Fun Phone solicita solo permisos relacionados con sus funciones: contactos, teléfono, registro de llamadas, cámara,
micrófono, calendario, notificaciones y alarmas. La [guía de uso](docs/USER_GUIDE.es.md#permisos) indica para qué sirve
cada uno. Puedes rechazarlos o revocarlos en cualquier momento.

## Tu control

Puedes borrar contenido en la app, borrar sus datos en los ajustes de Android o desinstalarla. El desarrollador no tiene
ninguna copia que borrar. Los archivos que exportaste siguen donde los guardaste.

## Preguntas

Abre un [issue](https://github.com/Moncada25/fun-phone/issues) o escribe a santiago.moncada.dev@gmail.com. Para problemas
de seguridad, sigue [SECURITY.es.md](SECURITY.es.md).

## Cómo comprobarlo

El código es público. [PRIVACY_DATA_FLOW.md](PRIVACY_DATA_FLOW.md) enumera cada flujo de datos y
[TELEMETRY.md](TELEMETRY.md) explica la política de telemetría, ambos en inglés. `scripts/verify-zero-collection.sh`
comprueba el código de red, los permisos y las dependencias de la versión de Google Play.
