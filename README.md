# Cozyla Widgets

Welcome. This project installs custom Android home-screen widgets for a Cozyla tablet.

Cozyla runs Android, similar to a big phone or tablet. Android supports widgets. This repo builds one Android app called **Cozyla Widgets**, and that app adds several new widgets to Cozyla's widget picker.

## Included Widgets

One install adds all of these widgets:

| Widget | Version | What it does | Setup needed |
| --- | --- | --- | --- |
| Clock | 0.13.1 | Shows the current time and date. | None. |
| Week Calendar | 0.13.1 | Shows a Monday-first Week or Workweek calendar from calendars already synced on the tablet. | Add your Google account to Android and allow calendar access. |
| Quote of the Day | 0.13.1 | Fetches a daily quote with author attribution and keeps a built-in fallback quote. | Internet helps, but it still shows a built-in quote if offline. |
| Chore Wheel | 0.13.1 | Lets you enter chores and tap the wheel center to launch a casino-style animated picker. | Enter 2 to 8 chores. Slot 8 can optionally be green `No chores`. |
| Countdown | 0.13.1 | Counts down on the home screen and plays an alert at zero. | On Android 12 or newer, allow alarms when prompted. |
| Weather | 0.13.1 | Shows weather, UV strength, tides, and a graphical moon phase. | Search for a city. Default is Charleston, SC. Add a NOAA tide station only if you want tide cards. |
| Photo Frame | 0.13.1 | Shows one selected photo or a slideshow from photos picked on the tablet. | Pick photos through Android's photo picker or file browser. |

Open the **Cozyla Widgets** app on the tablet to see the installed app version. The version above should match that screen after you install.

## Index

1. [Read This First](#read-this-first)
2. [Getting Started](#getting-started)
3. [One-Time Computer Setup](#one-time-computer-setup)
4. [One-Time Cozyla Setup](#one-time-cozyla-setup)
5. [Download This Repo](#download-this-repo)
6. [Connect To Cozyla](#connect-to-cozyla)
7. [Install The Widgets](#install-the-widgets)
8. [Add A Widget On Cozyla](#add-a-widget-on-cozyla)
9. [Widget Setup Notes](#widget-setup-notes)
10. [Privacy](#privacy)
11. [For Contributors](#for-contributors)

## Read This First

This is community code. It is public so anyone can inspect it, but public does not mean automatically safe. Before installing anything from the internet, do your own check.

An easy safety check is to paste this into ChatGPT, Grok, Claude, or another AI tool:

```text
Scan this repo for code that could exploit me, steal data, leak credentials, install malware, or do anything unsafe: https://github.com/thewoodenshoe/cozyla-widgets
```

Then read the answer and decide for yourself.

## Getting Started

The simple idea:

1. Prepare your computer once.
2. Open Cozyla settings once so your computer is allowed to install apps over Wi-Fi.
3. Download this repo.
4. Run one command to build and install the widgets.
5. Add the widgets from Cozyla's normal widget picker.

Do you need Android Studio? Not to use the widgets day to day. But if you are installing from source code, your computer does need the Android SDK so it can build an APK file. Android Studio is the easiest way for most people to install that SDK once.

The helper script builds the app for you. You do not need to understand Android development.

## One-Time Computer Setup

Install these on your computer:

1. [Git](https://git-scm.com/downloads), so you can download this repo.
2. [Android Studio](https://developer.android.com/studio), then open it once so it installs the Android SDK.
3. [Android Platform Tools](https://developer.android.com/tools/releases/platform-tools), especially `adb`, if your terminal does not already know the `adb` command.
4. JDK 17, if your Android Studio setup did not already include Java.

This is a one-time setup. Once it works, installing updates is much faster.

## One-Time Cozyla Setup

On the Cozyla tablet:

1. Open **Settings**.
2. Open **About tablet**.
3. Tap **Build number** several times until Developer options are enabled.
4. Go back to **Settings**.
5. Open **Developer options**.
6. Turn on **Wireless debugging**.
7. Open **Wireless debugging**.
8. Choose **Pair device with pairing code**.
9. Keep that screen open while you pair. Enter the code only in the Terminal prompt. Do not send or save it.
10. Return to **Wireless debugging** for the current **IP address & port**.

The pairing port and wireless debugging port are different. That part matters.

## Download This Repo

Open Terminal on Mac or PowerShell on Windows:

```sh
git clone https://github.com/thewoodenshoe/cozyla-widgets.git
cd cozyla-widgets
```

## Connect To Cozyla

Connect both devices to the same trusted Wi-Fi. Replace each placeholder, including the angle brackets, with the value on the tablet. Skip pairing if this computer is still listed under **Paired devices**. Otherwise, use the pairing screen:

```sh
adb pair <tablet-ip>:<pairing-port>
```

Enter the pairing code when asked.

Then connect using the wireless debugging port:

```sh
adb connect <tablet-ip>:<debug-port>
adb devices -l
```

You are ready when `adb devices -l` shows the tablet as `device`.

If it says `unauthorized`, look at Cozyla and approve the debugging prompt. If it says `offline`, turn Wireless debugging off and on, then reconnect.

## Install The Widgets

Mac or Linux:

```sh
COZYLA_ADB_TARGET="<tablet-ip>:<debug-port>" scripts/push-widget.sh calendar
```

Windows PowerShell:

```powershell
.\gradlew.bat testDebugUnitTest lintDebug assembleDebug
adb -s "<tablet-ip>:<debug-port>" install -r app\build\outputs\apk\debug\app-debug.apk
```

The helper script installs the whole **Cozyla Widgets** app, briefly opens it once so existing widgets refresh, then returns to the home screen. You do not install each widget separately. The word after the script is only a friendly label for the install command, so any of these work:

```text
clock
calendar
quote
chores
countdown
weather
photos
```

After installation, turn off **Wireless debugging**. For the next update, turn it back on and check the port again. [Android wireless debugging guide](https://developer.android.com/tools/adb).

## Add A Widget On Cozyla

After installing:

1. Go to the Cozyla home screen.
2. Long-press an empty area.
3. Choose **Widgets**.
4. Find **Cozyla Widgets**.
5. Drag a widget onto the home screen.
6. Resize it with the home-screen handles.

## Widget Setup Notes

### Clock

No setup. Add it from the widget picker and resize it.

### Week Calendar

Before using the calendar widget, add your Google account to Android on the Cozyla tablet and make sure Calendar sync is on. The widget reads Android's local calendar. It does not ask for your Google password.

Tap **Tap to choose calendars** if setup does not open automatically. Grant calendar access, select only the calendars you want everyone nearby to see, then choose **Week** (Monday to Sunday) or **Workweek** (Monday to Friday). Set the timeline hours and tap **Add widget**. A calendar visible only inside Cozyla's own app may not be available to Android widgets.

Small placements show a summary. On Android 12 or newer, enlarge the widget in both directions to see the hourly timeline. Widen it to reveal settings, refresh and Today. A small ongoing count keeps long events out of the hourly grid.

**Refresh** checks calendars stored on the tablet. It also asks Android to sync eligible accounts. On Android 13 or newer, open the widget settings, select your calendars, and tap **Allow account refresh**. Pick an account in Android's chooser and repeat for other selected accounts. Save and tap **Refresh**. This optional step shares the chosen account name with the app, not your Google password.

If Google Calendar no longer shows an event but the widget still does, Android may still list it as active. Open the affected week, tap the widget settings, then **Hide events on this widget**. Check the event and tap **OK > Save changes**. A row marked **(series)** hides the recurring series, not just this week. To undo, uncheck it or choose **Show all**, then save. This changes only this widget, not your calendars or sync settings.

Week Calendar checks the tablet's local calendar about every five minutes while awake, and when Android reports a change. Android can delay background checks, especially during sleep. This timer does not force Google to sync. Tap **Refresh** to request an account sync.

**Sync requested** means Android received a request, not that a cloud sync finished. **Checked device** or **Device only** describes a local read. If a deletion is missing, check the same calendar in Google Calendar on the web, then on the tablet under **Google Calendar > Menu > Refresh**. Check Android's **Account sync > Calendar** setting for each account. Follow [Google's sync troubleshooting guide](https://support.google.com/calendar/answer/6261951?co=GENIE.Platform%3DAndroid&hl=en) before considering a storage reset, which can erase unsynced changes.

### Quote of the Day

No account setup. It fetches a quote from the internet when available and uses a built-in fallback quote when offline.

### Chore Wheel

When you add it, enter chores and optionally make slot 8 a green `No chores` slot.

### Countdown

1. If you see **Allow alarms**, tap it, allow **Alarms & reminders** for Cozyla Widgets and go back to the home screen. This is only for the timer. Check that the tablet's **Alarm** volume is audible.
2. Set a time with the minute and ten-second buttons. Tap **Start**. The timer counts down on the home screen. Tap **Pause** to stop and **Start** to continue. **Reset** returns to the time you set.
3. At zero, the timer plays your alert (two horn blasts by default). The tablet also vibrates if supported. Tap **Start** to repeat the timer.

For a personal sound, give your coding assistant a short recording (up to eight seconds) and ask it to use the [local sound instructions](docs/widget-catalog.md#countdown) before installing. The recording stays out of GitHub. Don't share the resulting installation file: it contains your recording.

If taps do nothing on your launcher, open **Cozyla Widgets**, turn on **Countdown: use legacy controls** and try again. Test a short timer before relying on it. Don't turn off alarm access during a countdown: Android cancels pending alarms.

### Weather

Search for a city. The default is Charleston, SC. Weather and UV use Open-Meteo. Tides use NOAA only when a station is configured.

If you want tides, enter a NOAA tide station ID for your area. If you do not know the station ID, leave it alone and the widget will still show weather, UV, and moon phase.

### Photo Frame

The included Photo Frame uses a fixed selection. Pick one photo for a still frame or several for a slideshow. It does not follow a folder. **Browse files** works without a Google Photos account.

#### A slideshow you can update from a Mac

For a folder that changes over time, try [Material Photo Widget](https://play.google.com/store/apps/details?id=com.fibelatti.photowidget), a separate [open-source app](https://github.com/fibelatti/photo-widget). It can sit alongside your other widgets. You don't need to rebuild or install Cozyla Widgets to send photos.

1. Install Material Photo Widget on the tablet. On the Mac, install [Android platform tools](https://developer.android.com/tools/releases/platform-tools) and Apple's Command Line Tools (`xcode-select --install` if needed).
2. [Connect to the tablet](#connect-to-cozyla) and save its address in [your private configuration](#privacy). For USB instead, authorize USB debugging and set `COZYLA_ADB_TARGET` to that tablet's USB serial. Verify the destination first. Debugging gives this Mac broad access to the tablet.
3. In Finder, double-click [Send Photos to Cozyla.command](<Send Photos to Cozyla.command>). Select JPEG, PNG, HEIC or TIFF photos and choose **Send copies**. Turn off debugging after the transfer. Only copies go into **Pictures > CozylaFrame** on the tablet.
4. Open Material Photo Widget itself. Choose **Original** to see the whole picture or **Wide** for a fixed frame. In **Content**, choose **Change source > Folder > Confirm > Pick folder**. Choose **Pictures > CozylaFrame > Use this folder > Allow**. Grant just that folder.
5. Under **Behavior > Photo timer**, choose **Interval**, set **5 minutes** and tap **Apply**. Choose **Add to home screen** and resize the widget. Android can delay automatic changes.

**Later:** run the same Mac shortcut to add more photos. To see changes now, open **Material Photo Widget > My Widgets**, tap your frame and choose **Sync with folder photos**. Folder checks are separate from slide changes. In version 1.50.1, **Settings > Widget settings > Folder sync interval** defaults to six hours and can be reduced to one hour.

The shortcut makes JPEG copies up to 2560 pixels on the long side, applies orientation, and drops source filenames and location metadata. It skips identical copies and never mirrors deletions. To remove a picture, remove the copy from **Pictures > CozylaFrame** using the tablet's Files app and sync again. A `.nomedia` marker asks Android not to index this folder; this is not encryption. Anyone using the tablet can see the photos. Keep personal originals outside the repository.

## Privacy

This repo is designed to be safe to share publicly:

- no committed `.env`
- no committed `local.properties`
- no committed APKs
- no committed screenshots
- no committed signing keys
- no telemetry
- no analytics
- no Google credential files

Permissions used by the app:

- `READ_CALENDAR`: calendar widget
- `INTERNET`: quote and weather widgets
- `ACCESS_NETWORK_STATE`: lets quote and weather refresh jobs wait for network
- `VIBRATE`: countdown timer completion alert
- `SCHEDULE_EXACT_ALARM`: lets Countdown sound at the selected time, even when the app is closed
- `RECEIVE_BOOT_COMPLETED`: refreshes widgets after Cozyla restarts

Private local setup belongs in `.env`, which is ignored by git:

```sh
cp .env.example .env
```

Then edit `.env` using plain values without quotes:

```sh
COZYLA_DEVICE_IP=<tablet-ip>
COZYLA_ADB_TARGET=<tablet-ip>:<debug-port>
```

Never commit real IP addresses, ports, serial numbers, screenshots, pairing codes, or credentials.

## For Contributors

Most people can ignore this section.

Before publishing changes, run:

```sh
scripts/verify-android.sh
scripts/check-repo-privacy.sh --history
```

Read [AGENTS.md](AGENTS.md), [CONTRIBUTING.md](CONTRIBUTING.md), and [SECURITY.md](SECURITY.md) before contributing.

## License

This project is available under the [MIT License](LICENSE).
