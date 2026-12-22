# Changelog — BLACKBOX Software Workspace

All notable verified milestones on branch `dev/studio-foundation`:

## `v1.0.0-alpha` — 2026-12-22
### Phase 9 — Final Quality & Release Prep
- Added `docs/architecture/ARCHITECTURE.md`, `docs/development/TESTING_GUIDE.md`, and `docs/development/CHANGELOG.md`.
- Polished Dev Studio `v1.0.0-alpha` labels, Git subtitle, and Upcoming Tools status accuracy.
- Final regression tests, `gitleaks` scan, hygiene check, and headless Chrome UI check.

### Phase 8 (`7e9a9a7`) — Safe GitHub Workflow Controls
- Added guarded branch creation, `--ff-only` pull, confirmation & secret-checked commit, no-force push, and `main`/`master` protection.
- Added `docs/development/GITHUB_WORKFLOW.md` and Studio test coverage (`9/9 PASS`).

### Phase 7 (`a1cf6a2`) — Cloud Build & Test Automation
- Upgraded `.github/workflows/android-build.yml` with **`lintDebug`** + unsigned **`bundleRelease`** AAB.
- Added `src/ci-ops.mjs` + live **`Cloud Builds (CI)`** tab + `docs/development/BUILD_GUIDE.md`.
- Verified green on GitHub Actions run **`51032029389`** (`5m 49s`, all 4 artifacts uploaded).

### Phase 6 (`d6c235b`) — Provisional BLE Protocol & Mock Peripheral
- Added `docs/ble-protocol/BLACKBOX_BLE_PROTOCOL.md` (`v0.1.0-PROVISIONAL`), `BleProtocol.kt`, `MockBlePeripheral.kt`, interactive transfer harness in `DeviceScreen.kt`, and 6 `BleProtocolTest` JUnit4 tests (15 total).
- Verified green on GitHub Actions run **`51030601088`** (`2m 22s`, APK `16.37 MB`).

### Phase 5 (`e35850c`) — Android Repository & Core Screens
- Added `RecordingRepository`, `RecordingDetailScreen` (`Play` / `Transcript` / `Summary` / `GPS`, rename/favorite/delete confirm), `EmergencyScreen`, offline transcript search, and `RecordingRepositoryTest`.
- Verified green on GitHub Actions run **`51028294723`** (`2m 25s`, APK `16.36 MB`).

### Phases 0–4 (`9629583`, `913bf91`) — Inspection, Dev Studio, Kotlin Scaffold & Cloud CI
- Completed macOS env & GitHub repo inspection (`dikshant363/BLACKBOX-SOFTWARE`).
- Built zero-dep local `blackbox-dev-studio` (`127.0.0.1`, env checker, sandboxed file viewer, allowlisted runner, offline AI assistant).
- Scaffolded genuine native Kotlin `2.0.21` + AGP `8.7.3` + Compose BOM `2024.12.01` `blackbox-android/`.
- Fixed CI to use preinstalled `sdkmanager` (dropped removed `tools` pkg) — first green APK run **`51026594050`** (`4m 28s`, APK `16.27 MB`).
