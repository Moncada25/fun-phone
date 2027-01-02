# Default-dialer compatibility and telecom regression matrix

**Roadmap ID:** FP-101
**Last reviewed:** 2026-07-24
**Status:** FP-101 complete; this matrix remains a recurring release gate
**Supported app range:** Android 10+ (`minSdk 29`)

This is the release gate for call-critical changes. A build or unit test alone cannot prove Telecom,
carrier, lock-screen, Bluetooth, or OEM behavior, so automated checks protect deterministic app
contracts while the device matrix records real calls. Do not mark a device row passed from unrelated
app testing.

## Compatibility decision

- Fun Phone supports Android 10 and newer when the device exposes Android Telecom/default-dialer
  roles and telephony capability.
- The reference automated environment is the latest stable/target AOSP or Pixel emulator.
- Release candidates also require one current physical Pixel/AOSP-class device and one non-Pixel
  OEM. Samsung is the priority additional OEM because its phone/lock-screen behavior is distinct;
  Motorola is the currently available non-Pixel smoke device.
- Android 14+ exercises the `CallEndpoint` audio path. Android 10–13 exercises the legacy
  `CallAudioState` path. Both are release-critical.
- Dual-SIM, hold/swap, carrier features, Bluetooth, and full-screen incoming UI always require
  physical-device evidence. Emulator-only success is insufficient.
- If an OEM blocks a documented Android capability, record the exact device/build, fallback, and
  user recovery path instead of silently weakening the default-dialer contract.

## Automated coverage map

| ID | Contract | Automated evidence | Current status |
| --- | --- | --- | --- |
| TEL-A01 | Dial/CALL/tel intent filters, Telecom service binding, ringing/UI metadata, locked incoming activity, phone-call FGS declarations | `scripts/verify-telecom-contract.sh`; packaged assertions in `TelecomManifestContractTest` | `DONE` locally on Android 15/17; `instrumented.yml` runs the packaged assertions on an Android 15 emulator, green since 2026-12-21 |
| TEL-A02 | Default-dialer role is the first activation requirement and permissions recover one at a time | `PhoneStatusRequirementTest` | `DONE` |
| TEL-A03 | Call repository state reaches ringing/active/ended without losing mute, duration, or route state | `InCallViewModelTest`, `UiCallEqualityTest` | `DONE` |
| TEL-A04 | System mute-state callbacks do not fight the preferred route | `CallControllerMuteTest` | `DONE` |
| TEL-A05 | Missed-call notification is immediate, bounded, and caller-thread disk-safe | `MissedCallDisplayNameTest`, `RuntimeIoStrictModeTest` | `DONE` on Android 15/17 |
| TEL-A06 | Answer/reject/end/hold/unhold/DTMF/swap invoke the intended platform `Call` operations | `TelecomCallActionsTest` exercises the production seam, including legacy reject fallback and ordered DTMF | `DONE` |
| TEL-A07 | Android 14+ endpoint selection and legacy audio-route fallback preserve the selected route | `TelecomCallActionsTest` covers every legacy route and modern endpoint mapping; hardware behavior remains TEL-M07 | `DONE` |
| TEL-A08 | Incoming notification appears and Telecom cleans up a cancelled synthetic call | `scripts/smoke-emulator-incoming-call.sh` refuses physical devices, temporarily assigns the role, simulates GSM, asserts notification/cleanup, and restores the previous dialer | `DONE` on Android 17 emulator; `instrumented.yml` runs it on an Android 15 emulator, green since 2026-12-21; full-screen policy/actions remain device-only TEL-M08/M09 |
| TEL-A09 | The app never forces a default route: system routing (car/Android Auto, Bluetooth, wired) wins, and an in-app pick is retried at most once until the system confirms it | `AudioRouteRequestPolicyTest` | `DONE` |
| TEL-A10 | The contact's ringtone plays instead of the default one, a silent contact only vibrates, and a sound that cannot play falls back to the default | `ContactRingtoneTest`, `CallRingerTest`; the audible result remains device-only TEL-M04 | `DONE` |
| TEL-A11 | A call without a contact ringtone uses the general one: the phone default, a chosen sound, silence, or with random ringtones on, one from the list that does not repeat the previous one; a contact's ringtone or silence wins, and a sound that cannot play falls back to the default | `RingtonePlaylistPolicyTest`, `RingtonePlaylistPreferencesTest`, `CallRingerTest`; the audible result remains device-only TEL-M04 | `DONE` |
| TEL-A12 | The call screen keeps an answered call, returns to it after a rejected second call, hands over to the app when another call is already there, and closes when no call is left | `CallScreenPolicyTest`, `CallScreenViewModelTest`, `CallNotificationAvailabilityTest` | `DONE` |
| TEL-A13 | With Full screen, the app leaves an incoming call to the call screen and only shows it itself when that screen is not open after 1.5 seconds | `IncomingCallTurnPolicyTest`; what is seen on screen remains device-only TEL-M03 | `DONE` |
| TEL-A14 | On Android 13+, a call that Do Not Disturb lets through rings with the phone's own ringer mode; any other call keeps the mode Android reports | `CallRingerTest`; the audible result remains device-only TEL-M03 | `DONE` |
| TEL-A15 | A blocked prefix or country matches with and without the country code and the trunk zero, never blocks a contact, a number whose contact lookup failed or an emergency number | `CallPrefixPolicyTest`, `CallScreeningPolicyTest`, `CallScreeningDefaultsTest`; the emergency check reads the platform list and remains device-only TEL-M11 | `DONE` |
| TEL-A16 | With filter hours on, the rules act only inside a range; a range that crosses midnight belongs to the day it starts and follows the current time zone, daylight saving included | `CallScreeningSchedulePolicyTest` | `DONE` |
| TEL-A17 | Turning the phone face down silences the ringer once without rejecting the call; a phone already face down keeps ringing, and the sensor is registered only while a call rings or vibrates | `FlipToSilenceDetectorTest`, `CallRingerTest`; the real movement remains device-only TEL-M12 | `DONE` |
| TEL-A18 | Remind me in the missed-call notification opens a prefilled reminder only from the app's own notification entry | `LaunchIntentTrustPolicyTest`, `CallBackReminderPolicyTest` | `DONE` |
| TEL-A19 | An incoming call from a number that is not a contact shows at most two facts from the call log and the carrier verification, without delaying the ringer; hidden numbers, internet addresses and an unreadable call log claim nothing | `CallerContextPolicyTest`, `CallerFactsLoaderTest`, `IncomingCallerFactsTest`; the notification and the timing remain device-only TEL-M14 | JVM tests `DONE`; the Compose test has not run yet |
| TEL-A20 | A filtered call is answered to Android first and its reason is saved afterwards, outside the service; a failed save changes nothing for the call, and a call seen by both services keeps one reason | `ScreenedCallRecorderTest`, `ScreenedCallsRepositoryTest`, `ScreenedCallsSchemaTest`, `ScreenedCallDaoTest`, `AppDatabaseMigrationTest` | JVM tests `DONE`; the database tests have not run yet |
| TEL-A21 | History shows the rule that stopped each call, never one reason for two calls; an always allowed number passes every rule except the blocked list, and blocking it removes it from the allowed ones | `ScreeningReasonMatcherTest`, `CallHistoryViewModelTest`, `HistoryScreeningPolicyTest`, `CallScreeningPolicyTest`, `CallScreeningDefaultsTest`, `BlockedNumbersViewModelTest`, `HistoryScreeningTest` | JVM tests `DONE`; the Compose test has not run yet |
| TEL-A24 | With two or more active SIMs, the incoming call, its notification and History name the SIM of each call by its slot and name, without delaying the ringer; with one SIM, an unknown account or names that don't tell the SIMs apart, nothing is shown | `SimLabelPolicyTest`, `CallNotificationIdentityTest`, `CallHistoryViewModelTest`, `IncomingCallerFactsTest`, `HistoryScreeningTest`; the real SIM slots remain device-only TEL-M18 | JVM tests `DONE`; the Compose tests have not run yet |

## Manual scenario matrix

Record `PASS`, `FAIL`, `BLOCKED`, or `N/A`, plus evidence in the device table. Every supported release
must cover TEL-M01–TEL-M10 on the primary physical device, and TEL-M11–TEL-M15 and TEL-M18 when the release changes those features. TEL-M05, TEL-M06, and TEL-M07 cannot be
signed off without the matching hardware/carrier setup.

| ID | Scenario | Required observation |
| --- | --- | --- |
| TEL-M01 | Default-dialer role grant, revoke, and re-grant | Phone Status reflects each transition; outgoing and incoming handling recover after re-grant |
| TEL-M02 | Outgoing call and remote hang-up, started from Fun Phone and from another app (contacts app, browser `tel:` link) while Fun Phone is in the background | Correct number/state, in-call UI opens full screen in both cases, the contact name shows without a number-first flash, duration, recents entry, and cleanup; from outside Fun Phone the call screen appears with no notification, splash or blank screen first, also when the SIM chooser is needed, and with the chosen background from the start; hanging up shows no notification or floating banner |
| TEL-M03 | Incoming answer from unlocked and locked screen, including volume up when enabled and each answer style (swipe, circle swipe, vertical swipe, buttons, press and hold) | Ringing UI/notification appears once, also with Fun Phone open on screen; answer reaches active audio call; from the full-screen call, answering fades into the active call on the same screen, with no splash, home screen or tab in between and the call background (preset, own image or contact image) still on screen throughout, and hanging up returns to the previous app or the lock screen |
| TEL-M04 | Incoming reject, including volume down when enabled, and unanswered/missed call | Reject does not answer; volume keys only act while ringing and only when their setting is on; missed notification and recents are correct with no duplicate system alert; a contact with its own ringtone, from the phone or included in Fun Phone, rings with it from the first second and repeats without a gap, one set to silent only vibrates, one whose sound file was deleted rings with the default, and the ringtone stays after toggling the contact as favorite; the ringtone chosen in Settings sounds for contacts without one and for unknown numbers, and Silent only vibrates; with random ringtones on, consecutive calls from contacts without a ringtone and from unknown numbers use different sounds, included and own, the user's own songs repeat until answered, and a contact with its own ringtone keeps it |
| TEL-M05 | Hold/unhold and two-call swap | Active/held states and controls match the carrier; swap changes the audible call |
| TEL-M06 | DTMF against a real IVR | Digits `0-9`, `*`, and `#` are received once and in order |
| TEL-M07 | Earpiece, speaker, wired, and Bluetooth routing | Selected route becomes audible, survives mute changes, and falls back safely on disconnect; with a car/Android Auto connected the call stays on the car and a route picked on the car screen sticks |
| TEL-M08 | Full-screen incoming call while locked/backgrounded; with the phone unlocked over another app, once with Pop-up and once with Full screen, leaving the call screen with Home and turning the screen off while it rings | UI appears under allowed system policy; unlocked, only the chosen one appears, the pop-up returns after Home, and turning the screen off does not light it again; otherwise notification fallback is actionable. After answering, Home and Back leave the ongoing notification, tapping it opens the in-call screen in Fun Phone with no second call screen behind it, and Add call opens the keypad |
| TEL-M09 | Notification answer/reject/end actions | Each action affects only the intended call and clears stale notifications |
| TEL-M10 | Recents, contact name, missed-call fallback, and process return | Call log is correct; a saved contact's name is on the incoming screen and notification from the first frame, taken from Telecom's own contact name when the system provides it and from the app lookup otherwise; a contact saved only on the SIM shows its name too; unavailable or slow contact lookup falls back to number and the name fills in later; reopening shows no ghost call; reopening Fun Phone from the launcher or Recents during an active call, or placing a call from a contact's details or another app, shows the in-call screen directly, with no call log or tab frame first, and the number under the name from the first frame |
| TEL-M11 | Spam filter by prefix or country and filter hours, with a real call from a number outside the contacts and one from a contact with the same prefix | The first is rejected and appears in History as blocked, also when the carrier delivers it without the country code; the contact rings; outside the filter hours both ring |
| TEL-M12 | Turn over to silence with the screen on, off and locked, and with the phone already face down when the call arrives | Turning it over stops sound and vibration, the call keeps ringing for the caller and can still be answered; the phone that was already face down rings; with the option off nothing changes |
| TEL-M13 | Remind me from a missed call and from History | The missed notification clears, the reminder opens with the name, the number and a time one hour later, nothing is saved until the user confirms, and the saved reminder arrives without extra buttons |
| TEL-M14 | Incoming call from a number without calls, from one that called this week, from one you called and from a contact, with Full screen and with Pop-up, unlocked and locked | The phone rings without waiting for the facts; they appear on the call screen and in the notification without a second alert, and match History; the contact shows none; after answering, the call works as before |
| TEL-M15 | A call stopped by each active rule, one silenced, one hidden and one from a blocked number; then Always allow this number and a second call, with and without the country code; then block that number | History shows the right rule for each call; the allowed number rings, and stops ringing once it is blocked; deleting the entry leaves no reason behind |
| TEL-M18 | On a phone with two active SIMs, receive a call on each one, unlocked and locked, with Full screen and with Pop-up, and make one from each; then turn one SIM off | The call screen and the notification name the SIM that rings, matching the slot in Android's settings, without a second alert; History shows the same SIM for each call, also for earlier ones; with one SIM active no label is shown |

## Required OS/OEM release rows

| Tier | Device / OS | Why | Required scenarios | Current evidence |
| --- | --- | --- | --- | --- |
| Legacy | AOSP emulator, Android 10/API 29 | Minimum SDK and legacy Telecom/audio path | TEL-M01–M04, M06, M08–M10 | TEL-A01 and TEL-A08 `PASS` in `instrumented.yml` since 2026-12-30; manual calls `PLANNED` |
| Permission transition | AOSP emulator, Android 12 or 13 | Legacy audio plus modern role/notification restrictions | TEL-M01–M04, M06, M08–M10 | `PLANNED` |
| Modern reference | Pixel/AOSP, latest stable target | `CallEndpoint`, current full-screen/FGS policy | TEL-M01–M10 | `PLANNED` |
| Forward target | Pixel emulator, Android 17/API 37 | Target-SDK compatibility before release | TEL-M01–M04, M06, M08–M10 | TEL-A01 packaged contract `PASS`; manual calls `PLANNED` |
| Non-Pixel physical | Motorola Android 15 | Available OEM smoke and real carrier/audio hardware | TEL-M01–M10 | TEL-A01 packaged contract `PASS`; manual calls `PLANNED` |
| Priority OEM | Samsung current supported Android | OEM lock screen, notifications, Telecom, Bluetooth | TEL-M01–M10 | `BLOCKED` until device access |

## Execution sheet: world-class dialer plan, 2026-12-21

Moto g34 5G, Android 15 (`V1UGS35H.75-14-6-2-6`, patch 2026-11-01), real SIM. App
`com.bookverse.contacts.community.debug`. The maintainer runs the rows once, on the final PR #128
build, when every phase of `docs/plans/2026-12-20-world-class-dialer.md` is implemented. Column A
keeps the rows already run on `main` at `ece4950` (3.22.10, before the Telecom move) as the
baseline. Reviewed on 2026-12-30 after merging `main` past 3.22.20: rows M02, M03, M04, M10 and APP
include what changed there (outgoing call screen, still background, ringtones, SIM contacts). Use a saved test contact that is also starred; write results as `PASS`, `FAIL` (with
what was seen), `BLOCKED` or `N/A`, never a number or a name.

| ID | Steps | Expected | A `ece4950` | Final build |
| --- | --- | --- | --- | --- |
| UPG | Install the final build over the installed one without uninstalling; open it without granting anything | Default dialer is still Fun Phone; Phone Status shows it and call screening as active (Android lets the default dialer screen calls, so its screening role stays empty) | — | `PASS` (2026-12-30, `23ba3390` over 3.22.20) |
| TEL-M01 | Make Fun Phone the default phone app from its Phone Status, which also turns on call screening; revoke by choosing another default phone app in system settings; return and check Phone Status; grant again; place one outgoing and receive one incoming call | Phone Status shows each change without restarting the app; both calls work after the re-grant | `PASS` | `PASS` 2026-12-30 (`a34288e6`). The outgoing call was placed and ended correctly but reached only the carrier message: the SIM had no credit |
| TEL-M02 | a) Call the test line from Fun Phone's keypad; let the other side hang up. b) With Fun Phone in the background, call from the system Contacts app. c) Tap a `tel:` link in the browser and call | Full-screen in-call UI in all three; contact name with no number-first flash; duration runs; one recents entry each; nothing left in the notification shade after hang-up; from b) and c) the call screen opens first, with its background and without a notification or splash before it | `PASS` | `PASS` 2026-12-30 (`a34288e6`) with one difference: from the keypad and from a browser link the call connects, the timer runs and the other side hanging up closes the screen with no notice left. From Google Contacts, which sends `ACTION_CALL` straight to Fun Phone, the number opens on the keypad and needs one more tap; `main` does the same |
| TEL-M03 | Receive calls with the screen unlocked and then locked. Repeat with each answer style in Settings (Slider, Circle, Swipe up, Buttons, Press and hold), and once with "When a call comes in" set to Full screen and "Answer with volume" on, answering with volume up. T6: turn on Do Not Disturb set to allow starred contacts and receive a call from the starred test contact | One ringing UI or notification per call; answering reaches an active call with audio both ways; from the full-screen call, answering fades into the active call on the same screen with the background still in place, and hanging up returns to the previous app or the lock screen; with Fun Phone open and Full screen, the call screen opens once, with no banner first. T6 is an observation: note whether the phone rings, vibrates or stays silent | — | `PASS` 2026-12-30 (`23ba3390`). T6: the phone stayed silent for a starred contact that Do Not Disturb lets through. Fixed the same day and checked on the phone: it rings and vibrates, and total silence stays silent |
| TEL-M04 | a) Reject from the ringing screen. b) With "When a call comes in" set to Full screen and "Decline with volume" on, reject with volume down; with it off, press volume down while ringing. c) Let a call ring out unanswered. d) Give the test contact a Fun Phone ringtone, then Silent. e) In Settings turn on random ringtones and receive two calls from an unsaved line | Reject never answers; volume down rejects only when its setting is on and only while ringing; one missed-call notification and one recents entry, no duplicate system alert; the contact's ringtone sounds from the first second, Silent only vibrates, and the two random calls sound different | — | `PASS` 2026-12-30 (`23ba3390`), with ringtones checked by ear |
| TEL-M05 | During a call, put it on hold and resume; receive a second call, answer, swap between them | Hold/active states and controls match the carrier; swap changes the audible call | — | `PASS` 2026-12-30 (`a34288e6`), with a second outgoing call to the carrier line: hold, resume, swap, and the held call comes back when the other ends |
| TEL-M06 | Call an IVR and press `0-9`, `*` and `#` when it asks | Every digit is received once and in order | — | `PASS` 2026-12-30 (`a34288e6`): the twelve keys were sent once and in order, and the other phone heard each tone; the carrier menu answered the keys pressed in a second call |
| TEL-M07 | During a call switch earpiece → speaker → earpiece; mute and unmute on each; connect Bluetooth headphones and pick them; turn them off mid-call; wired headset if available | The selected route is audible, survives mute changes, and falls back to the earpiece or speaker when Bluetooth disconnects | — | `PASS` 2026-12-30 (`23ba3390`): earpiece, speaker and Bluetooth; mute survives the change between earpiece and speaker; turning Bluetooth off mid-call falls back to the earpiece. No wired headset |
| TEL-M08 | a) With "When a call comes in" set to Pop-up, receive a call while locked and while another app is in front; repeat with Full screen. b) With Full screen and another app in front, leave the ringing screen with Home; on another call turn the screen off while it rings. c) Answer from the full screen, then press Home and Back, tap the ongoing notification and use Add call | Locked: full-screen incoming UI. Unlocked with another app: only the chosen one appears, and the pop-up buttons work. The pop-up returns after Home; turning the screen off does not light it again. The ongoing notification stays after Home and Back, tapping it opens the in-call screen with no second call screen behind it, and Add call opens the keypad | — | `PASS` 2026-12-30 (`23ba3390`) |
| TEL-M09 | Answer from the notification; on another call reject from it; during an active call end it from the ongoing notification | Each action acts only on its call; no stale call notification remains | — | `PASS` 2026-12-30 (`23ba3390`). With an unseen missed call, Motorola grouped both notices and hid Hang up and Mute. Fixed the same day and checked on the phone |
| TEL-M10 | Receive a call from the saved contact, one from an unsaved line and, if the SIM can store contacts, one from a contact saved only on the SIM; miss one; during an active call reopen Fun Phone from the launcher and from Recents; after hanging up, reopen it | Name on screen and notification from the first frame; unsaved shows the number; the SIM contact shows its name, also in recents; recents correct; reopening mid-call shows the in-call screen directly; no ghost call afterwards | — | `PASS` 2026-12-30 (fixed build): saved and SIM-only names from the first frame, also in recents; an unsaved line shows its number; one missed-call notice; reopening from the launcher and Recents |
| APP | Outside a call: contact list, search and the keypad, by number and by name with T9 digits, with the phone's own contacts and those on the SIM; call history (filters, load more, delete, select); block and unblock a number from history, contact details and Settings | The list opens without a visible wait; search and the keypad find the same contacts as before; history and blocking behave as in 3.22; the blocking message shows on the screen where the action was taken | — | `PASS` 2026-12-30 (`a34288e6`): contact list with SIM contacts, search, keypad by number and by name with T9 digits; history filter, selection and delete; blocking from history, contact details and Settings, where the message is seen after closing the sheet. Load more was not reached: the phone has 131 calls and a page holds 150 |

An earlier PR build was already installed over A on 2026-12-21 without uninstalling; `cmd role`
still listed Fun Phone as the dialer role holder afterwards. The UPG row is still run on the final
build, and it is the one that counts.

## Evidence record

For each run, append one row. Never include real phone numbers, contact names, screenshots containing
PII, or carrier-account identifiers.

| Date | App version/commit | Device/build | SIM/audio setup | Scenarios | Result | Sanitized evidence / issue |
| --- | --- | --- | --- | --- | --- | --- |
| 2026-07-24 | 3.16.5 / working tree | Pixel 9 Pro emulator, Android 17 | No SIM/audio | TEL-A01 | `PASS` | Two packaged manifest-contract assertions passed |
| 2026-07-24 | 3.16.5 / working tree | Moto g34 5G, Android 15 | No call placed | TEL-A01 | `PASS` | Two packaged manifest-contract assertions passed |
| 2026-07-24 | 3.16.5 / working tree | Pixel 9 Pro emulator, Android 17 | Synthetic GSM `5550101` | TEL-A08 | `PASS` | Incoming notification observed, call cancelled, Telecom cleaned up, prior dialer restored |
| 2026-11-05 | 3.20.1 / working tree | Test Automation emulator, Android 15, Play debug | Synthetic GSM | Boot recovery, TEL-A01, TEL-A08 | `PASS` | Reminder recovery completed after reboot. An incoming notification appeared, the service stopped on cancellation, and the prior dialer was restored. |
| 2026-11-08 | 3.20.2 / local candidate | Moto g34 5G and isolated emulator, Android 15 | Synthetic telephone links; no call placed | TEL-A01; external-link prefill and editing | `PASS` | Packaged Telecom assertions pass. Direct ADB verifies cold/warm DIAL/VIEW/CALL, browser manifest resolution, repeated and empty links, international/service numbers, keypad editing and FAB return; emulator also preserves edits through rotation. Evidence: `app/build/reports/release-3.20.2/`. Carrier scenarios TEL-M01–M10 remain pending. |

## Release rule

FP-101 is complete because TEL-A01–TEL-A08 are automated and carrier/hardware/policy behavior is
explicitly assigned to stable manual scenarios across the supported OS/OEM tiers. The manual rows
are recurring release evidence, not claims already passed. Any change to `CallController`,
`FunPhoneInCallService`, incoming/ongoing call services, notifications, role handling, or call UI
must run the automated suite and the affected manual rows; a release cannot ship with a required
row missing or failed without a documented disposition.
