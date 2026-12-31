# Trademark policy

**English** · [Español](TRADEMARK.es.md)

## Summary

- The code in this repository is licensed under **GPL-3.0-or-later** (see [LICENSE](LICENSE)).
  Anyone may use, modify, redistribute and even sell it, as long as they comply with the GPL.
- The GPL is a copyright license and **grants no rights to the project's name or logo**. GPL v3
  itself allows reserving them (section 7(e)).
- "**Fun Phone**", its logo and icon, and the developer name "**Bookverse**" identify the official
  project. They have been used publicly on Google Play since April 2025. This policy does not claim
  that a formal trademark registration exists; Bookverse reserves the rights the law grants it.

## Covered marks and files

- The name "Fun Phone" and names likely to be confused with it (for example "FunPhone",
  "Fun Phone Pro" or "Fun Phone+").
- The app logo and icon, in any size, color or format.
- The brand files in this repository:
  - `app/src/main/ic_launcher-playstore.png`
  - `app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml`
  - `core/ui/src/main/res/drawable-nodpi/ic_launcher_foreground.png` and `app/src/main/res/drawable-nodpi/ic_launcher_foreground_adaptive.png`
  - `fastlane/metadata/android/*/images/icon.png` and `featureGraphic.jpg`
- Store listing material, which shows the official brand: `screenshots/`,
  `fastlane/metadata/android/*/images/phoneScreenshots/`, and the texts in `fastlane/metadata/` and
  `play-listing/`.

## Permitted without asking

- Redistributing **unmodified** official releases, or builds made from the unmodified official
  source (for example F-Droid, IzzyOnDroid, Obtainium or mirrors), under the original name and
  icon. Signing with a different key, or the minimal changes a store requires to publish without
  changing features, does not count as a modification.
- Using "Fun Phone" to refer to the project in articles, reviews, tutorials or comparisons.
- Saying that a fork is "based on Fun Phone" or a "fork of Fun Phone", as long as the fork has its
  own name and icon.
- Linking to the repository and to the official Google Play listing.

## NOT permitted without written permission from Bookverse

- Distributing a modified version under the "Fun Phone" name, a confusingly similar name, or the
  official logo or icon.
- Creating store listings, developer accounts, domains or social media accounts that use
  "Fun Phone" or the icon to distribute or promote unofficial versions.
- Suggesting that a version, product or service is official or endorsed by Bookverse.
- Publishing apps with package names under `com.bookverse` (including `com.bookverse.contacts` and
  `com.bookverse.contacts.community`).

## If you distribute a fork

You must:

1. Change the visible app name: `app_name` in `core/ui/src/main/res/values/strings.xml` and the other
   mentions of "Fun Phone" in `core/ui/src/main/res/values*/strings.xml` and
   `feature/*/src/main/res/values*/strings.xml`.
2. Replace the logo and icons listed above.
3. Change the `applicationId` in `app/build.gradle.kts` (`community` and `play` flavors) to one that
   does not start with `com.bookverse`.
4. Replace the store listing texts and screenshots in `fastlane/`, `play-listing/` and
   `screenshots/`.
5. State visibly that your version is an independent fork, not affiliated with Bookverse.
6. Comply with GPL-3.0-or-later: publish the corresponding source code and keep the copyright and
   license notices.

You may keep an attribution such as "Based on Fun Phone, © Bookverse, GPL-3.0-or-later" on the
About screen and in your README.

## Graphic asset license

All files in this repository, including icons, avatars, game illustrations and store listing
material, are distributed under GPL-3.0-or-later unless a file states otherwise.

That copyright license does not allow using the "Fun Phone" name or the logo and icon to identify
another app or service: that use is governed by this trademark policy. In practice, a fork may
reuse the avatars and game illustrations, but must replace the brand files and the store listing
material.

## Contact

For trademark usage requests, write to **santiago.moncada.dev@gmail.com**.
