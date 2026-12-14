# Versioning and Install Policy

## Versioning

Android uses two separate values:

- `versionCode`: internal positive integer used to decide upgrade/downgrade order.
- `versionName`: user-visible version string.

Project policy:

- Increment `versionCode` for every APK intended for installation on a device.
- Never reuse or decrease `versionCode` for normal installs.
- Use readable pre-release version names such as `0.1.0`, `0.2.0`, etc.
- Keep version settings in `app/build.gradle.kts`, not in `AndroidManifest.xml`.

Current release:

- `versionCode = 38`
- `versionName = "0.12.12"`
- Purpose: align appointment and hour positions on oversized hosts, soften calendar styling at all sizes and request local calendar refreshes every five minutes while awake.

## Install Path

A debug APK is sufficient for personal sideloading as long as updates are built with the same local debug signing key. Public distributors must use and protect their own release signing key outside the repository.

Required device state:

- Developer options enabled.
- USB debugging or wireless debugging enabled.
- The development machine authorized by the device.
- `adb devices -l` shows the device as `device`.

Use a trusted network. Replace the placeholders, including angle brackets. Pair only if this computer is no longer paired. Enter the code in the prompt. Use the main Wireless debugging screen for the separate connect port.

```sh
adb pair "<device-ip>:<pairing-port>"
adb connect "<device-ip>:<debug-port>"
adb devices -l
COZYLA_ADB_TARGET="<device-ip>:<debug-port>" scripts/push-widget.sh calendar
```

Run one install for the whole catalog. The helper checks the current files, tests and builds before installing to one authorized target. A serial also works for USB or an explicitly selected emulator. Without a target it requires a single physical device. For repeat installs, see the ignored settings in the README. Disable wireless debugging when done.

Manual APK sideloading is a fallback, but it is worse for iteration. ADB install is the correct path for rapid widget testing.

Sources:

- https://developer.android.com/studio/publish/versioning
- https://developer.android.com/reference/android/widget/RemoteViews
- https://developer.android.com/reference/android/widget/TextClock
