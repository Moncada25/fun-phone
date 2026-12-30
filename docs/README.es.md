# Documentación

[English](README.md) · **Español**

Encuentra el documento adecuado para lo que necesitas.

## Usar Fun Phone

| Documento | Qué responde |
|---|---|
| [Guía de uso](USER_GUIDE.es.md) | ¿Qué hace cada función y dónde está? |
| [Cómo obtener ayuda](../SUPPORT.es.md) | ¿Dónde pregunto o reporto algo? |
| [Política de privacidad](../PRIVACY.es.md) | ¿Qué ocurre con mis datos? |
| [Changelog](../CHANGELOG.md) (en inglés) | ¿Qué cambió en cada versión? |
| [Sitio web](https://moncada25.github.io/fun-phone-web/es/) | ¿Cómo se ve? |

## Contribuir

| Documento | Qué responde |
|---|---|
| [Contribuir](../CONTRIBUTING.es.md) | ¿Cómo propongo un cambio? |
| [Entorno](../SETUP.es.md) | ¿Cómo compilo y ejecuto la app? |
| [Arquitectura](ARCHITECTURE.es.md) | ¿Cómo se organiza el código? |
| [Desarrollo](DEVELOPMENT.es.md) | ¿Qué comandos, tests y controles hay? |
| [Código de Conducta](../CODE_OF_CONDUCT.es.md) | ¿Cómo nos tratamos? |
| [Política de seguridad](../SECURITY.es.md) | ¿Cómo reporto una vulnerabilidad? |
| [Política de marca](../TRADEMARK.es.md) | ¿Puedo usar el nombre y el ícono? |

## Mantener el proyecto

Estos documentos de trabajo existen en un solo idioma.

| Documento | Contenido | Idioma |
|---|---|---|
| [Cheatsheet](../CHEATSHEET.md) | Comandos para dispositivos y diagnóstico | Inglés |
| [Publicación](../RELEASING.md) | Proceso de release en Google Play y GitHub | Inglés |
| [PRD](../PRD.md) | Requisitos de producto | Inglés |
| [Gates de calidad](../QUALITY_RELEASE_GATES.md) | Controles de interfaz, accesibilidad y rendimiento | Inglés |
| [Matriz Telecom](../TELECOM_REGRESSION_MATRIX.md) | Controles de llamadas, automáticos y en teléfonos reales | Inglés |
| [Especificación de releases](../FUN_PHONE_PROGRESSIVE_RELEASE_SPEC.md) | Orden y estado de las versiones | Inglés |
| [Flujos de datos](../PRIVACY_DATA_FLOW.md), [telemetría](../TELEMETRY.md) y [Data Safety](../PLAY_DATA_SAFETY.md) | Auditoría de privacidad y formulario de Google Play | Inglés |
| [Ficha de Play](../PLAY_STORE_LISTING.md) y [sus exportaciones](../play-listing/README.md) | Fuente de los textos de la tienda | 5 idiomas |
| [Sistema de diseño](../DESIGN.md) | Componentes, color, movimiento y accesibilidad | Español |
| [Convenciones](conventions/README.md) | Reglas que comprueba una herramienta, y su porqué | Español |
| [Planes](plans/) | Análisis y fases de los cambios grandes | Español |
| [AGENTS.md](../AGENTS.md) | Instrucciones para agentes de desarrollo | Español |

## Cómo la mantenemos al día

- Un documento con versión `.es.md` cambia en los dos idiomas en el mismo pull request, con las mismas secciones en
  el mismo orden.
- Cada dato tiene una sola fuente. Las versiones viven en `release.properties`, los permisos en el manifest de
  Android y las dependencias en `gradle/libs.versions.toml`. Los documentos enlazan a ellas.
- Las imágenes usan datos ficticios. Las animaciones y la portada del video salen del video promocional, y las
  capturas, de la ficha de la tienda.
