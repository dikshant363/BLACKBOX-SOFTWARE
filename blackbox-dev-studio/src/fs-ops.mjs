import { readdir, readFile, stat } from "node:fs/promises";
import path from "node:path";

const BLOCKED_NAMES = new Set([".git", "node_modules", ".DS_Store"]);
const SECRET_PATTERNS = [
  /^\.env($|\.)/i,
  /\.keystore$/i,
  /\.jks$/i,
  /\.pem$/i,
  /\.key$/i,
  /\.p12$/i,
  /credentials\.json$/i,
  /id_rsa|id_ed25519/i,
];

export function isSecretPath(relPath) {
  const base = path.basename(relPath);
  return SECRET_PATTERNS.some((re) => re.test(base));
}

export function safeResolve(workspaceRoot, relPath = "") {
  const root = path.resolve(workspaceRoot);
  const cleaned = String(relPath || "").replaceAll("\\", "/");
  if (cleaned.includes("\0")) throw new Error("Invalid path");
  const full = path.resolve(root, cleaned);
  if (full !== root && !full.startsWith(root + path.sep)) {
    throw new Error("Path traversal blocked — stays strictly inside BLACKBOX-WORKSPACE");
  }
  const rel = path.relative(root, full);
  if (rel.split(path.sep).includes(".git")) {
    throw new Error("Direct access to .git internals is blocked");
  }
  return { root, full, rel };
}

export async function listWorkspaceTree(workspaceRoot, relDir = "", depth = 0, maxDepth = 3) {
  const { full } = safeResolve(workspaceRoot, relDir);
  const entries = await readdir(full, { withFileTypes: true });
  const out = [];
  for (const ent of entries.sort((a, b) => Number(b.isDirectory()) - Number(a.isDirectory()) || a.name.localeCompare(b.name))) {
    if (BLOCKED_NAMES.has(ent.name)) continue;
    const childRel = relDir ? `${relDir}/${ent.name}` : ent.name;
    if (ent.isDirectory()) {
      const node = { name: ent.name, path: childRel, type: "dir", children: [] };
      if (depth < maxDepth) {
        node.children = await listWorkspaceTree(workspaceRoot, childRel, depth + 1, maxDepth);
      }
      out.push(node);
    } else {
      const st = await stat(path.join(full, ent.name));
      out.push({
        name: ent.name,
        path: childRel,
        type: "file",
        size: st.size,
        blocked: isSecretPath(childRel),
      });
    }
  }
  return out;
}

export async function readWorkspaceFile(workspaceRoot, relPath, maxBytes = 128 * 1024) {
  const { full, rel } = safeResolve(workspaceRoot, relPath);
  if (!rel) throw new Error("Specify a file path");
  if (isSecretPath(rel)) {
    throw new Error("Blocked reading potential secret/credential file");
  }
  const st = await stat(full);
  if (!st.isFile()) throw new Error("Not a regular file");
  if (st.size > maxBytes) {
    throw new Error(`File too large for inline viewer (${st.size} bytes; max ${maxBytes})`);
  }
  const content = await readFile(full, "utf8");
  return { path: rel.replaceAll("\\", "/"), size: st.size, content };
}
