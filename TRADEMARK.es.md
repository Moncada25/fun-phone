# Política de marca

[English](TRADEMARK.md) · **Español**

## Resumen

- El código de este repositorio se licencia bajo la **GPL-3.0-or-later** (ver [LICENSE](LICENSE)).
  Cualquiera puede usarlo, modificarlo, redistribuirlo e incluso venderlo, siempre que cumpla la GPL.
- La GPL es una licencia de derechos de autor y **no concede derechos sobre el nombre ni el
  logotipo** del proyecto. La propia GPL v3 permite reservarlos (sección 7(e)).
- "**Fun Phone**", su logotipo e ícono y el nombre de desarrollador "**Bookverse**" identifican el
  proyecto oficial. Se usan públicamente desde abril de 2025 en Google Play. Esta política no afirma
  que exista un registro formal de marca; Bookverse se reserva los derechos que le reconozca la ley.

## Signos y archivos cubiertos

- El nombre "Fun Phone" y nombres que puedan confundirse con él (por ejemplo "FunPhone",
  "Fun Phone Pro" o "Fun Phone+").
- El logotipo y el ícono de la app, en cualquier tamaño, color o formato.
- Los archivos de marca de este repositorio:
  - `app/src/main/ic_launcher-playstore.png`
  - `app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml`
  - `core/ui/src/main/res/drawable-nodpi/ic_launcher_foreground.png` y `app/src/main/res/drawable-nodpi/ic_launcher_foreground_adaptive.png`
  - `fastlane/metadata/android/*/images/icon.png` y `featureGraphic.jpg`
- El material de ficha de tienda, que muestra la marca oficial: `screenshots/`,
  `fastlane/metadata/android/*/images/phoneScreenshots/`, los textos de `fastlane/metadata/` y
  `play-listing/`.

## Uso permitido sin pedir autorización

- Redistribuir **sin modificar** las versiones oficiales o builds compilados desde el código oficial
  sin cambios (por ejemplo F-Droid, IzzyOnDroid, Obtainium o mirrors), con el nombre y el ícono
  originales. Firmar con otra clave o aplicar los ajustes mínimos que exija la tienda para publicar,
  sin cambiar funciones, no cuenta como modificación.
- Mencionar "Fun Phone" para referirse al proyecto en artículos, reseñas, tutoriales o comparativas.
- Decir que un fork está "basado en Fun Phone" o es un "fork de Fun Phone", siempre que el fork
  tenga otro nombre y otro ícono.
- Enlazar al repositorio y a la ficha oficial de Google Play.

## Uso NO permitido sin autorización escrita de Bookverse

- Distribuir una versión modificada con el nombre "Fun Phone", un nombre confundible, o con el
  logotipo o el ícono oficiales.
- Crear fichas de tienda, cuentas de desarrollador, dominios o cuentas de redes sociales con
  "Fun Phone" o el ícono para distribuir o promocionar versiones no oficiales.
- Sugerir que una versión, producto o servicio es oficial o está respaldado por Bookverse.
- Publicar apps con identificadores de paquete bajo `com.bookverse` (incluidos
  `com.bookverse.contacts` y `com.bookverse.contacts.community`).

## Si distribuyes un fork

Debes:

1. Cambiar el nombre visible de la app: `app_name` en `core/ui/src/main/res/values/strings.xml` y las
   demás menciones de "Fun Phone" en `core/ui/src/main/res/values*/strings.xml` y
   `feature/*/src/main/res/values*/strings.xml`.
2. Reemplazar el logotipo y los íconos listados arriba.
3. Cambiar el `applicationId` en `app/build.gradle.kts` (sabores `community` y `play`) por uno que
   no empiece por `com.bookverse`.
4. Reemplazar los textos y capturas de ficha de `fastlane/`, `play-listing/` y `screenshots/`.
5. Indicar de forma visible que tu versión es un fork independiente, no afiliado a Bookverse.
6. Cumplir la GPL-3.0-or-later: publicar el código fuente correspondiente y conservar los avisos de
   copyright y de licencia.

Puedes conservar una atribución como "Basado en Fun Phone, © Bookverse, GPL-3.0-or-later" en la
pantalla "Acerca de" y en tu README.

## Licencia de los assets gráficos

Todos los archivos de este repositorio, incluidos íconos, avatares, ilustraciones de juegos y
material de ficha, se distribuyen bajo la GPL-3.0-or-later, salvo que un archivo indique otra cosa.

Esa licencia de derechos de autor no permite usar el nombre "Fun Phone" ni el logotipo e ícono para
identificar otra app o servicio: ese uso lo regula esta política de marca. En la práctica, un fork
puede reutilizar los avatares y las ilustraciones de juegos, pero debe reemplazar los archivos de
marca y el material de ficha.

## Contacto

Para solicitudes de uso de la marca, escribe a **santiago.moncada.dev@gmail.com**.
