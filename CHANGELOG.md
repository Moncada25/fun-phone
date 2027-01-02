# Changelog

All notable changes to Fun Phone will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.0.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

### Added
- Calls: when a number that isn't in your contacts calls, the call screen and its notification show whether you
  called it, how many times it called you in the last 7 days, or that your history has no calls with it. They
  also say when your carrier verified the number or couldn't. It is read on the phone and needs no new permission.
- History: a call stopped by the spam filter says why, such as a blocked prefix, a number that isn't in your
  contacts or a number similar to yours. It applies to calls filtered from this version on.
- Spam filter: **Always allow this number** in a filtered call lets that number through from then on. Numbers you
  blocked stay blocked, and the list is in Settings > Calls > Spam filter.

### Changed
- About: the feature grid is smaller and each feature shows its name. Tapping one explains it in a fixed panel
  instead of a floating bubble. It now includes the spam filter, call backgrounds, ringtones, the encrypted
  backup and the locks.
- Settings: 14 rows whose description only repeated the title no longer show it. Search still finds them by words
  such as "typography" or "merge".
- Device Status: it lists only the permissions that are missing, or "All set" when there is nothing left to do.
- Expenses: the counters that repeated nearby numbers or added little are gone from Categories, Budgets, a
  category's linked transactions and recent transactions.
- Duplicate contacts: the reason for a match is plain text, because it looked like a button and did nothing.
- Games: the instructions of Hangman, Tic-tac-toe and Sudoku are shorter.

### Fixed
- Hangman: in Spanish, German and Portuguese, a correct letter no longer shows a message that reads as a miss.

## [3.23.1] - 2026-12-31

### Added
- First run and Device Status: when Android 15 or newer may have blocked the phone app role because Fun Phone was
  installed outside an app store, they show the steps to allow it and open Fun Phone's Android settings.
- The user guide and the GitHub release notes explain the same steps.
- First run: the welcome asks what you want Fun Phone for. Phone and contacts works as before, without extra
  tools. Notes, passwords and other tools goes straight to the tools, without asking for permissions or
  changing your phone app. Everything sets up the phone and shows every tool.
- Tools: the tab can show a grid instead of a list, and the tools can be dragged in either view.
- Passwords: import from Chrome and other browsers (CSV), Bitwarden (CSV or unencrypted JSON) and KeePass or
  KeePassXC (CSV or XML), with folders, notes, addresses and two-step codes. Before saving, a review shows what
  will be added, what the vault already has and what is left out. KeePass databases (.kdbx) can't be opened: the
  app says how to export them.
- Notes: other apps can share text to Fun Phone with New note. It opens a note with that text, and the subject as
  its title, that you review and save.
- Backup: the full backup now includes contacts, also the ones without a number, but not their photos or ringtones. Restoring adds only the ones
  you don't have. Earlier backups still open.
- Backup: automatic backup, off by default. Choose a folder, how often and how many copies to keep. Settings show
  the last copy and its result, and a notification tells you if Fun Phone loses access to the folder or to your
  contacts. A copy without contacts never replaces the ones that have them. Passwords
  are included only if you turn that on.
- Spam filter: block numbers by prefix or country, with or without the country code. Contacts and emergency
  numbers always ring.
- Spam filter: filter hours. The rules can act only at the hours and days you choose, also past midnight.
- Calls: turn the phone face down to silence an incoming call, off by default. The call is not declined.
- History and missed calls: Remind me opens a reminder with the person and the number already filled in. When you
  open that reminder, you can call from it.

### Changed
- Tools: the Phone + organize preset now shows passwords and expenses. People who already use it keep the
  tools they had, listed as Custom.
- First run: the tool presets moved from the welcome to Settings.
- Tools: the view and the presets are now in a Tool options sheet. Tool Order is its own screen, only for
  arranging the tools and choosing which ones to show.
- Tools: when the app starts in Tools, Back exits from there instead of going to Favorites first. If the Tools
  tab is hidden, the app starts in Contacts.
- App lock: with the app lock on, the password vault asks for its own unlock only after the app is unlocked.
- QR: the Google Play version now reads QR codes with ZXing, like the community one, for the scanner, the
  gallery and the two-step codes of the password vault. Both versions read long and tilted codes better
  than ZXing did before, and the camera also reads light codes on a dark background.

### Removed
- ML Kit, the Google library that read QR codes in the Google Play version. According to Google, it sends
  device and app information, an installation identifier and usage metrics to Google.

### Fixed
- Backup: restoring a full backup without notes no longer ends in an error after adding everything else.
- Backup: errors such as a wrong passphrase now appear in front of the backup sheet instead of behind it.
- QR: text with a colon, such as "Meeting:5pm", is no longer offered as a link in the community version.
- QR: web addresses with a port and no scheme, such as "example.com:8080", now open in the browser.

## [3.23.0] - 2026-12-30

### Added
- Calls: a Ringtone setting for every call: the phone default, a sound from the phone, a Fun Phone
  ringtone, silent or random. Random plays a different ringtone on each call, from the Fun Phone
  ringtones you mark and up to 20 songs or sounds of your own. A ringtone chosen for a contact always
  comes first.
- Contacts: the contacts on the SIM card appear in the contact list and in the count by account, marked as
  SIM. A contact that is also on the phone appears once. They can be searched, called, edited and deleted
  like the others, with the name and number a SIM can store, and saved to the phone to add the rest.
- Contacts: a new contact can be saved on the SIM card, and an existing one copied to it.
- Calls: the caller's name also shows when the contact is only on the SIM card.
- Contacts: Import from the SIM, in Settings, copies its contacts to the phone or an account, skipping the
  ones already there.
- Contacts: sort by account groups the list by where each contact is saved.
- With two SIM cards, Android 12 or newer shows both; Android 10 and 11 use the default one.
- Tablets and foldables: wide windows use side navigation instead of the bottom bar. The widest ones show
  Contacts and History next to the contact's details, and the call screen keeps its controls together.

### Fixed
- Calls: on Android 13 or newer, contacts that Do Not Disturb lets through now ring and vibrate. Before,
  Fun Phone stayed silent for everyone.
- Calls: the notification of a call keeps its buttons in view when there is an unseen missed call.
- Calls: hanging up shows Call ended instead of Connecting for a moment.
- Calls: with Full screen, an incoming call opens its screen once while Fun Phone is open. Before, the app
  showed a banner and its own call screen, and then the call screen opened again on top.
  When the call ends, the app stays on the screen where you left it.
- Contacts, Android 10: a photo or call background changed twice in the same second shows the new one.
- Keypad: dialing the letters of a name finds the contact, as T9 search promised: 8378 finds Testing. It
  works from the start of any word, with or without accents. Before, only phone numbers were searched.

## [3.22.20] - 2026-12-29

### Added
- Contacts: the 18 included call backgrounds can be chosen for each contact, for incoming and ongoing calls.
- Contacts: eight original Fun Phone ringtones for each contact, with a preview.
- Contacts: the ringtone opens its own sheet with the phone default, a sound from the phone, a Fun Phone
  ringtone or silent. It can be changed from the contact's details without editing the contact.

### Fixed
- Calls: a contact's own ringtone now plays when they call. Before, every call used the phone's
  default ringtone. If the chosen sound no longer exists, the default one plays.
- Contacts: adding or removing a favorite no longer erases the contact's ringtone.

## [3.22.19] - 2026-12-26

### Added
- First run: "Use only my contacts" grants contacts without changing the phone app. Device Status offers it too.

### Changed
- First run: setup is now one step, making Fun Phone the phone app, and explains the access list Android may show first.
- First run: Custom is always one of the tool choices and opens the tool list; the separate menu switch is gone.
- First run: exact-alarm access is no longer requested. The birthday badge in contact details and Device Status still offer it.
- Contacts: a contact with only an incoming or only an ongoing call background uses it for the whole
  call, including calls you make. With both, each one stays in its place.

### Fixed
- Turning on a tool shows the tools menu again if it was hidden.
- Contacts load whenever their permission is granted, even if phone setup is unfinished.
- Calls: the background no longer disappears for a moment when a call is answered. It stays still
  while the buttons and texts change.
- Outgoing calls: a call started from outside Fun Phone opens with its background already in place.

## [3.22.18] - 2026-12-26

### Added
- Settings: Animations has a preview that plays the selected transition and speed on sample screens.

### Changed
- Settings: Surprise effect is now called Easter egg. Your chosen effect stays the same.

### Fixed
- Outgoing calls: a call started from another app, a widget or a contact card opens straight on the
  call screen, without loading the whole app or showing a notification first. The notification only
  appears if the call screen cannot open or you leave it.
- Calls: hanging up keeps the call screen until the call ends, so the floating call banner no longer
  flashes.

## [3.22.17] - 2026-12-25

### Added
- Favorites: press and hold a favorite to fan out Call, Text, WhatsApp and Remove around your
  finger. Slide onto one and release to run it, release anywhere else to cancel, or release without
  sliding to keep the actions open and tap one. Removing a favorite can be undone and puts it back
  in its place.
- Settings: Surprise effect picks how the app's hidden surprise celebrates: confetti, fireworks,
  hearts, stars or one at random. Finding it is up to you.

### Changed
- The hidden surprise fills the screen: most of its confetti used to fly off the top unseen.

### Fixed
- Incoming calls: answering from the full-screen call no longer closes the screen and opens the app.
  The same screen fades into the active call, and hanging up returns to where you were.
- Calls: the status bar icons stay readable over a call background after answering in the light
  theme.

## [3.22.16] - 2026-12-25

### Added
- Calls: eleven new call backgrounds. Six are quiet gradients (Graphite, Steel, Plum, Bronze, Dusty
  rose and Lagoon) and five are drawn scenes (Dunes, Mountains, Starry night, Waves and Contour
  lines). All of them keep the contact photo visible.

### Changed
- Calls: the six color backgrounds were redrawn with softer light and a darker lower half. Anyone
  who already chose one keeps it.
- Settings: call backgrounds are picked from a grid of previews instead of a list.
- Calls: Call options has a single choice for incoming calls, Pop-up or Full screen, instead of
  Immersive incoming call. Answering or declining with the volume keys is available with Full
  screen; anyone already using them, or Immersive, stays on Full screen.

### Fixed
- Calls: the answer and reject icons no longer fade into the Aurora, Sunset, Ocean, Forest and
  Ember backgrounds.
- Incoming calls: the full screen and the pop-up no longer appear together. With Full screen, the
  pop-up is only the fallback when the call screen cannot open or you leave it.

## [3.22.15] - 2026-12-24

### Added
- Incoming calls: a "Press and hold" call answer style. Answer and Reject only act once their ring
  fills, so a stray tap does nothing; with TalkBack a double tap still activates them.
- Calls: a pure black call background that, unlike your own image, keeps the contact photo visible.

### Changed
- Tools: reordering tools now looks and feels like reordering favorites: the lifted tool is
  outlined, the rest dim and the list scrolls near the edges. Only tools that are on can be moved;
  holding one that is off explains why.
- Notes and Passwords: folders are reordered the same way as favorites and tools.
- Contacts: the first time you save, scan or import contacts on a phone with an account, the app
  asks where new contacts should be saved instead of always using the phone. It asks once, and
  Settings can change it.
- Spam filter: blocking numbers that are not in your contacts now also turns on the exceptions for
  numbers you called and repeated calls. Anyone already using the rule keeps their choices.
- Keypad: dial tones follow the phone's own setting until you change them, and stay quiet when the
  phone is on silent or vibrate.
- Modern navigation bar: labels are visible and taps vibrate lightly by default. Anyone who already
  chose keeps their choice.

### Fixed
- Tools: while reordering, the dragged tool stays under the finger and the order is saved once, on
  drop. Reordering with the password manager off no longer loses the place of Passwords.
- Notes and Passwords: the dragged folder stays under the finger, and opening the folders screen
  before the folders load no longer erases their custom order.
- Calls: with a call background and the light theme, the status bar icons stay readable during the
  call.

## [3.22.14] - 2026-12-23

### Fixed
- Contacts: while reordering favorites, the dragged card stays under the finger, the list scrolls
  near the edges and the order is saved once, on drop. Opening the screen no longer saves the order.

### Changed
- Settings: Caller name at the top and Gold circle moved from Call options to Call appearance, next
  to the previews that show them. Gold circle still appears only for the Circle answer style.
- Settings: Theme style is now App appearance, and the list of styles has its own Theme style
  heading. Search still finds it by the previous name.

## [3.22.13] - 2026-12-23

### Added
- Calls: the call settings can preview the ongoing call screen as well as the incoming one, with
  the chosen background and the name position.

### Changed
- Settings: Call answer style and Call background are now one Call appearance sheet with both
  previews at the bottom, and the color sample is gone. Search still finds both previous names.
- Modern theme: the icons-only navigation bar is shorter.

## [3.22.12] - 2026-12-21

### Fixed
- Calls: placing a call from a contact's details or from another app opens the call screen
  directly again, without showing the call log first.
- Contacts: returning from a contact opened from a search keeps the searched text in the search
  bar, instead of showing an empty bar over a list that was still filtered.
- Navigation: with labels on, pressing a tab in the Modern bar highlights only the icon capsule,
  the same shape as the selected tab.

### Changed
- Expenses: Recurring transactions no longer has its own menu; its count opens a breakdown by
  category. Export and import live only in the Expenses menu: the CSV already includes recurring
  transactions, and Import also reads the JSON backups made by earlier versions.

## [3.22.11] - 2026-12-21

### Fixed
- Calls: Caller name at the top now also moves the name up on the outgoing and in-call screen,
  not only on incoming calls.

## [3.22.10] - 2026-12-20

### Added
- Incoming calls: Settings › Calls › Call options can draw the Circle answer style in gold and
  show the caller's name at the top of the screen; both are off by default and included in
  settings backups. The Circle ring is slightly thicker for everyone.
- Contacts: on the contact's birthday a cake appears next to the name in the contact list and
  the favorites grid.

### Changed
- Settings: permission status moved from Calls to General.

### Fixed
- Holidays: the agenda only offers calendars that still sync, keeps the newest of duplicate
  calendars and moves a saved calendar to its live copy, so existing installs stop showing
  stale events; syncing reloads the calendar list too.

## [3.22.9] - 2026-12-20

### Added
- Contacts: the birthday card in contact details is highlighted two days before the birthday
  and on the day.

### Fixed
- Expenses: dictating a quick capture now uses the same speech engine as the voice tools, so it
  works on device languages such as en-CO that the system dialog rejected; the field shows the
  words as you speak and the mic turns into a stop button.
- Holidays: declined and cancelled calendar events no longer appear in the agenda, and when a
  manual sync brings no change the screen offers to open Android's account sync settings.

## [3.22.8] - 2026-12-20

### Added
- Expenses: quick capture fills a new transaction from one line such as "lunch 25000
  yesterday", typed or dictated; the category is suggested from past transactions; the amount
  has a calculator keypad; the expenses widget has a + to add one; "Add expense" in the share
  sheet prefills it from shared text; and budgets can alert you when they reach their warning or
  limit.
- Modern theme: a Tap feedback switch for the navigation, and labels sit below the icons.
- Fun Bird is rebuilt: a level starts every six obstacles with its own scenery (eight in
  total) and more speed, there are pillars to fly over, hanging pipes to fly under and gates that
  move, and coins, gems, a shield that absorbs one hit and a star for double points to collect.
  Flying through the middle of a gap is a perfect pass and scores more.

### Security
- A configured PIN can no longer be replaced without entering it: turning Passwords off asks for
  the PIN or biometric, and locking a note no longer restarts the setup.
- The app lock locks again after opening another app from Fun Phone.
- The full backup asks for the PIN or biometric whenever one is configured, and locked reminders
  and recordings stay locked after a restore.
- With the app lock on, Android 10–12 no longer show the app's content in Recents.
- A contact QR code shows the name and numbers and asks before saving, and a malformed one no
  longer closes the app.

### Fixed
- Opening Fun Phone during a call shows the call screen right away instead of the call log first.
- The call screen shows the number under the contact name from the first moment, without waiting
  for the contact lookup.
- With two calls at once, the screen shows the call you are talking on and Hang up ends that call.
- A call from a private number shows "Unknown" instead of an empty name.
- The screen stays off against your ear on calls longer than ten minutes.
- Missed call actions always call or message the right number.
- Phone links with pauses or extensions dial only the number.
- An emergency number dialed while Fun Phone is not the default dialer opens the system dialer.
- The date picker saves the day you picked in every time zone.
- Editing a contact no longer changes its other events, email type or phone labels, and a
  birthday without a year keeps it.
- Contacts load even when one has a 29 February birthday without a year.
- Importing contacts from JSON skips the ones you already have and reports how many were added.
- Contact search ignores accents and number formatting, and also looks at email and company.
- A blocked contact stays marked as blocked when its number is saved without country code.
- A reminder that goes off no longer restarts the app or discards what you were writing, and
  opens its own note.
- Notes and checklists keep unsaved edits when the screen rotates.
- A reminder can be saved after notifications were denied: the dialog now leads to Settings.
- Pomodoro ends its session, plays its sound and stops ticking when you are on another screen, and
  Resume continues the right phase.
- The sliding puzzle can always be solved.
- 2048, Snake and Breakout keep your score when you restart.
- Text such as a vCard or "Total: 25 EUR" in a QR code is shown as text, not as a broken link.
- Holidays shows cached holidays when offline and no longer shows the previous country's.
- Default expense categories stay deleted or renamed, and follow the app language.
- Restoring recurring transactions keeps their categories and no longer duplicates them.
- Recurring transactions count from the month they start in, not in earlier months.
- CSV files saved by a spreadsheet with semicolons and decimal commas can be imported.
- Restoring a backup with passwords while the vault is off now says the passwords were skipped.
- Importing a settings file no longer shrinks the text to nothing or moves new contacts to the
  device account, and a file with missing fields is rejected.
- Cancelling the PIN from a home shortcut or a locked note in the widget no longer leaves it stuck.
- Editing a budget keeps the budget you opened when the screen rotates.
- Expenses opens on the current month after the month changes.
- Save on a new transaction always saves it, also after quick capture, the amount keypad or a
  shared text.
- "Add expense" in the share sheet works with apps that send formatted text or a charset.
- Voice transcription no longer drops the first words after opening the app on Android 13 and
  later.
- Adding a blocked number, adding a contact from the keypad and copying an edited password use
  what is on screen.

### Changed
- Voice transcription uses one engine for dictation and songs: on Android 13 and later it
  cleans up the microphone audio itself, and song mode keeps listening through instrumental
  breaks until you stop it.
- Navigation labels are a switch between labels on every tab and icons only; "selected tab
  only" now shows labels.
- The QR generator no longer shows an instructions line.
- A reminder that fires shows its notification without taking over the screen, so it no longer
  interrupts what you are editing; tapping it opens the reminder.
- The floating navigation of the Modern theme shows icons only by default. Anyone who already
  picked a label style keeps it; the choice is still under Personalization.
- Full backups use stable field names, so they keep restoring across app versions. Backups made
  by earlier versions are still read.

## [3.22.7] - 2026-12-17

### Fixed
- The caller's name is on the incoming call screen and notification from the start, instead of the
  number first and the name a moment later.
- A call started from another app opens the full call screen instead of only a notification.

### Changed
- Circle is now the default call answer style. Anyone who already picked a style keeps it.
- The Slider and Swipe up knobs pulse like a heartbeat while a call comes in.
- Call answer style and Call background are separate settings again, each with its own sheet and
  preview.
- Immersive incoming call, answer and decline with volume, and dial tones move into one Call
  options sheet, which shows how many are on.
- Save, share and restore contacts as JSON move into one Contacts backup sheet.
- The Animations & vibration settings section is gone: Animations moves to Personalization and
  Vibration to Calls.

## [3.22.6] - 2026-12-17

### Added
- A sync button in the holidays calendar asks Android to sync the selected accounts' calendars
  now, and the agenda refreshes on its own when the calendar data changes or you return to it.

### Changed
- The Circle call answer style now answers or declines only when the circle is dragged all the
  way, with the phone icon centred inside it.

## [3.22.5] - 2026-12-16

### Added
- Navigation labels for the Modern style: show them always, only on the selected tab, or hide
  them for an icons-only dock with larger icons.

### Changed
- Fewer, clearer settings. Glass effects and navigation labels now live in Theme style and only
  appear for the Modern style. Call answer style and call background are one Calls style sheet,
  with a preview of both. Animation speed and transition style are one Animations sheet, and
  vibration pattern and duration are one Vibration sheet.
- Search in Settings still finds the merged options by their previous names.
- The Slider, Circle and Swipe up call answer styles now answer or decline only when the knob
  or circle reaches the end, instead of after a short drag or flick, so calls are not taken by
  accident.

## [3.22.4] - 2026-12-16

### Added
- Atkinson Hyperlegible, a font designed for low vision, joins the recommended fonts.
- A "Swipe up" call answer style: swipe the phone icon up to answer or down to decline,
  like the incoming call screen on some Huawei and Honor phones.
- A "Circle" call answer style: drag the empty circle between the red and green phone
  icons, right to answer or left to decline, with droplets flowing toward each side as a hint.
- The default call answer style is now called "Slider" to tell it apart from the new styles.

### Changed
- Fewer near-duplicate fonts: Roboto and Roboto Serif were removed. Anyone who had one selected
  moves to System or Noto Serif.
- Noto Sans and Noto Serif ship as smaller static Latin, Greek and Cyrillic files. Together with
  the removed fonts, this cuts about 7 MB of fonts from the release app. Unused font files were
  also deleted from the source tree.

### Fixed
- Created and updated dates in the note and password sheets follow the app language instead of
  a fixed day/month order, and the calendar dates in notes and call history use the same style.
- Long setting values, such as an account email, no longer push the setting title onto two lines.

## [3.22.3] - 2026-12-12

### Added
- A "Black & white" accent color makes the app fully neutral: black accents on light themes and
  white accents on dark themes.

### Changed
- Settings rows that open a picker show their current value beside the title, and the description
  moves to the sheet the row opens, so long titles are no longer squeezed.

### Fixed
- The notes grid packs cards of different heights without gaps, and fast scrolling still works in
  grid mode.
- The snake can reach the edge of the board before wrapping or hitting the wall.

## [3.22.2] - 2026-12-12

### Added
- The accent color can follow the wallpaper (Material You) or be any custom color; a color that
  matches the background falls back to a readable selection color.
- A scheduled theme turns dark between two chosen times.
- The app lock can wait 1, 5 or 15 minutes in the background before locking.
- Declining a call with a message uses quick replies you can edit, and calls can have a global
  background (six gradients or your own image) that a contact's own background overrides.
- Notes and the password list can switch between a list and a two-column grid and sort by date or
  name, with pinned notes first. Tapping a password tile opens its editor.
- Generated QR codes can use one of eight dark colors and square, round or dot modules, and still
  scan.
- Each widget can be configured from the launcher: background opacity and color source for all of
  them, the folder and count for Notes, names for Favorites and missed calls only for Recent calls.
- Games end with a new result dialog showing a win or loss badge, the score and a new best.
- Pomodoro work, break, long break and session settings are kept across restarts.

### Security
- Only Fun Phone's own missed-call notification can trigger "Call back"; other apps can no longer
  make the app dial through launch extras, and call-screen extras need a live call.
- Autofill keeps the website for browsers outside the trusted list and always shows the picker
  there and on non-HTTPS pages, so a login saved for one site is never filled into another. An
  app that is not a trusted browser gets no suggested logins for the website it reports, and a
  native login next to web content always goes through the picker.
- The app lock also covers the contact detail opened from the favorites widget and birthday
  notifications, stays locked when authentication is temporarily unavailable, and hides the recents
  preview. Importing settings can no longer switch a lock off.
- Reminders of locked notes show generic text in notifications.
- Shared files live in a dedicated cache folder that is purged, and the web preview loads only
  after tapping "Load preview" and clears its cookies and storage afterwards.

### Fixed
- A new password saved from the form keeps the typed name, user and password instead of being
  stored empty.
- The vault no longer becomes unusable after moving to a new phone: unreadable entries are listed
  in a banner and can be removed, one damaged entry no longer blocks the rest, and failed saves
  show a message instead of closing the app.
- A duplicate expense category name is rejected instead of replacing the existing category.
- Incoming calls ring without waiting for a full contacts scan, and the ongoing-call notification
  stays while another call is still active.
- Contact photos and call backgrounds are no longer deleted while reading contacts.
- Deleting an audio clip asks for confirmation and keeps the saved file until the note is saved.
- Note reminders missed while the phone was off are delivered after boot, still fire without the
  exact-alarm permission, and no longer collide between notes.
- Contact, reminder, expense, voice and history inputs survive rotation, and Back asks before
  discarding a contact or reminder being edited.
- Breakout, Snake and Fun Bird pause when the app goes to the background; Hangman, Tic-Tac-Toe and
  2048 keep the match on rotation.

### Changed
- Dial pad keys and color swatches are usable with TalkBack, Switch Access and keyboards.
- Dates and times in notes and call history follow the device language and 12/24-hour setting.
- Contact avatars load as thumbnails off the main thread, and scanning a QR code from a large
  gallery image no longer freezes the screen.

## [3.22.1] - 2026-12-09

### Changed
- The incoming and in-call screens are redesigned with round controls. During a call, Mute,
  Keypad, Audio, Add call, Hold and Merge sit in a grid above a wide red hang up button that stays
  visible, also while the keypad is open. A tap on Audio toggles the speaker and a long press opens
  the audio route sheet. The keypad replaces the grid in place and Back closes it first. A second
  call on hold appears as a card at the top; tapping it swaps the calls.
- The incoming call screen uses the same round answer and reject buttons and a pulsing avatar, its
  slider works in right-to-left languages, and the system bar icons follow the screen background.
- The four actions in the call history sheet have the same height in every language and font size.
- The checklist item toggle shows only the target state ("Completed" or "Pending"), so it fits on
  one line next to the copy button.
- Store screenshots and README animations show the Modern style.

### Fixed
- National numbers dialed by hand are formatted for the selected country, so the trunk `0` is
  dropped where needed (`015 66 66 66` in Belgium is dialed as `+32 15 66 66 66`). Numbers the
  phone cannot format are dialed as typed, and contacts saved with a trunk `0` are matched.
- An incoming call on a locked phone shows the slide-to-answer screen instead of asking for the PIN.
- During a call on a locked phone, leaving the call screen no longer shows contacts, favorites or
  history without unlocking.
- The caller's name and photo no longer disappear after answering from the in-app incoming screen,
  after rotating, or when the caller hangs up before the call is answered.
- The hang up button no longer sits under the navigation bar, the Audio long press works, hanging
  up closes the screen once, and the phone label shows the number that is calling.
- Mute and Hold announce their state, labels are announced once, Hold is not offered while dialing,
  and the call banner buttons are 48 dp.

## [3.22.0] - 2026-12-07

### Changed
- Buttons, text fields, dialogs, sheets, cards, list rows, switches, chips and empty, loading and
  error states look and behave the same in every section. Action buttons are pills with readable
  contrast, forms open in bottom sheets that ask before discarding what you typed, confirmations
  and permission prompts share one sheet, and messages appear in a snackbar instead of a toast.
- The cycle settings, day estimate, holiday detail, calendar event, calendar selector, checklist
  item and call history detail sheets use the settings sheet style. The call history detail shows
  labelled actions to open the contact, open WhatsApp, block or unblock and delete.
- Saving or sharing contacts as JSON no longer asks about photos, which were never included.
- The empty tag manager offers a "Create tag" button, and the protected screen lock shows a short
  explanation with an Unlock action.
- The expense month and year selectors, the holidays calendar and the menstrual calendar share one
  period navigator. The month or year slides in the direction you move, you can swipe the selector
  to change it, a "Today" chip returns to the current period, and TalkBack announces each change.
- The "Add website" dialog in contact editing and the profile uses the same search field as the
  other pickers, with compact Instagram, LinkedIn, GitHub and Website chips, a result row that
  shows the address and opens it in the browser, and an empty state until something is typed. A
  pasted link switches to its platform. Website opens Google so you can search there, and the page
  you open from the results can be added directly.
- About shows GitHub and Email for the developer instead of LinkedIn, explains that the app is
  published as Bookverse, and closes with a single thank-you line. The copyright year now follows
  the current year.
- Store screenshots are refreshed in all five languages to show the current screens. The notes
  screenshot shows a Canvas note.

### Fixed
- Choosing biometrics or a PIN to protect content finishes the setup again: the method is saved and
  the protected action runs.
- Bottom sheets stay below the status bar while the keyboard is open, and long messages scroll so
  the actions stay reachable.
- The date picker shows every weekday and the next-month arrow on narrow screens.
- Buttons ignore extra taps while they are loading, so a form cannot be submitted twice.
- The contact tag manager rejects duplicate tag names, and deleting a contact from the widget shows
  its confirmation.
- Note and password lists keep space above the first card, and the tool reorder rows are cards
  again.
- The website preview no longer blanks pages whose resource URLs the strict URL parser rejected:
  resources are checked by host, and the preview identifies itself as the mobile browser.

## [3.21.10] - 2026-12-05

### Added
- The expense manager menu can import transactions from a CSV file created by its CSV export, so
  they can be moved to another phone. Invalid rows are skipped, categories are matched by name and
  type (missing ones are created), and rows already present are skipped, so the same file can be
  imported again without duplicates.

### Changed
- Paint tools sit in a floating dock that matches the Canvas note toolbar, with the options panel
  in a rounded card above it. "Import image" is now "Add image".
- In the modern style, the Snake and Breakout control buttons are liquid glass circles.
- The expense manager shows search and the Home/Budgets tabs only on those sections. Category rows
  use the transaction row layout, and the transaction form buttons match the contact form.
- Folder chips in Notes and Passwords no longer show an item count, since the top bar already
  shows the count for the selected folder.
- Paint menu options "Save drawing" and "Clear canvas" now use sentence case.
- The Favorites, Contacts and History screen titles drop the "My" prefix and now match their
  bottom bar tabs in every language.
- The count breakdown sheets opened from the top bar counter (contact accounts, note types,
  password strength, history types) now use the same sheet style as the other option sheets. The
  Games fun facts sheet uses the same header.

### Fixed
- Saved and shared drawings in Paint contain only the canvas, without the tool dock.

## [3.21.9] - 2026-12-05

### Added
- Canvas, a new note type that keeps rich text, to-dos, pictures, voice clips and one reminder in a
  single document. Blocks can be reordered by long-pressing and dragging, a floating bar at the
  bottom holds formatting and insert actions, and removing a block can be undone. Canvas notes
  support folders, tags, pinning, locking, the recycle bin, sharing as text and backups; voice clips
  and the reminder travel only in the encrypted full backup.
- Password exports can be saved as an encrypted `.funphonevault` file protected with a passphrase.
  Importing accepts these files, full Fun Phone backups and the previous JSON exports. The
  unencrypted JSON export stays available, with a warning, for moving to another password manager.

### Changed
- The notes and passwords lists share a new look: folders are scrollable tabs with their color and
  item count, and each row shows when it was last edited next to a preview of the note or the
  strength of the password. Locked notes never show their content in the list.
- Note, checklist, reminder and recording editors share a refreshed design: borderless titles, a
  floating format bar at the bottom of text notes, round checkboxes and a progress bar in
  checklists, chips instead of radio lists in reminders, and a larger timer with clearer controls
  in recordings.
- Vault PINs can have 4 to 8 digits; existing 4-digit PINs keep working. After each round of five
  wrong PINs the wait grows from 30 seconds to 1, 5 and 15 minutes, up to 1 hour, and a correct PIN
  resets it.
- The vault's biometric prompt only accepts strong (class 3) biometrics. The device PIN, pattern or
  password is offered only when no strong biometric is enrolled, so nobody loses access; on
  Android 10 the previous biometrics keep working alongside it. Biometric protection can only be
  set up with enrolled biometrics.
- Voice Tools mode and the Expenses tabs, transaction type, search filter and category type
  selectors share one style: each option shows an icon and its label, without the check mark.
- The READMEs show the Origin Tech featured badge. No user-visible change.
- The agent harness turns its conventions into deterministic checks: custom ktlint rules with a
  baseline, Claude Code guard hooks and versioned agent skills. No user-visible change.

### Security
- Files created when sharing a single password are removed from the app cache on the next share or
  app start.

## [3.21.8] - 2026-12-04

### Changed
- Games share one flat, tonal design: boards and tiles drop their borders, restart stays in the top
  bar, and the 2048 palette follows the accent color. Memory style, Hangman category and Snake mode
  appear as chips above the score so long names are no longer cut off.
- Snake keeps its board corners visible and draws walls as a solid edge and wraparound as a dashed
  edge. The Breakout arena fits the screen and its paddle controls sit higher.
- QR history opens in the searchable dialog: filter entries by content, open or delete each one, and
  clear the history after confirming.
- Share options, vCard photo options, contact accounts and the remaining option pickers use the same
  sheet style as Settings, with icons. Sharing a contact as a QR code opens a sheet.

## [3.21.7] - 2026-12-02

### Added
- Public Holidays: tap today or a future day in the calendar to create a reminder for that date. It
  is saved as a reminder note, and reminders are marked in the month grid and listed in the agenda.
  Locked reminders show a generic label and still ask for authentication before opening.
- One-off reminders can repeat on a custom interval, such as every 2 days, every 3 weeks or every
  6 months. Backups keep the interval.
- Settings › Personalization › Transition style adds Shared axis, Fade through, Cube and Stack.

### Fixed
- Flip, Rotate, Reveal and Zoom transitions now show the 3D card flip, rotation, circular reveal and
  blur their names describe. Scale, Shrink, Expand, Elastic and Wave cross-fade instead of
  overlapping two opaque screens. The Spanish label for Reveal is corrected.

## [3.21.6] - 2026-12-02

### Added
- Settings › Personalization › App icon offers twelve phone-themed launcher icons besides the
  classic one, all with a monochrome layer for themed icons. The new icon is applied after leaving
  the app and never during a call, and dynamic shortcuts follow it.
- The dial pad collapses: swipe down from a digit to hide the keys and give contact suggestions more
  room, and swipe up from the call row to bring them back, in the Modern, Minimal and Retro styles.
  Accessibility services get expand and collapse actions.

### Changed
- Song transcription keeps successive phrases as separate lines, shows the current partial lyric and
  waits longer between phrases. On Android 13 and later, compatible recognition services return
  segments within one microphone session. Recognition stops when the screen leaves the foreground.
- On phones, Voice Tools switches between transcription and read-aloud with the app's segmented
  selector or by swiping between pages.
- `scripts/cloud-setup.sh` and SETUP.md document how to prepare Claude Code cloud sessions. No
  user-visible change.

## [3.21.5] - 2026-11-30

### Changed
- Search for contacts and select several favorites before applying the selection.
- Search by country name in the holiday calendar or by country name or calling code in the dialer.
- In read-only notes, the reminder action is labeled “View reminder”.

### Fixed
- Contacts without photos now show consistent initials across contact lists, calls and the favorites widget.
- Search fields in light glass dialogs have a clearer edge against white backgrounds.

## [3.21.4] - 2026-11-23

### Added
- The About screen offers voluntary contributions through Bre-B in Colombia. Scan the QR code or
  copy the payment key in either edition. Community also offers international contributions through
  GitHub Sponsors.

### Changed
- Opening search gives haptic feedback. Expense transactions use the same search bar as Notes.
- Tool Order presets have clearer text contrast.
- Store screenshots have been refreshed in all five languages.

### Fixed
- Rotating the device after launching Fun Phone from a widget or shortcut keeps the current screen.
- Background contact lookups skip unavailable data when permission is missing, preventing permission
  prompts from appearing over other apps.

## [3.21.3] - 2026-11-20

### Added
- Contact details list the contact's SIP addresses. Tapping one places a `sip:` call through a
  calling account that supports SIP, such as one registered by a SIP app that works with the system
  dialer; with several such accounts the account picker opens, and with none a message explains
  that no account supports SIP. Fun Phone still has no SIP stack of its own.
- The spam filter has new rules, all off by default and evaluated only on the device: block spoofed
  numbers whose caller ID fails the carrier's verification (Android 11 and later), block numbers
  that match one in the profile except for the last four digits (saved contacts still ring), and,
  for numbers not in contacts, ring silently instead of rejecting, allow numbers called in the last
  30 days and allow a number that calls again within 15 minutes.

### Changed
- When a call brought Fun Phone up from another app, the app moves to the background once no call
  is left, so the user returns to where they were. Calls started from Fun Phone keep returning to it.
- Tool descriptions in the Tools tab and the About links use the same text style and monochrome
  icons as Settings.
- Lint warnings are cleared and the lint ratchet allows at most 10 warnings. No user-visible change.

### Fixed
- With answering or declining with the volume keys on, a call ringing while another app was open
  only showed the heads-up notification and the key went to that app. The full-screen incoming
  call screen now opens in that case, so the key reaches Fun Phone.
- Every `+1` number was labelled as Canada. North American numbers now resolve by area code and
  other shared dial codes resolve to their main country, and the phone field no longer flips back
  to Canada while editing.
- Cancelling the profile creation form reopened it. The form now replaces the profile screen, and
  cancelling returns to where the profile was opened.
- With Android Auto or a Bluetooth car kit connected, calls moved back to the earpiece shortly after
  Telecom routed them to the car. The app no longer forces a default route, and routes picked on
  the car, a headset or the system are kept.

## [3.21.2] - 2026-11-19

### Added
- An opt-in Calls setting, next to answering with volume up, declines a ringing call when the
  volume down key is released. Both keys only act while a call is ringing and their setting is on,
  and the setting is part of the settings backup; older backups keep it off.
- Creating a contact offers CardDAV address books such as DAVx5 besides the local account. Accounts
  are also read from the contacts provider and only kept when their sync adapter supports uploading,
  so read-only accounts such as Signal or WhatsApp stay out.

### Changed
- Animation speed is a slider in 50 ms steps from off to 1200 ms, with quick presets. Existing
  Fast, Normal, Slow and Off settings and backups keep their durations.
- Changing the theme mode or dark style reveals the new theme in a circle from the tapped option,
  across the main window and any open sheet. It follows the animation speed and is off when
  animations are off.
- The call history groups each day's calls in one card under a left-aligned day title. Saved
  contacts show their photo or initials, unknown numbers a neutral avatar, missed calls use the
  error color, the time moves to the trailing edge and the call button has a 48 dp target.
- Tool names in the Tools tab are semi-bold, and the Minimalist and Retro theme styles now have a
  description in the style picker.
- The PRD describes the current module layout, locales and features. No user-visible change.

### Fixed
- In landscape the in-call avatar covered the name, number and timer, and the keypad cut off the
  `* 0 #` row. Landscape now shows the caller on the left and the controls on the right, short
  windows open the keypad, More and audio route sheets fully expanded and scrollable, and side
  cutouts and navigation bars are respected.
- The contacts library turned contacts saved to an account it could not see into local contacts.
  Inserts now go to the chosen writable account and fall back to local only for a stale default.

## [3.21.1] - 2026-11-19

### Changed
- The add and edit contact form follows the contact details design: neutral icons beside each
  field, dividers with section headers, pickers as detail rows, an Add/Change photo text button and
  a fixed Cancel/Save bar. The name error only shows after the name is edited.
- Pomodoro drops its cards for a thin ring with tabular digits, a cycle indicator, inline metrics
  and labelled round controls.
- The profile screen matches contact details: the shared header, labelled quick actions for call,
  WhatsApp and email, and divided list rows with long press to copy.
- The games scoreboard shows the favorite game instead of the best streak, which did not say which
  game it belonged to.
- Every more options button gives haptic feedback.
- The README media is refreshed and the README documents the module layout. No user-visible
  change.
- The Google Play short and full descriptions are rewritten in all five languages to list the
  current features, with the privacy disclosures in one closing paragraph.
- Pull request checks run only for the Gradle modules a change affects, and CI now runs the unit
  tests of every library module. No user-visible change.

### Fixed
- Leaving the password editor with back kept the unsaved edits and restored them on the next visit.
  Going back now discards the draft; only Save writes the entry.
- Read-only contact tags looked disabled and sat below the tag icon. They now use full-contrast text
  and line up with the other detail rows.

## [3.21.0] - 2026-11-18

### Changed
- Contact details drop the stacked cards for a flat list. The header shows the photo, name, company
  and labelled quick actions (Call, Message, WhatsApp, Email, Favorite); contact info, about,
  websites, tags and recent activity follow as sections, and Share, Block and Delete close the list.
  Tapping a number calls it, each number has a message shortcut and long press still copies.
- The games catalog looks like a retro arcade: each game is an arcade cabinet card with its art and
  record, a scoreboard shows games played, best streak and games tried, and recent games come first
  in a carousel. Instructions, setup and options dialogs share the arcade header. The same ten games
  and saved stats are kept.
- The About screen is redesigned around the open source project, with links to the repository,
  issues, releases, contributing guide and license, and a shorter version card. The onboarding
  welcome step has a new hero, three value propositions and a note that no account is needed.
- The tools list is one outlined card with monochrome icons, and the paint controls fit in a single
  row of tool icons that open their options.
- The "Lock the whole app" switch moves from the backup sheet to Security and privacy.
- The theme, generic Compose components, Room database, settings DataStore, encryption and PIN code,
  shared resources and generic utilities now live in the `:core:designsystem`, `:core:database`,
  `:core:datastore`, `:core:security`, `:core:ui` and `:core:common` Android library modules, and
  contacts, the dialer, settings, widgets, games, expenses, notes, QR, the vault and the tools live
  in `:feature:contacts`, `:feature:dialer`, `:feature:settings`, `:feature:widgets`,
  `:feature:games`, `:feature:expenses`, `:feature:notes`, `:feature:qr`, `:feature:vault` and
  `:feature:tools`, with shared Gradle setup in `build-logic` convention plugins. No user-visible
  change.
- Each feature module now owns its strings and their Spanish, German, French and Portuguese
  translations; `:core:ui` keeps only the strings that several modules share. The localization gate
  checks every module and rejects a string name declared in two modules. No text changes.
- `:app` uses an application convention plugin, shared components read the accent bar style from
  the theme instead of the settings view model, call history no longer depends on the contacts
  module, and the Baseline Profile was regenerated for the new modules. No user-visible change.

### Fixed
- Google Play hid the app from landscape-only devices because the photo crop screen is locked to
  portrait. The app now declares portrait screens as optional.
- The dialer suggested a contact for a short number by treating its first digits as a calling code:
  typing 30122 showed a contact saved as 122. Calling codes are now only stripped when at least seven
  digits remain.

## [3.20.8] - 2026-11-18

### Added
- Recent calls and Monthly expenses home screen widgets. Recent calls lists the latest calls with
  call-back buttons; Monthly expenses shows this month's spending, income and budget progress, and
  hides amounts when sensitive sections are locked.
- The password manager's Website field has a picker of common services (streaming, email and
  social, shopping and payments, gaming and developer). Picking one fills the address and, when
  empty, the account name. Known services also suggest the entry in their Android apps and related
  sign-in domains when autofilling; only exact matches fill without asking.

### Changed
- The favorites widget now uses Jetpack Glance like the other widgets: it follows Material You
  colors, light and dark mode, and adapts its columns to the widget size.
- All widgets use the system widget corner radius, show a localized name and preview in the widget
  picker, and refresh when their data changes and after the app restarts.
- Personalization options apply instantly again from their own sheets, without the preview and
  Apply step. Theme and accent changes crossfade; font size and list density keep their sliders.

### Fixed
- Widgets and background work failed in release builds because R8 removed the WorkManager input
  merger constructor.
- The notes widget did not refresh after notes changed, and its "+" button opened the notes list
  instead of a new note.
- Creating a new note from a shortcut while another note was open showed an empty editor.
- Settings sheets with long lists, such as font type or accent color, could bounce endlessly at the
  top of the screen after a fast upward swipe.
- Missed calls showed two notifications: Fun Phone's and the system "Call Management" one. Fun Phone
  now handles the system missed-call request itself, adds Call back and Message actions, clears the
  system missed-call count when the notification is opened or dismissed.
- The phone could keep ringing and vibrating after a call was missed, declined or hung up by the
  caller. The ringtone and vibration now belong to the call itself and stop as soon as it stops
  ringing, including when the app is in the background or its process is stopped.
- Ringing and vibration stopped when leaving the incoming call screen while the call was still
  ringing. They now continue until the call is answered, declined or missed, and the volume or
  power button silences them as on other dialers.
- The incoming call notification disappeared after unlocking the phone without answering. It now
  stays visible with Answer and Decline for the whole ringing period, opens the incoming call screen
  when tapped, and shows over the lock screen as a full-screen call.
- Declining a call on the lock screen briefly opened Fun Phone over the lock screen.
- Declined calls and calls answered on another device showed a missed call notification.
- A ringing call during another call plays the call waiting tone instead of the full ringtone.
- Missed and ongoing call notifications used the incoming call icon; they now show the standard
  missed call and call icons.
- The app icon looked blurry in grouped notifications and as a themed icon. It now has a simplified
  monochrome layer.

## [3.20.7] - 2026-11-17

### Fixed
- Filling a saved login from the password manager into another app no longer crashes on Android 15+
  or in dark mode: `Theme.Contacts` now extends an AppCompat theme in every configuration.

### Changed
- The profile screen shows a fixed "Your profile" title instead of "Profile of <first name>".
- `RELEASING.md` documents the release process for Google Play, GitHub Releases and F-Droid, and
  `scripts/release.sh` builds and verifies both artifacts from a clean checkout of the release tag.

## [3.20.6] - 2026-11-17

### Added
- Fun Phone is open source under GPL-3.0.
- Signed `community` release APKs for GitHub Releases and Obtainium, using a dedicated
  `COMMUNITY_RELEASE_*` key. Without it the build stays unsigned for F-Droid.
- Fastlane metadata (`fastlane/metadata/android`) generated with the Play listing export.

### Changed
- Release APKs no longer embed the encrypted Google dependency metadata block (the Play bundle
  keeps it), as F-Droid's scanner requires.
- The `community` release reports a plain `versionName` (for example `3.20.6`).
- The `community` build scans QR codes with ZXing and no longer ships ML Kit, Google Play Services,
  Play Core or Firebase classes. The `play` build keeps ML Kit.

### Removed
- The unused ML Kit text recognition dependency.

## [3.20.5] - 2026-11-16

### Added
- Dialer: when the typed digits match exactly one contact, show it as a chip that calls it.
- Ship a Baseline Profile (startup and core journeys) with `profileinstaller`, plus a
  `:baselineprofile` generator and macrobenchmark module.

### Fixed
- History no longer crashes when a local recent and a system call-log entry share the same id;
  selection and deletion now target the right source.
- Contacts re-aggregated by a sync adapter (e.g. WhatsApp) keep working for edit, favorite and
  delete without restarting the app.
- Dialer: the country chip always shows the flag and calling code, opens the country picker and
  preselects the device country; short service numbers are dialed without the calling code.

### Changed
- Raise the minimum supported version to Android 10 (API 29) and remove the Android 9 fallbacks for
  default-dialer requests, call direction, emergency numbers, gallery saves and cursor tinting.
- Add Settings › Glass effects (Automatic/On/Off). Automatic gives full Modern glass to devices that
  declare media performance class 12+, blur without refraction to 6 GB+ RAM devices, and solid
  tonal bars below that.
- Give the Gradle and Kotlin compiler daemons 3 GB heaps so clean CI builds no longer run out of memory.
- Add social-network home previews, validated profile links, load/error/retry states and browser fallback.
- Let core lists and Settings scroll behind transparent protected status bars; strengthen neutral surface contrast.
- Lock protected sessions immediately on background/screen off; defer vault decryption until authentication.
- Migrate legacy PIN verifiers after successful unlock, with salted PBKDF2 and durable attempt limiting.
- Encrypt restorable password/protected-note drafts and mark password clipboard copies sensitive.
- Preserve encrypted checklist, reminder, recording and protected-expense drafts across re-auth;
  resume vault document selection only after authentication, without changing backup formats.
- Exit normally on Back without killing the process or its active call services.
- Align the companion site's privacy disclosures, accessibility, local fonts and dependency security.


## [3.20.2] - 2026-11-08

Local release candidate; Play publication and delivered-build validation remain pending.

### Added
- Modern appearance with a one-time migration that preserves existing preferences.
- Glass navigation and circular Modern action buttons, compact-first headers with reachable actions,
  persistent scrolling search bars, and draft appearance previews.
- Six accent seeds and local variable Inter/Manrope font weights.

### Changed
- Preserve tab/header positions and secondary navigation history, including backward transitions.
- Adapt shared controls to large text and retain solid backdrop fallbacks for protected/limited devices.
- Highlight the selected Modern dock icon and label with the chosen accent, keeping press feedback rounded.

### Fixed
- Prefill the dialer immediately from external telephone links, including cold starts and repeated links.
- Keep route and phone input in one navigation update; retain edits across configuration changes
  without persisting the number in saved-state bundles or placing a call automatically.
- Preserve international `+` prefixes while editing and avoid adding a second country code.

### Play Store notes

#### en-US

• Meet Modern: scrolling titles and search, glass navigation and a new floating action button.
• Personalize with six new colors, improved fonts and a preview before applying changes.
• Enjoy smoother navigation and improved large-text layouts.
• Fixed phone links: the number now appears immediately in the dialer.

#### es-419

• Estrenamos Moderno: títulos y búsqueda que acompañan el scroll, navegación de cristal y un nuevo botón flotante.
• Más personalización: seis colores nuevos, fuentes mejoradas y vista previa antes de aplicar.
• Navegación más fluida y mejor adaptación al tamaño del texto.
• Corregimos los enlaces de llamada: el número aparece directamente en el marcador.

#### de-DE

• Neuer Stil Modern: scrollende Titel und Suche, Glasnavigation und eine neue schwebende Aktionstaste.
• Mehr Personalisierung: sechs neue Farben, verbesserte Schriften und eine Vorschau vor dem Anwenden.
• Flüssigere Navigation und bessere Darstellung großer Texte.
• Telefonlinks korrigiert: Die Nummer erscheint jetzt sofort im Wählfeld.

#### fr-FR

• Découvrez Moderne : titres et recherche au défilement, navigation en verre et nouveau bouton flottant.
• Personnalisez avec six nouvelles couleurs, des polices améliorées et un aperçu avant application.
• Navigation plus fluide et meilleure adaptation aux grands textes.
• Liens téléphoniques corrigés : le numéro apparaît immédiatement dans le composeur.

#### pt-BR

• Conheça Moderno: títulos e busca que acompanham a rolagem, navegação de vidro e novo botão flutuante.
• Personalize com seis novas cores, fontes aprimoradas e prévia antes de aplicar.
• Navegação mais fluida e melhor adaptação a textos grandes.
• Links de chamada corrigidos: o número aparece imediatamente no discador.

## [3.18.6] - 2026-09-04

### Changed
- Refreshed the contact photo, avatar, and incoming-call background selectors to match the current
  Settings sheet design.
- Simplified Paint shape controls so shapes are resized directly with pinch-to-zoom.

### Fixed
- Prevented contact refreshes from deleting an incoming-call background while it is still being
  copied, so valid gallery and camera images can be applied reliably.

### Play Store notes

#### en-US
• Add birthdays to contact profiles and improve holiday and calendar browsing.
• Improve incoming calls, custom backgrounds, contact-photo loading, and update feedback.
• Refresh Settings, Expenses, Paint, Favorites, Pomodoro, Voice, and contact photo selectors.
• Resize Paint shapes directly with pinch-to-zoom through a simpler toolbar.
• Improve sheets, interactions, and local processing of private data.

#### es-419
• Añade cumpleaños a los perfiles y mejora la navegación de festivos y calendarios.
• Mejora las llamadas entrantes, los fondos personalizados, la carga de fotos y la confirmación al actualizar contactos.
• Renueva Ajustes, Gastos, Pintura, Favoritos, Pomodoro, Voz y los selectores de fotos y avatares.
• Ajusta las formas en Pintura con el gesto de pellizcar y una barra más simple.
• Mejora las hojas, las interacciones y el procesamiento local de datos privados.

#### de-DE
• Geburtstage in Kontaktprofilen und bessere Navigation durch Feiertage und Kalender.
• Verbesserte eingehende Anrufe, Anrufhintergründe, Fotoladevorgänge und Rückmeldungen bei Kontaktupdates.
• Überarbeitete Ansichten für Einstellungen, Ausgaben, Paint, Favoriten, Pomodoro, Sprache und Fotoauswahl.
• Formen in Paint lassen sich über eine einfachere Leiste direkt per Zwei-Finger-Zoom skalieren.
• Verbesserte Sheets, Interaktionen und lokale Verarbeitung privater Daten.

#### fr-FR
• Ajout des anniversaires aux profils et meilleure navigation dans les jours fériés et calendriers.
• Amélioration des appels entrants, arrière-plans, photos et confirmations de mise à jour des contacts.
• Nouvelles interfaces pour les réglages, dépenses, peinture, favoris, Pomodoro, voix et sélecteurs de photos.
• Redimensionnement des formes dans Peinture par pincement avec une barre simplifiée.
• Meilleures feuilles, interactions et traitement local des données privées.

#### pt-BR
• Adicione aniversários aos perfis e melhore a navegação por feriados e calendários.
• Melhore chamadas recebidas, fundos personalizados, fotos e confirmações ao atualizar contatos.
• Renove Configurações, Despesas, Paint, Favoritos, Pomodoro, Voz e os seletores de fotos.
• Redimensione formas no Paint com gesto de pinça e uma barra mais simples.
• Melhore folhas, interações e o processamento local de dados privados.

## [3.18.5] - 2026-09-03

### Added
- Dedicated checklist item editing with copy and completion controls.
- Month-based holiday and selected-calendar event browsing.
- Round or square card styles for Favorites.
- User-requested social and website previews through the approved HTTPS WebView path.

### Changed
- Refreshed Settings, contact editing, photo tools, Expenses, Pomodoro, and Voice screens.
- Added bounded image processing for imported contact photos and Paint content.
- Improved incoming-call background handling, contact-photo loading, and contact update feedback.
- Made holiday and calendar browsing read-only while adding birthday details to contact profiles.

### Play Store notes

#### en-US
• Add birthdays to contact profiles and improve holiday and calendar browsing.
• Improve incoming-call handling, contact-photo loading, and contact update feedback.
• Refresh Settings, Expenses, Paint, Favorites, Pomodoro, and Voice screens.
• Improve sheets, interactions, and local processing of private data.

#### es-419
• Añade cumpleaños a los perfiles y mejora la navegación de festivos y calendarios.
• Mejora las llamadas entrantes, la carga de fotos y la confirmación al actualizar contactos.
• Renueva Ajustes, Gastos, Pintura, Favoritos, Pomodoro y Voz.
• Mejora las hojas, las interacciones y el procesamiento local de datos privados.

#### de-DE
• Geburtstage in Kontaktprofilen und eine bessere Navigation durch Feiertage und Kalender.
• Verbesserte eingehende Anrufe, Fotoladevorgänge und Rückmeldungen beim Aktualisieren von Kontakten.
• Überarbeitete Ansichten für Einstellungen, Ausgaben, Paint, Favoriten, Pomodoro und Sprache.
• Verbesserte Sheets, Interaktionen und lokale Verarbeitung privater Daten.

#### fr-FR
• Ajout des anniversaires dans les profils et meilleure navigation dans les jours fériés et calendriers.
• Amélioration des appels entrants, du chargement des photos et du retour après mise à jour des contacts.
• Nouvelles interfaces pour les réglages, dépenses, peinture, favoris, Pomodoro et voix.
• Meilleures feuilles, interactions et traitement local des données privées.

#### pt-BR
• Adicione aniversários aos perfis e melhore a navegação por feriados e calendários.
• Melhore chamadas recebidas, carregamento de fotos e confirmação ao atualizar contatos.
• Renove Configurações, Despesas, Pintura, Favoritos, Pomodoro e Voz.
• Melhore folhas, interações e o processamento local de dados privados.

## [3.17.10] - Unreleased

### Added
- A typed diagnostic-event facade and regression guards that reject direct Android logging and
  stack-trace printing outside the sanitized implementation.

### Changed
- Debug diagnostics now emit content-free event identifiers, while release builds discard them;
  names, numbers, URIs, note content, call handles, credentials, and exception messages are no
  longer written by production logging paths.
- Moved speed-dial configuration and contact-picker presentation out of the oversized Settings
  screen; the extracted UI now consumes immutable values and explicit callbacks instead of feature
  ViewModels.
- Decoupled shared selection, theme, color, and switch components from settings state ownership;
  preference dialogs now use one explicit route and immutable presentation inputs.

## [3.17.9] - Unreleased

### Changed
- Closed the Android Lint correctness debt and made zero lint errors a release gate.
- Kept Room schema version 29, legacy migration fixtures, local backup formats, and PIN/biometric
  authentication contracts unchanged.
- Merged the lint closure work package through PR #62 without creating a standalone Play update.
- Moved call-banner contact lookup and holiday dependencies behind injected domain boundaries.
- Made call notification permission and channels part of dialer onboarding and Phone Status readiness.

### Fixed
- Removed the unavailable Telecom missed-call cancellation API and added the API 28–30 phone-number
  comparison fallback.
- Replaced Compose resource reads tied to `LocalContext.current` with configuration-aware resources.
- Restored reliable access to active calls through incoming and ongoing `CallStyle` notifications,
  exact in-call navigation, foreground restoration, and persistent in-app controls.
- Unified the ongoing-call foreground-service lifecycle and refreshed mute and speaker actions from
  the current Telecom state.
- Prevented a late ongoing `CallStyle` refresh from crashing after answering on the lock screen while
  Fun Phone transitions back to its in-call UI.
- Deferred ongoing-service shutdown until a pending foreground start completes, preventing Android's
  foreground-service timeout during the same lock-screen transition.

## [3.17.8] - 2026-08-14

### Added
- A focused ktlint guard that reports unused Kotlin imports locally and in CI.

### Changed
- Restored the stable pre-refactor application baseline while preserving the existing Room,
  backup, PIN, and biometric contracts.
- Aligned history search with the contacts search field and focused it immediately when opened.
- Dependency updates return to deliberate manual review instead of automated Dependabot pull
  requests.

### Fixed
- Removed unused Kotlin imports and restored source-format compliance for the release branch.

## [3.17.6] - 2026-08-03

### Added
- A one-time, localized network disclosure before the public-holidays tool contacts Nager.Date.

### Changed
- Restored the optional HTTPS public-holiday lookup with bounded responses, timeouts and an
  in-memory country/year cache. Contacts, calls and calendar entries are never included.

### Fixed
- Restored the previous launcher artwork so the Android splash screen no longer shows the
  unintended generic phone icon.
- The holidays tool no longer crashes when checking connectivity without
  `ACCESS_NETWORK_STATE`; stale or mis-merged builds now show the offline state instead.

## [3.17.5] - 2026-08-01

### Added
- Respectful Play In-App Review eligibility after three connected calls on three distinct days,
  only while Fun Phone is the default dialer, with a 180-day local cooldown.
- Unit coverage for Android 9 call-direction fallback and review eligibility boundaries.

### Changed
- Both Play and Community builds now use a zero-collection architecture with no Internet
  permission, Firebase, analytics, advertising, remote photo storage, or embedded web previews.
- Contact photos share as local `content://` files through Android Sharesheet.

### Fixed
- Android 9 no longer calls the API 29-only `Call.Details.getCallDirection()` method when
  classifying disconnected calls.

### Removed
- Firebase Auth, Storage, Analytics, App Check, Google Services and the obsolete online holiday
  lookup from release runtime dependencies.

## [3.17.1] - 2026-07-27

### Added
- Search and scoped deletion for local call history.
- Non-destructive Room migrations from every exported legacy schema 2–7.
- Broader adaptive-layout, accessibility, contact CRUD, dialer-result, and biometric-state coverage.

### Changed
- Tool personalization now shows a Custom state and uses the configured accent color.
- Contact setup requests the complete permission contract needed to create and edit local contacts.
- Onboarding, authentication dialogs, and blocked-number management are safer at large font sizes and compact heights.

### Fixed
- Local contacts no longer use an unregistered Android sync-account sentinel.
- Biometric cancellation, failed attempts, and terminal lockout now produce distinct state transitions.

### Upgrade notes
- Version code 231 preserves the `com.bookverse.contacts` Play application ID and Room schema 29.
- Updating from 3.17.0 does not introduce a schema change or remove additional user data.

## [3.17.0] - 2026-07-24

### Added
- Community and Play distribution boundaries with explicit Firebase adapters.
- Simplified onboarding, limited mode recovery, Phone Status diagnostics, and configurable tool presets.
- Focused UI, domain, migration, reminder, widget, and benchmark coverage.

### Changed
- Calls and contacts now lead the product hierarchy across onboarding, listing, and release documentation.
- Notification, receiver, widget, navigation, and high-risk UI paths were made more deterministic and testable.
- Database upgrades no longer use a destructive fallback.

### Removed
- Academic Management UI, navigation, persistence logic, resources, dependency, and Room tables.

### Upgrade notes
- Version code 230 preserves the `com.bookverse.contacts` Play application ID.
- The verified 28→29 migration removes only Academic Management tables and preserves representative notes and expense data.
- Explicit non-destructive migrations now preserve available notes, checklists, history, favorites,
  reminders, and recordings when upgrading directly from exported database schemas 2–7.
- Users upgrading from 3.16.5 keep app preferences and non-academic Room data; Android Contacts Provider data remains outside the app database.

---

### Added
- 🎉 Fun Phone adoptó GPL v3 y preparó su publicación FOSS reproducible.
- CI/CD pipelines with GitHub Actions
- Automated release builds with keystore security
- PR validation with code quality checks
- `CONTRIBUTING.md` — Guía completa de contribución para la comunidad
- `CODE_OF_CONDUCT.md` — Código de conducta (Contributor Covenant v2.1)
- `SECURITY.md` — Política de reporte responsable de vulnerabilidades
- `PRIVACY.md` — Política de privacidad detallada (datos locales vs. Firebase)
- `TRADEMARK.md` — Política de uso de marca "Fun Phone" y assets gráficos
- `SETUP.md` — Guía paso a paso para configurar el entorno de desarrollo
- `.github/ISSUE_TEMPLATE/` — Templates para bug reports y feature requests
- `.github/PULL_REQUEST_TEMPLATE.md` — Template de PR con checklist
- `.github/FUNDING.yml` — Configuración de GitHub Sponsors
- `.github/CODEOWNERS` — Asignación automática de reviewers
- `google-services.json.example` — Plantilla de Firebase para contribuidores
- `gradle.properties.example` — Plantilla de Gradle sin credenciales

### Changed
- Licencia cambiada de MIT a **GPL v3** para mayor protección del código
- `README.md` actualizado con badges FOSS, documentación de comunidad y guía de setup
- `.gitignore` actualizado para excluir `google-services.json` y `gradle.properties`
- Sección de "Primeros Pasos" en README actualizada (sin credenciales expuestas)

### Security
- Removidas credenciales placeholder de `gradle.properties` del repositorio
- `google-services.json` excluido del control de versiones
- Archivos `.example` creados como plantillas seguras para contribuidores

### Removed
- Academic Management UI, navigation, persistence logic, localized resources, and Apache POI dependency.
- Academic Room tables through a targeted 28→29 migration that preserves unrelated app data.
- Backup en la nube de notas y contraseñas (Firebase Storage) — el código no estaba conectado a la UI
- `BackupRepository`, `BackupViewModel`, `BackupModels`, `BackupValidator` y la dependencia `firebase-firestore-ktx` (no se utilizaba en ningún archivo de código)

---

## [3.12.9] - 2024-12-16

### Added
- Comprehensive CI/CD setup with GitHub Actions
- Three workflows: Android CI, PR Checks, and Release builds
- Automated artifact uploads and GitHub Releases
- Security-focused release signing with encrypted secrets
- Helper script for setting up release credentials
- Detailed CI/CD documentation and guides

### Changed
- Updated build configuration to prevent accidental release builds without valid keystore
- Improved Gradle task guards for release variants
- Enhanced security model for CI/CD pipelines

### Fixed
- CI build failures due to missing release credentials
- Workflow errors when building release variants in CI

### Documentation
- Added `.github/CI_CD_GUIDE.md` with complete setup instructions
- Added `.github/CI_CD_OVERVIEW.md` with visual workflow diagrams
- Added `.github/workflows/README.md` with quick reference
- Added `keystore.properties.example` template
- Updated main README with CI/CD badges and setup info

---

## [3.12.0] - 2024-12-01

### Added
- Academic Management module (Gestión Académica)
- Course tracking with CRUD operations
- Assignment management with due dates
- Grade calculator with weighted averages
- Schedule viewer with conflict detection
- Study statistics and analytics
- Material 3 redesign for academic screens

### Changed
- Updated Room database to version 12
- Improved navigation with academic section
- Enhanced Material 3 theming system

### Fixed
- Various UI inconsistencies in dark mode
- Performance improvements in lazy lists

---

## [3.11.0] - 2024-11-15

### Added
- Menstrual calendar with cycle tracking
- Expense manager with budget tracking
- Enhanced paint studio with more brushes
- New mini-games: Memory Match, Tic-Tac-Toe

### Changed
- Migrated all screens to Jetpack Compose
- Updated to Compose BOM 2025.04.00
- Improved app startup performance

### Fixed
- Crash on some devices with ML Kit
- QR scanner reliability improvements

---

## [3.10.0] - 2024-10-20

### Added
- Voice utilities (Speech-to-Text, Text-to-Speech)
- Public holidays API integration
- Calendar integration
- Widget system for favorites

### Changed
- Updated Firebase SDKs to latest versions
- Improved encryption with Tink 1.18
- Enhanced biometric authentication

### Fixed
- Memory leaks in some ViewModels
- Contact sync issues

---

## [3.9.0] - 2024-09-15

### Added
- Password manager (Vault) with encryption
- QR code generator and scanner
- Paint studio for drawing
- Initial game suite (Snake, 2048, Minesweeper)

### Changed
- Complete UI overhaul with Material 3
- Migrated to Jetpack Compose for all new features
- Updated minimum SDK to 28 (Android 9)

### Security
- Implemented Tink encryption for sensitive data
- Added biometric authentication for vault
- Enhanced Firebase App Check integration

---

## [3.8.0] - 2024-08-01

### Added
- Notes with rich text support
- Audio recording in notes
- Reminder system with AlarmManager
- Import/Export functionality

### Changed
- Improved search performance
- Better dark mode support
- Updated to Material 3 components

---

## [3.7.0] - 2024-07-01

### Added
- Contact management with Contacts Provider integration
- Call history and dialer
- Favorites system
- vCard import/export

### Changed
- Initial architecture with MVVM + Repository pattern
- Room database for local storage
- Firebase integration for backups

---

## Version Format

Version numbers follow this pattern: `MAJOR.MINOR.PATCH`

- **MAJOR**: Breaking changes or major new features
- **MINOR**: New features, backwards compatible
- **PATCH**: Bug fixes, minor improvements

Build numbers increment with each release.

---

## Links

- [GitHub Releases](https://github.com/Moncada25/fun-phone/releases)
- [Documentation](.github/CI_CD_GUIDE.md)
- [Contributing Guidelines](CONTRIBUTING.md)
