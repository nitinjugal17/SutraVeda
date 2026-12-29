package com.nitinjugal.sutraveda.engine

/**
 * Self-contained single-page HTML console served directly by the embedded in-app HTTP server
 * at GET /. Zero external CDN assets or internet requests — works 100% offline.
 */
object LocalServerHtmlPage {

    fun escapeHtml(raw: String): String = buildString(raw.length) {
        for (ch in raw) {
            when (ch) {
                '&' -> append("&amp;")
                '<' -> append("&lt;")
                '>' -> append("&gt;")
                '"' -> append("&quot;")
                '\'' -> append("&#39;")
                else -> append(ch)
            }
        }
    }

    fun render(profileName: String, cityName: String, host: String, port: Int): String {
        val safeName = escapeHtml(profileName.ifBlank { "No active profile" })
        val safeCity = escapeHtml(cityName.ifBlank { "Offline" })
        val safeAddr = escapeHtml("$host:$port")
        return """
<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="utf-8" />
<meta name="viewport" content="width=device-width,initial-scale=1" />
<title>SutraVeda Local Analysis Server</title>
<style>
  :root{--bg:#0E131B;--card:#171F2C;--card2:#1F2A3A;--border:#2B394E;--gold:#E5B95C;--teal:#4FD1C5;--text:#EDF2F7;--muted:#94A3B8;}
  *{box-sizing:border-box}
  body{margin:0;background:var(--bg);color:var(--text);font-family:system-ui,-apple-system,sans-serif;line-height:1.45;padding:18px;max-width:1080px;margin-inline:auto}
  h1{margin:0 0 4px;font-size:1.5rem;color:var(--gold)}
  .sub{color:var(--muted);font-size:.86rem;margin-bottom:16px}
  .badge{display:inline-block;padding:3px 9px;border-radius:999px;background:#13322D;color:var(--teal);font-size:.75rem;font-weight:600;margin-left:8px}
  .grid{display:grid;grid-template-columns:repeat(auto-fit,minmax(220px,1fr));gap:10px;margin-bottom:14px}
  .card{background:var(--card);border:1px solid var(--border);border-radius:14px;padding:14px;margin-bottom:14px}
  .label{color:var(--muted);font-size:.72rem;text-transform:uppercase;letter-spacing:.04em}
  .val{font-size:1.1rem;font-weight:700;color:var(--gold);margin-top:2px}
  .chips{display:flex;flex-wrap:wrap;gap:8px;margin:10px 0}
  button{background:var(--card2);color:var(--text);border:1px solid var(--border);border-radius:10px;padding:9px 13px;font-size:.84rem;cursor:pointer;font-weight:600}
  button:hover{border-color:var(--gold);color:var(--gold)}
  button.primary{background:var(--gold);color:#111;border-color:var(--gold)}
  .row{display:flex;gap:8px;flex-wrap:wrap}
  input{flex:1;min-width:220px;background:var(--card2);border:1px solid var(--border);color:var(--text);border-radius:10px;padding:10px 12px;font-size:.9rem}
  pre{background:#0A0E14;border:1px solid var(--border);border-radius:12px;padding:12px;overflow:auto;max-height:520px;font-size:.78rem;color:#C8E6DF;white-space:pre-wrap;word-break:break-word}
</style>
</head>
<body>
  <h1>SutraVeda In-App Server <span class="badge">OFFLINE • $safeAddr</span></h1>
  <div class="sub">Active Profile: <strong>$safeName</strong> ($safeCity) — All 4 analysis engines, D1–D60 Vargas, Dashas, Local RAG &amp; MCP Tools in one place.</div>

  <div class="grid" id="summaryGrid">
    <div class="card"><div class="label">Status</div><div class="val" id="mStatus">Checking...</div></div>
    <div class="card"><div class="label">Lagna / Moon</div><div class="val" id="mLagna">—</div></div>
    <div class="card"><div class="label">Active Dasha</div><div class="val" id="mDasha">—</div></div>
    <div class="card"><div class="label">Anka / Palm / Face</div><div class="val" id="mMulti">—</div></div>
  </div>

  <div class="card">
    <div class="label">Quick Actions &amp; Endpoints</div>
    <div class="chips">
      <button class="primary" onclick="callApi('POST','/api/analyze',{})">Run Full 4-Domain Analysis</button>
      <button onclick="callApi('GET','/api/status')">/api/status</button>
      <button onclick="callApi('GET','/api/report')">/api/report</button>
      <button onclick="callApi('GET','/api/jyotish')">/api/jyotish</button>
      <button onclick="callApi('GET','/api/dashas')">/api/dashas</button>
      <button onclick="callApi('GET','/api/vargas')">/api/vargas</button>
      <button onclick="callApi('GET','/api/vargas/D9')">D9 Navamsa</button>
      <button onclick="callApi('GET','/api/numerology')">/api/numerology</button>
      <button onclick="callApi('GET','/api/palmistry')">/api/palmistry</button>
      <button onclick="callApi('GET','/api/face')">/api/face</button>
      <button onclick="callApi('GET','/api/mcp/tools')">/api/mcp/tools</button>
    </div>
    <div class="row">
      <input id="qInput" placeholder="Ask Oracle or search RAG (e.g. career during current dasha)..." />
      <button class="primary" onclick="askChat()">POST /api/chat</button>
      <button onclick="searchRag()">GET /api/rag/search</button>
    </div>
  </div>

  <div class="card">
    <div class="label" id="respMeta">Response Inspector</div>
    <pre id="respOut">Loading status...</pre>
  </div>

<script>
async function callApi(method, path, bodyObj) {
  const t0 = performance.now();
  const meta = document.getElementById('respMeta');
  const out = document.getElementById('respOut');
  meta.textContent = method + ' ' + path + ' ...';
  try {
    const opts = { method, headers: {} };
    if (bodyObj !== undefined) {
      opts.headers['Content-Type'] = 'application/json';
      opts.body = JSON.stringify(bodyObj);
    }
    const res = await fetch(path, opts);
    const txt = await res.text();
    const ms = Math.round(performance.now() - t0);
    meta.textContent = method + ' ' + path + ' • HTTP ' + res.status + ' • ' + ms + ' ms';
    try { out.textContent = JSON.stringify(JSON.parse(txt), null, 2); }
    catch { out.textContent = txt; }
    if (path === '/api/status' || path === '/api/analyze') loadSummary();
  } catch (e) {
    meta.textContent = method + ' ' + path + ' • ERROR';
    out.textContent = String(e);
  }
}
function askChat() {
  const q = document.getElementById('qInput').value.trim() || 'What does my current dasha indicate?';
  callApi('POST', '/api/chat', { question: q });
}
function searchRag() {
  const q = document.getElementById('qInput').value.trim() || 'jupiter career';
  callApi('GET', '/api/rag/search?q=' + encodeURIComponent(q));
}
async function loadSummary() {
  try {
    const r = await fetch('/api/status');
    const j = await r.json();
    document.getElementById('mStatus').textContent = 'ONLINE (' + j.requests_served + ' req)';
    const s = j.summary || {};
    document.getElementById('mLagna').textContent = (s.lagna || '—') + ' / ' + (s.moon_sign || '—');
    document.getElementById('mDasha').textContent = (s.mahadasha || '—') + ' - ' + (s.antardasha || '—');
    document.getElementById('mMulti').textContent = (s.moolank || '-') + '/' + (s.bhagyank || '-') + ' • ' + (s.palm_element || '-') + ' • ' + (s.face_archetype || '-');
  } catch {}
}
loadSummary();
callApi('GET', '/api/status');
</script>
</body>
</html>
        """.trimIndent()
    }
}
