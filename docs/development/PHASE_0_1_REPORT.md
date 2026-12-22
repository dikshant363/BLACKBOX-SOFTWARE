# BLACKBOX Development Studio — Phase 0 & Phase 1 Report

Date: **2026-12-22**  
Status: **Phase 0 (Environment Inspection) COMPLETE · Phase 1 (GitHub Inspection) COMPLETE · Safe Stop Before Cloning/Installing/Modifying**

> **Two Separate Products Rule:**  
> - **`blackbox-dev-studio/`** = Local macOS developer tool running on your Mac.  
> - **`blackbox-android/`** = Genuine **native Android Kotlin + Jetpack Compose** app (NOT a web app, Flutter app, or macOS app).

---

## 1. Phase 0 — Verified Local Mac Environment Inspection

No software was installed and no system settings were changed.

| Item | Detected Value | Status | Impact / Notes |
|---|---|---|---|
| **macOS** | `macOS 27.3` (`26C62`) | `INSTALLED` | Current, supported |
| **CPU / Architecture** | `arm64` (Apple Silicon) | `INSTALLED` | Fast local builds + ARM64 emulator support |
| **RAM** | `16 GB` (`17,179,869,184` bytes) | `INSTALLED` | Sufficient for Android Studio + Gradle + Emulator |
| **Free Disk Space** | `120 Gi` free (`228 Gi` total) | `INSTALLED` | Enough for Android SDK (~5–10 GB) + emulator images (~5 GB) |
| **Git** | `2.56.1` (`/opt/homebrew/bin/git`) | `INSTALLED` | Ready |
| **Git Global Identity** | `Dikshant Aggarwal` / `dikshant@example.com` | `PLACEHOLDER` | Update email before first real commit! |
| **GitHub CLI (`gh`)** | `/opt/homebrew/bin/gh` (logged in as `dikshant363`, HTTPS keyring) | `INSTALLED` | Authenticated; token NEVER logged or stored in repo |
| **Homebrew** | `7.0.21` (`/opt/homebrew/bin/brew`) | `INSTALLED` | Ready (only install with your approval!) |
| **Java (`openjdk-17.jdk`)** | `/Library/Java/JavaVirtualMachines/openjdk-17.jdk` → `/opt/homebrew/opt/openjdk@17/...` | `BROKEN SYMLINK` | Target missing! No Java 17 runtime present |
| **Java (`openjdk@27`)** | `27.0.1.1` (`/opt/homebrew/opt/openjdk`) | `INCOMPATIBLE` | Too new for standard Android Gradle Plugin 8.x; `JAVA_HOME` is unset |
| **Gradle** | Not found | `MISSING` | Project will use Gradle Wrapper (`./gradlew`) once JDK 17/21 is installed |
| **Kotlin CLI** | Not found | `MISSING` | Not required separately (Gradle downloads Kotlin plugin) |
| **Android Studio** | `/Applications/Android Studio.app` missing | `MISSING` | Recommended beginner way to get JDK + SDK + Emulator + Layout Inspector |
| **Android SDK / `adb` / `sdkmanager`** | `~/Library/Android/sdk` missing · `ANDROID_HOME` & `ANDROID_SDK_ROOT` empty | `MISSING` | **Blocks real Android APK/AAB compilation & emulator testing** |
| **Full `Xcode.app`** | Missing (`/Library/Developer/CommandLineTools` only) | `MISSING` | `xcodebuild` unavailable; macOS `.app` SwiftUI GUI packaging harder without Xcode |
| **Swift** | `Apple Swift 6.4.4` (CLT) | `INSTALLED` | Swift Package Manager works for CLI tools |
| **Node.js / npm** | `v22.23.5` (`/opt/homebrew/opt/node@22/bin/node`) | `INSTALLED` | Ready TODAY for local-first studio CLI + web dashboard! |
| **Python / Rust / Bun** | `Python 3.12`, `rustc/cargo`, `bun`, `pnpm`, `yarn`, `cmake`, `jq`, `ripgrep`, `gitleaks` | `INSTALLED` | All available locally |

---

## 2. Phase 1 — Verified GitHub Repository Inspection

- **Repository URL:** `https://github.com/dikshant363/BLACKBOX-SOFTWARE`
- **Visibility:** **Private** (`"isPrivate": true`)
- **Authentication:** `gh` CLI already logged in as `dikshant363` (HTTPS protocol, keyring storage; scopes: `gist`, `read:org`, `repo`, `workflow`). Zero tokens printed or saved.
- **Repository State:** **EMPTY** (`"isEmpty": true`, `defaultBranchRef: ""`, HTTP 404 on `/contents`, `git ls-remote` returned zero refs/branches/commits).
- **Existing Work Risk:** None remotely — **still**, we will create `main` for baseline docs/scaffold and perform all ongoing work on a separate development branch (`dev/studio-foundation`). Never force-push or silently modify `main`.

---

## 3. Recommended Local Structure (`BLACKBOX-WORKSPACE`)

Keep the Mac tool and the native Android app cleanly separated:

```text
BLACKBOX-WORKSPACE/
├── blackbox-dev-studio/        # Local macOS developer tool (runs on your Mac)
├── blackbox-android/           # Genuine native Kotlin + Jetpack Compose Android app
├── blackbox-device-firmware/   # ESP32-S3 firmware (placeholder until real Phase 5)
├── docs/
│   ├── architecture/
│   ├── ble-protocol/
│   └── development/
└── README.md
```

### Existing Workspace Note
`/Users/dikshantagarwal/Desktop/blackbox` currently holds your **hardware research, PRD, 25 beginner lessons, 6 Anatomy figures, and all 11 interactive simulators** (zero files deleted or modified!).  
**Decision needed:** Should `BLACKBOX-WORKSPACE` be cloned into:
- **Option A (Recommended):** `/Users/dikshantagarwal/Desktop/blackbox/BLACKBOX-WORKSPACE` (stays inside the existing Antigravity workspace boundary), OR
- **Option B:** A separate folder (e.g., `/Users/dikshantagarwal/Desktop/BLACKBOX-WORKSPACE`) if you explicitly authorize working there.

---

## 4. Recommended Stack for `blackbox-dev-studio` (Honest Engineering Call)

Because **`Xcode.app` is NOT installed** (only CLT Swift 6.4.4), building a signed native SwiftUI macOS `.app` bundle with full IDE ergonomics adds friction right now.

| Option | Pros | Trade-Off | Recommendation |
|---|---|---|---|
| **A. Local CLI + Local Dark-First Dashboard (`Node 22` + TypeScript/ES modules, bound strictly to `127.0.0.1`)** | Works **TODAY** with zero installs! Safe command runner, live Git diff viewer, file browser, task board, AI assistant interface, docs viewer, and Gradle build/test panel in one clean macOS browser window. | Opens in Chrome/Safari instead of a `.app` window initially (can wrap natively later if Xcode is installed). | **RECOMMENDED for Phase 2** |
| **B. Native Swift / SwiftUI (CLT only)** | Native Mac feel | Without `Xcode.app`, SwiftUI previews, signing, asset catalogs & bundling are limited/slower. | Option if you install `Xcode.app` |

Meanwhile, **`blackbox-android/`** remains **100% genuine native Android Kotlin + Jetpack Compose + Material 3 + MVVM + Coroutines/Flow + Room + DataStore + BLE + Media3 + `MockBlackboxDevice`**.

---

## 5. Exact Missing Setup (DO NOT Run Without Your Approval!)

To actually compile the native Kotlin Android app (`./gradlew assembleDebug` & `./gradlew testDebugUnitTest`), you need **Java 17 (or 21)** + **Android SDK** (`platform-tools`, `build-tools`, Android platform API):

### Easiest Beginner Option — Install Android Studio (includes JBR 17/21 + SDK + Emulator!)
1. Download from `developer.android.com/studio` (Apple Silicon `.dmg`), OR with your approval: `brew install --cask android-studio`.
2. Open Android Studio once → let the Setup Wizard install **Android SDK**, **SDK Command-line Tools**, **Platform-Tools**, and **Android Emulator**.
3. Fix the placeholder git email before your first commit:
   ```sh
   git config --global user.email "YOUR_REAL_EMAIL_OR_GITHUB_NOREPLY"
   ```

### Lightweight CLI-Only Option (no full IDE GUI, ~1.5 GB)
With your explicit approval:
- Install `openjdk@17` via Homebrew (`brew install openjdk@17`)
- Install Android `cmdline-tools` + `sdkmanager "platform-tools" "platforms;android-35" "build-tools;35.0.0"`

*(Note: Zero installs will be performed unless you explicitly approve them!)*

---

## 6. Phased Plan (Add-On Roadmap Aligned)
- **Phase 0 — Environment inspection:** **DONE** (this report)
- **Phase 1 — GitHub inspection & safe setup plan:** **DONE** (repo verified empty & private; waiting for clone path + email confirmation)
- **Phase 2 — `blackbox-dev-studio` foundation:** Workspace, safe command runner, logs, local dark-first dashboard (`127.0.0.1`), environment checker, GitHub status & diff panel
- **Phase 3 — `blackbox-android` scaffold:** Genuine native Kotlin + Jetpack Compose + Material 3 + modular architecture (`app`, `core-*`, `feature-*` — kept lean!)
- **Phase 4 — AI development assistant panel** (code explanation, reviewable diffs, error analysis — no blind auto-edits!)
- **Phase 5 — Android app core screens & `MockBlackboxDevice`** (Standard vs GPS Edition strictly separated!)
- **Phase 6 — Provisional BLE protocol & mock peripheral harness**
- **Phase 7 — Gradle builds, APK/AAB output viewer, unit & lint tests** *(requires JDK 17 + Android SDK!)*
- **Phase 8 — Safe GitHub workflow** (branch, diff review, commit, pull, push — never force-push!)
- **Phase 9 — Final quality, docs & release prep**
