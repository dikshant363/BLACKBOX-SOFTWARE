import http from "node:http";
import { readFile } from "node:fs/promises";
import path from "node:path";
import { fileURLToPath } from "node:url";
import { inspectEnvironment } from "./env-check.mjs";
import { listWorkspaceTree, readWorkspaceFile } from "./fs-ops.mjs";
import { getGitOverview, getGitDiff, getGitBranches, createFeatureBranch, commitSafe, pullSafe, pushSafe } from "./git-ops.mjs";
import { ALLOWED_COMMANDS, getLogs, runAllowlistedCommand } from "./command-runner.mjs";
import { analyzeWorkspaceFile, diagnoseBuildError } from "./assistant.mjs";
import { getCloudCiRuns } from "./ci-ops.mjs";

const HERE = path.dirname(fileURLToPath(import.meta.url));
const STUDIO_ROOT = path.resolve(HERE, "..");
const WORKSPACE_ROOT = path.resolve(STUDIO_ROOT, "..");
const PUBLIC_DIR = path.join(STUDIO_ROOT, "public");
const PORT = Number(process.env.PORT || 4310);

const TASKS = [
  { phase: "Phase 0", title: "Environment Inspection", status: "DONE", note: "macOS 27.3 arm64, 16 GB RAM, 120 Gi free; JDK 17 & Android SDK missing" },
  { phase: "Phase 1", title: "GitHub Repository Inspection", status: "DONE", note: "dikshant363/BLACKBOX-SOFTWARE verified private & empty; gh logged in" },
  { phase: "Phase 2", title: "Local Dev Studio Foundation", status: "DONE", note: "Zero-dep Node 22 server (127.0.0.1), env checker, file explorer, git diff & allowlisted runner" },
  { phase: "Phase 3", title: "Native Kotlin Android Scaffold", status: "DONE", note: "blackbox-android/ created (Kotlin 2.0.21 + Compose BOM 2024.12.01 + MockBlackboxDevice)" },
  { phase: "Phase 4", title: "AI Coding Assistant Panel", status: "DONE", note: "Offline code explainer, security/hygiene reviewer & build-error diagnoser (zero files auto-edited!)" },
  { phase: "Phase 5", title: "Android Screens & Repository Layer", status: "DONE", note: "RecordingDetail (Play/Transcript/Summary/GPS), Emergency log, filters, rename/delete dialogs & 9 JUnit4 tests" },
  { phase: "Phase 6", title: "BLE Protocol & Mock Peripheral", status: "DONE", note: "Provisional v0.1.0 UUIDs, chunk resume, dup guard, SHA-256 E402, MockBlePeripheral & 6 new JUnit4 tests" },
  { phase: "Phase 7", title: "Cloud Build & Test Automation", status: "DONE", note: "GitHub Actions runs JUnit4 + Android Lint + Debug APK + Unsigned Release AAB + live Studio CI viewer!" },
  { phase: "Phase 8", title: "Safe GitHub Workflow Controls", status: "DONE", note: "Branch creation, ff-only pull, guarded commit & no-force push + GITHUB_WORKFLOW.md" },
  { phase: "Phase 9", title: "Final Quality & Release Prep", status: "DONE", note: "ARCHITECTURE, TESTING_GUIDE, CHANGELOG, Studio v1.0.0-alpha & final audit complete!" },
];

const MIME = {
  ".html": "text/html; charset=utf-8",
  ".css": "text/css; charset=utf-8",
  ".js": "text/javascript; charset=utf-8",
  ".json": "application/json; charset=utf-8",
  ".svg": "image/svg+xml",
};

function isAllowedHost(hostHeader = "") {
  return /^(127\.0\.0\.1|localhost)(:\d+)?$/i.test(hostHeader.trim());
}

function sendJson(res, status, data) {
  res.writeHead(status, {
    "Content-Type": "application/json; charset=utf-8",
    "Cache-Control": "no-store",
    "X-Content-Type-Options": "nosniff",
  });
  res.end(JSON.stringify(data));
}

function readJsonBody(req, maxBytes = 8192) {
  return new Promise((resolve, reject) => {
    let body = "";
    req.on("data", (chunk) => {
      body += chunk;
      if (body.length > maxBytes) reject(new Error("Request body too large"));
    });
    req.on("end", () => {
      try { resolve(body ? JSON.parse(body) : {}); }
      catch { reject(new Error("Invalid JSON")); }
    });
    req.on("error", reject);
  });
}

export function createStudioServer(workspaceRoot = WORKSPACE_ROOT) {
  return http.createServer(async (req, res) => {
    // DNS rebinding guard — local loopback only!
    if (!isAllowedHost(req.headers.host || "")) {
      return sendJson(res, 403, { error: "Forbidden host — Dev Studio accepts localhost / 127.0.0.1 only." });
    }
    const url = new URL(req.url || "/", `http://127.0.0.1:${PORT}`);
    const p = url.pathname;

    try {
      if (req.method === "GET" && p === "/api/health") {
        return sendJson(res, 200, { ok: true, studio: "blackbox-dev-studio", version: "1.0.0-alpha", workspaceRoot });
      }
      if (req.method === "GET" && p === "/api/env") {
        return sendJson(res, 200, await inspectEnvironment());
      }
      if (req.method === "GET" && p === "/api/git") {
        return sendJson(res, 200, await getGitOverview(workspaceRoot));
      }
      if (req.method === "GET" && p === "/api/git/diff") {
        return sendJson(res, 200, await getGitDiff(workspaceRoot));
      }
      if (req.method === "GET" && p === "/api/git/branches") {
        return sendJson(res, 200, await getGitBranches(workspaceRoot));
      }
      if (req.method === "POST" && p === "/api/git/branch") {
        const { name } = await readJsonBody(req);
        return sendJson(res, 200, await createFeatureBranch(workspaceRoot, name));
      }
      if (req.method === "POST" && p === "/api/git/commit") {
        const { message, confirm } = await readJsonBody(req);
        return sendJson(res, 200, await commitSafe(workspaceRoot, message, confirm));
      }
      if (req.method === "POST" && p === "/api/git/pull") {
        const { confirm } = await readJsonBody(req);
        return sendJson(res, 200, await pullSafe(workspaceRoot, confirm));
      }
      if (req.method === "POST" && p === "/api/git/push") {
        const { confirm } = await readJsonBody(req);
        return sendJson(res, 200, await pushSafe(workspaceRoot, confirm));
      }
      if (req.method === "GET" && p === "/api/ci") {
        return sendJson(res, 200, await getCloudCiRuns(8));
      }
      if (req.method === "GET" && p === "/api/files") {
        return sendJson(res, 200, { root: path.basename(workspaceRoot), tree: await listWorkspaceTree(workspaceRoot) });
      }
      if (req.method === "GET" && p === "/api/file") {
        const rel = url.searchParams.get("path") || "";
        return sendJson(res, 200, await readWorkspaceFile(workspaceRoot, rel));
      }
      if (req.method === "GET" && p === "/api/tasks") {
        return sendJson(res, 200, { tasks: TASKS });
      }
      if (req.method === "GET" && p === "/api/commands") {
        return sendJson(res, 200, {
          commands: Object.entries(ALLOWED_COMMANDS).map(([id, s]) => ({ id, label: s.label, desc: s.desc })),
          logs: getLogs(),
        });
      }
      if (req.method === "POST" && p === "/api/commands/run") {
        const { id } = await readJsonBody(req);
        const result = await runAllowlistedCommand(workspaceRoot, String(id || ""));
        return sendJson(res, 200, result);
      }
      if (req.method === "POST" && p === "/api/assistant/analyze") {
        const { path: rel } = await readJsonBody(req);
        return sendJson(res, 200, await analyzeWorkspaceFile(workspaceRoot, String(rel || "")));
      }
      if (req.method === "POST" && p === "/api/assistant/diagnose") {
        const { errorText } = await readJsonBody(req, 32768);
        return sendJson(res, 200, diagnoseBuildError(String(errorText || "")));
      }

      // Static files strictly inside public/
      const reqPath = p === "/" ? "index.html" : p.replace(/^\/+/, "");
      const fileFull = path.resolve(PUBLIC_DIR, reqPath);
      if (!fileFull.startsWith(PUBLIC_DIR + path.sep)) {
        return sendJson(res, 403, { error: "Forbidden static path" });
      }
      const ext = path.extname(fileFull);
      const data = await readFile(fileFull);
      res.writeHead(200, {
        "Content-Type": MIME[ext] || "application/octet-stream",
        "X-Content-Type-Options": "nosniff",
        "Content-Security-Policy": "default-src 'self'; style-src 'self' 'unsafe-inline'; script-src 'self'; img-src 'self' data:;",
      });
      res.end(data);
    } catch (err) {
      const msg = err?.message || "Internal error";
      const code = /blocked|forbidden|not in the safe allowlist/i.test(msg) ? 403 : err?.code === "ENOENT" ? 404 : 400;
      sendJson(res, code, { error: msg });
    }
  });
}

if (process.argv[1] && path.resolve(process.argv[1]) === fileURLToPath(import.meta.url)) {
  const server = createStudioServer();
  server.listen(PORT, "127.0.0.1", () => {
    console.log(`BLACKBOX Development Studio v1.0.0-alpha listening strictly on http://127.0.0.1:${PORT}`);
    console.log(`Workspace root: ${WORKSPACE_ROOT}`);
    console.log("Safety: Read-only git, allowlisted commands only, zero external dependencies.");
  });
}
