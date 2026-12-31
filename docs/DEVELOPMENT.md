# Development

**English** · [Español](DEVELOPMENT.es.md)

Commands, tests, checks and CI. To prepare your machine, start with [SETUP.md](../SETUP.md). For the structure
of the code, see [ARCHITECTURE.md](ARCHITECTURE.md).

## Everyday loop

```bash
./gradlew installCommunityDebug
./scripts/check.sh
```

The first command builds and installs the app. The second runs the same checks as pull requests, only for the
modules you changed since `origin/main`.

| Command | What it runs | When to use it |
|---|---|---|
| `./scripts/check.sh --guards` | Fast guards, without Gradle | Documentation, texts and resources |
| `./scripts/check.sh` | Guards, plus the affected modules | Before you open a pull request |
| `./scripts/check.sh --full` | Guards, plus every module | Changes to the build or to shared code |

## Build and test

| Command | Purpose |
|---|---|
| `./gradlew assembleCommunityDebug` | Build the community APK |
| `./gradlew assemblePlayDebug` | Build the Google Play APK |
| `./gradlew testCommunityDebugUnitTest testDebugUnitTest` | Run the JVM tests of every module |
| `./gradlew :feature:notes:testDebugUnitTest` | Run the JVM tests of one feature |
| `./gradlew connectedCommunityDebugAndroidTest connectedDebugAndroidTest` | Run the instrumented tests on a device |
| `./gradlew ktlintCheck` | Check style and the project's own rules |
| `./gradlew lintCommunityDebug` | Run Android lint |
| `./scripts/smoke-emulator-incoming-call.sh <emulator>` | Simulate an incoming call |

`./gradlew ktlintFormat` rewrites files across the project, so use it only on your own changes.

## Which tests to run

| If you change | Check |
|---|---|
| Documentation | `./scripts/check.sh --guards` and the links |
| Logic | JVM tests of the module |
| Interface | JVM tests, `assembleCommunityDebug` and the related Compose tests |
| Texts | `./scripts/verify-localization.sh` |
| A Room entity | A build that exports the schema, plus the instrumented migration tests |
| Calls | `./scripts/verify-telecom-contract.sh`, JVM tests and the [Telecom matrix](../TELECOM_REGRESSION_MATRIX.md) |
| Permissions, network or dependencies | `./scripts/verify-zero-collection.sh` and [PRIVACY_DATA_FLOW.md](../PRIVACY_DATA_FLOW.md) |

[QUALITY_RELEASE_GATES.md](../QUALITY_RELEASE_GATES.md) has the full criteria for accessibility, performance and
large screens.

## Guards

Scripts in `scripts/` that fail when a project rule breaks. Each failure names the document to follow.

| Script | What it protects |
|---|---|
| `verify-localization.sh` | All five languages have the same strings, plurals and placeholders |
| `verify-telecom-contract.sh` | The manifest declarations that make the app a dialer |
| `verify-feature-boundaries.sh` | Features don't depend on each other without permission |
| `verify-zero-collection.sh` | Only approved network paths, with no Firebase, ML Kit, ads or advertising ID |
| `verify-quality-contract.sh` | Critical tests exist and large files don't grow |
| `verify-accent-color-contract.sh` | The accent color is used as the design system says |
| `verify-lint-ratchet.sh` | Zero lint errors and a maximum number of warnings |
| `verify-android-only.sh` | No Kotlin Multiplatform or iOS targets |
| `verify-doc-sources.py` | Documents don't repeat versions that have another source |
| `verify-play-listing.sh` | The store texts match their source and fit Google Play's limits |

Conventions about the code itself are ktlint rules in `:ktlint-rules`, listed in
[conventions](conventions/README.md) (in Spanish).

## CI

| Workflow | When it runs | What it does |
|---|---|---|
| [`pr-checks.yml`](../.github/workflows/pr-checks.yml) (`validate`) | Pull requests to `main` | Guards, then ktlint, build, tests and lint of the affected modules |
| [`secrets.yml`](../.github/workflows/secrets.yml) (`gitleaks`) | Pushes and pull requests to `main` | Looks for leaked secrets |
| [`instrumented.yml`](../.github/workflows/instrumented.yml) | Pushes to `main`, and pull requests that touch calls, the database or instrumented tests | Instrumented tests on emulators |
| [`android.yml`](../.github/workflows/android.yml) | Pushes to `main` | Full community build, tests, lint and release metadata |

`main` is protected: every change arrives through a pull request, `validate` and `gitleaks` must pass, and pull
requests are squash-merged.

To see which modules CI will choose for your branch:

```bash
./scripts/ci-affected-modules.py --base origin/main
```

A change to the shared build files, `build-logic/`, `gradle/` or `release.properties` runs everything. One that
only touches documentation, images or store texts runs the guards and skips Gradle.

## Performance

The `communityBenchmark` build is optimized like a release and installs next to the other builds. It is only for
local measurements and is never published.

```bash
./gradlew installCommunityBenchmark
RELEASE_LIKE=true DEVICE_STABILIZED=true \
  ./scripts/measure-core-performance.sh com.bookverse.contacts.community.benchmark
```

Set `DEVICE_STABILIZED=true` only after you restart the phone and let it cool down. Use empty or fictional data.

## Releases

Each version ships to Google Play and GitHub Releases from the same tag. Maintainers follow
[RELEASING.md](../RELEASING.md).
