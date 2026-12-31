# Contributing to Fun Phone

**English** · [Español](CONTRIBUTING.es.md)

Thank you for helping. You can contribute without writing code: bug reports, translations, documentation
and testing on different phones are just as useful.

Issues, pull requests and discussions can be in **English or Spanish**. By taking part, you agree to
follow the [Code of Conduct](CODE_OF_CONDUCT.md).

## Choose how to help

| You want to | Start here |
|---|---|
| Report a bug | Search the [existing issues](https://github.com/Moncada25/fun-phone/issues), then use the [bug form](https://github.com/Moncada25/fun-phone/issues/new/choose) |
| Suggest a feature | [Open a request](https://github.com/Moncada25/fun-phone/issues/new/choose) before you write code, so we can agree on it |
| Fix something small | Pick a [good first issue](https://github.com/Moncada25/fun-phone/labels/good%20first%20issue) or send the pull request directly |
| Improve a translation | Edit the `strings.xml` files. See [Translations](#translations) |
| Report a vulnerability | Follow [SECURITY.md](SECURITY.md). Never use a public issue |

## What fits the project

Fun Phone is an Android phone app that keeps data on the phone. Please open an issue before you work on
anything that would:

- add a network connection, a permission or a dependency;
- change the database, the encryption, the call services or the architecture.

Ads, analytics, tracking, Firebase and remote accounts are not accepted. Neither are iOS or Kotlin
Multiplatform versions: the project is Android only.

## Prepare your environment

[SETUP.md](SETUP.md) has the full steps. In short, with JDK 25 and the Android SDK (API 37):

```bash
git clone https://github.com/YOUR_USER/fun-phone.git
cd fun-phone
./gradlew installCommunityDebug
```

Use the `community` build to contribute: it needs no account, key or Google library. To find your way
around the code, read [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md).

## Make a change

1. Create a branch from `main`, such as `feat/short-name`, `fix/short-name` or `docs/short-name`.
2. Keep it to one topic. Leave unrelated refactors, reformatting and dependency updates for another pull
   request.
3. Add tests for new logic, JVM tests first.
4. Run the same checks as CI:

   ```bash
   ./scripts/check.sh
   ```

   It runs the repository guards and the Gradle tasks of the modules you changed. `--guards` skips Gradle
   and takes seconds, which is enough for documentation.
5. Commit with [Conventional Commits](https://www.conventionalcommits.org/): `feat:`, `fix:`, `docs:`,
   `refactor:`, `test:` or `chore:`. For example, `fix(calls): keep the speaker on after hold`.
6. Open the pull request against `main` and complete the template. For visual changes, include before and
   after screenshots with fictional data.

If you change the interface or calls, try it on a device or emulator and say which one you used.

## Code conventions

Many conventions are checked automatically, and each failure names the document that explains it. They are
listed in [docs/conventions](docs/conventions/README.md) (in Spanish). The ones you will meet first:

- Compose and Material 3 only: no XML layouts or fragments.
- ViewModels receive their dependencies through the constructor and expose `StateFlow`. Dependency
  injection is manual, with no Hilt or Dagger.
- Screens collect state with `collectAsStateWithLifecycle()`.
- Dialogs, sheets and buttons come from the shared components, and colors and text styles from the theme.
  See [DESIGN.md](DESIGN.md) (in Spanish).
- Names and tests explain the code instead of comments.
- A change to a Room entity needs a version bump, the exported schema and a migration test. Destructive
  migrations are not accepted because they delete people's data.
- Never log contacts, numbers, notes or passwords.

## Translations

The app has five languages: English (the baseline), Spanish, German, French and Portuguese.

- Each string lives in the module that uses it: `feature/<name>/src/main/res/values*/strings.xml`, or
  `core/ui/src/main/res/values*/strings.xml` when several modules share it.
- A new string goes into all five files, with the same name, placeholders and plurals.
- Check them with `./scripts/verify-localization.sh`.

If you can't write one of the languages well, say so in the pull request.

## Documentation

Documents with an `.es.md` version exist in English and Spanish. Change both in the same pull request, and
keep the same sections in the same order. The [documentation index](docs/README.md) shows which documents
have both.

Don't copy version numbers into documents: `release.properties` is their source. Check product claims
against the code or the [changelog](CHANGELOG.md).

## AI-assisted contributions

You may use AI assistants. The maintainer uses them too, and [AGENTS.md](AGENTS.md) (in Spanish) describes
how they work in this repository. The rules are the same as for any contribution:

- **You own the change.** Understand every line you send and be able to explain it in the review.
- **You test it.** Run the checks and, if it touches the interface or calls, try it on a device or
  emulator.
- **You disclose it.** Mark the box in the pull request template and say what was generated or assisted.
- **You keep it focused.** No mass refactors or batches of generated pull requests without an issue first.
- **A person verifies every report.** Bug and security reports need steps that someone reproduced.
- **You respect licenses and privacy.** No code that is incompatible with the GPL, and no real personal
  data.

## Review and release

The maintainer reviews each pull request for behavior, tests, translations, privacy and accessibility. The
`validate` and `gitleaks` checks must pass, and pull requests are squash-merged.

Maintainers prepare the releases with [RELEASING.md](RELEASING.md). Please don't change
`release.properties` or the store release notes in a contribution.

## License

By contributing, you agree to license your work under [GPL-3.0-or-later](LICENSE), the license of the
project.
