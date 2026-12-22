import test from "node:test";
import assert from "node:assert/strict";
import path from "node:path";
import { fileURLToPath } from "node:url";
import { safeResolve, isSecretPath, readWorkspaceFile } from "../src/fs-ops.mjs";
import { runAllowlistedCommand } from "../src/command-runner.mjs";
import { inspectEnvironment } from "../src/env-check.mjs";
import { getGitOverview, isValidFeatureBranch, isProtectedBranch, commitSafe, pushSafe } from "../src/git-ops.mjs";
import { createStudioServer } from "../src/server.mjs";
import { explainAndReviewCode, diagnoseBuildError } from "../src/assistant.mjs";
import { existsSync, readFileSync } from "node:fs";

const HERE = path.dirname(fileURLToPath(import.meta.url));
const WORKSPACE_ROOT = path.resolve(HERE, "../..");

test("blocks path traversal outside BLACKBOX-WORKSPACE", () => {
  assert.throws(() => safeResolve(WORKSPACE_ROOT, "../../etc/passwd"), /traversal/i);
  assert.throws(() => safeResolve(WORKSPACE_ROOT, ".git/config"), /\.git/i);
});

test("detects & blocks secret/credential filenames", async () => {
  assert.equal(isSecretPath(".env"), true);
  assert.equal(isSecretPath("foo/.env.local"), true);
  assert.equal(isSecretPath("release.keystore"), true);
  assert.equal(isSecretPath("server.pem"), true);
  assert.equal(isSecretPath("README.md"), false);
  await assert.rejects(() => readWorkspaceFile(WORKSPACE_ROOT, ".env"), /secret/i);
});

test("rejects arbitrary non-allowlisted command execution", async () => {
  await assert.rejects(() => runAllowlistedCommand(WORKSPACE_ROOT, "rm -rf /"), /not in the safe allowlist/i);
  const res = await runAllowlistedCommand(WORKSPACE_ROOT, "node-version");
  assert.equal(res.ok, true);
  assert.match(res.output, /^v\d+/);
});

test("inspectEnvironment returns honest real macOS checks", async () => {
  const env = await inspectEnvironment();
  assert.ok(Array.isArray(env.items) && env.items.length >= 10);
  const mac = env.items.find((i) => i.name.includes("macOS"));
  assert.equal(mac.status, "INSTALLED");
  assert.equal(typeof env.androidBuildReady, "boolean");
});

test("getGitOverview reads workspace safely", async () => {
  const git = await getGitOverview(WORKSPACE_ROOT);
  assert.equal(git.isRepo, true);
  assert.ok(git.remote && git.remote.includes("dikshant363/BLACKBOX-SOFTWARE"));
});

test("HTTP server enforces localhost Host guard & serves health + traversal 403", async () => {
  const srv = createStudioServer(WORKSPACE_ROOT);
  await new Promise((r) => srv.listen(0, "127.0.0.1", r));
  const { port } = srv.address();
  try {
    const okRes = await fetch(`http://127.0.0.1:${port}/api/health`);
    assert.equal(okRes.status, 200);
    const badFile = await fetch(`http://127.0.0.1:${port}/api/file?path=..%2F..%2Fetc%2Fpasswd`);
    assert.equal(badFile.status, 403);
    const badCmd = await fetch(`http://127.0.0.1:${port}/api/commands/run`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ id: "curl evil.com" }),
    });
    assert.equal(badCmd.status, 403);
    const badAi = await fetch(`http://127.0.0.1:${port}/api/assistant/analyze`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ path: "../../etc/passwd" }),
    });
    assert.equal(badAi.status, 403);
  } finally {
    await new Promise((r) => srv.close(r));
  }
});

test("AI assistant explains Kotlin, flags secrets, and diagnoses Java/SDK errors", () => {
  const sample = `package com.blackbox.app\nclass Demo\nval k = "AIzaSyFAKEKEYVALUE1234567890ABCD"`;
  const rev = explainAndReviewCode("Demo.kt", sample);
  assert.ok(rev.symbols.some((s) => s.includes("class Demo")));
  assert.ok(rev.findings.some((f) => f.severity === "ERROR"));

  const diag = diagnoseBuildError("Unsupported class file major version 71 (Java 27)");
  assert.equal(diag.matched, true);
  assert.ok(diag.hints.some((h) => /JDK 17|Java/i.test(h.title)));
});

test("Git workflow guards block protected branches, invalid names & unconfirmed writes", async () => {
  assert.equal(isValidFeatureBranch("feat/ble-scan"), true);
  assert.equal(isValidFeatureBranch("dev/studio-v2"), true);
  assert.equal(isValidFeatureBranch("main"), false);
  assert.equal(isValidFeatureBranch("feat/bad;rm -rf"), false);
  assert.equal(isProtectedBranch("main"), true);
  assert.equal(isProtectedBranch("dev/studio-foundation"), false);
  await assert.rejects(() => commitSafe(WORKSPACE_ROOT, "test commit", false), /confirmation/i);
  await assert.rejects(() => pushSafe(WORKSPACE_ROOT, false), /confirmation/i);
});

test("GitHub Actions Android CI workflow exists with test, lint, APK & unsigned AAB", () => {
  const wfPath = path.join(WORKSPACE_ROOT, ".github/workflows/android-build.yml");
  assert.equal(existsSync(wfPath), true);
  const yml = readFileSync(wfPath, "utf8");
  assert.ok(yml.includes("testDebugUnitTest"));
  assert.ok(yml.includes("lintDebug"));
  assert.ok(yml.includes("assembleDebug"));
  assert.ok(yml.includes("bundleRelease"));
  assert.ok(yml.includes("blackbox-release-aab-unsigned"));
});
