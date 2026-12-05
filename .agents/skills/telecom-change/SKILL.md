---
name: telecom-change
description: Change Fun Phone's default-dialer and call flow (InCallService, call screens, call notifications, audio routing) while keeping the Telecom contract and its regression matrix. Use for changes in the call services, CallController, DefaultCallRepository, in-call screens or the manifest telecom entries.
---

# Telecom change

A regression here breaks phone calls for people who use Fun Phone as their default dialer.

## Steps

1. Read `TELECOM_REGRESSION_MATRIX.md` and the services in `:app`: `FunPhoneInCallService`,
   `IncomingCallService`, `OngoingCallService`, `NotificationService` and
   `CallNotificationManager`, plus `CallController` and `DefaultCallRepository`.
2. Keep the contract: services, receivers, intent filters, permissions and notification channels
   in `app/src/main/AndroidManifest.xml`. Never rename classes Android stores by name.
3. Put the decision logic in pure policies and cover it with JVM tests before touching services.
4. Keep the restore target, audio routing, lock screen and banner behaviour consistent across the
   incoming, ongoing and ended states.
5. Validate:
   - `./scripts/verify-telecom-contract.sh`
   - unit tests of `:app` and of the affected modules
   - `./scripts/smoke-emulator-incoming-call.sh` on an emulator when it is available
   - the rows of the manual matrix that the change touches. Name the ones that need a real device,
     carrier or OEM, and leave them to the user.
