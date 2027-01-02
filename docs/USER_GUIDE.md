# User guide

**English** · [Español](USER_GUIDE.es.md)

What Fun Phone does and where to find it. For a visual tour, visit the
[website](https://moncada25.github.io/fun-phone-web/features/). For the changes in each version, see
the [changelog](../CHANGELOG.md).

- [Set it up](#set-it-up)
- [Calls](#calls)
- [Backgrounds and ringtones](#backgrounds-and-ringtones)
- [Dialer](#dialer)
- [Contacts and favorites](#contacts-and-favorites)
- [Spam filter](#spam-filter)
- [Tools](#tools)
- [Personalization](#personalization)
- [Widgets, shortcuts and large screens](#widgets-shortcuts-and-large-screens)
- [Backup and restore](#backup-and-restore)
- [Locks](#locks)
- [Permissions](#permissions)
- [Common problems](#common-problems)

## Set it up

1. Install Fun Phone from one of the [download options](../README.md#download). It needs Android 10
   or newer.
2. Choose what you want Fun Phone for: **Phone and contacts**, **Notes, passwords and other tools** or
   **Everything**. The second one takes you straight to the tools, without asking for permissions. You can
   change this later.
3. For calls, tap **Use Fun Phone for calls** and accept the Android request. If you prefer to keep your current
   phone app, choose **Use only my contacts**.

**Settings > General > Device Status** lists what is ready and what is missing, and takes you to each
permission.

The app has four tabs: **Favorites**, **Contacts**, **History** and **Tools**.

## Calls

These options are in **Settings > Calls**.

- **Call answer style:** slider, swipe up, circle, buttons, or press and hold. The last one only acts
  when its ring fills, so a stray tap does nothing.
- **When a call comes in:** a pop-up over what you are doing, or full screen. With full screen, you can
  also answer and decline with the volume keys.
- **Numbers you don't have saved:** the call shows whether you called that number, how many times it called you
  in the last 7 days, or that your history has no calls with it. It also says if your carrier verified the
  number, where the carrier does that. Fun Phone must be your phone app.
- **Quick replies:** decline with a message. You can edit the list.
- **During a call:** mute, keypad, speaker, Bluetooth, hold, add a call and merge calls.
- **SIM for calls:** always use one SIM or choose it for each call. It depends on the phone and carrier.
- **Which SIM a call used:** with two active SIMs, the incoming call, its notification and History show it, such as
  **SIM 1** and the carrier name. Android 10 shows only the name. Calls from a SIM you removed don't show it.
- **Turn over to silence:** in **Call options**, off by default. Turning the phone face down stops the ringing
  without declining the call. If the phone was already face down, it rings as usual.

**History** shows recent, missed and filtered calls. Tap one and choose **Remind me to call back** to create a
reminder with the person and the number filled in. A missed call notification has the same option. You choose
the time, and when you open the reminder you can call from it.

## Backgrounds and ringtones

- **18 backgrounds:** 13 colors and 5 drawn scenes. You can also use a photo from your gallery or
  camera.
- **8 original ringtones,** besides the phone default, any sound on your phone, or silent.
- **Random ringtones:** a different one on each call, taken from the Fun Phone ringtones you mark and up
  to 20 songs or sounds of your own.

Set them for all calls in **Settings > Calls**, or for one person from the contact. What you choose for
a contact always comes first. A contact can have one background for incoming calls and another for
ongoing calls.

## Dialer

- **T9 search:** spell a name with the number keys, or type part of a number. `3662` finds Emma. It
  works from the start of any word, with or without accents.
- **Speed dial:** hold a key to call the person assigned to it. Key 1 is reserved for voicemail.
- **Country hint:** the flag and country code appear as you type.

## Contacts and favorites

- **Favorites:** hold a photo to call, text, open WhatsApp or remove it, without lifting your finger.
- **Tags, duplicates and recycle bin:** group contacts, merge repeated ones and restore deleted ones.
- **SIM card:** contacts on the SIM appear in the list with a **SIM** mark. You can call, search, edit
  and delete them, save new ones on the SIM, or copy them to the phone with **Import from the SIM**. A
  SIM stores only a name and one number. With two SIM cards, Android 12 or newer shows both, while
  Android 10 and 11 use the default one.
- **Share:** export and import vCard and JSON files, or share a contact as a QR code.

Contacts live in your Android accounts. An account such as Google may sync them under its own settings.

## Spam filter

Turn on the rules you need in **Settings > Calls > Spam filter**. They run on the phone, and no number
is looked up online.

| Rule | What it blocks |
|---|---|
| Blocked numbers in any format | A blocked number, with or without its country code |
| Hidden numbers | Calls that hide their caller ID |
| Numbers by prefix or country | Numbers that start with the digits you choose, with or without the country code. Your contacts and emergency numbers still ring |
| Spoofed numbers | Calls that fail your carrier's verification, where the carrier supports it |
| Numbers that look like yours | Numbers almost identical to the ones in your profile. Your contacts still ring |
| Numbers not in contacts | Unknown numbers. You can let them ring silently, or allow numbers you called recently and repeated calls |

Filtered calls don't ring and appear in History as blocked, with the rule that stopped them. If one was a
mistake, tap it and choose **Always allow this number**: the filter lets it through from then on. If your carrier
couldn't verify the number, the app warns you first. The list is in **Always allowed numbers**, inside the spam
filter. A number you block always stays blocked. Calls filtered before this version don't show the reason.

**Filter hours** makes the rules act only at certain times, with up to four time ranges and the days of each
one. A range can end the next day, such as from 10 PM to 7 AM. The hours follow the time zone of the phone.
Outside them every call rings, except the numbers in your blocked list, which Android always blocks.

## Tools

Every tool is optional. In **Settings > Tools > Tool options** you choose a preset and a list or grid view.
**Tool Order**, in the same place, arranges the tools and shows or hides each one. To remove the
whole tab, choose the **Essential phone** preset or turn off **Show tools menu** in **Settings > Tools**.

To open a tool straight from your home screen, add it in **Settings > Shortcuts & widgets**.

| Tool | What it does | Good to know |
|---|---|---|
| **Notes** | Rich text, checklists, images, folders, tags, voice recordings and repeating reminders | You can lock a note, and deleted notes go to a recycle bin |
| **Password manager** | Encrypted passwords, two-step codes, a generator, reuse warnings and Android autofill | Opens with PIN or biometrics, and locks when you leave or turn off the screen |
| **Expense manager** | Income, spending, budgets with alerts, monthly and yearly views, and CSV | Write "Lunch 12 yesterday" and the form fills itself in |
| **QR** | Reads codes from the camera or an image, and creates links, Wi-Fi, contacts and more | Wi-Fi codes are left out of the history because they contain the password |
| **Voice tools** | Speech to text and text to speech, with audio you can share | Uses the speech provider set in Android |
| **Holidays calendar** | Public holidays, contact birthdays and events from your calendars | Holidays go online only after you approve |
| **Pomodoro** | Work and break blocks that keep counting in the background | A notification marks the end of each block |
| **Cycle calendar** | Estimated phases of the menstrual cycle | Educational estimates, not medical advice. Stored only on the phone |
| **Paint** | Eight brushes, shapes, text, blur and collages | Saves to your gallery |
| **Games** | Fun Bird, Snake, Minesweeper, 2048, Puzzle, Tic Tac Toe, Hangman, Breakout, Sudoku and Memory Cards | They work offline and keep your records |

### Send text to Notes from another app

In any app, choose **Share** and then **New note**. Fun Phone opens a note with that text, and with the subject
as its title when there is one. It isn't saved until you say so: if you go back, the app asks first.

### Import passwords from another app

In **Passwords**, open the round button and choose **Import**. You can open these files:

| Comes from | File |
|---|---|
| Chrome and other browsers | CSV |
| Bitwarden | CSV, or JSON without encryption |
| KeePass and KeePassXC | CSV or XML. Databases (.kdbx) can't be opened, so export them first |
| Fun Phone | Its own encrypted or JSON file |

Before saving, you see what will be added, what is already in the vault and what is left out, such as cards
or entries without a password. Notes, folders, addresses and two-step codes come along.

These files hold your passwords as plain text, except the encrypted one from Fun Phone. Delete them when you
finish, also from the trash.

## Personalization

In **Settings > Personalization**:

- **Style:** Modern, Minimalist or Retro.
- **Theme:** light, dark, the system setting or a schedule. The dark theme can be AMOLED, dark gray or
  dim.
- **Color:** 33 accent colors, plus a monochrome option.
- **Font:** more than 25 fonts, with adjustable size.
- **App icon:** 13 icons. The change applies when you leave the app.
- **Animations:** style and speed, with a preview, or none.

## Widgets, shortcuts and large screens

- **Widgets** for favorites, recent calls, notes and expenses. Protected notes and locked expenses never
  show their content.
- **Shortcuts** to the dialer, notes, passwords, games and other screens.
- **Tablets and foldables:** wide windows use side navigation. The widest ones show the contact's
  details next to Contacts and History.

## Backup and restore

Nothing is backed up online. You create the files and choose where to keep them, in
**Settings > Backup & restore**.

| Backup | Contains | Format |
|---|---|---|
| **Full backup** | Contacts, passwords, notes, reminders, recordings, expenses, QR history, game statistics and cycle data | One file encrypted with your passphrase |
| **Contacts** | Your contacts | vCard or JSON, not encrypted |
| **Settings** | App settings | JSON, not encrypted |

Keep the passphrase safe: nobody can recover it for you. To move everything to another phone, or from
the Google Play version to the community version, use the full backup and the settings one. Passwords are
included only while the password manager is turned on. Contact photos and ringtones are not included.
Restoring adds the contacts you don't have yet and leaves the others as they are. Contacts without a number,
such as those with only an email, are included too.

### Automatic backup

In **Settings > Backup & restore > Automatic backup** you can let Fun Phone save the full backup every day,
week or month. It is off until you turn it on:

1. Choose a passphrase. Fun Phone keeps it encrypted on the phone to make the copies, and erases it when you
   turn this off.
2. Choose a folder. Fun Phone can only write there, and never goes online.

You also decide how many copies to keep. Fun Phone deletes only its own old copies from this phone. Passwords
stay out unless you turn on **Include passwords**. The same screen shows the date and result of the last copy,
and a notification tells you if Fun Phone loses access to the folder.

If Fun Phone can't read your contacts, it still saves the rest, warns you and keeps the copies that have them.
Those copies without contacts have their own limit, the same number you chose.

A folder on the same phone is lost with the phone. Copy the files somewhere else from time to time.

## Locks

- **Lock the whole app** asks for your fingerprint, face or screen lock when you open Fun Phone. You can
  always answer calls.
- **Section locks** protect notes, passwords or expenses only.

## Permissions

Android asks for each permission. You can say no and keep using what doesn't need it.

| Permission | Used for |
|---|---|
| Default phone app | Handling incoming and outgoing calls |
| Contacts | Showing, searching and editing contacts |
| Phone and call log | Placing calls, following their state and showing History |
| Notifications | Showing incoming, ongoing and missed calls, and reminders |
| Exact alarms | Delivering reminders on time. Optional |
| Camera | Reading QR codes and taking photos |
| Microphone | Recording voice notes and dictation |
| Calendar | Showing events from the calendars you choose. Read only |
| Internet | Public holidays and link previews, when you ask for them |

The [privacy policy](../PRIVACY.md) explains what happens to each kind of data.

## Common problems

**Incoming calls don't appear.** Open **Device Status**, check that Fun Phone is the default phone app
and that notifications are allowed.

**Android blocks Fun Phone as the phone app.** Android 15 and newer, including GrapheneOS, can deny this
role to apps installed outside an app store. To allow it:

1. Try to set Fun Phone as the phone app once. The option in step 3 only appears after Android shows
   "App was denied access".
2. Open Android Settings > Apps > Fun Phone.
3. Open the ⋮ menu at the top right, choose **Allow restricted settings** and confirm with your screen
   lock.
4. Go back to Fun Phone and set it as the phone app again.

**A contact doesn't ring.** Check the contact's own ringtone, which may be silent, then the spam filter
and Do Not Disturb.

**I can't choose a SIM.** Dual SIM depends on the phone, the carrier and the Android version.

**The Google Play and community versions show different data.** They are separate apps. Use the
[backups](#backup-and-restore) to move your data.

**Something else.** See [how to get help](../SUPPORT.md).
