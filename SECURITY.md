# Security policy

**English** · [Español](SECURITY.es.md)

## Report a vulnerability

**Please don't open a public issue for a security problem.** Write to
**santiago.moncada.dev@gmail.com** with:

- what the problem is and what someone could do with it;
- the steps to reproduce it;
- the Fun Phone version, whether it comes from Google Play or GitHub, and your Android version and device;
- how to contact you and whether you want credit, if you like.

Use fictional data. Don't send real contacts, passwords or backups.

## What to expect

| Step | When |
|---|---|
| We confirm that we received the report | Within 48 hours |
| We tell you our assessment | Within 7 days |
| We publish the fix | In a new release, as soon as it is ready |
| We credit you in the changelog and release notes | With the release, if you want it |

Please give us time to publish the fix before you share the details.

## Supported versions

| Version | Supported |
|---|---|
| 3.x | Yes. Fixes ship in a new release, so check first that the problem is in the [latest version](https://github.com/Moncada25/fun-phone/releases/latest) |
| Earlier than 3.0 | No |

## Scope

| Area | Priority |
|---|---|
| Password vault, its encryption and its autofill | Critical |
| PIN and biometric access, app lock and encrypted backups | Critical |
| Storage of sensitive data | High |
| Android permissions and exported components | High |
| Network connections | High |
| Call services and call screening | Medium |

Out of scope:

- vulnerabilities in third-party dependencies, which should be reported to their maintainers. Do tell us if
  the way Fun Phone uses one makes it exploitable;
- attacks that need physical access to an unlocked phone;
- social engineering;
- denial of service.

## Check your download

Install Fun Phone only from [Google Play](https://play.google.com/store/apps/details?id=com.bookverse.contacts)
or [GitHub Releases](https://github.com/Moncada25/fun-phone/releases). The [README](README.md#download)
explains how to verify the signature of the community APK.
