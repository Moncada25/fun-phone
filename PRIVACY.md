# Fun Phone privacy policy

**English** · [Español](PRIVACY.es.md)

**Effective date:** 2026-11-03\
**Last updated:** 2026-12-31\
**Applies to:** the Google Play and community versions of Fun Phone, 3.18.0 and later

## In short

- Fun Phone has no ads, account, Firebase or developer cloud.
- The developer doesn't collect, sell or receive your contacts, calls or personal content.
- Fun Phone's own code goes online for two optional features, and only when you ask.
- QR codes are read on the phone. Google Play versions up to 3.23.0 use a Google library for it that sends
  technical metrics to Google. Later versions don't include it. The community version has no Google libraries.

## What stays on your phone

Contacts, favorites, call history, settings, notes, passwords, expenses and the rest of your content are stored
and processed on the device. This includes:

- **Call backgrounds and ringtones.** The photos and sounds you choose are copied to the app's private storage.
  They are not part of contact exports.
- **Filtered calls.** When the spam filter blocks or silences a call, the app saves its number, its time and the rule
  that acted, to explain it. It keeps at most 500 calls from the last 90 days, and they are not part of any backup
  file. Deleting a call in History deletes its reason. The numbers you always allow are kept in the app settings until
  you remove them.
- **SIM card contacts.** They are read to show them in the app. The SIM changes only when you save, edit or
  delete a contact on it.
- **Vault and protected notes.** They lock when you leave the app or turn off the screen. Their drafts are
  encrypted and come back only after you unlock.
- **Backups.** The full backup is a file encrypted with your passphrase, and it includes your contacts. If you turn on
  the automatic backup, Fun Phone saves that file in the folder you choose, without going online. To do it alone, it
  keeps your passphrase on the phone, encrypted with a key protected by the Android Keystore, and erases it when you
  turn the option off. Passwords are included only if you ask for it. If the folder belongs to an app that syncs
  files, that app may upload the encrypted file under its own policy.

Android cloud backup is turned off for the app. Android's own transfer between devices, which you authorize, still
works.

## What goes online

| Feature | When | What is sent | Who receives it |
|---|---|---|---|
| Public holidays | After you accept the notice, when you open or refresh the tool | The country and year you choose | `date.nager.at` |
| Social and web preview | When you load a profile, a search or a website | The address you request. The site may also use cookies | The site you choose, or Google for searches |

As with any web connection, the service that answers also receives your IP address and technical data about the
request, and handles them under its own policy. Fun Phone never adds contacts, calls or calendar events. Both
connections use HTTPS.

## Software from other providers

- **Google ML Kit, only in Google Play versions up to 3.23.0.** Their QR scanner processes images on the phone.
  According to [Google's disclosure](https://developers.google.com/ml-kit/android-data-disclosure), ML Kit sends
  Google device and app information, an identifier for the installation, and performance and usage metrics. Later
  versions read QR codes with ZXing, which sends nothing. Update the app to remove ML Kit.
- **Google Play In-App Review, only in the Google Play version.** Google Play shows the review card. Fun Phone
  doesn't know whether you left a review or what it says.
- **Speech.** Dictation and reading aloud use the speech provider set in Android, which may process audio or text
  online.
- **Your accounts.** An account you add to Android, such as Google, may sync contacts and calendars under its own
  settings.
- **Links and sharing.** When you open a link or share a file, the app you choose receives it.

Each provider applies its own policy.

## Permissions

Fun Phone asks only for permissions tied to its features: contacts, phone, call log, camera, microphone, calendar,
notifications and alarms. The [user guide](docs/USER_GUIDE.md#permissions) says what each one is for. You can deny
or revoke them at any time.

## Your control

You can delete content in the app, clear its data in the Android settings or uninstall it. The developer has no
copy to delete. Files you exported stay where you saved them.

## Questions

Open an [issue](https://github.com/Moncada25/fun-phone/issues) or write to santiago.moncada.dev@gmail.com. For
security problems, follow [SECURITY.md](SECURITY.md).

## How to check it

The code is public. [PRIVACY_DATA_FLOW.md](PRIVACY_DATA_FLOW.md) lists each data flow, and
[TELEMETRY.md](TELEMETRY.md) explains the policy on telemetry. `scripts/verify-zero-collection.sh` checks the
network code, permissions and dependencies of the Google Play version.
