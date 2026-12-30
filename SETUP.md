# Set up your environment

**English** · [Español](SETUP.es.md)

From a clean machine to Fun Phone running on a device. For everyday commands, tests and CI, continue with
[docs/DEVELOPMENT.md](docs/DEVELOPMENT.md).

## Requirements

| Tool | Version |
|---|---|
| JDK | 25 |
| Android SDK | API 37 |
| Android Studio (optional) | A recent stable version that supports the Android Gradle Plugin in [`gradle/libs.versions.toml`](gradle/libs.versions.toml) |
| Device or emulator | Android 10 (API 29) or newer |
| Gradle | The wrapper in the repository (`./gradlew`) |

If you don't use Android Studio, tell Gradle where the SDK is with the `ANDROID_HOME` environment variable.

## Build and install

```bash
git clone https://github.com/Moncada25/fun-phone.git
cd fun-phone
./gradlew installCommunityDebug
```

To contribute, clone your fork instead. To build the APK without installing it, use
`./gradlew assembleCommunityDebug`.

## Choose a build

| Flavor | Package | What it adds |
|---|---|---|
| `community` | `com.bookverse.contacts.community` | Nothing: no Google libraries. Use it to contribute |
| `play` | `com.bookverse.contacts` | ML Kit for the QR scanner and Google Play In-App Review |

Debug builds add `.debug` to the package, so they install next to the published app and never touch its data.
Neither flavor uses Firebase or needs a `google-services.json` file.

## Make it the phone app

To test calls, open Fun Phone and tap **Use Fun Phone for calls**. You can also choose it in the Android
settings, under the default phone app.

An emulator can receive a simulated call:

```bash
./scripts/smoke-emulator-incoming-call.sh emulator-5554
```

Real audio, Bluetooth, dual SIM and lock screen behavior need a physical phone.
[TELECOM_REGRESSION_MATRIX.md](TELECOM_REGRESSION_MATRIX.md) lists what to check.

## Release signing

You don't need this to contribute: debug builds sign themselves.

Maintainers sign release builds with keys kept outside the repository. Copy the example file and fill in
absolute paths:

```bash
cp gradle.properties.example gradle.properties.private
```

| Distribution | Properties |
|---|---|
| `play` | `RELEASE_STORE_FILE`, `RELEASE_KEY_ALIAS`, `RELEASE_STORE_PASSWORD`, `RELEASE_KEY_PASSWORD` |
| `community` | The same names, starting with `COMMUNITY_RELEASE_` |

- Git ignores that file. Never commit keys or passwords, or add them to `gradle.properties`.
- Environment variables with the same names also work and take priority.
- Without the community properties, `assembleCommunityRelease` builds an unsigned APK, which is what F-Droid
  needs.
- Keep an encrypted copy of each key: every update must be signed with the same one.

[RELEASING.md](RELEASING.md) covers the whole release process.

## Claude Code in the cloud

Cloud sessions run on Ubuntu 24.04 without the Android SDK. `scripts/cloud-setup.sh` installs JDK 25 and the
SDK, with fixed checksums. In the environment settings on claude.ai/code:

1. **Setup script:** paste the contents of `scripts/cloud-setup.sh`.
2. **Network access:** choose `Limited`, turn on "Allow package managers" and allow these domains:

   ```text
   dl.google.com
   jitpack.io
   ```

3. **Environment variables:**

   ```text
   JAVA_HOME=/opt/jdk-25
   ANDROID_HOME=/opt/android-sdk
   ```

There is no emulator, so instrumented tests and call checks stay local. Never upload signing keys to that
environment. When the JDK or SDK changes, update the version and checksum in the script and paste it again.

## Troubleshooting

**"SDK location not found".** Open the project once in Android Studio, or set `ANDROID_HOME`.

**Gradle reports an unsupported Java version.** Check that `java -version` shows 25. In Android Studio, choose
that JDK in the Gradle settings.

**"Release signing not configured".** You ran a release task. Use a debug build, or configure
[release signing](#release-signing).

**Room reports a schema mismatch.** Raise the version in `AppDatabase`, build again to export the schema and
include the new file from `core/database/schemas/`.

**The build runs out of memory.** Close other Gradle builds. The project asks for up to 3 GB for Gradle and 3 GB
for Kotlin.

**Something else.** See [SUPPORT.md](SUPPORT.md).
