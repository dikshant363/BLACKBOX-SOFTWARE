# BLACKBOX Software Ecosystem Architecture

## Two Separate Products (Never Mixed!)

```text
BLACKBOX-WORKSPACE/
├── blackbox-dev-studio/        # Product 1: Local Mac developer tool (Node 22, zero deps, 127.0.0.1)
├── blackbox-android/           # Product 2: Genuine native Kotlin + Jetpack Compose Android app
├── blackbox-device-firmware/   # Future Product 3: ESP32-S3 firmware (ESP-IDF)
├── .github/workflows/          # Cloud Android CI (Temurin JDK 17, API 35, Gradle 8.9)
└── docs/                       # Shared architecture, provisional BLE protocol & guides
```

## Security & Honesty Boundaries
- **Dev Studio (`blackbox-dev-studio/`):**
  - Strictly bound to **`127.0.0.1`** with localhost `Host` header guard (DNS-rebinding protection) & CSP header.
  - Strictly sandboxed file reads (blocks `../`, `.git/`, `.env*`, `*.keystore`, `*.jks`, `*.pem`, `*.key`).
  - Strictly allowlisted command execution (`execFile`, zero raw shell strings).
  - Guarded Git workflow (blocks `main`/`master` commits & pushes, blocks secret filenames, `--ff-only` pulls, never uses `--force`, requires `confirm: true`).
  - Offline static AI analyzer (`LOCAL_STATIC_ANALYZER`) — external cloud LLM honestly marked **`NOT CONFIGURED`**.
- **Android App (`blackbox-android/`):**
  - Genuine **native Kotlin `2.0.21` + Jetpack Compose + Material 3** (`AGP 8.7.3`, `minSdk 26`, `compileSdk/targetSdk 35`).
  - Hardware-independent contracts (`DeviceClient`, `RecordingRepository`) allow seamless swap from `MockBlackboxDevice` / `InMemoryRecordingRepository` to real BLE GATT / Room SQLite later.
  - `allowBackup="false"`, `neverForLocation` on `BLUETOOTH_SCAN`, zero silent uploads, zero hardcoded API keys, zero GPL-3.0 `VoiceSkip` code.
  - Strict separation between **Standard Edition** (`hasGps = false`) and **GPS Edition** (`hasGps = true`).
  - Release AAB is **unsigned** — never commit signing keystores to Git!

## Honest Known Limitations
1. Real physical BLACKBOX hardware & real Android BLE GATT pairing/transfer: **NOT TESTED YET**.
2. Room SQLite persistence & Media3 audio playback: **architecture ready; in-memory/scrubber used in v1 alpha**.
3. On-device Whisper / opt-in cloud AI summaries: **NOT CONFIGURED**.
4. Play Store release signing keystore: **not created yet** (add via GitHub Secrets when ready).
5. Emergency SOS alerts: **NO SMS/cellular integration — simulated history only**.
