---
name: cozyla-android
description: Build, debug, review, resize-test or install native Android widgets in Cozyla Widgets. Use for RemoteViews, CalendarContract, launcher compatibility, release checks and targeted ADB installs in this repository.
---

# Cozyla Android workflow

Read `AGENTS.md` first. Map the name to a provider in `docs/widget-catalog.md`. One APK updates every widget. Never assume a device address, account, grid size or connection port.

## Reproduce the failure

1. Check branch and local edits. Trace provider registration, metadata, preview, layout, state by widget ID, renderer, update path and tests. For new widgets use the catalog checklist. Check for drift between code, setup instructions, permissions and SDK pins.
2. Separate picker, placement, configuration, data, job, layout and host delivery. For a missing widget try a clean emulator placement. For a stuck widget inspect scheduling and reapply. For missing events start with a visible synthetic calendar. Never pull real event data or publish device dumps.
3. Write the smallest failing test or capture a repeatable launcher sequence. Use JVM tests for calculations, Robolectric for provider contracts and measured layouts, and a launcher for placement, taps and resizing. For example run `./gradlew testDebugUnitTest --tests '*Calendar*'`.
4. Keep platform callbacks in the provider, data access in the repository and layout decisions in a testable size policy. Prefer the existing Java and XML structure. Verify platform changes against the primary links in `docs/widget-best-practices.md`.

## Prove the change

- Apply the matrix in `docs/widget-best-practices.md`. Exercise the minimum, both sides of each breakpoint, orientation changes and large-to-small reapply. Assert measured bounds, content and tap targets. Include dense and empty content.
- For Calendar cover Friday vs Sunday, all-day UTC, overnight and DST, conflicting short events, selection isolation, denied access, recovery and rapid navigation. Start with CalendarHostTest, CalendarTimelineLayoutTest and CalendarRepositoryTest.
- Use an isolated tablet AVD with synthetic fixtures. Check fresh placement, APK replacement, settings persistence and reboot. Confirm vendor-specific behavior separately on Cozyla.
- Bump the shared version once per installable change. Run `scripts/verify-android.sh`. Review lint changes and `git diff --check`. Before any push verify commit identity, staged changes and `scripts/check-repo-privacy.sh --history`. Block publication on failure. The only approved historical warning is the pinned author metadata in the privacy script. Never add exceptions to pass a release. Use an explicit verified GitHub noreply author for squash merges and recheck the resulting main branch.
- Install physically only when requested. Follow `docs/versioning-and-install.md`. Use one authorized target. Never uninstall to resolve a signing conflict, print pairing data or disable device security. When asked for instructions leave the tablet alone.
- Report build number, concrete defects fixed, evidence, uncovered states and next physical test. Mark device verification pending until the actual updated widget is observed.
