# Política de seguridad

[English](SECURITY.md) · **Español**

## Reporta una vulnerabilidad

**No abras un issue público para un problema de seguridad.** Escribe a
**santiago.moncada.dev@gmail.com** con:

- cuál es el problema y qué podría hacer alguien con él;
- los pasos para reproducirlo;
- la versión de Fun Phone, si viene de Google Play o de GitHub, y tu versión de Android y dispositivo;
- cómo contactarte y si quieres crédito, si lo deseas.

Usa datos ficticios. No envíes contactos, contraseñas ni respaldos reales.

## Qué esperar

| Paso | Cuándo |
|---|---|
| Confirmamos que recibimos el reporte | En 48 horas |
| Te contamos nuestra evaluación | En 7 días |
| Publicamos la corrección | En una versión nueva, en cuanto esté lista |
| Te damos crédito en el changelog y las notas de la versión | Con la versión, si lo quieres |

Danos tiempo para publicar la corrección antes de compartir los detalles.

## Versiones con soporte

| Versión | Con soporte |
|---|---|
| 3.x | Sí. Las correcciones salen en una versión nueva, así que comprueba primero que el problema esté en la [última versión](https://github.com/Moncada25/fun-phone/releases/latest) |
| Anteriores a 3.0 | No |

## Alcance

| Área | Prioridad |
|---|---|
| Bóveda de contraseñas, su cifrado y su autocompletado | Crítica |
| Acceso con PIN y biometría, bloqueo de la app y respaldos cifrados | Crítica |
| Almacenamiento de datos sensibles | Alta |
| Permisos de Android y componentes exportados | Alta |
| Conexiones de red | Alta |
| Servicios de llamadas y filtro de llamadas | Media |

Fuera de alcance:

- vulnerabilidades en dependencias de terceros, que deben reportarse a quienes las mantienen. Avísanos si la
  forma en que Fun Phone usa una de ellas la hace explotable;
- ataques que necesitan acceso físico a un teléfono desbloqueado;
- ingeniería social;
- denegación de servicio.

## Comprueba tu descarga

Instala Fun Phone solo desde
[Google Play](https://play.google.com/store/apps/details?id=com.bookverse.contacts) o
[GitHub Releases](https://github.com/Moncada25/fun-phone/releases). El [README](README.es.md#descarga)
explica cómo verificar la firma del APK community.
