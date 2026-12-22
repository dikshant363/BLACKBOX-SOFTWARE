# Safe GitHub Workflow Guide

Repository: `https://github.com/dikshant363/BLACKBOX-SOFTWARE` *(private)*

## Golden Rules Enforced by `blackbox-dev-studio`
1. **Never commit or force-push directly to `main` / `master`.** All work happens on `dev/*`, `feat/*`, `fix/*`, `docs/*`, or `chore/*`.
2. **Always review changed files & readable diff** before committing.
3. **Never commit secrets** (`.env*`, `*.keystore`, `*.jks`, `*.pem`, `*.key`). Dev Studio blocks secret filenames automatically, and you can double-check with `gitleaks`.
4. **Always use fast-forward pulls (`git pull --ff-only`)** so history never gets silently rewritten.
5. **Every push to `dev/**` triggers GitHub Actions CI** (`testDebugUnitTest`, `lintDebug`, `assembleDebug`, unsigned `bundleRelease`).

## Typical Beginner Loop
1. Check **Git & GitHub** tab → review changed files & diff.
2. Enter a short clear commit message (e.g. `feat: add waveform bar`) → confirm **Stage & Commit**.
3. Click **Push Branch** (no `--force`).
4. Open **Cloud Builds (CI)** tab → confirm green **`SUCCESS`** before opening a Pull Request into `main`.
