# Que cada persona sepa por qué suena o se filtra un número y pueda corregirlo en un toque

Estado: aprobado el 2026-12-31. Fases 1 a 3 implementadas; falta probarlas en un emulador y con
llamadas reales.
Base: Moncada25/fun-phone#169, ya en `main`, que añadió prefijos, horarios, voltear para silenciar y
"Recordarme". Hallazgos hechos por lectura del código; nada se ejecutó en un dispositivo.

Sin permisos nuevos, rutas de red ni dependencias. Room suma una tabla (fase 2). Nada de esto graba,
contesta ni transcribe llamadas: Android reserva ese audio para apps preinstaladas.

| Lo que se pidió | Fases |
|---|---|
| 1. Contexto del número al entrar la llamada | 1 |
| 2. Por qué se filtró y "Permitir siempre" | 2 y 3 |
| 3. Pausar el filtro un rato | 4 |
| 4. Opciones después de hablar con un desconocido | 6 |
| 5. Niveles sencillos | 5 |

## Hallazgos

- `IncomingCallScreen` muestra de un desconocido solo el número. `FunPhoneInCallService` ya busca al
  contacto en paralelo con un límite de 300 ms, así que el contexto puede seguir el mismo camino.
- La verificación del operador solo se usa para bloquear, en `FunPhoneCallScreeningService`; la pantalla
  de la llamada no la recibe. Existe desde Android 11.
- El registro de llamadas de Android dice que una app filtró la llamada (`BLOCK_REASON`), no qué regla
  suya actuó. Una llamada silenciada queda como perdida o recibida, sin ninguna marca.
- El filtro responde a Android y después Android puede destruir el servicio: `onDestroy` cancela
  `serviceScope`. Guardar el motivo en ese scope lo perdería a veces.
- Fuera del horario el filtro deja pasar todo, pero `FunPhoneInCallService` consulta aparte la lista de
  números bloqueados y los rechaza igual. La pausa hereda ese comportamiento.
- Un contacto con verificación fallida se bloquea hoy si esa regla está activa: ser contacto no lo salva.
- Android solo entrega las llamadas a `FunPhoneInCallService` si Fun Phone es la app de teléfono. Con
  solo el rol de filtrado funcionan las fases 2 a 5, pero no el contexto (1) ni el aviso posterior (6).

## Decisions

### Contexto del número
- **Solo para números que no son contactos**, en la pantalla de la llamada y en su notificación. De un
  contacto ya se sabe quién es.
- **Una política pura elige como máximo dos datos**, en este orden: verificación fallida, lo llamaste
  (fecha), llamó N veces en 7 días, no hay llamadas anteriores, verificado por el operador.
- **Dice "Sin llamadas anteriores en el historial", no "Primera vez que llama"**: el registro puede estar
  borrado o recortado por el teléfono y la app no debe afirmar lo que no sabe.
- **Nunca retrasa el timbre**: la consulta corre aparte y el dato aparece cuando llega. Sin permiso de
  registro, con error o con número oculto, la pantalla queda como hoy.

### Motivo y "Permitir siempre"
- **Tabla Room `screened_calls`** con número, hora de la llamada y motivo como texto estable. Descartado
  DataStore, que reescribe el archivo entero en cada llamada, y `RecentOperation`, que duplicaría la
  entrada que ya pone Android en el Historial.
- **Primero se responde a Android y después se guarda**, en un scope que sobrevive al servicio. Si falla
  el guardado, la llamada se filtra igual y el Historial dice "Llamada bloqueada", como hoy.
- **El motivo se une a la entrada del Historial por número y hora de creación**, con tolerancia de un
  minuto y sin repetir un motivo en dos llamadas; las ocultas se unen por hora. Si no hay motivo propio
  se usa `BLOCK_REASON`; si tampoco, el texto actual.
- **Se conservan 90 días y como máximo 500 filas.** Borrar una entrada del Historial borra su motivo. La
  tabla no entra en la copia completa ni en los diagnósticos.
- **"Permitir siempre" es una lista propia en DataStore**, junto a las demás reglas, con un máximo de 200
  números y su pantalla para quitar cada uno. Descartado crear un contacto, que llenaría la agenda.
- **Un número permitido gana a todas las reglas salvo la lista de bloqueados**; en ese caso la acción es
  "Desbloquear", que ya existe. Bloquear un número permitido lo saca de la lista de permitidos.
- **Si se filtró por verificación fallida, antes de permitirlo se avisa** de que alguien pudo suplantar
  ese número. Un número oculto no ofrece "Permitir siempre".

### Pausa
- **1 o 4 horas, con "Reanudar" visible.** Se guarda la hora de fin y se compara al entrar cada llamada:
  no hace falta alarma ni trabajo en segundo plano, y sobrevive a un reinicio.
- **Una pausa que termina a más de 4 horas se ignora**: cubre un cambio del reloj del teléfono, que si no
  dejaría el filtro apagado sin aviso.
- **Los números bloqueados siguen bloqueados** durante la pausa, y la hoja lo dice.
- Ajustes muestra "En pausa hasta las 17:30". Quedan fuera un widget o un botón de Ajustes rápidos.

### Niveles
- **El nivel se calcula de las reglas activas, no se guarda**: así nunca contradice a las reglas.
  Cualquier otra combinación es "Personalizado", y nadie que ya use el filtro ve cambiar sus reglas.

| Regla | Suave | Equilibrado | Estricto |
|---|---|---|---|
| Bloqueados en cualquier formato | Bloquea | Bloquea | Bloquea |
| Verificación fallida | Bloquea | Bloquea | Bloquea |
| Parecidos al tuyo | — | Bloquea | Bloquea |
| No están en contactos | — | Suenan en silencio | Bloquea |
| Ocultos | — | — | Bloquea |
| Excepciones: llamados hace poco y repetidos | — | Sí | Sí |

- **Ocultos solo en Estricto**: hospitales y oficinas suelen llamar así.
- **Prefijos, horario, permitidos y pausa no cambian con el nivel**: son datos de cada persona.
- **Pasar de Personalizado a un nivel pide confirmación**, porque reemplaza la combinación actual. Las
  reglas quedan debajo, en "Opciones avanzadas".

### Después de hablar con un desconocido
- **Una notificación silenciosa, no una pantalla encima**: quien cuelga suele guardar el teléfono.
  Al tocarla abre una hoja con Guardar contacto, Bloquear, Bloquear parecidos y Escribir nota.
- **Solo llamadas entrantes contestadas**, de un número visible que no es contacto, emergencia ni
  conferencia. Si no se pudo comprobar que no es un contacto, no se avisa.
- **Encendida por defecto, con un interruptor en Ajustes y "No volver a mostrar" en la hoja.** Se retira
  sola tras una hora. Descartado apagada por defecto: nadie la encontraría.
- **Todas las acciones abren la app**, así que respetan el bloqueo de la app. Ninguna bloquea ni guarda
  desde la pantalla bloqueada.
- **"Bloquear parecidos" abre la hoja de prefijos con uno propuesto**, el número sin sus últimas cuatro
  cifras, editable y sin guardar hasta confirmar. No afecta a los contactos.
- **La nota usa el borrador de texto compartido** de #169, con el número y la fecha: no se guarda sola.

## Phases

Dos pull requests: el primero con las fases 1 a 3 y el segundo con la 4, la 5 y la 6. Un commit por fase.

### Phase 1: al sonar un desconocido se ve si ya hubo llamadas con ese número
- [x] Contracts: `CallerFact` y `CallerContextPolicy` (puros), `CallerHistorySource`,
      `UiCall.callerFacts`; textos y plurales en cinco idiomas
- [x] Files: `:core:ui` `domain/call/` e `IncomingCallLayout`; `:feature:calls` `FunPhoneInCallService`,
      `CallRepository`, `IncomingCallScreen` e `IncomingCallService`
- [x] Tests: orden y máximo de datos, límites de 7 días, sin permiso, número oculto y dirección de
      internet; el de Compose con texto al 200 % compila, pero no se ha ejecutado
- [ ] Validation: `./scripts/check.sh --full` y `verify-telecom-contract.sh` pasan. Faltan
      `IncomingCallerFactsTest` y `smoke-emulator-incoming-call.sh`, que necesitan un emulador, y TEL-M14

Notas de la fase 1:

- Si el registro no se puede leer, no se afirma nada; la verificación del operador se muestra igual.
- Una llamada recibida hace más de 7 días no da ningún dato: ni "reciente" ni "sin llamadas anteriores".
- `check.sh` sin `--full` compara commits, así que omite Gradle si los cambios no tienen commit.

### Phase 2: el teléfono recuerda por qué filtró cada llamada
- [x] Contracts: entidad `ScreenedCall`, `ScreenedCallDao`, `AppDatabase` +1 con `AutoMigration` y schema
      exportado; `ScreenedCallsRepository` y `ScreenedCallRecorder` en `AppContainer`
- [x] Files: `:core:database`; `CallScreeningVerdict.storedReason`; `:feature:calls`
      `FunPhoneCallScreeningService` y el rechazo de bloqueados en `FunPhoneInCallService`
- [x] Tests: retención, motivo desconocido, guardado que falla y una sola fila cuando actúan los dos
      servicios; la migración y el DAO tienen test instrumentado, que compila pero no se ha ejecutado
- [ ] Validation: `./scripts/check.sh --full` pasa. Falta `:core:database:connectedDebugAndroidTest`, que
      necesita un emulador
- [x] Docs: `PRIVACY_DATA_FLOW.md`, `PRIVACY.md` y `PRIVACY.es.md`

Notas de la fase 2:

- Si una llamada se silencia y además está bloqueada, queda el motivo del bloqueo, sin importar cuál se
  guarde primero.
- La limpieza de 90 días corre también al iniciar la app: si el filtro deja de actuar, los datos viejos
  se borran igual.
- `verify-quality-contract.sh` congela la versión de Room: pasa de 33 a 34 y exige el test y el esquema nuevos.
- Falta medir con una llamada real que la hora guardada coincida con la del Historial, antes de la fase 3.

### Phase 3: el Historial explica el filtrado y permite siempre un número
- [x] Contracts: `ScreeningReasonMatcher`, `AllowedNumbersPolicy`, `CallScreeningSettings.allowedNumbers`,
      `CallLogEntry.systemReason` con `BLOCK_REASON`, `RecentOperation.screening` como dato `@Ignore`
- [x] Files: `CallScreeningPolicy`, `CallPreferences`; `:feature:dialer` `AndroidCallLogSource`,
      `CallHistoryViewModel`, `HistoryScreen`, `HistoryDetailActions`; `:core:ui` `HistoryItem`;
      `:feature:contacts` `BlockedNumbersStore`; `:feature:settings` hoja de números permitidos
- [x] Tests: unión por número y hora, dos llamadas seguidas, ocultas, prioridad de permitido frente a cada
      regla, bloquear uno permitido, borrar una entrada borra su motivo; los de Compose compilan, pero no
      se han ejecutado
- [ ] Validation: `./scripts/check.sh --full` y `assembleCommunityDebug` pasan. Faltan los tests de Compose,
      que necesitan un emulador, y TEL-M15

Notas de la fase 3:

- El mantenedor pidió seguir sin medir antes la hora con una llamada real. Si no coincide en menos de un
  minuto, el Historial se ve como antes, sin motivo: nunca muestra uno equivocado de otro número.
- "Permitir siempre" solo sale si la regla fue de Fun Phone. Si filtró Android u otra app, permitirlo aquí
  no cambiaría nada.

### Phase 4: pausar el filtro mientras se espera una llamada
- [ ] Contracts: `ScreeningPausePolicy`, `CallScreeningSettings.pausedUntil`
- [ ] Files: `CallPreferences`, `FunPhoneCallScreeningService`; `CallSettingsSheets`, `SettingsSections` y
      `CallSettingsViewModel`
- [ ] Tests: antes, durante y al vencer; reloj atrasado y adelantado; pausa junto con horario
- [ ] Validation: `./scripts/check.sh`, Compose de la hoja; TEL-A22 y TEL-M16

### Phase 5: elegir Suave, Equilibrado o Estricto
- [ ] Contracts: `CallScreeningLevel` y `CallScreeningLevelPolicy`; escritura de todas las reglas en una
      sola edición de `CallPreferences`
- [ ] Files: `:core:ui` `domain/call/`; `:feature:settings` hoja del filtro con "Opciones avanzadas"
- [ ] Tests: ida y vuelta de cada nivel, Personalizado, y que prefijos, horario, permitidos y pausa no
      cambian; Compose de la confirmación
- [ ] Validation: `./scripts/check.sh`, `assembleCommunityDebug`, claro, oscuro y texto al 200 %

### Phase 6: guardar, bloquear o anotar tras hablar con un desconocido
- [ ] Contracts: `AfterCallPolicy`, `SimilarNumberPolicy`, `AfterCallRequest` en `LaunchIntentTrustPolicy`,
      canal de notificación silencioso
- [ ] Files: `:feature:calls` `FunPhoneInCallService` y `CallNotificationManager`; `:app` `MainActivity`,
      `MainScreen` y destino de la hoja; `:feature:settings` interruptor
- [ ] Tests: cuándo se avisa y cuándo no, prefijo propuesto en forma nacional e internacional, entrada
      externa no confiable, recreación de la hoja
- [ ] Validation: `./scripts/check.sh`, `verify-telecom-contract.sh`; TEL-A23 y TEL-M17

Cada fase actualiza `CHANGELOG.md`, `PRD.md`, `docs/USER_GUIDE.md` y `docs/USER_GUIDE.es.md` si cambia lo
que describen.

## Manual checks

Con llamadas reales en un teléfono, además de TEL-M01 a TEL-M10:

- **Unión del motivo:** que la hora que recibe el filtro coincida con la del registro. Es el supuesto más
  importante de la fase 3; se mide al terminar la 2, y si no coincide se ajusta la tolerancia.
- Contexto con el teléfono bloqueado, en pantalla completa y emergente, sin retraso del timbre.
- "Permitir siempre" tras un bloqueo, y una segunda llamada del mismo número con y sin código de país.
- Pausa que vence sola y pausa tras reiniciar.
- Aviso posterior con la app bloqueada, y ausencia de aviso con contactos y llamadas perdidas.
- Verificación del operador, solo si la SIM y la red la entregan; si no, queda como no comprobada.
