# Architecture Overview

- `blackbox-dev-studio/` — Zero-dependency Node 22 local macOS developer tool bound strictly to `127.0.0.1`.
- `blackbox-android/` — Planned Phase 3 genuine native Android app (**Kotlin + Jetpack Compose + Material 3**).
- `blackbox-device-firmware/` — Planned ESP32-S3 firmware (ESP-IDF).

Never mix Mac developer-tool code into the native Android app module tree.
