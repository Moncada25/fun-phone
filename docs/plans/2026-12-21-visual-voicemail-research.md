# Investigación: buzón de voz visual en Fun Phone (fase 12)

Fecha: 2026-12-21. Alcance: decidir con datos si Fun Phone (marcador predeterminado, local-first,
flavors `community` y `play`, `MIN_SDK=29`, `TARGET_SDK=37` según `release.properties`) debe
implementar buzón de voz visual (VVM). Sin código de producto ni permisos nuevos en esta fase.

## 1. Lo que existe hoy en el repositorio

- **Llamar al buzón**: `PhoneActions.callVoicemail` (`app/.../utils/PhoneActions.kt`) usa
  `TelephonyManager.voiceMailNumber` y, si no hay número, `TelecomManager.placeCall` con el URI
  `voicemail:`. La pulsación larga de la tecla 1 del teclado (`NumberKeypad.kt`,
  `KEYPAD_VOICEMAIL = "1"`) lo invoca, y la marcación rápida reserva la posición 1
  (`SpeedDialSettingsDialog.kt`, `speed_dial_voicemail_reserved`).
- **Registro de llamadas**: `recentTypeForCallLogType` (`feature/dialer/.../AndroidCallLogSource.kt`)
  no mapea `CallLog.Calls.VOICEMAIL_TYPE`; esas filas caen en `RecentType.CALL_UNKNOWN`.
- **Manifest**: no declara `READ_VOICEMAIL`, `ADD_VOICEMAIL`, `WRITE_VOICEMAIL`, `SEND_SMS` ni un
  `VisualVoicemailService`. Sí declara `INTERNET`, `READ_CALL_LOG` y `WRITE_CALL_LOG`.
- **Plan**: `docs/plans/2026-12-20-world-class-dialer.md` ya dejaba el VVM como investigación
  (fase 12) por dependencia del operador, permisos y falta de SIM para validar.

## 2. Plataforma Android

### 2.1 Quién hace de cliente VVM

- `VisualVoicemailService` (API 26) lo implementan los marcadores que quieren manejar VVM OMTP o
  similar. Telephony lo enlaza cuando se conecta el servicio celular, llega un SMS de VVM o se
  retira la SIM, y la documentación dice que solo enlaza al marcador predeterminado
  (https://developer.android.com/reference/android/telephony/VisualVoicemailService). El servicio
  se protege con `BIND_VISUAL_VOICEMAIL_SERVICE` (`signature|privileged`, solo el sistema enlaza)
  (https://developer.android.com/reference/android/Manifest.permission#BIND_VISUAL_VOICEMAIL_SERVICE).
- El `CarrierMessagingService` va antes en la cadena de filtrado de SMS y puede interceptar el SMS
  de VVM antes de que llegue al servicio (misma página).
- En el código de Telephony (`RemoteVvmTaskManager.getRemotePackage`,
  https://android.googlesource.com/platform/packages/services/Telephony/+/refs/heads/main/src/com/android/phone/vvm/RemoteVvmTaskManager.java)
  el orden de elección es: marcador predeterminado, paquetes VVM del operador
  (`carrier_vvm_package_name_string[_array]`) y por último el cliente VVM del sistema
  (`system_visual_voicemail_client`). Consecuencia práctica:
  - Si Fun Phone **no** declara el servicio, el cliente VVM sigue siendo la app del operador o el
    marcador del sistema (Google Teléfono / AOSP Dialer), que escribe los mensajes en
    `VoicemailContract`.
  - Si Fun Phone **sí** lo declara, pasa a ser el cliente y el del sistema deja de enlazarse: Fun
    Phone tendría que implementar entero el protocolo (activación SMS, IMAP, sincronización, PIN,
    cuota). No hay camino intermedio de "solo mostrar".
- El AOSP Dialer implementa ese servicio (`com.android.voicemail.impl.OmtpService` en
  https://android.googlesource.com/platform/packages/apps/Dialer/+/refs/heads/main/java/com/android/voicemail/impl/AndroidManifest.xml).
  Su tabla pública de operadores (`vvm_config.xml`) solo contiene la entrada `TEST`; la lista real
  de Google Teléfono no es pública.

### 2.2 APIs de TelephonyManager

Fuente: https://developer.android.com/reference/android/telephony/TelephonyManager

- `setVisualVoicemailSmsFilterSettings`: registra el filtro de SMS que dispara
  `onSmsReceived`. El llamador debe ser el marcador predeterminado, el del sistema o la app VVM del
  operador.
- `sendVisualVoicemailSms`: envía los SMS de activación/desactivación/estado; el llamador debe ser
  el marcador predeterminado y requiere `SEND_SMS`.
- `getVisualVoicemailPackageName`: devuelve el paquete responsable del VVM para la suscripción
  (requiere `READ_PHONE_STATE`, que Fun Phone ya tiene). Útil como diagnóstico sin implementar nada.
- `getVoiceMailNumber`: ya se usa hoy para la llamada al buzón.

### 2.3 VoicemailContract y permisos

Fuentes: https://developer.android.com/reference/android/provider/VoicemailContract y
https://developer.android.com/reference/android/Manifest.permission

- Dos tablas: `Voicemails` (los mensajes, con audio vía `HAS_CONTENT` y `ACTION_FETCH_VOICEMAIL`)
  y `Status` (estado del "voicemail source": configuración, conectividad, cuota).
- Una "voicemail source" sincroniza con un servidor remoto e inserta con `source_package`. El
  mínimo para acceder al proveedor es `ADD_VOICEMAIL` o privilegios de operador.
- `ADD_VOICEMAIL`: `dangerous`. `READ_VOICEMAIL` y `WRITE_VOICEMAIL`: `signature|privileged|role`.
- El rol `android.app.role.DIALER` concede, vía el conjunto `phone`, `ADD_VOICEMAIL` y, **desde
  API 31**, `READ_VOICEMAIL` y `WRITE_VOICEMAIL`
  (https://android.googlesource.com/platform/packages/modules/Permission/+/refs/heads/main/PermissionController/res/xml/roles.xml).
  Con `MIN_SDK=29`, en Android 10 y 11 Fun Phone no podría leer mensajes de otras fuentes.
- Los mensajes también aparecen en `CallLog.Calls` con `VOICEMAIL_TYPE` y `VOICEMAIL_URI`.

### 2.4 Protocolo OMTP / CVVM

Fuente: https://source.android.com/docs/core/permissions/voicemail

- Android incluye un cliente OMTP desde 6.0. El operador debe dar un servidor VVM OMTP y definir
  por Carrier Config: número destino, puerto, `vvm_type_string` (`vvm_type_omtp` o
  `vvm_type_cvvm`), paquete VVM del operador, prefetch y si requiere datos celulares
  (https://developer.android.com/reference/android/telephony/CarrierConfigManager).
- Flujo: SMS `ACTIVATE` → SMS `STATUS` con credenciales → sincronización por **IMAP** (metadatos,
  transcripción y audio) → SMS de sincronización ante mensajes nuevos. AOSP indica soporte solo de
  OMTP 1.1 y que no usa cifrado para la autenticación IMAP.
- Si hay app VVM del operador instalada, puede desactivar el cliente AOSP.

### 2.5 Validación sin SIM / emulador

- El flujo real (SMS del operador + servidor IMAP) no se puede validar en emulador: no hay
  servidor VVM del operador. AOSP pide probar con una SIM con configuración válida.
- Sí se puede probar en emulador la lectura de `VoicemailContract`/`CallLog` insertando filas con
  una app de prueba que tenga `ADD_VOICEMAIL` (así lo hacen las pruebas CTS del proveedor).

## 3. Política de Google Play

- La política de SMS y registro de llamadas restringe el grupo SMS (`SEND_SMS`, `RECEIVE_SMS`…) y
  el de registro (`READ_CALL_LOG`, `WRITE_CALL_LOG`, `PROCESS_OUTGOING_CALLS`). El manejador
  predeterminado de Teléfono puede usar `SEND_SMS`, `READ_CALL_LOG`, `WRITE_CALL_LOG` y
  `PROCESS_OUTGOING_CALLS`, debe ser predeterminado antes de pedirlos y dejar de usarlos al perder
  el rol; exige el formulario de declaración de permisos y reenviarlo si cambia el uso
  (https://support.google.com/googleplay/android-developer/answer/10208820).
- Los permisos de buzón (`READ/ADD/WRITE_VOICEMAIL`) **no aparecen** en esa política. Pero un
  cliente VVM propio necesita `SEND_SMS` (restringido): obliga a actualizar la declaración del
  Play Console.
- Data safety define "recopilar" como transmitir datos fuera del dispositivo; lo procesado solo en
  el dispositivo no se declara (https://support.google.com/googleplay/android-developer/answer/10787469).
  La categoría "Archivos de audio › grabaciones de voz" sería la aplicable.

## 4. Soporte de operadores

- **Global**: la página de Google Teléfono lista como operadores con VVM a AT&T, Cellcom, Coriolis,
  Google Fi, O2, Orange y T-Mobile, y avisa que no todos los operadores o países lo ofrecen
  (https://support.google.com/phoneapp/answer/2811844). En los assets públicos de AOSP CarrierConfig
  solo T-Mobile US (`vvm_type_cvvm`, app `com.tmobile.vvm.application`) y Coriolis
  (`vvm_type_omtp`) definen claves VVM
  (https://android.googlesource.com/platform/packages/apps/CarrierConfig/+/refs/heads/main/assets/).
- **Colombia**:
  - Claro CO: existe `carrier_config_carrierid_1442_Claro-CO.xml` en AOSP, **sin claves VVM**. No se
    encontró documentación oficial de Claro sobre buzón visual; el buzón clásico se consulta por
    llamada.
  - Movistar (en integración con Tigo), Tigo y WOM: **no se encontró** información pública de VVM.
    Las configs AOSP de "Movistar" listadas no son de Colombia de forma comprobable.
  - Desconocido: las configs que el fabricante o Google Play Services inyectan por OTA no son
    públicas; un operador podría tener VVM sin figurar en AOSP.
- **Latinoamérica en general**: ningún operador latinoamericano aparece con VVM en las fuentes
  públicas revisadas. EE. UU. y parte de Europa (Orange, O2) concentran el soporte documentado.

## 5. Impacto en privacidad

- Un cliente VVM propio abriría una **ruta de red nueva, en segundo plano y no iniciada por el
  usuario**: conexión IMAP al servidor del operador (según AOSP, sin cifrado en la autenticación
  IMAP en OMTP 1.1) y SMS de control. Rompe el modelo "two user-initiated third-party network
  flows" de `PRIVACY_DATA_FLOW.md` y el principio de AGENTS.md §1.6.
- `PRIVACY_DATA_FLOW.md` necesitaría una fila `NETWORK-003` (destino: operador; datos: audio,
  número llamante, fecha, transcripción; credenciales IMAP guardadas en el dispositivo) y revisar
  la evidencia de inspección de red de §"Acceptance evidence".
- `PLAY_DATA_SAFETY.md`: el audio va del operador al dispositivo, no al desarrollador; previsiblemente
  seguiría sin "recopilación", pero habría que reclasificar el flujo, actualizar "encrypted in
  transit" (IMAP sin TLS sería un "No" parcial si el operador no usa SSL,
  `vvm_ssl_enabled_bool`) y reenviar la declaración de `SEND_SMS`.
- **Solo lectura** (mostrar lo que el sistema ya escribió en `VoicemailContract`) no añade red: la
  descarga la hace el cliente del sistema o del operador bajo su política. Sí añadiría
  `READ_VOICEMAIL` (por rol, API 31+) y audio personal que no debe ir a logs (AGENTS.md §1.7).

## 6. Alternativas

1. **Atajo "Llamar al buzón"** (ya existe): tecla 1 larga y marcación rápida. Coste cero.
2. **Mostrar el tipo buzón en el historial**: mapear `VOICEMAIL_TYPE` a un tipo propio en lugar de
   `CALL_UNKNOWN`. Solo usa `READ_CALL_LOG` (ya concedido); sin audio ni permisos nuevos.
3. **Lista de mensajes de solo lectura** desde `VoicemailContract`/`CallLog` cuando otro cliente
   (Google Teléfono o la app del operador) es el responsable: reproducción local del audio ya
   descargado, sin red. Requiere `READ_VOICEMAIL` (API 31+) y solo sirve si algún cliente VVM
   está activo, lo que en Colombia no está demostrado.
4. **Abrir la app VVM del operador** si `getVisualVoicemailPackageName()` devuelve un paquete
   distinto de Fun Phone: un botón que lanza esa app.
5. **Cliente VVM completo** (`VisualVoicemailService` + IMAP): máximo coste y conflicto de
   privacidad; descartado salvo evidencia de usuarios con operador compatible.

## 7. Lo que muestra el Moto g34 del mantenedor

Comprobado el 2026-12-21 con `adb shell dumpsys carrier_config` (solo lectura) en el Moto g34 5G
con Android 15 y la SIM del mantenedor: `vvm_type_string` y `vvm_destination_number_string` están
vacíos, `vvm_port_number_int` es 0 y `carrier_vvm_package_name_string` no nombra ningún paquete.
El operador de esa SIM no configura buzón visual en ese teléfono, así que ningún cliente (ni
Google Teléfono, ni el del operador, ni Fun Phone) recibiría mensajes OMTP. Es un dato de una SIM y
un teléfono; no prueba nada sobre los demás operadores.

## 8. Recomendación

**No seguir con el cliente VVM completo. Alternativa reducida: opciones 1 y 2 ahora; 3 y 4 solo si
la comprobación manual muestra un cliente VVM activo en la SIM del mantenedor.**

Razones:

- Ningún operador colombiano aparece con VVM en fuentes públicas, y la SIM del mantenedor no lo
  tiene configurado (§7); el valor esperado para los usuarios actuales es bajo o nulo.
- Ser cliente VVM desplaza al del sistema, exige implementar OMTP/IMAP completo, `SEND_SMS`
  (restringido en Play) y una ruta de red de fondo que contradice la promesa local-first.
- No se puede validar en emulador ni en CI: depende de una SIM y un operador compatibles en el
  dispositivo del mantenedor.
- El mapeo de `VOICEMAIL_TYPE` es local, con test JVM, y no cambia permisos ni Data safety.

## 9. Comprobación manual (mantenedor, con su SIM)

1. Con Google Teléfono como marcador predeterminado: Ajustes › Buzón de voz. Si aparece
   "Buzón de voz visual" (interruptor) o una pestaña Buzón con mensajes, el operador entrega VVM.
2. Dejar un mensaje de voz desde otro teléfono y ver si llega como entrada visual (no solo como
   notificación de "llamar al buzón").
3. Con Fun Phone como predeterminado, comprobar si en el historial aparecen filas desconocidas
   tras ese mensaje (serían `VOICEMAIL_TYPE`).
4. Con adb: `adb shell dumpsys carrier_config | grep -i vvm` para ver `vvm_type_string` y
   `carrier_vvm_package_name_string_array` de la SIM; vacío indica que el operador no configura
   VVM en ese dispositivo. Hecho en el Moto el 2026-12-21 (§7).
5. Anotar operador y resultado en el plan (fase 12) para cerrar la decisión.
