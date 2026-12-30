# Documentation

**English** · [Español](README.es.md)

Find the right document for what you need.

## Use Fun Phone

| Document | What it answers |
|---|---|
| [User guide](USER_GUIDE.md) | What does each feature do and where is it? |
| [Get help](../SUPPORT.md) | Where do I ask or report something? |
| [Privacy policy](../PRIVACY.md) | What happens to my data? |
| [Changelog](../CHANGELOG.md) | What changed in each version? |
| [Website](https://moncada25.github.io/fun-phone-web/) | What does it look like? |

## Contribute

| Document | What it answers |
|---|---|
| [Contributing](../CONTRIBUTING.md) | How do I propose a change? |
| [Setup](../SETUP.md) | How do I build and run the app? |
| [Architecture](ARCHITECTURE.md) | How is the code organized? |
| [Development](DEVELOPMENT.md) | Which commands, tests and checks are there? |
| [Code of Conduct](../CODE_OF_CONDUCT.md) | How do we treat each other? |
| [Security policy](../SECURITY.md) | How do I report a vulnerability? |
| [Trademark policy](../TRADEMARK.md) | Can I use the name and icon? |

## Maintain the project

These working documents exist in one language.

| Document | Contents | Language |
|---|---|---|
| [Cheatsheet](../CHEATSHEET.md) | Commands for devices and diagnosis | English |
| [Releasing](../RELEASING.md) | Release process for Google Play and GitHub | English |
| [PRD](../PRD.md) | Product requirements | English |
| [Quality gates](../QUALITY_RELEASE_GATES.md) | Interface, accessibility and performance checks | English |
| [Telecom matrix](../TELECOM_REGRESSION_MATRIX.md) | Call checks, automatic and on real phones | English |
| [Release specification](../FUN_PHONE_PROGRESSIVE_RELEASE_SPEC.md) | Order and state of releases | English |
| [Data flows](../PRIVACY_DATA_FLOW.md), [telemetry](../TELEMETRY.md) and [Data Safety](../PLAY_DATA_SAFETY.md) | Privacy audit and Google Play form | English |
| [Play listing](../PLAY_STORE_LISTING.md) and [its exports](../play-listing/README.md) | Source of the store text | 5 languages |
| [Design system](../DESIGN.md) | Components, color, motion and accessibility | Spanish |
| [Conventions](conventions/README.md) | Rules checked by a tool, and why they exist | Spanish |
| [Plans](plans/) | Analysis and phases of the larger changes | Spanish |
| [AGENTS.md](../AGENTS.md) | Instructions for coding agents | Spanish |

## How we keep it up to date

- A document with an `.es.md` version changes in both languages in the same pull request, with the same
  sections in the same order.
- Each fact has one source. Versions live in `release.properties`, permissions in the Android manifest and
  dependencies in `gradle/libs.versions.toml`. Documents link to them.
- Images use fictional data. The animations and video cover come from the promo video, and the screenshots from
  the store listing.
