# Contributing

Read `AGENTS.md` before changing code. The repository is public and its security rules apply to human and AI-generated contributions.

1. Configure Git with a GitHub noreply email.
2. Create a branch instead of committing directly to `main`.
3. Use synthetic test data and keep all local device details in ignored files.
4. Run the required checks:

```sh
scripts/verify-android.sh
scripts/check-repo-privacy.sh --history
```

5. Follow the [widget test matrix](docs/widget-best-practices.md) and record actual Android versions, sizes, scenarios and any untested device behavior.
6. Only after both checks pass, open a pull request and describe permission, exported-component, storage, dependency, or privacy effects.

Do not report vulnerabilities in a public issue. Follow `SECURITY.md`.
