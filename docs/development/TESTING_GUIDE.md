# Testing Guide (Both Products Separately)

## 1. Mac Tool — `blackbox-dev-studio`
Run locally on your Mac (zero installs needed beyond existing Node 22):
```sh
cd /Users/dikshantagarwal/Desktop/blackbox/BLACKBOX-WORKSPACE/blackbox-dev-studio
npm test
```
**Verified status:** **`9 / 9 PASS`** — covers path traversal `403`, secret filename blocks, allowlist command enforcement, live macOS env diagnostics, Git read & protected-branch guards, confirmation enforcement, AI explainer/secret/Java-27 diagnoser, and CI workflow verification.

## 2. Native Android App — `blackbox-android` (Cloud CI)
No local JDK/Android SDK is installed on your Mac. Every push to `dev/**` or `main` touching `blackbox-android/**` runs automatically on GitHub Actions (`ubuntu-latest`, Temurin JDK 17, API 35, Gradle 8.9):
- `gradle testDebugUnitTest` — **15 JUnit4 tests** (`MockBlackboxDeviceTest`, `RecordingRepositoryTest`, `BleProtocolTest`)
- `gradle lintDebug` — Android Lint static checks
- `gradle assembleDebug` — builds **`blackbox-debug-apk`** (`~16.37 MB`)
- `gradle bundleRelease` — builds **`blackbox-release-aab-unsigned`** (`~10.54 MB`)

**Last verified green CI run:** **`51032029389`** (`success` in `5m 49s`).

## 3. Secret Scan (Pre-Push Hygiene)
```sh
gitleaks detect --no-git --source /Users/dikshantagarwal/Desktop/blackbox/BLACKBOX-WORKSPACE
```

## 4. Honest Unexecuted Tests (`NOT TESTED`)
- Physical Android device install & runtime UI instrumentation tests
- Real ESP32-S3 BLE GATT pairing, chunk transfer & Wi-Fi SoftAP sync
- Real microphone audio recording, Media3 playback & battery runtime
- Real outdoor Quectel L76K GPS cold-start / accuracy test
