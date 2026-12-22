import { execFile } from "node:child_process";
import { existsSync, lstatSync, readlinkSync } from "node:fs";
import { promisify } from "node:util";
import os from "node:os";
import path from "node:path";
import { fileURLToPath } from "node:url";

const execFileAsync = promisify(execFile);

async function runQuiet(bin, args = [], timeout = 4000) {
  try {
    const { stdout, stderr } = await execFileAsync(bin, args, { timeout, encoding: "utf8" });
    return { ok: true, out: (stdout || stderr || "").trim() };
  } catch (err) {
    return { ok: false, out: (err.stdout || err.stderr || err.message || "").trim() };
  }
}

function checkJava17() {
  const link = "/Library/Java/JavaVirtualMachines/openjdk-17.jdk";
  if (!existsSync(link)) {
    try {
      const st = lstatSync(link);
      if (st.isSymbolicLink()) {
        return {
          name: "Java JDK 17",
          status: "BROKEN",
          value: "Dangling symlink",
          detail: `Points to missing target: ${readlinkSync(link)}`,
          fix: "Install Android Studio (includes JBR 17/21) or run: brew install openjdk@17 (after approval).",
        };
      }
    } catch {
      // fall through
    }
    return {
      name: "Java JDK 17",
      status: "MISSING",
      value: "Not installed",
      detail: "Required for Android Gradle builds (AGP 8.x).",
      fix: "Install Android Studio or brew install openjdk@17 (after approval).",
    };
  }
  return {
    name: "Java JDK 17",
    status: "INSTALLED",
    value: "Present",
    detail: link,
    fix: "Verify with java -version.",
  };
}

export async function inspectEnvironment() {
  const home = os.homedir();
  const [swVers, gitVer, ghVer, swiftVer, brewVer, java27, nodeVer, adbRes, gradleRes] = await Promise.all([
    runQuiet("sw_vers", ["-productVersion"]),
    runQuiet("git", ["--version"]),
    runQuiet("gh", ["--version"]),
    runQuiet("swift", ["--version"]),
    runQuiet("brew", ["--version"]),
    runQuiet("/opt/homebrew/opt/openjdk/bin/java", ["-version"]),
    Promise.resolve({ ok: true, out: process.version }),
    runQuiet("which", ["adb"]),
    runQuiet("which", ["gradle"]),
  ]);

  const totalGb = (os.totalmem() / 1024 ** 3).toFixed(0);
  const androidStudio = existsSync("/Applications/Android Studio.app");
  const androidSdk = existsSync(path.join(home, "Library/Android/sdk"));
  const cmdlineTools = existsSync(path.join(home, "Library/Android/sdk/cmdline-tools"));
  const xcodeApp = existsSync("/Applications/Xcode.app");
  const dfRes = await runQuiet("df", ["-h", "/"]);
  const freeDisk = dfRes.ok ? (dfRes.out.split("\n")[1]?.trim().split(/\s+/)[3] || "unknown") : "unknown";

  const items = [
    {
      name: "macOS & Architecture",
      status: "INSTALLED",
      value: `macOS ${swVers.ok ? swVers.out : os.release()} · ${os.arch()}`,
      detail: os.arch() === "arm64" ? "Apple Silicon — fast ARM64 builds & emulator" : "Intel Mac",
      fix: "",
    },
    {
      name: "RAM & Free Disk",
      status: Number(totalGb) >= 16 ? "INSTALLED" : "WARN",
      value: `${totalGb} GB RAM · ${freeDisk} free`,
      detail: "Recommended: 16 GB RAM & 20+ GB free for Android SDK + emulator.",
      fix: "",
    },
    {
      name: "Git",
      status: gitVer.ok ? "INSTALLED" : "MISSING",
      value: gitVer.ok ? gitVer.out.replace("git version ", "") : "Not found",
      detail: "Local version control & diff tracking.",
      fix: gitVer.ok ? "" : "Install Xcode CLT or brew install git.",
    },
    {
      name: "GitHub CLI (gh)",
      status: ghVer.ok ? "INSTALLED" : "MISSING",
      value: ghVer.ok ? ghVer.out.split("\n")[0].replace("gh version ", "") : "Not found",
      detail: "Note: token values are never read or displayed by Dev Studio.",
      fix: ghVer.ok ? "" : "Install gh CLI if you want GitHub API workflows.",
    },
    {
      name: "Node.js",
      status: "INSTALLED",
      value: nodeVer.out,
      detail: "Powers blackbox-dev-studio local server (zero external deps).",
      fix: "",
    },
    checkJava17(),
    {
      name: "OpenJDK 27 (Homebrew)",
      status: java27.ok ? "INCOMPATIBLE" : "MISSING",
      value: java27.ok ? (java27.out.split("\n")[0] || "Present") : "Not installed",
      detail: java27.ok ? "Too new for standard Android Gradle Plugin 8.x — use JDK 17/21." : "Optional.",
      fix: "Do NOT point JAVA_HOME at JDK 27 for AGP 8.x builds.",
    },
    {
      name: "Android Studio",
      status: androidStudio ? "INSTALLED" : "MISSING",
      value: androidStudio ? "Installed" : "Not found",
      detail: "/Applications/Android Studio.app",
      fix: androidStudio ? "" : "Install Android Studio (includes JBR + SDK + Emulator).",
    },
    {
      name: "Android SDK",
      status: androidSdk ? "INSTALLED" : "MISSING",
      value: androidSdk ? "Present" : "Not found",
      detail: `~/Library/Android/sdk · ANDROID_HOME=${process.env.ANDROID_HOME || "(unset)"}`,
      fix: androidSdk ? "" : "Install via Android Studio Setup Wizard (required for APK/AAB builds).",
    },
    {
      name: "Command-line Tools & adb",
      status: cmdlineTools && adbRes.ok ? "INSTALLED" : "MISSING",
      value: `${cmdlineTools ? "cmdline-tools OK" : "cmdline-tools missing"} · ${adbRes.ok ? "adb OK" : "adb missing"}`,
      detail: "Needed for headless builds and device/emulator installs.",
      fix: "Enable Android SDK Command-line Tools in Android Studio SDK Manager.",
    },
    {
      name: "Gradle (global)",
      status: gradleRes.ok ? "INSTALLED" : "OPTIONAL",
      value: gradleRes.ok ? gradleRes.out : "Use ./gradlew wrapper",
      detail: "Phase 3 will include Gradle Wrapper inside blackbox-android/.",
      fix: "",
    },
    {
      name: "Xcode & Swift",
      status: xcodeApp ? "INSTALLED" : "PARTIAL",
      value: `${xcodeApp ? "Xcode OK" : "CLT only"} · ${swiftVer.ok ? swiftVer.out.split("\n")[0].replace("swift-driver version: ", "Swift ") : "no swift"}`,
      detail: "Xcode.app is optional unless building a signed native SwiftUI macOS .app.",
      fix: xcodeApp ? "" : "Full Xcode not required for Node-based Dev Studio or Android Kotlin.",
    },
    {
      name: "Homebrew",
      status: brewVer.ok ? "INSTALLED" : "MISSING",
      value: brewVer.ok ? brewVer.out.split("\n")[0].replace("Homebrew ", "") : "Not found",
      detail: "Package manager (never runs automatically without approval).",
      fix: "",
    },
  ];

  const androidReady = androidSdk && (androidStudio || checkJava17().status === "INSTALLED");
  return {
    checkedAt: new Date().toISOString(),
    androidBuildReady: androidReady,
    blockers: items.filter((i) => ["MISSING", "BROKEN", "INCOMPATIBLE"].includes(i.status) && /Java JDK 17|Android/.test(i.name)).map((i) => `${i.name}: ${i.value}`),
    items,
  };
}

// Allow CLI usage: `npm run check`
if (process.argv[1] && path.resolve(process.argv[1]) === fileURLToPath(import.meta.url)) {
  const report = await inspectEnvironment();
  console.log(JSON.stringify(report, null, 2));
}
