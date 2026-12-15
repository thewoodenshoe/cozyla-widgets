# Security Policy

## Reporting A Vulnerability

Do not open a public issue for a suspected vulnerability or privacy exposure. Use GitHub's private vulnerability reporting for this repository from the Security tab.

Include the affected version or commit, reproduction steps using synthetic data, impact, and any suggested mitigation. Do not include real calendar content, account details, device identifiers, credentials, or signing keys in the report.

## Security Model

- The app reads calendars through Android's local `CalendarContract` provider after the user grants `READ_CALENDAR`.
- The shared APK has `INTERNET` and `ACCESS_NETWORK_STATE` for weather and quotes. These permissions apply to the entire app. Calendar code must not send calendar or account data over the network. There is no embedded Google OAuth, analytics or telemetry.
- The optional system account chooser grants the shared APK visibility of the chosen account, not credentials. Visibility can outlast widget removal. Refresh only requests a calendar sync for selected, visible, sync-enabled calendars. Account names are not stored. No sync settings are changed. Package visibility queries are limited to the Google calendar app and calendar sync adapter.
- Countdown uses the shared APK's user-controlled `SCHEDULE_EXACT_ALARM` access only for an active, user-started timer. Its controls and finish receiver are private. Duration and deadline stay in app-private storage; the default horn is generated locally. Debug builds can include an optional gitignored timer recording. Treat that APK as private because its audio can be extracted.
- Google accounts and credentials remain managed by Android. The app never receives or stores Google passwords or OAuth tokens.
- Calendar event titles are rendered in the launcher and may remain visible in its cached widget until the next update. For calendars, only selected local calendar IDs and widget display preferences are stored in app-private preferences, which are excluded from backup.
- Local ADB addresses and ports belong in the ignored `.env` file. Pairing codes are entered directly into `adb pair` and must not be stored.

Only the latest commit on `main` is supported. Security fixes may be released without preserving behavior that creates unnecessary exposure.
