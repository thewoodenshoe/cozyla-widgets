# AI Contributor Instructions

Read and follow `/AGENTS.md` before changing this repository. Its Public Repository Security Rules are mandatory. Use the shared workflow in `.agents/skills/cozyla-android/SKILL.md` and the resize, lifecycle and launcher checks in `docs/widget-best-practices.md`. Test both sides of layout breakpoints and reapply, including permission loss. Distinguish emulator evidence from Cozyla results.

- Assume all generated code, tests, documentation, commit messages, and workflow output will be public.
- Assume users start from zero. Keep install docs plain enough for non-technical tablet owners and explicit about security decisions.
- Use only synthetic fixture data. Never copy values from a connected Android device, calendar provider, `.env`, `local.properties`, ignored files, terminal history, or screenshots.
- Android owns calendar sync. Calendar data must stay local and read-only. The shared APK uses network access for weather and quote updates. Require explicit approval and a documented threat model for new transmissions.
- Minimize exported Android components, keep `PendingIntent` objects explicit and immutable, and keep app-private preferences out of backup.
- Pin build downloads and GitHub Actions to immutable versions. Do not add dependencies without a concrete reliability or security benefit.
- Before proposing a public push, run:

```sh
scripts/verify-android.sh
scripts/check-repo-privacy.sh --history
```

Stop publication when any check fails. Follow `SECURITY.md` for vulnerability reports.
