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
| TEL-A01 | Dial/CALL/tel intent filters, Telecom service binding, ringing/UI metadata, locked incoming activity, phone-call FGS declarations | `scripts/verify-telecom-contract.sh`; packaged assertions in `TelecomManifestContractTest` | `DONE` locally on Android 15/17; `instrumented.yml` runs the packaged assertions on an Android 15 emulator, first green run pending |
| TEL-A02 | Default-dialer role is the first activation requirement and permissions recover one at a time | `PhoneStatusRequirementTest` | `DONE` |
| TEL-A03 | Call repository state reaches ringing/active/ended without losing mute, duration, or route state | `InCallViewModelTest`, `UiCallEqualityTest` | `DONE` |
| TEL-A04 | System mute-state callbacks do not fight the preferred route | `CallControllerMuteTest` | `DONE` |
| TEL-A05 | Missed-call notification is immediate, bounded, and caller-thread disk-safe | `MissedCallDisplayNameTest`, `RuntimeIoStrictModeTest` | `DONE` on Android 15/17 |
| TEL-A06 | Answer/reject/end/hold/unhold/DTMF/swap invoke the intended platform `Call` operations | `TelecomCallActionsTest` exercises the production seam, including legacy reject fallback and ordered DTMF | `DONE` |
| TEL-A07 | Android 14+ endpoint selection and legacy audio-route fallback preserve the selected route | `TelecomCallActionsTest` covers every legacy route and modern endpoint mapping; hardware behavior remains TEL-M07 | `DONE` |
| TEL-A08 | Incoming notification appears and Telecom cleans up a cancelled synthetic call | `scripts/smoke-emulator-incoming-call.sh` refuses physical devices, temporarily assigns the role, simulates GSM, asserts notification/cleanup, and restores the previous dialer | `DONE` on Android 17 emulator; `instrumented.yml` runs it on an Android 15 emulator, first green run pending; full-screen policy/actions remain device-only TEL-M08/M09 |
| TEL-A09 | The app never forces a default route: system routing (car/Android Auto, Bluetooth, wired) wins, and an in-app pick is retried at most once until the system confirms it | `AudioRouteRequestPolicyTest` | `DONE` |
| TEL-A10 | The contact's ringtone plays instead of the default one, a silent contact only vibrates, and a sound that cannot play falls back to the default | `ContactRingtoneTest`, `CallRingerTest`; the audible result remains device-only TEL-M04 | `DONE` |
| TEL-A11 | A call without a contact ringtone uses the general one: the phone default, a chosen sound, silence, or with random ringtones on, one from the list that does not repeat the previous one; a contact's ringtone or silence wins, and a sound that cannot play falls back to the default | `RingtonePlaylistPolicyTest`, `RingtonePlaylistPreferencesTest`, `CallRingerTest`; the audible result remains device-only TEL-M04 | `DONE` |
| TEL-A12 | The call screen keeps an answered call, returns to it after a rejected second call, hands over to the app when another call is already there, and closes when no call is left | `CallScreenPolicyTest`, `CallScreenViewModelTest`, `CallNotificationAvailabilityTest` | `DONE` |
| TEL-A13 | With Full screen, the app leaves an incoming call to the call screen and only shows it itself when that screen is not open after 1.5 seconds | `IncomingCallTurnPolicyTest`; what is seen on screen remains device-only TEL-M03 | `DONE` |

## Manual scenario matrix

Record `PASS`, `FAIL`, `BLOCKED`, or `N/A`, plus evidence in the device table. Every supported release
must cover TEL-M01–TEL-M10 on the primary physical device. TEL-M05, TEL-M06, and TEL-M07 cannot be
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

## Required OS/OEM release rows

| Tier | Device / OS | Why | Required scenarios | Current evidence |
| --- | --- | --- | --- | --- |
| Legacy | AOSP emulator, Android 10/API 29 | Minimum SDK and legacy Telecom/audio path | TEL-M01–M04, M06, M08–M10 | `PLANNED` |
| Permission transition | AOSP emulator, Android 12 or 13 | Legacy audio plus modern role/notification restrictions | TEL-M01–M04, M06, M08–M10 | `PLANNED` |
| Modern reference | Pixel/AOSP, latest stable target | `CallEndpoint`, current full-screen/FGS policy | TEL-M01–M10 | `PLANNED` |
| Forward target | Pixel emulator, Android 17/API 37 | Target-SDK compatibility before release | TEL-M01–M04, M06, M08–M10 | TEL-A01 packaged contract `PASS`; manual calls `PLANNED` |
| Non-Pixel physical | Motorola Android 15 | Available OEM smoke and real carrier/audio hardware | TEL-M01–M10 | TEL-A01 packaged contract `PASS`; manual calls `PLANNED` |
| Priority OEM | Samsung current supported Android | OEM lock screen, notifications, Telecom, Bluetooth | TEL-M01–M10 | `BLOCKED` until device access |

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
