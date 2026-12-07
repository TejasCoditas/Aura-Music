# Aura Music – Project Rules

## Branching
- Work directly on `main` (this is a personal fork); do not create feature branches unless asked.
- Push to `main` with `git push origin main`. Tag pushes are blocked in cloud sessions – releases are created by CI, never by hand.

## Commit messages drive releases (IMPORTANT)
Every push to `main` runs `.github/workflows/android.yml`, which reads commit messages since the latest `v*` tag
(`.github/scripts/next_version.sh`), picks a semver bump, builds, tags and publishes a release.
Start the **subject line** with one of these keywords:

| Keyword at start of subject | Bump |
|---|---|
| `feat:` / `add` / `new` / `implement` | minor |
| `fix:` / `bug` / `hotfix` / `perf` / `refactor` / `improve` / `update` / `revert` | patch |
| `feat!:` or body contains `BREAKING CHANGE` | major |
| `docs:` / `chore:` / `ci:` / `test:` (no keyword) | no release (the pushed commit itself must have a keyword; pending earlier fix/feat commits ship with the next keyword commit) |
| `[skip release]` anywhere in the latest commit | no release |

- Force a bump with `[release major|minor|patch]` in the message when the prefix doesn't match.
- Use `[skip release]` for work-in-progress or intermediate commits so they don't ship a build.
- Prefer one meaningful commit per push; the highest bump among all commits since the last tag wins.
- Never create or edit tags, `versionName`, or `release-docs/vX.Y.Z.md` just to release – CI does it.
  (The CI bot commits `chore(release): vX.Y.Z [skip release]` back to `main`.)

## Release notes
- If `release-docs/vX.Y.Z.md` exists for the computed version it is used as the release body; otherwise CI generates one from commit subjects.
- To hand-write notes, commit `release-docs/vX.Y.Z.md` (matching the next version) **before** pushing the releasing commit.

## Secrets
- None are mandatory. Optional: `SUPABASE_PUBLIC_URL`, `SUPABASE_ANON_KEY`, `GOOGLE_SERVICES_JSON`, `FIREBASE_SERVICE_ACCOUNT`
  (signing uses the committed `keystore/release.keystore`).

## Code notes
- Playback queue/shuffle/repeat live in `core/media/AuraPlayerManager.kt` (`isShuffleEnabled` and `repeatMode` are independent).
- Anything that plays from a filtered/searched list must pass the **full source list** as the queue, never the filtered view.
- No Android SDK in cloud sessions: verify compilation via the GitHub Actions run (`gh api repos/<owner>/<repo>/actions/runs`).
- Kotlin: use `0.5f` Float literals for `Color.copy(alpha = ...)`.
