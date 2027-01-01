# Privacy and data-flow audit

**Audited target:** working tree based on 3.19.6 (code 259), not a Play publication claim
**Last updated:** 2026-12-30, to retire the ML Kit flow (PLAY-002), which Play versions up to 3.23.0 include
**Model:** local-first dialer with two user-initiated third-party network flows in its own code

## Distribution boundary

| Control | Community | Play |
|---|---:|---:|
| Internet permission | Yes | Yes |
| Firebase / Google Services | No | No |
| Analytics / crash reporting / ads added by Fun Phone | No | No |
| Metrics sent by a bundled library | No | No since the version after 3.23.0; up to 3.23.0, Google ML Kit (PLAY-002) |
| Cloud photo upload | No | No |
| Play In-App Review client | No | Yes |

## Data flows

| ID | Trigger | Data and destination | Retention / control |
|---|---|---|---|
| LOCAL-001 | Contacts and dialer use | Contacts, call log and role state are read through Android providers on-device | Controlled by Android permissions and source providers |
| LOCAL-002 | Notes, passwords, settings, reminders and favorites | Stored only in app databases/preferences on-device | Clear app data, delete content, or uninstall |
| LOCAL-003 | QR/barcode scan and generation | Camera frames, gallery images and generated content are processed locally, with ZXing in both distributions | Temporary frames are not stored unless the user saves/shares output |
| LOCAL-004 | User assigns an incoming-call background to a contact | The original image is copied to app-private storage and displayed only when that contact calls | Replace/remove it from the contact form, delete the contact, clear app data, or uninstall; it is excluded from contact exports and cloud backup |
| LOCAL-005 | Modern chrome draws a translucent bar | Haze processes the visible background in transient on-device graphics layers | No disk output or network flow; layers leave composition with the screen. Notes, vault, expenses, cycle, calls, camera, voice and games use solid surfaces instead |
| LOCAL-006 | User adds their own songs or sounds to the random ringtones | Only the audio files picked in Android's file picker are copied, with their file name, to app-private storage and played on-device for incoming calls. No media permission is requested | Remove each one from Settings > Calls > Ringtone, clear app data, or uninstall; they are excluded from exports and cloud backup |
| LOCAL-007 | The app shows the contact list or a call, or the user saves a contact on the SIM | Names and numbers are read from the SIM card through Android's SIM phonebook provider and kept only in memory; imported contacts go to the account the user chose | Uses the contacts permissions already granted; the SIM changes only when the user saves, edits or deletes a contact on it |
| LOCAL-008 | User creates a full backup, or turns on the automatic one | One file encrypted with the user's passphrase (PBKDF2-HMAC-SHA256 with 600,000 iterations, AES-GCM streaming) holds contacts, notes, reminders, recordings, expenses, QR history, game statistics, cycle data and, only when chosen, the vault. The automatic backup writes it from WorkManager to the folder granted in Android's folder picker. Fun Phone makes no network request for it; a provider that syncs that folder handles the encrypted file under its own policy | Off by default. Turning it off cancels the work, releases the folder and erases the stored passphrase; the copies already made stay in the folder until the user deletes them. Rotation deletes only automatic copies made by this installation |
| LOCAL-009 | A call rings with Turn over to silence on | The accelerometer is read in memory to detect that the phone was turned face down | Off by default, needs no permission, is registered only while the phone rings or vibrates, and nothing is stored |
| LOCAL-010 | A call arrives with filter prefixes or filter hours | The number is compared on-device with the prefixes and hours stored in the app settings | Remove each prefix or turn the rules off; nothing is looked up online |
| LOCAL-011 | The spam filter blocks or silences a call | The number, the start time and the rule that acted are written to `screened_calls` in the app database after answering Android; never to logs or diagnostics | 90 days and at most 500 calls, pruned on each filtered call and when the app process starts; deleting the call in History deletes its row, and clearing app data erases all. Numbers chosen with Always allow this number stay in the app settings until removed. Not part of the full backup or the notes export; Android's device transfer moves it with the rest of the database |
| SHARE-001 | User shares a contact/photo/export | A local `content://` URI is granted to the target selected in Android Sharesheet | Target app receives the selected file under its own policy |
| EXTERNAL-001 | User opens a web/social/WhatsApp link | Android hands the URL/phone number to the selected external app | Fun Phone makes no direct web request |
| SYSTEM-001 | User activates speech recognition or synthesis | Android sends audio/text to the speech provider configured by the user | Provider policy applies; Fun Phone keeps only the returned text or generated local file |
| SYSTEM-002 | User connects and selects calendars to view events | Calendar data is read from Android Calendar Provider; synchronization remains handled by the account provider configured on the device. The sync button only asks Android (`ContentResolver.requestSync`) to run that account's own sync now, and the agenda reloads when the provider changes | Controlled by READ_CALENDAR and the selected calendars; Fun Phone makes no direct calendar network request and never copies contact birthdays into calendar events |
| PLAY-001 | Eligible user reaches the post-call review moment | Google Play may display its native review card | Fun Phone stores only local date/version of the request; it cannot see rating, text, or completion |
| PLAY-002 (retired) | Play versions up to 3.23.0 use their QR scanner, built on Google ML Kit | Images are processed on-device. According to [Google's disclosure](https://developers.google.com/ml-kit/android-data-disclosure), the SDK sends Google device and app information, a per-installation identifier, and performance and usage metrics. The merged Play manifest of those versions includes its `com.google.android.datatransport` components | Google's policy applies, and its documentation describes no way to turn it off. The traffic was never measured here. Later Play versions scan with ZXing, as the community distribution always has, and include none of these components; updating the app removes them |
| TRANSFER-001 | User starts local device transfer | Data is exchanged only through Android's user-authorized nearby/system transport | Explicit action; receiving/sending device controls the session. The Keystore-wrapped vault key files (`crypto_manager_prefs`, legacy `secure_prefs`) are excluded because their hardware key never leaves the device; transferred vault rows are restored from the encrypted vault backup |
| NETWORK-001 | User accepts the disclosure and opens/refreshes Public Holidays | HTTPS request to `date.nager.at` with selected country/year; the service necessarily receives IP and request metadata | In-memory response cache for 7–30 days; Nager.Date policy controls server-side handling |
| NETWORK-002 | User taps Load preview in the social preview for a profile, an HTTPS website or a free-text web search | HTTPS URL is loaded in the embedded WebView; the selected site (Google for free-text searches) receives the URL, IP, cookies and request metadata under its own policy | User-triggered only: nothing loads on an empty query or while typing; cookies, web storage and cache are cleared when the preview closes; no contacts, calls or app database content is added to the request |

## Retired network paths

The 3.18.0 build retains the removal of Firebase Auth, Storage, Analytics and App Check, and never
fetches hosted contact-photo fields. Website and social URLs are prepared locally; the user-requested
preview is the explicit WebView network exception, while the public-holidays lookup remains isolated
to `date.nager.at` after its disclosure. Legacy remote-photo fields can still be parsed for
compatibility but are never fetched.

Play versions up to 3.23.0 scan QR codes with Google ML Kit, which sends metrics to Google (PLAY-002).
The version after 3.23.0 replaces it with ZXing and removes the SDK and its `datatransport` components.

## Acceptance evidence

- Inspect `processPlayReleaseMainManifest` / merged manifest for required Internet/network-state
  permissions and absence of AD_ID.
- Inspect `playReleaseRuntimeClasspath` and the merged manifest for absence of Firebase, ML Kit,
  Google `datatransport` and ad/analytics artifacts; `scripts/verify-zero-collection.sh` fails if they return.
- Run network inspection on Android 10, 14 and 16; verify that only the accepted holidays flow
  reaches `date.nager.at` and that social/web traffic occurs only after the user selects the preview.
- Re-audit on any permission, dependency, speech-provider, review-library, sharing, or backup change.

## Protected-session boundary (upgrade work package)

- Authentication unlocks a session; background/screen off locks it immediately. Vault observers
  and decrypted lists stop at lock, and row decryption runs off the main thread.
- PIN verifiers are versioned PBKDF2-HMAC-SHA256 with 600,000 iterations and random salt; legacy
  SHA-256 verifiers migrate only after a successful PIN. Five failures impose a durable 30s wait.
- Password and protected-note editor drafts put ciphertext, not clear text, in saved state.
  Protected windows prevent capture/recents exposure. Password copies are marked sensitive;
  cleanup after 30s is best effort while the process is alive and Android permits clipboard access.
- Password import reads the file picked in Android's file picker on device. The parsed entries stay in memory
  behind the vault lock, are discarded when it locks and never reach logs, error messages or saved state, which
  keeps only the file address. Nothing is written until the user confirms the review. The picked file is not
  copied or deleted: the app reminds the user to delete it.
- A scheduled backup can't ask for its passphrase, so the automatic backup stores it. The passphrase is encrypted with
  `CryptoManager` (AES-GCM with the data key that an Android Keystore key wraps) and only the ciphertext reaches the
  settings DataStore. It is stored in the same step that turns the option on: until
  a usable folder is chosen it stays only in memory, and a setup that fails, is cancelled or loses its process stores
  nothing. It is not part of the settings file, never reaches logs or saved state, and can't be decrypted
  after a device transfer, which makes the app ask for it again. Someone who can already run code as the app could
  use it, like the vault key; asking every time would not be automatic, and a key known only to the phone would make
  the copies useless on another one. Including the vault, or changing the passphrase while it is included, asks for
  the vault unlock first.
- Expense quick capture can dictate one line through the system speech activity
  (`RecognizerIntent`, offline preferred). It falls under SYSTEM-001: Fun Phone keeps only the
  returned text, which fills the form and is never logged; the app requests no microphone access
  for it.
- Voice Tools transcribes through the system speech recognizer (`SpeechRecognizer`) and falls
  under SYSTEM-001. On Android 13+ the app captures the microphone itself, conditions the audio in
  memory and pipes it to that recognizer; nothing is written to disk and no other destination
  receives it.
- Text shared to "Add expense" from another app is held in memory only, cut to 4000 characters,
  parsed on device to prefill the transaction form and dropped once consumed or after two
  minutes. It is never logged or written to saved state, and the form opens behind the sensitive
  sections lock.
- Text shared to "New note" from another app is held in memory until the app opens, cut to 20,000 characters, and
  fills a new note that is saved only when the user confirms it. Until then it lives in the note editor, whose
  Android saved state keeps it across a recreation like any note being written. It is never logged.
- Modern Notes, Password list and Expenses chrome renders a transient, local GPU backdrop of
  visible content. Authenticated content stays inside `ProtectedScreenHost` and its secure window;
  locking removes that content and its optical layer. Backgrounding drops the backdrop state.
  This render layer is not saved, exported, logged or transmitted; protected editors keep the
  solid fallback.
- Canvas notes (`Workspace` in code) keep their blocks in the app database and their voice clips in app-private
  storage (`files/recordings`); a clip is deleted when its block is removed and saved; clips no longer referenced by any note
  (for example after a note is permanently deleted) are removed the next time the Canvas editor
  starts, once they are 24 hours old. A Canvas reminder
  notification shows only the reminder message, never document text. Voice clips and the reminder
  travel only in the encrypted full backup, not in the plain notes export.
- That work package did not change Room, encryption keys, vault ciphertext or backup formats. The current
  Room version is the one in `AppDatabase.kt`.
- Returning from the vault's document picker requires a new authenticated session before its URI
  is processed. Pending picker state contains metadata only; a locked vault cannot export an empty
  list as if it were a valid backup. A subsequent lock cancels the active transfer.
