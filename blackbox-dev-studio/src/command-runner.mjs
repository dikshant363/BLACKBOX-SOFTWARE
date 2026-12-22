import { execFile } from "node:child_process";
import { promisify } from "node:util";

const execFileAsync = promisify(execFile);

// STRICT ALLOWLIST — never accepts raw shell strings from client or repo!
export const ALLOWED_COMMANDS = {
  "git-status": { label: "Git Status", desc: "Inspect modified/untracked files safely", bin: "git", args: ["status", "-sb"] },
  "git-branch": { label: "Git Branches", desc: "List local branches", bin: "git", args: ["branch", "-a"] },
  "git-diff-stat": { label: "Git Diff Stat", desc: "Summary of changed lines", bin: "git", args: ["diff", "--stat"] },
  "node-version": { label: "Node Version", desc: "Confirm local Node runtime", bin: process.execPath, args: ["-v"] },
  "swift-version": { label: "Swift Version", desc: "Check macOS CLT Swift compiler", bin: "swift", args: ["--version"] },
  "ci-runs": { label: "Cloud CI Runs", desc: "Fetch recent GitHub Actions build runs (read-only)", bin: "gh", args: ["run", "list", "--repo", "dikshant363/BLACKBOX-SOFTWARE", "--limit", "5"] },
  "studio-tests": { label: "Run Studio Tests", desc: "Execute blackbox-dev-studio unit/security tests", bin: process.execPath, args: ["--test", "tests/studio.test.mjs"], subDir: "blackbox-dev-studio" },
};

const logs = [];

export function getLogs() {
  return logs.slice(-40);
}

export async function runAllowlistedCommand(workspaceRoot, cmdId) {
  const spec = ALLOWED_COMMANDS[cmdId];
  if (!spec) {
    throw new Error(`Command '${cmdId}' is NOT in the safe allowlist.`);
  }
  const cwd = spec.subDir ? `${workspaceRoot}/${spec.subDir}` : workspaceRoot;
  const startedAt = new Date().toISOString();
  try {
    const { stdout, stderr } = await execFileAsync(spec.bin, spec.args, {
      cwd,
      timeout: 15000,
      encoding: "utf8",
      env: { ...process.env, GIT_TERMINAL_PROMPT: "0" },
    });
    const entry = {
      id: cmdId,
      label: spec.label,
      cmd: `${spec.bin} ${spec.args.join(" ")}`,
      ok: true,
      exitCode: 0,
      output: [stdout, stderr].filter(Boolean).join("\n").trim() || "(no output)",
      startedAt,
    };
    logs.push(entry);
    return entry;
  } catch (err) {
    const entry = {
      id: cmdId,
      label: spec.label,
      cmd: `${spec.bin} ${spec.args.join(" ")}`,
      ok: false,
      exitCode: typeof err.code === "number" ? err.code : 1,
      output: [err.stdout, err.stderr, err.message].filter(Boolean).join("\n").trim(),
      startedAt,
    };
    logs.push(entry);
    return entry;
  }
}
