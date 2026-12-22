# Cloud Build Guide (GitHub Actions — Zero Local Installs!)

Your Mac intentionally has **no Android SDK / JDK 17 installed**. Every build runs cleanly on GitHub's Ubuntu runners via `.github/workflows/android-build.yml`.

## What Runs on Every Push to `dev/**` or `main`
1. **Temurin JDK 17** + preinstalled `sdkmanager` (`platform-tools`, `platforms;android-35`, `build-tools;35.0.0`)
2. **Gradle `8.9`** (`gradle/actions/setup-gradle@v4`)
3. **`gradle testDebugUnitTest`** → uploads **`blackbox-unit-test-report`** (`14 days`)
4. **`gradle lintDebug`** → uploads **`blackbox-lint-report`** (`14 days`)
5. **`gradle assembleDebug`** → uploads **`blackbox-debug-apk`** (`30 days`)
6. **`gradle bundleRelease`** → uploads **`blackbox-release-aab-unsigned`** (`30 days`)

## Important Security Note on Release AAB
- The CI-generated `app-release.aab` is **UNSIGNED** (never commit `.jks` / `.keystore` files or passwords into Git!).
- When you are ready for Google Play Console later, configure signing credentials exclusively via **GitHub Actions Secrets** (`Settings → Secrets and variables → Actions`).
- Never auto-install APKs onto a phone without explicit user approval.
