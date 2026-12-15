# Building reliable Cozyla widgets

Use this checklist with [AGENTS.md](../AGENTS.md) and the [catalog](widget-catalog.md). The goal is correct content after real launcher transitions, not just an APK that installs.

## Host and platform boundaries

- [Cozyla Calendar+](https://support.cozyla.com/hc/en-us/articles/26643934200731-Customize-Widgets-on-the-Home-Screen) documents adding an app widget from a long press, dragging and resizing it. Use Android App Widgets by default. That guidance does not guarantee exact sizes, automatic setup, preview format, broadcast delivery or the same behavior on every firmware.
- Prior project observations on Cozyla include legacy picker images on Android 14, repeated updates when components are toggled and unreliable Countdown broadcast taps. Keep both preview formats and the existing declared job services. For Countdown test fast explicit broadcasts first, then the opt-in no-display compatibility controls if taps are lost. Reproduce on the current launcher before applying a workaround to another widget.
- The [Cozyla calendar integration](https://support.cozyla.com/hc/en-us/articles/44232569069211-How-to-sync-Google-Calendar-with-Cozyla-Calendar) and the [Android Calendar Provider](https://developer.android.com/identity/providers/calendar-provider) are different interfaces. Confirm visible local calendars in setup. A linked vendor account alone is not proof that the Android provider has events.

## Layout and accessibility

1. Follow the [widget quality guidelines](https://developer.android.com/docs/quality-guidelines/widget-quality) and [provider contract](https://developer.android.com/develop/ui/views/appwidgets). Declare initial layout, description, min and resize bounds, target cells, resize axes and [both previews](https://developer.android.com/develop/ui/views/appwidgets/previews). Use realistic synthetic preview data. Match the shipped layout.
2. Treat target cells as hints. Use dp for host dimensions and sp for text. Fill the host bounds. Prefer a few responsive layouts. For time grids whose geometry depends on height, use [exact sizes on API 31+](https://developer.android.com/develop/ui/views/appwidgets/layouts). Handle absent, empty, duplicate or zero sizes and retain the older min-bounds fallback. Cap variants and payload sizes. Never combine independent maxima as if the host guaranteed that rectangle.
3. Keep the layout RemoteViews-compatible. Reset text, visibility, styles, actions and sensitive content during reapply. A hidden title may still be in a reused hierarchy. Test the old and new hierarchy, not only the size classifier.
4. Prefer fewer rows or an explicit overflow count to unreadable type. Keep action targets at least 48 x 48 dp, label icons, preserve contrast and check long translations, larger fonts and RTL. Test [system bar insets](https://developer.android.com/develop/ui/views/layout/edge-to-edge) on configuration screens when targeting API 35+.

## Lifecycle and data

- [Configuration](https://developer.android.com/develop/ui/views/appwidgets/configuration) must validate the widget ID and provider, start canceled, preserve draft state and update on successful save. If setup is optional on Android 12+, render an actionable first state and retain a reconfiguration path. Do not assume the launcher automatically opens setup.
- Key state, action identity and jobs per instance. PendingIntent extras alone do not distinguish actions. Use explicit immutable internal actions. Clean up work and preferences on deletion. Test a second instance to detect cross-talk.
- Keep blocking work off provider and [JobService](https://developer.android.com/reference/android/app/job/JobService) callbacks. Cancel stopped queries, discard obsolete results and finish each active job once. Check schedule rejection. Separate setup, denied access, empty data, transient error and last good content. Do not display cached titles after detecting permission loss.
- [Periodic updates](https://developer.android.com/develop/ui/views/appwidgets/advanced) are inexact, with a 30-minute minimum for nonzero provider periods. Use host clocks for ticking time. For Countdown measure a complete ten-second run, the first displayed value, and one alarm playback at zero with and without the app process alive. Test denied alarm access, pause/resume under five seconds and stale alarms. Offer refresh for data widgets. Test replacement, unlock, reboot and relevant date, time and zone changes. Avoid polling or triggering a refresh loop.
- For Week Calendar, use [Instances](https://developer.android.com/reference/android/provider/CalendarContract.Instances) for recurring events, filter by visibility and explicitly selected IDs, skip cancelled or invalid intervals and keep titles out of persistent storage. Treat [all-day events](https://developer.android.com/reference/android/provider/CalendarContract.Events) as UTC dates with exclusive ends. Compute local day boundaries with calendar arithmetic, including DST. Use device time format. Bound long titles and avoid logging rows.
- When Google Calendar and the launcher disagree, compare the same dates and calendar selections against the Android provider. A successful sync request does not guarantee matching rows. Verify shared invitation identity before combining copies; never infer deletion from a title, duration, missing search result or recurrence pattern. Test hiding, restoring, switching weeks and updating a second widget independently. Never clear storage as a diagnostic step.
- Check the merged manifest and [security model](../SECURITY.md) before exposing a component, adding a dependency or changing data flow. A permission belongs to the shared APK. Use the Gradle wrapper, CI JDK and declared SDKs. Review behavior changes before raising target SDK.

## Verification matrix

Use each provider's actual minimum and default. These are repeatable Week Calendar samples in dp, not a claim about Cozyla's grid.

| Scenario | Inputs | Required observation |
| --- | --- | --- |
| Minimum and compact | 250 x 100, 300 x 120 | Useful content or setup, no false empty label on an all-day date |
| Wide, square, default | 620 x 160, 300 x 300, 620 x 300 | Actions fit, no invisible overflow, readable dates and bounded titles |
| Breakpoints | Width 419/420, 459/460, 499/500 and height 159/160, 189/190, 239/240, 359/360 | Change one dimension at a time. Check visible controls, slot count and time format |
| Large, tall, repeated resize | 1000 x 700, 500 x 800, then shrink and expand | No stale days, overlap, cut-off bottom event or misaligned hour rows |
| Host differences | Pre-31 fallback, API 31+ exact sizes, API 34 tablet and target API | Missing options, multiple sizes, rotation, large text and supported theme states |
| Lifecycle | Fresh placement, cancel, deny, grant, select, edit, delete, replace, reboot | Correct result, recovery and persistence per instance, no stuck loading |
| Calendar content | Empty, all-day, night, DST, year rollover, short adjacent events, dense overlaps | Friday vs Sunday, local dates, visible overflow and no conflicting text |

Use deterministic measured bounds for XML and pixel **and** text bounds for bitmap renderers. Exercise the user's primary action on a launcher. Keep real screenshots and diagnostics private. Report the tested subset and remaining gaps.

Run `scripts/verify-android.sh` and inspect lint warnings. Before publishing run `scripts/check-repo-privacy.sh --history` as well. For an authorized install use the [targeted install procedure](versioning-and-install.md), then inspect the version and widget on that launcher. Never treat a successful build or emulator test as physical verification.
