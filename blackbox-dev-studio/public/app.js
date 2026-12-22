const TITLES = {
  dashboard: ["Project Dashboard", "Live Mac diagnostics, safe workspace explorer & GitHub status for BLACKBOX-SOFTWARE"],
  env: ["Environment Diagnostics", "Real live checks — zero hardcoded results or automatic installs"],
  files: ["Workspace Files", "Strictly sandboxed inside BLACKBOX-WORKSPACE (secrets & .git blocked)"],
  assistant: ["AI Development Assistant", "Offline local code explainer, security scanner & build-error diagnoser (External LLM: NOT CONFIGURED)"],
  git: ["Git & GitHub Status", "Guarded branch, diff, commit, --ff-only pull & no-force push (protects main)"],
  ci: ["Cloud Builds (GitHub Actions)", "Live run history, JUnit tests, Lint, Debug APK & Unsigned Release AAB"],
  runner: ["Safe Command Runner", "Strictly allowlisted local commands only — arbitrary shell injection blocked"],
  tasks: ["Development Tasks", "Add-On Master Prompt Phases 0–9 tracker"],
  roadmap: ["Upcoming Studio Modules", "Honest status for AI Assistant, BLE Sim & Android Gradle Builds"],
};

let state = { env: null, git: null, branches: null, ci: null, diff: null, files: null, tasks: null, cmds: null, curFile: null, gitActionMsg: "", aiFile: "blackbox-android/app/src/main/java/com/blackbox/app/core/bluetooth/DeviceClient.kt", aiResult: null, diagInput: "", diagResult: null, view: "dashboard" };

function esc(s) {
  return String(s ?? "").replace(/&/g, "&amp;").replace(/</g, "&lt;").replace(/>/g, "&gt;").replace(/"/g, "&quot;");
}
function badgeCls(st) {
  if (["INSTALLED", "DONE", "OK"].includes(st)) return "b-ok";
  if (["PARTIAL", "OPTIONAL", "NEXT", "WARN"].includes(st)) return "b-blue";
  if (["BROKEN", "INCOMPATIBLE", "BLOCKED"].includes(st)) return "b-err";
  if (["MISSING"].includes(st)) return "b-warn";
  return "b-muted";
}

async function api(url, opts) {
  const r = await fetch(url, opts);
  const data = await r.json();
  if (!r.ok) throw new Error(data.error || "Request failed");
  return data;
}

async function loadAll() {
  const [env, git, branches, ci, diff, files, tasks, cmds] = await Promise.all([
    api("/api/env"),
    api("/api/git"),
    api("/api/git/branches"),
    api("/api/ci"),
    api("/api/git/diff"),
    api("/api/files"),
    api("/api/tasks"),
    api("/api/commands"),
  ]);
  Object.assign(state, { env, git, branches, ci, diff, files, tasks, cmds });
  renderAll();
}

function renderDashboard() {
  const e = state.env;
  const g = state.git;
  const blockersHtml = '<div class="banner-warn"><strong>Cloud Build Mode Active (Zero Local Installs):</strong> Local Android SDK is intentionally NOT installed on your Mac. Use <code>.github/workflows/android-build.yml</code> to compile <code>app-debug.apk</code> &amp; run JUnit tests in GitHub Actions!</div>';
  document.getElementById("view-dashboard").innerHTML =
    blockersHtml +
    '<div class="grid-kpi">' +
      '<div class="card"><div class="kpi-k">Mac Studio Runtime</div><div class="kpi-v" style="color:var(--ok);">LIVE</div><div class="muted small">Node ' + esc(processLabel(e)) + ' · 127.0.0.1</div></div>' +
      '<div class="card"><div class="kpi-k">Android Build Ready</div><div class="kpi-v" style="color:' + (e.androidBuildReady ? "var(--ok)" : "var(--err)") + ';">' + (e.androidBuildReady ? "YES" : "NO") + '</div><div class="muted small">' + (e.androidBuildReady ? "JDK & SDK detected" : "JDK 17 + Android SDK missing") + '</div></div>' +
      '<div class="card"><div class="kpi-k">Git Branch</div><div class="kpi-v" style="font-size:16px;">' + esc(g.branch || "uninitialized") + '</div><div class="muted small">' + g.files.length + ' changed/untracked files</div></div>' +
      '<div class="card"><div class="kpi-k">Two Products</div><div class="kpi-v" style="font-size:16px;">SEPARATED</div><div class="muted small">dev-studio ≠ android</div></div>' +
    '</div>' +
    '<div class="two-col">' +
      '<div class="card"><h3>Workspace Layout</h3>' +
        '<div class="row"><span><code>blackbox-dev-studio/</code> · Mac tool</span><span class="badge b-ok">PHASE 2 LIVE</span></div>' +
        '<div class="row"><span><code>blackbox-android/</code> · Native Kotlin app</span><span class="badge b-muted">PHASE 3 NEXT</span></div>' +
        '<div class="row"><span><code>blackbox-device-firmware/</code> · ESP32</span><span class="badge b-muted">PLANNED</span></div>' +
        '<div class="row"><span><code>docs/</code> · Shared specs &amp; guides</span><span class="badge b-blue">READY</span></div>' +
      '</div>' +
      '<div class="card"><h3>Git Safety Check</h3>' +
        '<div class="row"><span>Remote origin</span><span class="badge b-blue">' + (g.remote ? "CONFIGURED" : "UNSET") + '</span></div>' +
        '<div class="row"><span>Git email</span><span class="badge ' + (g.emailIsPlaceholder ? "b-warn" : "b-ok") + '">' + esc(g.email || "unset") + '</span></div>' +
        '<div class="row"><span>Automatic pushes / force-push</span><span class="badge b-ok">DISABLED</span></div>' +
        '<p class="muted small" style="margin-top:8px;">GitHub repo <code>dikshant363/BLACKBOX-SOFTWARE</code> was verified private &amp; empty. Zero pushes happen without your approval.</p>' +
      '</div>' +
    '</div>';
}

function processLabel(e) {
  return (e.items.find((i) => i.name === "Node.js")?.value || "").replace(/^v/, "");
}

function renderEnv() {
  document.getElementById("view-env").innerHTML =
    '<div class="card"><h2>Live Mac &amp; Android Toolchain Report</h2>' +
    '<p class="muted small" style="margin-bottom:10px;">Checked at ' + esc(state.env.checkedAt) + '</p>' +
    state.env.items.map((it) =>
      '<div class="row"><div><strong>' + esc(it.name) + '</strong> — <span>' + esc(it.value) + '</span>' +
      '<div class="muted small">' + esc(it.detail) + (it.fix ? '<br>Fix: ' + esc(it.fix) : '') + '</div></div>' +
      '<span class="badge ' + badgeCls(it.status) + '">' + esc(it.status) + '</span></div>'
    ).join("") + '</div>';
}

function treeHtml(nodes, depth = 0) {
  return nodes.map((n) => {
    const pad = depth * 14;
    if (n.type === "dir") {
      return '<div class="tree-item muted" style="padding-left:' + (pad + 8) + 'px;">▸ ' + esc(n.name) + '/</div>' + treeHtml(n.children || [], depth + 1);
    }
    const sel = state.curFile?.path === n.path ? " sel" : "";
    return '<div class="tree-item file' + sel + '" data-file="' + esc(n.path) + '" style="padding-left:' + (pad + 12) + 'px;">' + (n.blocked ? "🔒 " : "") + esc(n.name) + '</div>';
  }).join("");
}

function renderFiles() {
  const cf = state.curFile;
  document.getElementById("view-files").innerHTML =
    '<div class="file-layout">' +
      '<div class="card"><h3>' + esc(state.files.root) + '/</h3><div style="margin-top:8px;">' + treeHtml(state.files.tree) + '</div></div>' +
      '<div class="card"><h3>' + esc(cf ? cf.path : "Select a file to inspect") + '</h3>' +
        (cf
          ? (cf.error ? '<div class="banner-warn" style="margin-top:8px;">' + esc(cf.error) + '</div>'
            : '<div class="muted small">' + cf.size + ' bytes (read-only viewer)</div><pre class="code-pre">' + esc(cf.content) + '</pre>')
          : '<p class="muted small" style="margin-top:6px;">Path traversal (<code>..</code>), <code>.git/</code> internals, and secret files (<code>.env</code>, <code>*.keystore</code>, <code>*.pem</code>) are blocked by the server.</p>') +
      '</div>' +
    '</div>';
}

function flattenFiles(nodes, out = []) {
  for (const n of nodes || []) {
    if (n.type === "dir") flattenFiles(n.children, out);
    else if (!n.blocked) out.push(n.path);
  }
  return out;
}

function renderAssistant() {
  const allFiles = flattenFiles(state.files.tree);
  if (!allFiles.includes(state.aiFile) && allFiles.length) state.aiFile = allFiles[0];
  const ar = state.aiResult;
  const dr = state.diagResult;
  document.getElementById("view-assistant").innerHTML =
    '<div class="banner-warn"><strong>Honest Engine Status:</strong> Running <code>LOCAL_STATIC_ANALYZER</code> (100% offline · ₹0 · zero API keys). External cloud LLM is <strong>NOT CONFIGURED</strong> — zero source code leaves your Mac!</div>' +
    '<div class="two-col">' +
      '<div class="card">' +
        '<h3>1. Explain &amp; Security-Review a File</h3>' +
        '<p class="muted small">Inspects real code read-only (never edits files silently).</p>' +
        '<select class="field" id="ai-file-sel" style="margin:8px 0;">' +
          allFiles.map((fp) => '<option value="' + esc(fp) + '"' + (fp === state.aiFile ? " selected" : "") + '>' + esc(fp) + '</option>').join("") +
        '</select>' +
        '<button class="btn primary" id="btn-ai-analyze">Analyze File Safely</button>' +
        (ar ? (ar.error
          ? '<div class="banner-warn" style="margin-top:10px;">' + esc(ar.error) + '</div>'
          : '<div style="margin-top:12px;">' +
              '<div class="muted tiny">' + esc(ar.engine) + '</div>' +
              '<p class="small" style="margin:6px 0;">' + esc(ar.summary) + '</p>' +
              (ar.symbols.length ? '<h3 style="margin-top:10px;">Detected Structure</h3>' + ar.symbols.map((sy) => '<div class="row"><code>' + esc(sy) + '</code></div>').join("") : '') +
              '<h3 style="margin-top:10px;">Security &amp; Hygiene Findings</h3>' +
              ar.findings.map((f) => '<div class="row"><div><strong>' + esc(f.issue) + '</strong>' + (f.fix ? '<div class="muted tiny">' + esc(f.fix) + '</div>' : '') + '</div><span class="badge ' + (f.severity === "ERROR" ? "b-err" : f.severity === "WARN" ? "b-warn" : "b-ok") + '">' + esc(f.severity) + '</span></div>').join("") +
            '</div>') : '') +
      '</div>' +
      '<div class="card">' +
        '<h3>2. Diagnose a Gradle / Kotlin / CI Error</h3>' +
        '<p class="muted small">Paste any error line from GitHub Actions to get a plain-language fix.</p>' +
        '<textarea class="field" id="diag-in" placeholder="e.g. Unresolved reference: NavHost  or  SDK location not found" style="margin:8px 0;">' + esc(state.diagInput) + '</textarea>' +
        '<button class="btn primary" id="btn-diag-run">Diagnose Error</button>' +
        (dr ? '<div style="margin-top:12px;">' + dr.hints.map((h) => '<div class="row"><div><strong>' + esc(h.title) + '</strong><div class="muted small">' + esc(h.cause) + '</div><div class="tiny" style="color:var(--ok);margin-top:3px;">Fix: ' + esc(h.fix) + '</div></div><span class="badge ' + (dr.matched ? "b-blue" : "b-muted") + '">' + (dr.matched ? "MATCH" : "GENERIC") + '</span></div>').join("") + '</div>' : '') +
      '</div>' +
    '</div>';
}

function renderGit() {
  const g = state.git;
  const brs = state.branches?.branches || [];
  const emailWarn = g.emailIsPlaceholder
    ? '<div class="banner-warn">Placeholder git email detected (<code>' + esc(g.email) + '</code>). Run <code>git config user.email "you@..."</code> inside BLACKBOX-WORKSPACE before your first real commit!</div>'
    : "";
  const msgBanner = state.gitActionMsg
    ? '<div class="card" style="margin-bottom:14px;border-color:var(--line-strong);"><div class="muted tiny">Last Safe Git Action</div><pre class="code-pre" style="max-height:110px;">' + esc(state.gitActionMsg) + '</pre></div>'
    : "";
  document.getElementById("view-git").innerHTML =
    emailWarn +
    msgBanner +
    '<div class="card" style="margin-bottom:14px;">' +
      '<div style="display:flex;justify-content:space-between;align-items:center;gap:8px;flex-wrap:wrap;margin-bottom:10px;">' +
        '<div><h3>Safe GitHub Controls (No Force-Push · Protects main)</h3>' +
        '<p class="muted small">' + esc(g.safetyNote || "") + '</p></div>' +
        '<span class="badge b-ok">SAFE GUARDS ON</span>' +
      '</div>' +
      '<div class="two-col">' +
        '<div><label class="muted tiny">Create Feature Branch (dev|feat|fix|docs|chore/&lt;name&gt;)</label>' +
          '<div style="display:flex;gap:8px;margin-top:4px;"><input class="field" id="git-branch-in" placeholder="feat/my-feature"><button class="btn" id="btn-git-branch">Create</button></div>' +
        '</div>' +
        '<div><label class="muted tiny">Stage &amp; Commit Changed Files (Review diff first!)</label>' +
          '<div style="display:flex;gap:8px;margin-top:4px;"><input class="field" id="git-commit-in" placeholder="feat: describe your change"><button class="btn primary" id="btn-git-commit">Commit</button></div>' +
        '</div>' +
      '</div>' +
      '<div style="display:flex;gap:8px;flex-wrap:wrap;margin-top:10px;">' +
        '<button class="btn" id="btn-git-pull">Safe Pull (--ff-only)</button>' +
        '<button class="btn primary" id="btn-git-push">Push Branch (No --force)</button>' +
      '</div>' +
    '</div>' +
    '<div class="two-col">' +
      '<div class="card"><h3>Repository Overview</h3>' +
        '<div class="row"><span>Branch</span><code>' + esc(g.branch || "none") + '</code></div>' +
        '<div class="row"><span>Git email</span><code class="tiny">' + esc(g.email || "unset") + '</code></div>' +
        '<div class="row"><span>Remote origin</span><code class="tiny">' + esc(g.remote || "(none)") + '</code></div>' +
        '<h3 style="margin-top:12px;">Branches (' + brs.length + ')</h3>' +
        brs.map((b) => '<div class="row"><code>' + (b.current ? "● " : "") + esc(b.name) + '</code><span class="badge ' + (b.protected ? "b-warn" : b.current ? "b-ok" : "b-muted") + '">' + (b.protected ? "PROTECTED" : b.current ? "ACTIVE" : "BRANCH") + '</span></div>').join("") +
        '<h3 style="margin-top:12px;">Changed / Untracked Files (' + g.files.length + ')</h3>' +
        (g.files.length ? g.files.map((f) => '<div class="row"><code>' + esc(f.path) + '</code><span class="badge b-blue">' + esc(f.status) + '</span></div>').join("") : '<p class="muted small">Working tree clean.</p>') +
      '</div>' +
      '<div class="card"><h3>Recent Commits</h3>' +
        (g.log.length ? g.log.map((l) => '<div class="row"><code class="tiny">' + esc(l) + '</code></div>').join("") : '<p class="muted small">No commits yet.</p>') +
        '<h3 style="margin-top:12px;">Readable Diff</h3>' +
        '<pre class="code-pre">' + esc((state.diff.staged || state.diff.unstaged) ? (state.diff.staged + "\n" + state.diff.unstaged).trim() : "(No tracked diffs — " + state.diff.note + ")") + '</pre>' +
      '</div>' +
    '</div>';
}

function renderCi() {
  const ci = state.ci || { ok: false, runs: [], note: "Not loaded" };
  const rows = ci.runs.length
    ? ci.runs.map((r) => {
        const cls = r.conclusion === "success" ? "b-ok" : r.conclusion === "failure" ? "b-err" : "b-blue";
        const lbl = r.status === "completed" ? r.conclusion.toUpperCase() : r.status.toUpperCase();
        return '<div class="row"><div><strong>Run #' + esc(r.id) + ' · ' + esc(r.workflow) + '</strong>' +
          '<div class="muted small">Branch: <code>' + esc(r.branch) + '</code> · Commit: <code>' + esc(r.sha) + '</code> · ' + esc((r.createdAt || "").replace("T", " ").slice(0, 19)) + 'Z</div>' +
          '</div><div style="display:flex;align-items:center;gap:8px;"><span class="badge ' + cls + '">' + esc(lbl) + '</span>' +
          '<a class="btn" style="text-decoration:none;" href="' + esc(r.url) + '" target="_blank" rel="noopener">Open Run</a></div></div>';
      }).join("")
    : '<p class="muted small">No CI runs fetched yet (' + esc(ci.note) + ').</p>';

  document.getElementById("view-ci").innerHTML =
    '<div class="grid-kpi">' +
      '<div class="card"><div class="kpi-k">Local Gradle / SDK</div><div class="kpi-v" style="font-size:16px;color:var(--muted);">NOT INSTALLED</div><div class="muted small">Intentionally skipped</div></div>' +
      '<div class="card"><div class="kpi-k">Cloud CI (GitHub)</div><div class="kpi-v" style="color:' + (ci.ok ? "var(--ok)" : "var(--warn)") + ';">' + (ci.ok ? "CONNECTED" : "OFFLINE") + '</div><div class="muted small">' + esc(ci.runs.length) + ' recent run(s)</div></div>' +
      '<div class="card"><div class="kpi-k">Artifacts Built</div><div class="kpi-v" style="font-size:15px;">APK · AAB · QA</div><div class="muted small">Debug APK, Unsigned AAB, JUnit, Lint</div></div>' +
    '</div>' +
    '<div class="card"><h2>Recent GitHub Actions Runs</h2><p class="muted small" style="margin-bottom:10px;">' + esc(ci.note) + '</p>' + rows + '</div>' +
    '<div class="card" style="margin-top:14px;"><h3>Release Signing Safety</h3><p class="muted small">The CI-built <code>app-release.aab</code> is <strong>UNSIGNED</strong>. Never commit <code>.jks</code> / <code>.keystore</code> files — add signing secrets ONLY inside GitHub Actions Secrets when ready for Play Store!</p></div>';
}

function renderRunner() {
  document.getElementById("view-runner").innerHTML =
    '<div class="cmd-grid">' +
      state.cmds.commands.map((c) =>
        '<div class="card"><h3>' + esc(c.label) + '</h3><p class="muted small" style="min-height:34px;">' + esc(c.desc) + '</p>' +
        '<button class="btn primary" data-run="' + esc(c.id) + '" style="margin-top:8px;">Run Safe Command</button></div>'
      ).join("") +
    '</div>' +
    '<div class="card"><h3>Terminal Log (Allowlisted Only)</h3>' +
      '<pre class="code-pre" id="cmd-log">' + esc(
        state.cmds.logs.length
          ? state.cmds.logs.slice().reverse().map((l) => "[" + l.startedAt.slice(11, 19) + "] " + l.label + " (exit " + l.exitCode + ")\n$ " + l.cmd + "\n" + l.output + "\n").join("\n")
          : "(No commands executed yet. Click any button above!)"
      ) + '</pre></div>';
}

function renderTasks() {
  document.getElementById("view-tasks").innerHTML =
    '<div class="card"><h2>BLACKBOX Development Studio Roadmap</h2>' +
    state.tasks.tasks.map((t) =>
      '<div class="row"><div><strong>' + esc(t.phase) + ' · ' + esc(t.title) + '</strong><div class="muted small">' + esc(t.note) + '</div></div>' +
      '<span class="badge ' + badgeCls(t.status) + '">' + esc(t.status) + '</span></div>'
    ).join("") + '</div>';
}

function renderRoadmap() {
  document.getElementById("view-roadmap").innerHTML =
    '<div class="two-col">' +
      '<div class="card"><h3>Cloud Android CI (GitHub Actions)</h3><span class="badge b-ok">LIVE · GREEN</span><p class="muted small" style="margin-top:6px;">Builds JUnit4 (15 tests), Android Lint, Debug APK &amp; Unsigned Release AAB with zero local installs! Latest verified run: <code>#51032029389</code>.</p></div>' +
      '<div class="card"><h3>AI Coding Assistant</h3><span class="badge b-ok">OFFLINE LIVE</span><p class="muted small" style="margin-top:6px;">Offline code explainer, secret/hygiene scanner &amp; build-error diagnoser active. External cloud LLM: <strong>NOT CONFIGURED</strong>.</p></div>' +
      '<div class="card"><h3>BLE Protocol &amp; Mock Harness</h3><span class="badge b-blue">SIMULATED LIVE</span><p class="muted small" style="margin-top:6px;">Provisional <code>v0.1.0</code> UUIDs, chunk resume &amp; SHA-256 <code>E402</code> verified in unit tests. Real physical BLE hardware: <strong>NOT TESTED</strong>.</p></div>' +
      '<div class="card"><h3>Safe GitHub Workflow</h3><span class="badge b-ok">LIVE</span><p class="muted small" style="margin-top:6px;">Protected <code>main</code>, secret check, confirmation gate, <code>--ff-only</code> pull &amp; no-force push active.</p></div>' +
      '<div class="card"><h3>Room SQLite &amp; Media3 Audio</h3><span class="badge b-muted">FUTURE</span><p class="muted small" style="margin-top:6px;">Repository/scrubber contracts ready; wire real SQLite &amp; audio engine when hardware arrives.</p></div>' +
      '<div class="card"><h3>Release Signing &amp; Play Store</h3><span class="badge b-warn">UNSIGNED</span><p class="muted small" style="margin-top:6px;">CI produces unsigned AAB. Add keystore ONLY via GitHub Secrets when ready for release.</p></div>' +
    '</div>';
}

function renderAll() {
  if (!state.env) return;
  const [t, sub] = TITLES[state.view];
  document.getElementById("view-title").textContent = t;
  document.getElementById("view-sub").textContent = sub;
  document.querySelectorAll(".nav-btn").forEach((b) => b.classList.toggle("active", b.dataset.view === state.view));
  document.querySelectorAll(".panel").forEach((p) => p.classList.toggle("active", p.id === "view-" + state.view));
  renderDashboard();
  renderEnv();
  renderFiles();
  renderAssistant();
  renderGit();
  renderCi();
  renderRunner();
  renderTasks();
  renderRoadmap();
}

document.addEventListener("click", async (e) => {
  const nb = e.target.closest("[data-view]");
  if (nb) { state.view = nb.dataset.view; renderAll(); return; }
  const fl = e.target.closest("[data-file]");
  if (fl) {
    try { state.curFile = await api("/api/file?path=" + encodeURIComponent(fl.dataset.file)); }
    catch (err) { state.curFile = { path: fl.dataset.file, error: err.message }; }
    renderFiles();
    return;
  }
  const rn = e.target.closest("[data-run]");
  if (rn) {
    rn.disabled = true;
    rn.textContent = "Running…";
    try { await api("/api/commands/run", { method: "POST", headers: { "Content-Type": "application/json" }, body: JSON.stringify({ id: rn.dataset.run }) }); }
    catch (err) { alert(err.message); }
    state.cmds = await api("/api/commands");
    renderRunner();
    return;
  }
  if (e.target.closest("#btn-ai-analyze")) {
    const sel = document.getElementById("ai-file-sel");
    state.aiFile = sel.value;
    try { state.aiResult = await api("/api/assistant/analyze", { method: "POST", headers: { "Content-Type": "application/json" }, body: JSON.stringify({ path: state.aiFile }) }); }
    catch (err) { state.aiResult = { error: err.message }; }
    renderAssistant();
    return;
  }
  if (e.target.closest("#btn-diag-run")) {
    state.diagInput = document.getElementById("diag-in").value;
    state.diagResult = await api("/api/assistant/diagnose", { method: "POST", headers: { "Content-Type": "application/json" }, body: JSON.stringify({ errorText: state.diagInput }) });
    renderAssistant();
    return;
  }
  if (e.target.closest("#btn-git-branch")) {
    const name = document.getElementById("git-branch-in").value.trim();
    try { const r = await api("/api/git/branch", { method: "POST", headers: { "Content-Type": "application/json" }, body: JSON.stringify({ name }) }); state.gitActionMsg = r.output; await loadAll(); }
    catch (err) { state.gitActionMsg = "BLOCKED: " + err.message; renderGit(); }
    return;
  }
  if (e.target.closest("#btn-git-commit")) {
    const msg = document.getElementById("git-commit-in").value.trim();
    if (!confirm("Stage ALL reviewed changes and commit with:\n\n" + msg)) return;
    try { const r = await api("/api/git/commit", { method: "POST", headers: { "Content-Type": "application/json" }, body: JSON.stringify({ message: msg, confirm: true }) }); state.gitActionMsg = r.output; await loadAll(); }
    catch (err) { state.gitActionMsg = "BLOCKED: " + err.message; renderGit(); }
    return;
  }
  if (e.target.closest("#btn-git-pull")) {
    if (!confirm("Run safe fast-forward pull (git pull --ff-only)?")) return;
    try { const r = await api("/api/git/pull", { method: "POST", headers: { "Content-Type": "application/json" }, body: JSON.stringify({ confirm: true }) }); state.gitActionMsg = r.output; await loadAll(); }
    catch (err) { state.gitActionMsg = "BLOCKED: " + err.message; renderGit(); }
    return;
  }
  if (e.target.closest("#btn-git-push")) {
    if (!confirm("Push current branch '" + (state.git?.branch || "") + "' to origin (NO --force)?")) return;
    try { const r = await api("/api/git/push", { method: "POST", headers: { "Content-Type": "application/json" }, body: JSON.stringify({ confirm: true }) }); state.gitActionMsg = r.output; await loadAll(); }
    catch (err) { state.gitActionMsg = "BLOCKED: " + err.message; renderGit(); }
  }
});
document.getElementById("btn-refresh").addEventListener("click", loadAll);

loadAll().catch((err) => {
  document.getElementById("view-dashboard").innerHTML = '<div class="banner-warn">Failed to load local API: ' + esc(err.message) + '</div>';
});
