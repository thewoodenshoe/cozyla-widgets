# Widget Catalog

This project is a catalog of Android widgets. Each widget should be independently understandable, testable, and installable through the shared APK.

## Current Widgets

| ID | Name | Version | Provider | Layout | Status |
| --- | --- | --- | --- | --- | --- |
| `clock` | Clock | 0.13.1 | `com.cozyla.widgets.clock.ClockWidgetProvider` | `widget_clock.xml` | MVP |
| `calendar` | Week Calendar | 0.13.1 | `com.cozyla.widgets.calendar.CalendarWidgetProvider` | `widget_calendar.xml` | Android 14 emulator and Cozyla tested |
| `quote` | Quote of the Day | 0.13.1 | `com.cozyla.widgets.quote.QuoteWidgetProvider` | `widget_quote.xml` | MVP |
| `chores` | Chore Wheel | 0.13.1 | `com.cozyla.widgets.chores.ChoreWheelProvider` | `widget_chore_wheel.xml` | MVP |
| `countdown` | Countdown | 0.13.1 | `com.cozyla.widgets.countdown.CountdownWidgetProvider` | `widget_countdown.xml` | MVP |
| `weather` | Weather | 0.13.1 | `com.cozyla.widgets.weather.WeatherWidgetProvider` | `widget_weather.xml` | MVP |
| `photos` | Photo Frame | 0.13.1 | `com.cozyla.widgets.photos.PhotoFrameWidgetProvider` | `widget_photo_frame.xml` | MVP |

## Week Calendar

- Monday-first Week and Monday-Friday Workweek modes
- explicit selection per widget from visible Android calendars, initially none selected
- compact, wide-short, square, default, and large-tablet size policies
- configurable whole-hour timeline on Android 12+ at 500 x 360 dp or larger, defaulting to 6:00 AM-midnight
- shorter timeline ranges enlarge each hour and event while preserving overlap lanes and compact all-day strips
- previous, today, next, refresh, open-calendar, and reconfigure actions
- manual refresh requests [Android account sync](https://developer.android.com/reference/android/content/ContentResolver#requestSync(android.accounts.Account,java.lang.String,android.os.Bundle)) for selected visible calendars with sync enabled. On API 33+, use the system account chooser in widget settings for accounts not yet visible to the app. On API 34+ also check for a visible calendar sync adapter. Request status is not proof of a completed cloud sync.
- on Android 7+ a [content trigger](https://developer.android.com/reference/android/app/job/JobInfo.Builder#addTriggerContentUri(android.app.job.JobInfo.TriggerContentUri)) rereads local changes. A shared five-minute [non-waking alarm](https://developer.android.com/reference/android/app/AlarmManager#setRepeating(int,long,long,android.app.PendingIntent)) requests local reads on all supported versions. It is inexact and can be delayed. The launcher timer remains a fallback. Only manual Refresh requests account sync.
- matching Google invitations with the same organizer, source ID, title and occurrence across selected calendars count once. Do not merge on title or time alone.
- **Hide events on this widget** stores only opaque, per-widget keys for selected entries. The list uses the displayed week. Hiding a series applies across weeks; a distinct exception or rescheduled event may reappear. **Show all** restores every hidden item on this widget. Providers without source metadata can still display events.
- timed spans covering a whole local day or lasting at least 48 hours are counted above the grid. Real all-day events retain their UTC dates.
- `CalendarContract.Instances` queries performed off the main thread through `JobScheduler`

Direct Google OAuth is intentionally not embedded in the widget. Android owns account authentication and calendar synchronization; the widget receives read-only access after the user grants `READ_CALENDAR` in its configuration Activity.

## Quote of the Day

- fetches quote of the day from ZenQuotes
- falls back to built-in attributed quotes when offline or the API fails
- displayed as `quote - author`
- resizable static widget

## Chore Wheel

- configuration Activity accepts chores and can reserve slot 8 as a green `No chores` result
- chores are stored only in app-private preferences for that widget instance
- wheel tap opens a native spin Activity with smooth Canvas animation and redraws the widget when the result is picked
- full-screen wheel center and `Spin again` both start a spin
- `No chores` results play a longer Canvas fireworks celebration and tone sequence
- close-call animation targets land near a segment boundary about half the time
- result text is computed from the final wheel rotation under the pointer, and the green slot is explicit metadata rather than a label-name guess
- full-screen spin view includes `Spin again` and `Done` controls after each completed spin
- wheel labels are placed from the same segment-center angle used to paint their colored wedge
- long wheel labels are wrapped/scaled against measured segment width so they stay inside their wedge

## Countdown

- Start, Pause, Reset and duration changes use private, immutable foreground broadcasts. Select the legacy no-display Activity in the app only for launchers that miss taps.
- Android 7+ uses the launcher's [countdown chronometer](https://developer.android.com/reference/android/widget/RemoteViews#setChronometerCountDown(int,%20boolean)) with an [elapsed realtime](https://developer.android.com/reference/android/os/SystemClock#elapsedRealtime()) deadline. Only the displayed seconds round up. Android 6 redraws once per second while the process is alive.
- Each timer uses one [exact wakeup alarm](https://developer.android.com/develop/background-work/services/alarms) at the deadline. A local callback covers short timers Android may defer. Both routes share one completion check. The completion sound uses alarm volume; Do Not Disturb, device sleep policies and the user's audio settings still apply.
- On Android 12+ grant Alarms & reminders before starting. Revoking access cancels alarms. Package refresh and reboot restore active timers, not expired alerts from an earlier boot or install.
- The default alert is a synthesized horn. For a private debug build, decode a recording to headerless mono signed 16-bit little-endian PCM at 24 kHz, at most eight seconds, in `app/src/debug/assets/countdown_alert.pcm` (gitignored). Do not include source metadata. Verify the asset locally in the APK; never share that APK. Without this file the same code builds with the default horn.
- The launcher may undercut the declared minimum width. At 260 dp or taller and below 276 dp wide, pair the minute controls above the second controls. Test 179 x 362 dp as well as the advertised sizes.
- Minimum 212 x 150 dp. Test the hour boundary, rapid taps, zero, repeated starts, a paused timer, a second widget and the compatibility control on the actual launcher.

## Weather

- configuration Activity searches by city and defaults to Charleston, SC
- Open-Meteo supplies weather and UV strength without API keys
- NOAA CO-OPS supplies high/low tide prediction cards when a station is configured
- moon phase is calculated locally and drawn as a circle in the widget bitmap
- rendered as a bitmap for better visual control across resized widget surfaces

## Photo Frame

- configuration Activity uses Android's system photo picker
- configuration Activity also offers Android's file browser as a fallback when the photo picker does not expose Google Photos
- stores selected photo URIs and slideshow interval only in app-private preferences
- supports static photo or slideshow mode
- tapping the widget opens Google Photos when installed, otherwise photos.google.com

## Adding A Widget

For each new widget:

1. Add a provider class under `app/src/main/java/com/cozyla/widgets/<widget-id>/`.
2. Add a layout under `app/src/main/res/layout/widget_<widget-id>.xml`.
3. Add metadata under `app/src/main/res/xml/<widget-id>_widget_info.xml`.
4. Register the provider in `AndroidManifest.xml`.
5. Add tests for metadata and layout contracts.
6. Add the widget to `README.md` and this catalog.
7. Update the picker preview and verify the widget on a physical device.

Keep widget IDs stable because scripts and docs use them.
