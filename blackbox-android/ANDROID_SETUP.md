# Android Setup Guide (macOS Apple Silicon)

Current verified Mac blockers (from Phase 0):
- `/Library/Java/JavaVirtualMachines/openjdk-17.jdk` is a **broken symlink**
- `openjdk@27` is **too new** for AGP `8.7.3`
- **Android Studio** and **Android SDK** (`~/Library/Android/sdk`) are **not installed**

## Option A — Recommended Beginner Setup (Android Studio)
1. Install Android Studio for **Mac with Apple Silicon** (`developer.android.com/studio`), OR approve `brew install --cask android-studio`.
2. Open Android Studio once → complete Setup Wizard to install **Android SDK 35**, **Build-Tools**, **Platform-Tools (`adb`)**, and **Android Emulator**.
3. Open folder: `BLACKBOX-WORKSPACE/blackbox-android`.
4. Android Studio will detect the bundled **JBR (JDK 17/21)**, generate `gradlew` / `gradle-wrapper.jar` if prompted, and sync Gradle automatically.
5. Run unit tests: `./gradlew testDebugUnitTest`
6. Build debug APK: `./gradlew assembleDebug`
   - Expected APK path: `app/build/outputs/apk/debug/app-debug.apk`

*(Do NOT silently install on a phone without explicit user approval!)*
