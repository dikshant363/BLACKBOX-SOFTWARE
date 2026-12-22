import { execFile } from "node:child_process";
import { promisify } from "node:util";

const execFileAsync = promisify(execFile);

async function git(cwd, args) {
  try {
    const { stdout, stderr } = await execFileAsync("git", args, {
      cwd,
      timeout: 6000,
      encoding: "utf8",
      env: { ...process.env, GIT_TERMINAL_PROMPT: "0" },
    });
    return { ok: true, out: (stdout || "").trimEnd(), err: (stderr || "").trimEnd() };
  } catch (err) {
    return { ok: false, out: (err.stdout || "").trimEnd(), err: (err.stderr || err.message || "").trimEnd() };
  }
}

export async function getGitOverview(workspaceRoot) {
  const inside = await git(workspaceRoot, ["rev-parse", "--is-inside-work-tree"]);
  if (!inside.ok || inside.out.trim() !== "true") {
    return { isRepo: false, branch: null, remote: null, files: [], log: [], note: "Local git repo not initialized yet." };
  }

  const [branchRes, remoteRes, statusRes, logRes, userEmailRes] = await Promise.all([
    git(workspaceRoot, ["branch", "--show-current"]),
    git(workspaceRoot, ["remote", "get-url", "origin"]),
    git(workspaceRoot, ["status", "--porcelain"]),
    git(workspaceRoot, ["log", "-n", "10", "--oneline"]),
    git(workspaceRoot, ["config", "user.email"]),
  ]);

  const files = statusRes.ok && statusRes.out
    ? statusRes.out.split("\n").filter(Boolean).map((line) => ({
        status: line.slice(0, 2).trim() || "?",
        path: line.slice(3),
      }))
    : [];

  return {
    isRepo: true,
    branch: branchRes.ok ? (branchRes.out.trim() || "(unborn HEAD)") : "(unknown)",
    remote: remoteRes.ok ? remoteRes.out.trim() : null,
    email: userEmailRes.ok ? userEmailRes.out.trim() : "(unset)",
    emailIsPlaceholder: (userEmailRes.out || "").trim() === "dikshant@example.com",
    files,
    log: logRes.ok && logRes.out ? logRes.out.split("\n").filter(Boolean) : [],
    safetyNote: "Read-only in Phase 2 — zero automatic commits, resets, or pushes.",
  };
}

export async function getGitDiff(workspaceRoot) {
  const [unstaged, staged] = await Promise.all([
    git(workspaceRoot, ["diff"]),
    git(workspaceRoot, ["diff", "--cached"]),
  ]);
  return {
    unstaged: unstaged.ok ? unstaged.out : "",
    staged: staged.ok ? staged.out : "",
    note: "Untracked new files are shown in File Status until staged with user approval.",
  };
}
