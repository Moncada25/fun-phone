# Developer cheatsheet

Commands for working with a device and diagnosing problems. Builds, tests, guards and CI are in
[docs/DEVELOPMENT.md](docs/DEVELOPMENT.md), and releases in [RELEASING.md](RELEASING.md).

## Packages

| Build | Package |
|---|---|
| Google Play release | `com.bookverse.contacts` |
| Community release | `com.bookverse.contacts.community` |
| Community debug | `com.bookverse.contacts.community.debug` |
| Community benchmark | `com.bookverse.contacts.community.benchmark` |

The examples use the community debug build. Classes keep the `com.bookverse.contacts` package in every build.

```bash
PKG=com.bookverse.contacts.community.debug
```

## Install and open

```bash
./gradlew installCommunityDebug
adb shell am start -n $PKG/com.bookverse.contacts.MainActivity
adb shell am force-stop $PKG
```

## Inspect the app

```bash
adb shell dumpsys package $PKG | grep -E 'versionName|versionCode'
adb shell dumpsys package $PKG | grep permission
adb shell dumpsys meminfo $PKG
adb shell am start -W -n $PKG/com.bookverse.contacts.MainActivity
```

The last command measures the startup time.

## Permissions and phone role

```bash
adb shell pm grant $PKG android.permission.READ_CONTACTS
adb shell pm revoke $PKG android.permission.READ_CONTACTS
adb shell cmd role get-role-holders android.app.role.DIALER
adb shell cmd role add-role-holder android.app.role.DIALER $PKG
```

## Calls

```bash
./scripts/smoke-emulator-incoming-call.sh emulator-5554
adb -s emulator-5554 emu gsm call 5550101
adb -s emulator-5554 emu gsm cancel 5550101
adb shell dumpsys telecom
```

The script only accepts emulators. The output of `dumpsys telecom` can contain real phone numbers, so review it
before you share it.

## Logs

```bash
adb logcat -c
adb logcat --pid=$(adb shell pidof $PKG)
adb logcat -b crash
```

Remove names, numbers and other personal data before you attach a log to an issue.

## Language, theme and text size

```bash
adb shell cmd locale set-app-locales $PKG --locales de
adb shell cmd uimode night yes
adb shell settings put system font_scale 1.3
```

`set-app-locales` needs Android 13 or newer. To go back, use an empty value for `--locales`, `night no` and
`font_scale 1.0`.

## Dependencies

```bash
./gradlew :app:dependencies --configuration communityDebugRuntimeClasspath
./gradlew :app:dependencyInsight --configuration playReleaseRuntimeClasspath --dependency com.google.android.play:review
```

## Commands that delete data

| Command | What it deletes |
|---|---|
| `adb shell pm clear $PKG` | All the data of that build on the device |
| `adb uninstall $PKG` | The app and its data |
| `./gradlew clean` | Build outputs, including local release artifacts in `build/` |
