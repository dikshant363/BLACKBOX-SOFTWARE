import { execFile } from "node:child_process";
import { promisify } from "node:util";
import { isSecretPath } from "./fs-ops.mjs";

const execFileAsync = promisify(execFile);
const BRANCH_RE = /^(dev|feat|fix|docs|chore)\/[a-z0-9][a-z0-9._-]{1,48}$/;

async function git(cwd, args) {
  try {
    const { stdout, stderr } = await execFileAsync("git", args, {
      cwd,
      timeout: 12000,
      encoding: "utf8",
      env: { ...process.env, GIT_TERMINAL_PROMPT: "0" },
    });
    return { ok: true, out: (stdout || "").trimEnd(), err: (stderr || "").trimEnd() };
  } catch (err) {
    return { ok: false, out: (err.stdout || "").trimEnd(), err: (err.stderr || err.message || "").trimEnd() };
  }
}

export function isValidFeatureBranch(name = "") {
  return BRANCH_RE.test(String(name || "").trim());
}

export function isProtectedBranch(branch = "") {
  const b = String(branch || "").trim().toLowerCase();
  return b === "main" || b === "master" || b === "";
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
    safetyNote: "Guarded safe workflow — blocks main/master commits, secret files, force-push & unconfirmed actions.",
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

export async function getGitBranches(workspaceRoot) {
  const res = await git(workspaceRoot, ["branch", "-a", "--format=%(refname:short)|%(HEAD)"]);
  if (!res.ok) return { branches: [] };
  const branches = res.out.split("\n").filter(Boolean).map((line) => {
    const [name, head] = line.split("|");
    return { name, current: head === "*", protected: isProtectedBranch(name) };
  });
  return { branches };
}

export async function createFeatureBranch(workspaceRoot, name) {
  const clean = String(name || "").trim();
  if (!isValidFeatureBranch(clean)) {
    throw new Error("Branch must match dev|feat|fix|docs|chore/<lowercase-name> (e.g. feat/ble-scan).");
  }
  const res = await git(workspaceRoot, ["checkout", "-b", clean]);
  if (!res.ok) throw new Error(res.err || "Could not create branch");
  return { ok: true, branch: clean, output: res.err || res.out || `Switched to ${clean}` };
}

export async function commitSafe(workspaceRoot, message, confirm) {
  if (confirm !== true) throw new Error("Explicit confirmation (confirm: true) required before committing.");
  const msg = String(message || "").trim();
  if (msg.length < 4 || msg.length > 140) {
    throw new Error("Commit message must be 4–140 characters.");
  }
  const overview = await getGitOverview(workspaceRoot);
  if (isProtectedBranch(overview.branch)) {
    throw new Error(`Blocked direct commit to protected branch '${overview.branch}'. Create a dev/* or feat/* branch first!`);
  }
  if (overview.emailIsPlaceholder || !overview.email || overview.email === "(unset)") {
    throw new Error("Set a real git user.email before committing.");
  }
  const secretHit = overview.files.find((f) => isSecretPath(f.path));
  if (secretHit) {
    throw new Error(`Blocked commit — potential secret file detected: ${secretHit.path}`);
  }
  if (!overview.files.length) {
    throw new Error("Working tree is clean — nothing to commit.");
  }
  const addRes = await git(workspaceRoot, ["add", "-A"]);
  if (!addRes.ok) throw new Error(addRes.err || "git add failed");
  const commitRes = await git(workspaceRoot, ["commit", "-m", msg]);
  if (!commitRes.ok) throw new Error(commitRes.err || "git commit failed");
  return { ok: true, branch: overview.branch, output: commitRes.out || commitRes.err };
}

export async function pullSafe(workspaceRoot, confirm) {
  if (confirm !== true) throw new Error("Explicit confirmation required before pulling.");
  const res = await git(workspaceRoot, ["pull", "--ff-only"]);
  if (!res.ok) throw new Error(res.err || res.out || "Fast-forward pull failed");
  return { ok: true, output: res.out || res.err || "Already up to date." };
}

export async function pushSafe(workspaceRoot, confirm) {
  if (confirm !== true) throw new Error("Explicit confirmation required before pushing.");
  const overview = await getGitOverview(workspaceRoot);
  if (isProtectedBranch(overview.branch)) {
    throw new Error(`Blocked push to protected branch '${overview.branch}'. Push a dev/* or feat/* branch instead!`);
  }
  // Never uses --force!
  const res = await git(workspaceRoot, ["push", "-u", "origin", overview.branch]);
  if (!res.ok) throw new Error(res.err || res.out || "Push failed");
  return { ok: true, branch: overview.branch, output: [res.out, res.err].filter(Boolean).join("\n") };
}
