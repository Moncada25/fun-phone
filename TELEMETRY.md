# Telemetry policy

Fun Phone 3.18.0+ sends no analytics or telemetry in either Play or Community builds.

The code keeps a small `Telemetry` interface so product events remain decoupled from UI code, but
both release containers bind it to `NoOpTelemetry`. No event, identifier, contact value, phone
number, call metadata, free-form text, or device information leaves the app through it.

This policy covers Fun Phone's own code. Play versions up to 3.23.0 also include Google ML Kit for QR
scanning, and [Google states](https://developers.google.com/ml-kit/android-data-disclosure) that the SDK sends it
diagnostic and usage metrics. Later Play versions and the Community distribution don't include it. See PLAY-002 in
[PRIVACY_DATA_FLOW.md](PRIVACY_DATA_FLOW.md).

Release verification:

1. Confirm the merged release manifest contains `INTERNET` and `ACCESS_NETWORK_STATE` for the
   disclosed Nager.Date holiday lookup and the user-requested HTTPS social/web preview.
2. Confirm the Play runtime dependency graph has no Firebase, Crashlytics, Analytics, Auth,
   Storage, App Check, Google Services, ML Kit, Google `datatransport`, or advertising SDK.
3. Exercise onboarding, calls, contact sharing, QR generation, settings, review eligibility, and
   social/web preview while inspecting traffic; only the holidays and user-requested preview flows
   may access the network.
4. Treat any additional host, telemetry sink or background network access as a privacy-model change
   requiring a new review of this file, `PRIVACY.md`, and Play Data Safety before release.
