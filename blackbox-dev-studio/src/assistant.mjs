import { readWorkspaceFile } from "./fs-ops.mjs";

const ERROR_PATTERNS = [
  {
    match: /unsupported class file major version|java\.lang\.UnsupportedClassVersionError|requires java 17|jvm/i,
    title: "Java / JDK Version Mismatch",
    cause: "Android Gradle Plugin 8.7.3 expects JDK 17 (your Mac had OpenJDK 27 + broken JDK 17 symlink).",
    fix: "Build in GitHub Actions (.github/workflows/android-build.yml) which sets up Temurin JDK 17 cleanly — zero local install needed!",
  },
  {
    match: /SDK location not found|ANDROID_HOME|ANDROID_SDK_ROOT/i,
    title: "Android SDK Missing",
    cause: "No local Android SDK is installed (intentional — cloud CI builds handle this for you!).",
    fix: "Push branch to GitHub so android-build.yml sets up Android SDK API 35 automatically.",
  },
  {
    match: /Unresolved reference:\s*(\w+)/i,
    title: "Missing Import or Symbol Typo",
    cause: "Kotlin could not find a referenced class, function, or resource name.",
    fix: "Check the package import at the top of the .kt file, confirm exact spelling/case, and verify the dependency exists in gradle/libs.versions.toml.",
  },
  {
    match: /Compose Compiler|org\.jetbrains\.kotlin\.plugin\.compose/i,
    title: "Compose Compiler Plugin Mismatch",
    cause: "Kotlin 2.0+ ships the Compose Compiler as a Gradle plugin matching the Kotlin version.",
    fix: "Keep kotlin = \"2.0.21\" aligned across kotlin-android and kotlin-compose plugins in libs.versions.toml.",
  },
  {
    match: /BLUETOOTH_CONNECT|BLUETOOTH_SCAN|SecurityException.*bluetooth/i,
    title: "Missing Runtime Bluetooth Permission",
    cause: "Android 12+ requires requesting BLUETOOTH_SCAN / BLUETOOTH_CONNECT at runtime before BLE calls.",
    fix: "Request runtime permission only when user toggles Real BLE mode in Phase 6 (keep Mock mode permission-free!).",
  },
  {
    match: /OutOfMemoryError|GC overhead|Daemon disappeared/i,
    title: "Gradle Out of Memory",
    cause: "The build JVM ran out of heap space.",
    fix: "Adjust org.gradle.jvmargs=-Xmx2048m (or -Xmx3072m in CI) inside gradle.properties.",
  },
  {
    match: /Duplicate class/i,
    title: "Duplicate Dependency Class",
    cause: "Two libraries pull conflicting versions of the same artifact.",
    fix: "Let compose-bom manage Compose versions (omit explicit versions on individual Compose artifacts).",
  },
];

export function explainAndReviewCode(relPath, content) {
  const lines = content.split("\n");
  const isKotlin = relPath.endsWith(".kt");
  const isXml = relPath.endsWith(".xml");
  const isGradle = relPath.endsWith(".kts") || relPath.endsWith(".toml");
  const isYaml = relPath.endsWith(".yml") || relPath.endsWith(".yaml");

  const symbols = [];
  const findings = [];

  if (isKotlin) {
    lines.forEach((line, idx) => {
      const ln = idx + 1;
      const pkg = line.match(/^\s*package\s+([\w.]+)/);
      if (pkg) symbols.push(`Package: ${pkg[1]}`);
      const cls = line.match(/\b(data class|enum class|sealed interface|sealed class|interface|class)\s+(\w+)/);
      if (cls) symbols.push(`L${ln}: ${cls[1]} ${cls[2]}`);
      const comp = line.match(/@Composable/);
      if (comp) {
        const nextFn = (lines[idx + 1] || "").match(/fun\s+(\w+)/);
        symbols.push(`L${ln}: @Composable ${nextFn ? nextFn[1] : "UI function"}`);
      }
      if (/\bStateFlow\b/.test(line) && !symbols.some((s) => s.includes("StateFlow"))) {
        symbols.push("Uses reactive Kotlin StateFlow (safe live UI updates)");
      }
      if (/\b(Log\.d|println)\s*\(.*(transcript|audio|token|secret)/i.test(line)) {
        findings.push({ severity: "WARN", line: ln, issue: "Possible sensitive audio/transcript/token logging", fix: "Remove audio content, transcripts, or secrets from logs." });
      }
      if (/allowBackup\s*=\s*"true"/i.test(line)) {
        findings.push({ severity: "WARN", line: ln, issue: "Cloud backup enabled", fix: "Set allowBackup=\"false\" to protect private voice notes." });
      }
      if (/isSimulated\s*=\s*true|SIMULATED/.test(line) && !findings.some((f) => f.issue.includes("Honest"))) {
        findings.push({ severity: "OK", line: ln, issue: "Honest simulated-data marker present", fix: "Good — keeps mock data visually distinct from real hardware." });
      }
    });
  } else if (isXml) {
    if (/allowBackup="true"/.test(content)) {
      findings.push({ severity: "WARN", line: 1, issue: "allowBackup=\"true\" in AndroidManifest.xml", fix: "Use android:allowBackup=\"false\" for private recordings." });
    }
    if (/BLUETOOTH_SCAN/.test(content) && !/neverForLocation/.test(content)) {
      findings.push({ severity: "WARN", line: 1, issue: "BLUETOOTH_SCAN without neverForLocation", fix: "Add android:usesPermissionFlags=\"neverForLocation\" if not scanning for location." });
    }
  } else if (isGradle) {
    if (/compileSdk\s*=\s*35/.test(content)) findings.push({ severity: "OK", line: 1, issue: "Targets Android API 35 (modern)", fix: "" });
    if (/JavaVersion\.VERSION_17/.test(content)) findings.push({ severity: "OK", line: 1, issue: "Pinned cleanly to Java 17 (matches GitHub Actions CI)", fix: "" });
  } else if (isYaml) {
    if (/setup-java@/.test(content) && /java-version:\s*"?17"?/.test(content)) {
      findings.push({ severity: "OK", line: 1, issue: "GitHub Actions uses Temurin JDK 17 cleanly", fix: "" });
    }
  }

  // Generic secret hygiene check on ANY file
  lines.forEach((line, idx) => {
    const ln = idx + 1;
    if (/(AIza[0-9A-Za-z_-]{20,}|gho_[0-9A-Za-z]{20,}|sk-[0-9A-Za-z]{20,}|api_key\s*=\s*"[^"]{12,}")/i.test(line)) {
      findings.push({ severity: "ERROR", line: ln, issue: "Possible hardcoded API key or token!", fix: "Move secrets out of source code immediately; use env vars / OS keystore." });
    }
    if (/VoiceSkip/i.test(line) && /import /i.test(line)) {
      findings.push({ severity: "ERROR", line: ln, issue: "GPL-3.0 VoiceSkip import detected", fix: "Do NOT copy GPL-3.0 code without explicit licence review." });
    }
  });

  if (!findings.length) {
    findings.push({ severity: "OK", line: 0, issue: "No static security or hygiene warnings found", fix: "" });
  }

  const summary = isKotlin
    ? `Kotlin source file (${lines.length} lines). Found ${symbols.length} key structure item(s). Plain-language tip: Kotlin classes hold state safely, @Composable functions draw Material 3 UI, and StateFlow updates screens automatically when state changes.`
    : isXml
      ? `Android XML config (${lines.length} lines). Defines app permissions, backup policy & launcher activity.`
      : isGradle
        ? `Gradle build / version catalog file (${lines.length} lines). Controls exact compatible Android, Kotlin & Compose versions.`
        : isYaml
          ? `GitHub Actions workflow (${lines.length} lines). Runs cloud builds on GitHub Ubuntu runners — zero local tools needed.`
          : `Project file (${lines.length} lines). Read-only analysis complete — no files were modified.`;

  return {
    engine: "LOCAL_STATIC_ANALYZER (Offline · ₹0 · No API Key)",
    externalAiStatus: "NOT CONFIGURED (zero code sent to any external server!)",
    file: relPath,
    lineCount: lines.length,
    summary,
    symbols: symbols.slice(0, 20),
    findings,
    reviewStepNote: "Read-only inspection: propose changes first, review diff, run CI tests, never silently overwrite files.",
  };
}

export async function analyzeWorkspaceFile(workspaceRoot, relPath) {
  const { path: cleanPath, content } = await readWorkspaceFile(workspaceRoot, relPath);
  return explainAndReviewCode(cleanPath, content);
}

export function diagnoseBuildError(errorText = "") {
  const text = String(errorText || "").trim();
  if (!text) {
    return { matched: false, engine: "LOCAL_ERROR_DIAGNOSER", hints: [{ title: "Paste a real error", cause: "Input was empty.", fix: "Paste any Gradle, Kotlin, or GitHub Actions log line to diagnose it." }] };
  }
  const hints = ERROR_PATTERNS
    .filter((p) => p.match.test(text))
    .map(({ title, cause, fix }) => ({ title, cause, fix }));

  return {
    matched: hints.length > 0,
    engine: "LOCAL_ERROR_DIAGNOSER (Offline · ₹0)",
    hints: hints.length ? hints : [{
      title: "No exact known pattern matched",
      cause: "This error is outside our built-in offline rules.",
      fix: "Copy the first 'e:' Kotlin compiler line or 'FAILURE: Build failed' block from GitHub Actions logs and inspect the file line number inside Workspace Files.",
    }],
  };
}
