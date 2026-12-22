import { execFile } from "node:child_process";
import { promisify } from "node:util";

const execFileAsync = promisify(execFile);
const REPO = "dikshant363/BLACKBOX-SOFTWARE";

/**
 * Fetches recent GitHub Actions runs using local `gh` keyring auth.
 * Never reads, prints, or returns access tokens.
 */
export async function getCloudCiRuns(limit = 8) {
  try {
    const { stdout } = await execFileAsync(
      "gh",
      [
        "run", "list",
        "--repo", REPO,
        "--limit", String(limit),
        "--json", "databaseId,workflowName,status,conclusion,headBranch,headSha,url,createdAt",
      ],
      { timeout: 8000, encoding: "utf8" },
    );
    const runs = JSON.parse(stdout || "[]").map((r) => ({
      id: r.databaseId,
      workflow: r.workflowName,
      status: r.status,
      conclusion: r.conclusion || (r.status === "completed" ? "unknown" : "running"),
      branch: r.headBranch,
      sha: (r.headSha || "").slice(0, 7),
      url: r.url,
      createdAt: r.createdAt,
    }));
    return { ok: true, repo: REPO, runs, note: "Live from GitHub Actions via gh CLI (zero tokens exposed)." };
  } catch (err) {
    return {
      ok: false,
      repo: REPO,
      runs: [],
      note: "Offline or gh unavailable — showing honest disconnected state.",
      error: (err.stderr || err.message || "Unavailable").trim().slice(0, 200),
    };
  }
}
