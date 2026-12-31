# Traer contraseñas de otros gestores, recibir texto en Notas, copiar todo cada cierto tiempo y afinar las llamadas

Cuatro funciones que ya existen en apps rivales y que faltan en Fun Phone. Van en un solo pull
request, con un commit por función. Ninguna cambia el esquema de Room, añade permisos, abre rutas
de red ni agrega dependencias nuevas al catálogo.

## Decisions

### Importar contraseñas
- **Análisis en funciones puras** en `domain/passwords/imports/` de `:feature:vault`: el texto entra,
  sale una lista de candidatas y de omitidas. Se descarta analizar dentro de la pantalla.
- **El formato se reconoce por el contenido** (cabeceras del CSV, raíz del JSON o del XML), no por la
  extensión: los proveedores de archivos la cambian.
- **KDBX queda fuera**: abrirlo exige una librería o escribir Argon2 y el cifrado interno. La app
  reconoce la firma del archivo y explica cómo exportar a CSV o XML.
- **Un JSON de Bitwarden cifrado se rechaza** con un mensaje propio.
- **La vista previa vale también para la copia propia de Fun Phone**: un solo camino de guardado.
- **La vista previa vive en `PasswordsViewModel`**, solo en memoria, y se borra al bloquear la bóveda.
  En el estado restaurable queda solo la URI; al desbloquear se lee otra vez.
- **Ya existe** significa mismo nombre, usuario y contraseña; en archivos de otros gestores también
  mismo sitio, usuario y contraseña, porque cada gestor nombra distinto. La copia propia conserva la
  comparación exacta para no perder entradas repetidas.
- **Nada se pierde en silencio**: campos propios, direcciones extra y códigos que no son TOTP van a la
  nota; notas seguras, tarjetas e identidades se cuentan como omitidas con su motivo.
- El XML con `<!DOCTYPE` se rechaza antes de analizarlo, para no resolver entidades externas.

### Compartir texto hacia Notas
- **Activity trampolín** `AddNoteShareActivity`, como la de gastos, y destino `SHARED_NOTE`. El texto
  viaja en memoria (`PendingSharedNote`), no en los extras de `MainActivity`.
- **El borrador es un estado aparte** de la nota en edición: abrir un texto compartido no borra la
  lista o la nota que estaba abierta. Si había una nota de texto con cambios, se guarda como al salir.
- El asunto es la primera línea y el título. Una nota conserva su título mientras su primera línea
  siga siendo ese título.
- **Volver atrás pregunta** si se guarda o se descarta un texto compartido: en las demás notas volver guarda, y
  un texto que llega de otra app no debe guardarse solo.
- El texto se corta en 20 000 caracteres, con aviso, para que quepa en el estado de la Activity.

### Copia automática
- **Sección nueva `contacts.json`** en el mismo formato 1: las copias anteriores se leen igual y una
  app anterior ignora la sección. Lleva nombre, teléfonos, correos, empresa, notas, cumpleaños,
  enlaces y favorito; no lleva foto ni tono.
- **Restaurar no duplica** con `ContactDuplicatePolicy`, la misma regla de vCard y JSON. Los contactos
  entran en la cuenta predeterminada de la app.
- **WorkManager** con trabajo periódico único y uno manual único. Un `Mutex` evita dos copias a la vez
  y `AutoBackupPolicy` evita repetir una copia recién hecha.
- **La frase se guarda cifrada con `CryptoManager`** (clave envuelta por Android Keystore). Sin ella
  una copia programada no puede cifrarse. Se descarta pedirla cada vez (no sería automática) y una
  clave propia del teléfono (la copia no se abriría en otro).
- **La rotación solo borra archivos propios**: el nombre lleva una marca de esta instalación, así que
  las copias manuales y las de otro teléfono en la misma carpeta se quedan.
- **Una copia sin contactos no cuenta como completa.** Si falta el permiso se guarda lo demás con otro nombre de
  archivo, se avisa una vez y esas copias rotan solo entre ellas. Así no expulsan a las que tienen contactos.
- **La frase no se guarda hasta que hay carpeta.** Mientras se elige vive en memoria; se escribe en el mismo paso
  que enciende la opción. Si el proceso muere, se pide otra vez.
- **Los contactos sin número entran en la copia.** La regla de duplicados compara números, así que para ellos se
  comparan nombre y correos.
- **La bóveda se incluye solo si el usuario lo activa** tras autenticarse, apagado por defecto.
- **Una copia sin notas se restaura sin error**, y los errores salen delante de la hoja: ambos fallos ya
  existían y con los contactos en la copia iban a verse más.
- **Aviso** en una notificación y en Ajustes si se pierde la carpeta, la frase o falla la copia.

### Llamadas
- **Prefijos en `CallScreeningPolicy`** con una política pura para comparar en forma nacional e
  internacional. El país se elige de la lista existente y se guarda como `+NN`. Solo bloquea si se
  comprobó que el número no es un contacto; ante la duda, la llamada suena. Nunca bloquea emergencias.
- **El horario pausa todas las reglas del filtro.** Un tramo pertenece al día en que empieza y se
  evalúa con la zona horaria del momento de la llamada. Sin tramos, el filtro actúa siempre.
- **Voltear para silenciar vive en `CallRinger`**: el sensor se registra al sonar y se suelta en el
  mismo punto que el tono. Exige ver antes el teléfono en otra posición: si ya estaba boca abajo, la
  llamada suena.
- **El volteo se detecta con el acelerómetro y un filtro propio**, no con el sensor de gravedad: en el emulador
  ese sensor no reaccionó al giro, y no todos los teléfonos lo tienen. El filtro absorbe la vibración del timbre.
- **Devolver llamada** abre el formulario de recordatorio de Notas ya relleno, desde la hoja del
  historial y desde la notificación de perdida. La notificación del recordatorio no cambia.
- El filtro, el horario y los prefijos se guardan en DataStore, junto a las reglas actuales.

## Phases

### Phase 1: importar contraseñas de Bitwarden, Chrome y KeePass
- [x] Contracts: `ParsedPasswordFile`, `ImportCandidate`, `PasswordImportPreview`, `PasswordStore.importAll`
- [x] Files: `:feature:vault` `domain/passwords/imports/`, `PasswordJsonUtils`, `PasswordBackupActions`,
      `PasswordImportPreviewSheet`, `PasswordsViewModel`; `PasswordDao` (inserción en lote)
- [x] Tests: lector CSV, cada formato, duplicados, memoria del ViewModel al bloquear
- [x] Validation: unit tests de `:feature:vault`, localización, `assembleCommunityDebug`

### Phase 2: compartir texto hacia Notas
- [x] Contracts: `SharedNoteDraft`, `PendingSharedNote`, `HomeShortcutDestination.SHARED_NOTE`
- [x] Files: manifest, `AddNoteShareActivity`, `MainScreen`, `SecondaryScreenContent`, `NoteScreen`
- [x] Tests: política del texto y del título; instrumentado de arranque, app abierta y recreación
- [x] Validation: unit tests, `assembleCommunityDebug`, prueba en dispositivo con bloqueo de la app

### Phase 3: copia automática cifrada con contactos
- [x] Contracts: `ContactsBackup`, `AutoBackupSettings`, `AutoBackupPolicy`, `AutoBackupWorker`
- [x] Files: `:feature:settings` `data/backup/`, `domain/backup/`, hojas de Ajustes; `AppContainer`
- [x] Tests: ida y vuelta de contactos, copia anterior, vencimiento, rotación, estados de error
- [x] Validation: unit tests, `verify-zero-collection.sh`, prueba en dispositivo con una carpeta real
- [x] Docs: `PRIVACY_DATA_FLOW.md`, `PRIVACY.md`/`.es.md`, `SECURITY`, `PLAY_DATA_SAFETY.md`, guías

### Phase 4: reglas de llamadas, volteo y devolver llamada
- [x] Contracts: `CallPrefixPolicy`, `CallScreeningSchedulePolicy`, `FlipToSilencePolicy`,
      `CallBackReminderPolicy`
- [x] Files: `:core:ui` `domain/call/`, `CallPreferences`; `:feature:calls` `CallRinger`, servicio de
      filtro y notificación de perdidas; `:feature:dialer` historial; `:feature:settings` hojas
- [x] Tests: cada política, preferencias y petición de la notificación
- [x] Validation: `verify-telecom-contract.sh`, unit tests, `TELECOM_REGRESSION_MATRIX.md`

## Manual checks
- Llamadas reales: prefijo con y sin código de país, horario activo e inactivo, volteo con pantalla
  encendida, apagada y bloqueada, y recordatorio desde una perdida.
- Huella real antes de la vista previa y antes de incluir la bóveda.
- Una copia programada que corre sola tras un día y tras reiniciar el teléfono.
