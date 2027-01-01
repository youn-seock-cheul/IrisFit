export function renderAdminConsoleHtml(): string {
  return `<!DOCTYPE html>
<html lang="ko">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>IrisFit Global Ops Control Tower</title>
  <style>
    :root {
      --bg: #071312;
      --bg-2: #0c1d1b;
      --panel: #102421;
      --panel-2: #152e2a;
      --border: rgba(110, 231, 183, 0.16);
      --border-strong: rgba(110, 231, 183, 0.36);
      --text: #eefaf6;
      --muted: #93b8ad;
      --mint: #34d399;
      --mint-bright: #6ee7b7;
      --blue: #38bdf8;
      --amber: #fbbf24;
      --red: #f87171;
      --purple: #a78bfa;
      --shadow: 0 12px 32px rgba(0, 0, 0, 0.36);
    }
    body.light {
      --bg: #eefaf5;
      --bg-2: #e3f5ee;
      --panel: #ffffff;
      --panel-2: #f4fbf8;
      --border: rgba(15, 118, 86, 0.16);
      --border-strong: rgba(15, 118, 86, 0.38);
      --text: #0b261f;
      --muted: #4b7066;
      --mint: #059669;
      --mint-bright: #047857;
      --blue: #0284c7;
      --amber: #d97706;
      --red: #dc2626;
      --purple: #7c3aed;
      --shadow: 0 8px 24px rgba(11, 59, 46, 0.08);
    }
    * { box-sizing: border-box; }
    body {
      margin: 0;
      font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, "Noto Sans KR", sans-serif;
      background: var(--bg);
      color: var(--text);
      line-height: 1.5;
      min-height: 100vh;
    }
    .app-shell { display: flex; min-height: 100vh; }
    aside {
      width: 256px;
      flex-shrink: 0;
      background: var(--bg-2);
      border-right: 1px solid var(--border);
      padding: 20px 14px;
      display: flex;
      flex-direction: column;
      gap: 18px;
      position: sticky;
      top: 0;
      height: 100vh;
      overflow-y: auto;
    }
    .brand {
      display: flex;
      align-items: center;
      gap: 10px;
      padding: 4px 10px;
    }
    .eye-logo {
      width: 32px;
      height: 20px;
      border-radius: 999px;
      background: var(--mint);
      position: relative;
      flex-shrink: 0;
    }
    .eye-logo::after {
      content: "";
      width: 11px;
      height: 11px;
      border-radius: 50%;
      background: #061814;
      position: absolute;
      top: 4.5px;
      left: 10.5px;
    }
    .brand-title { font-weight: 800; font-size: 16px; letter-spacing: -0.2px; }
    .brand-sub { font-size: 11px; color: var(--muted); }
    .nav-group-label {
      font-size: 11px;
      font-weight: 700;
      text-transform: uppercase;
      letter-spacing: 0.6px;
      color: var(--muted);
      padding: 0 12px;
      margin-bottom: 4px;
    }
    .nav-list { display: flex; flex-direction: column; gap: 4px; }
    .nav-btn {
      display: flex;
      align-items: center;
      justify-content: space-between;
      width: 100%;
      text-align: left;
      padding: 10px 12px;
      border-radius: 12px;
      border: 1px solid transparent;
      background: transparent;
      color: var(--text);
      font-size: 13.5px;
      font-weight: 600;
      cursor: pointer;
      transition: all 0.15s ease;
    }
    .nav-btn:hover { background: var(--panel-2); border-color: var(--border); }
    .nav-btn.active {
      background: rgba(52, 211, 153, 0.16);
      border-color: var(--border-strong);
      color: var(--mint-bright);
    }
    .nav-btn.locked { opacity: 0.55; cursor: default; }
    .nav-pill {
      font-size: 10px;
      padding: 2px 7px;
      border-radius: 999px;
      background: var(--panel-2);
      border: 1px solid var(--border);
      color: var(--muted);
    }
    .sidebar-footer {
      margin-top: auto;
      padding-top: 12px;
      border-top: 1px solid var(--border);
      display: flex;
      flex-direction: column;
      gap: 8px;
      font-size: 12px;
      color: var(--muted);
    }
    main {
      flex: 1;
      min-width: 0;
      padding: 22px 26px 48px;
      max-width: 1340px;
    }
    .topbar {
      display: flex;
      flex-wrap: wrap;
      justify-content: space-between;
      align-items: center;
      gap: 12px;
      margin-bottom: 20px;
    }
    .topbar h1 { margin: 0; font-size: 22px; font-weight: 800; }
    .topbar-sub { font-size: 12.5px; color: var(--muted); margin-top: 2px; }
    .actions { display: flex; flex-wrap: wrap; gap: 8px; align-items: center; }
    button.btn {
      background: var(--panel);
      color: var(--text);
      border: 1px solid var(--border);
      border-radius: 10px;
      padding: 8px 13px;
      font-size: 12.5px;
      font-weight: 600;
      cursor: pointer;
      transition: all 0.15s ease;
    }
    button.btn:hover { border-color: var(--mint); }
    button.btn.primary {
      background: var(--mint);
      border-color: var(--mint);
      color: #05221a;
      font-weight: 800;
    }
    body.light button.btn.primary { color: #ffffff; }
    button.btn.danger { color: var(--red); border-color: rgba(248, 113, 113, 0.4); }
    button.btn.sm { padding: 5px 10px; font-size: 11.5px; border-radius: 8px; }
    button.btn:disabled { opacity: 0.5; cursor: not-allowed; }
    .kpi-grid {
      display: grid;
      grid-template-columns: repeat(auto-fit, minmax(175px, 1fr));
      gap: 12px;
      margin-bottom: 20px;
    }
    .kpi {
      background: var(--panel);
      border: 1px solid var(--border);
      border-radius: 16px;
      padding: 16px;
      box-shadow: var(--shadow);
    }
    .kpi .k-label { font-size: 12px; color: var(--muted); font-weight: 600; }
    .kpi .k-val { font-size: 28px; font-weight: 800; margin-top: 6px; letter-spacing: -0.5px; }
    .kpi .k-sub { font-size: 11px; color: var(--muted); margin-top: 4px; }
    .grid-2 {
      display: grid;
      grid-template-columns: repeat(auto-fit, minmax(340px, 1fr));
      gap: 16px;
      margin-bottom: 20px;
    }
    .panel {
      background: var(--panel);
      border: 1px solid var(--border);
      border-radius: 18px;
      padding: 18px;
      box-shadow: var(--shadow);
    }
    .panel h2 { margin: 0 0 12px; font-size: 15.5px; font-weight: 800; display: flex; align-items: center; justify-content: space-between; }
    .bar-row { display: flex; align-items: center; gap: 10px; margin-bottom: 9px; font-size: 12.5px; }
    .bar-label { width: 88px; color: var(--muted); flex-shrink: 0; font-weight: 600; }
    .bar-track { flex: 1; height: 10px; border-radius: 999px; background: var(--panel-2); overflow: hidden; }
    .bar-fill { height: 100%; border-radius: 999px; background: linear-gradient(90deg, var(--mint), var(--blue)); }
    .bar-val { width: 42px; text-align: right; font-weight: 700; }
    .filter-bar {
      display: flex;
      flex-wrap: wrap;
      gap: 8px;
      margin-bottom: 14px;
    }
    input.ctrl, select.ctrl, textarea.ctrl {
      background: var(--panel);
      color: var(--text);
      border: 1px solid var(--border);
      border-radius: 10px;
      padding: 8px 12px;
      font-size: 13px;
      font-family: inherit;
    }
    input.ctrl:focus, select.ctrl:focus, textarea.ctrl:focus {
      outline: none;
      border-color: var(--mint);
    }
    .ticket-card {
      background: var(--panel);
      border: 1px solid var(--border);
      border-radius: 16px;
      padding: 16px;
      margin-bottom: 12px;
      box-shadow: var(--shadow);
    }
    .t-head { display: flex; flex-wrap: wrap; justify-content: space-between; gap: 8px; align-items: center; margin-bottom: 10px; }
    .badges { display: flex; flex-wrap: wrap; gap: 6px; align-items: center; }
    .badge {
      padding: 3px 9px;
      border-radius: 999px;
      font-size: 11px;
      font-weight: 700;
      border: 1px solid var(--border);
      background: var(--panel-2);
    }
    .b-mint { color: var(--mint-bright); border-color: rgba(52, 211, 153, 0.45); background: rgba(52, 211, 153, 0.12); }
    .b-blue { color: var(--blue); border-color: rgba(56, 189, 248, 0.45); background: rgba(56, 189, 248, 0.12); }
    .b-amber { color: var(--amber); border-color: rgba(251, 191, 36, 0.45); background: rgba(251, 191, 36, 0.12); }
    .b-red { color: var(--red); border-color: rgba(248, 113, 113, 0.45); background: rgba(248, 113, 113, 0.12); }
    .b-purple { color: var(--purple); border-color: rgba(167, 139, 250, 0.45); background: rgba(167, 139, 250, 0.12); }
    .feedback-grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(260px, 1fr)); gap: 10px; margin-bottom: 10px; }
    .quote-box {
      background: var(--panel-2);
      border: 1px solid var(--border);
      border-radius: 12px;
      padding: 10px 12px;
      font-size: 13px;
      white-space: pre-wrap;
      word-break: break-word;
    }
    .quote-label { font-size: 10.5px; color: var(--muted); font-weight: 700; margin-bottom: 4px; text-transform: uppercase; }
    .meta-line { font-size: 12px; color: var(--muted); margin-bottom: 8px; }
    .report-layout { display: grid; grid-template-columns: 280px 1fr; gap: 16px; }
    .report-item {
      padding: 12px;
      border-radius: 12px;
      border: 1px solid var(--border);
      background: var(--panel-2);
      cursor: pointer;
      margin-bottom: 8px;
    }
    .report-item.active { border-color: var(--mint); background: rgba(52, 211, 153, 0.12); }
    table.tbl { width: 100%; border-collapse: collapse; font-size: 12.5px; }
    table.tbl th, table.tbl td {
      padding: 10px 10px;
      text-align: left;
      border-bottom: 1px solid var(--border);
      vertical-align: top;
    }
    table.tbl th { color: var(--muted); font-size: 11.5px; font-weight: 700; }
    .modal-backdrop {
      position: fixed;
      inset: 0;
      background: rgba(3, 12, 10, 0.78);
      display: none;
      align-items: center;
      justify-content: center;
      z-index: 100;
      padding: 16px;
    }
    .modal-backdrop.open { display: flex; }
    .modal-box {
      width: 100%;
      max-width: 560px;
      background: var(--panel);
      border: 1px solid var(--border-strong);
      border-radius: 20px;
      padding: 22px;
      box-shadow: var(--shadow);
    }
    .toast {
      position: fixed;
      bottom: 22px;
      right: 22px;
      background: var(--panel);
      border: 1px solid var(--mint);
      color: var(--text);
      padding: 12px 16px;
      border-radius: 12px;
      font-size: 13px;
      font-weight: 600;
      box-shadow: var(--shadow);
      display: none;
      z-index: 200;
    }
    .empty { padding: 36px; text-align: center; color: var(--muted); font-size: 13.5px; }
    @media (max-width: 900px) {
      .app-shell { flex-direction: column; }
      aside { width: 100%; height: auto; position: static; border-right: none; border-bottom: 1px solid var(--border); }
      .nav-list { flex-direction: row; flex-wrap: wrap; }
      .nav-btn { width: auto; }
      .report-layout { grid-template-columns: 1fr; }
      main { padding: 16px; }
    }
  </style>
</head>
<body>
<div class="app-shell">
  <aside>
    <div class="brand">
      <div class="eye-logo"></div>
      <div>
        <div class="brand-title">IrisFit Ops</div>
        <div class="brand-sub">Global Control Tower · Phase 1</div>
      </div>
    </div>

    <div>
      <div class="nav-group-label">Operations (Phase 1)</div>
      <div class="nav-list">
        <button class="nav-btn active" data-tab="overview"><span>📊 종합 현황</span></button>
        <button class="nav-btn" data-tab="voc"><span>📥 통합 VOC · 버그함</span><span class="nav-pill" id="nav-open-count">0</span></button>
        <button class="nav-btn" data-tab="reports"><span>📑 종합 리포트 · 개선안</span><span class="nav-pill" id="nav-report-count">0</span></button>
        <button class="nav-btn" data-tab="aiops"><span>🛡️ AI Ops · 감사 로그</span></button>
      </div>
    </div>

    <div>
      <div class="nav-group-label">Roadmap (Phase 2~3)</div>
      <div class="nav-list">
        <button class="nav-btn locked" type="button" title="Phase 2에서 활성화 예정"><span>👥 글로벌 사용자 관리</span><span class="nav-pill">P2</span></button>
        <button class="nav-btn locked" type="button" title="Phase 2에서 활성화 예정"><span>💰 재무 · 수익 관제</span><span class="nav-pill">P2</span></button>
        <button class="nav-btn locked" type="button" title="Phase 3에서 활성화 예정"><span>📢 글로벌 원격 공지</span><span class="nav-pill">P3</span></button>
      </div>
    </div>

    <div class="sidebar-footer">
      <div id="admin-identity">인증 확인 중...</div>
      <div id="storage-badge">저장소: 확인 중</div>
      <div style="display:flex; gap:6px;">
        <button class="btn sm" id="btn-theme" style="flex:1;">☀️ 테마 전환</button>
        <button class="btn sm danger" id="btn-logout" style="display:none;">로그아웃</button>
      </div>
    </div>
  </aside>

  <main>
    <div class="topbar">
      <div>
        <h1 id="page-title">종합 운영 현황</h1>
        <div class="topbar-sub" id="page-sub">글로벌 VOC · 버그 · AI 개선 리포트 통합 관제</div>
      </div>
      <div class="actions">
        <button class="btn" id="btn-poll">📥 채널 즉시 수집</button>
        <button class="btn primary" id="btn-quick-report">✨ 주간 종합 리포트 생성</button>
        <button class="btn" id="btn-refresh">🔄 새로고침</button>
      </div>
    </div>

    <section id="tab-overview"></section>
    <section id="tab-voc" style="display:none;"></section>
    <section id="tab-reports" style="display:none;"></section>
    <section id="tab-aiops" style="display:none;"></section>
  </main>
</div>

<!-- Admin Login Modal -->
<div class="modal-backdrop" id="auth-modal">
  <div class="modal-box">
    <div style="display:flex; align-items:center; gap:10px; margin-bottom:10px;">
      <div class="eye-logo"></div>
      <h2 style="margin:0; font-size:18px;">IrisFit 관리자 인증</h2>
    </div>
    <p style="font-size:13px; color:var(--muted); margin-top:0;">
      Cloud Run 환경변수 <code>ADMIN_ACCESS_TOKEN</code> (또는 <code>OPS_CALLBACK_SECRET</code>)을 입력해 접속하세요.
    </p>
    <div style="display:flex; flex-direction:column; gap:10px;">
      <input class="ctrl" id="login-email" type="email" placeholder="관리자 이메일 (예: scyoun0101@gmail.com)" value="scyoun0101@gmail.com" />
      <input class="ctrl" id="login-token" type="password" placeholder="관리자 접속 토큰 입력" />
      <div id="login-error" style="color:var(--red); font-size:12px; display:none;"></div>
      <button class="btn primary" id="btn-login-submit" style="padding:11px;">관리자 콘솔 접속</button>
    </div>
  </div>
</div>

<!-- Multilingual Reply Modal -->
<div class="modal-backdrop" id="reply-modal">
  <div class="modal-box">
    <h2 style="margin:0 0 6px; font-size:17px;">🌍 글로벌 다국어 답변 발송</h2>
    <div id="reply-meta" style="font-size:12px; color:var(--muted); margin-bottom:12px;"></div>
    <div style="display:flex; flex-direction:column; gap:10px;">
      <div>
        <div class="quote-label">1. 한국어 답변 초안 작성</div>
        <textarea class="ctrl" id="reply-ko-input" rows="4" style="width:100%;" placeholder="한국어로 답변을 입력한 뒤 [사용자 언어로 자동 번역]을 누르세요."></textarea>
      </div>
      <div style="display:flex; gap:8px; align-items:center;">
        <select class="ctrl" id="reply-target-lang">
          <option value="ko">한국어 (KO)</option>
          <option value="en">영어 (EN)</option>
          <option value="ja">일본어 (JA)</option>
          <option value="es">스페인어 (ES)</option>
          <option value="zh">중국어 (ZH)</option>
          <option value="fr">프랑스어 (FR)</option>
        </select>
        <button class="btn" id="btn-translate-reply">✨ 사용자 언어로 자동 번역</button>
      </div>
      <div>
        <div class="quote-label">2. 실제 발송될 최종 답변</div>
        <textarea class="ctrl" id="reply-final-input" rows="4" style="width:100%;" placeholder="실제 고객에게 발송될 텍스트"></textarea>
      </div>
      <div style="display:flex; justify-content:flex-end; gap:8px; margin-top:4px;">
        <button class="btn" id="btn-reply-cancel">취소</button>
        <button class="btn primary" id="btn-reply-send">📨 답변 실제 발송</button>
      </div>
    </div>
  </div>
</div>

<div class="toast" id="toast"></div>

<script>
const LANG_NAMES = { ko: "한국어", en: "영어", ja: "일본어", es: "스페인어", zh: "중국어", fr: "프랑스어" };
const STATUS_LABELS = {
  TRIAGED: "승인 대기",
  ON_HOLD: "보류 중",
  FIX_APPROVED: "DevAgent 작업 중",
  PR_CREATED: "PR 생성됨",
  TESTED_INTERNAL: "내부 테스트",
  RELEASE_APPROVED: "배포 승인",
  DEPLOYED: "48h 모니터링",
  COMPLETED: "완료",
  FIX_FAILED: "수정 실패",
  REJECTED: "반려"
};

let state = {
  tab: "overview",
  selectedYear: "ALL",
  overview: null,
  tickets: [],
  reports: [],
  selectedReportId: null,
  auditLogs: [],
  filters: { q: "", status: "ALL", source: "ALL", lang: "ALL", category: "ALL" },
  replyTicket: null
};

function esc(s) {
  return String(s ?? "").replace(/&/g,"&amp;").replace(/</g,"&lt;").replace(/>/g,"&gt;").replace(/"/g,"&quot;");
}

function showToast(msg) {
  const el = document.getElementById("toast");
  el.textContent = msg;
  el.style.display = "block";
  clearTimeout(window.__toastTimer);
  window.__toastTimer = setTimeout(() => { el.style.display = "none"; }, 3400);
}

function getAuthHeaders() {
  const token = localStorage.getItem("irisfit_admin_token") || "";
  const email = localStorage.getItem("irisfit_admin_email") || "";
  const headers = { "Content-Type": "application/json" };
  if (token) headers["Authorization"] = "Bearer " + token;
  if (email) headers["X-Admin-Email"] = email;
  return headers;
}

async function apiFetch(url, opts = {}) {
  const res = await fetch(url, {
    ...opts,
    headers: { ...getAuthHeaders(), ...(opts.headers || {}) }
  });
  if (res.status === 401) {
    document.getElementById("auth-modal").classList.add("open");
    throw new Error("관리자 인증이 필요합니다.");
  }
  const data = await res.json().catch(() => ({}));
  if (!res.ok) throw new Error(data.error || "요청 처리 중 오류 (" + res.status + ")");
  return data;
}

function statusBadgeClass(st) {
  if (["COMPLETED", "DEPLOYED", "RELEASE_APPROVED"].includes(st)) return "b-mint";
  if (["FIX_APPROVED", "PR_CREATED", "TESTED_INTERNAL"].includes(st)) return "b-purple";
  if (["ON_HOLD", "TRIAGED"].includes(st)) return "b-amber";
  if (["FIX_FAILED", "REJECTED"].includes(st)) return "b-red";
  return "b-blue";
}

function renderBars(mapObj, labelFn) {
  const entries = Object.entries(mapObj || {}).sort((a, b) => b[1] - a[1]);
  if (!entries.length) return '<div class="empty" style="padding:18px;">데이터 없음</div>';
  const maxVal = Math.max(1, ...entries.map((e) => e[1]));
  return entries.map(([k, v]) => {
    const pct = Math.max(6, Math.round((v / maxVal) * 100));
    return \`<div class="bar-row">
      <div class="bar-label">\${esc(labelFn ? labelFn(k) : k)}</div>
      <div class="bar-track"><div class="bar-fill" style="width:\${pct}%"></div></div>
      <div class="bar-val">\${v}</div>
    </div>\`;
  }).join("");
}

function formatDelta(val, suffix = "") {
  if (val > 0) return \`<span style="color:var(--mint-bright); font-weight:700;">+\${val}\${suffix}</span>\`;
  if (val < 0) return \`<span style="color:var(--red); font-weight:700;">\${val}\${suffix}</span>\`;
  return \`<span style="color:var(--muted);">변동 없음</span>\`;
}

function renderMonthlyYoYChart(yoy) {
  if (!yoy) return "";
  if (!yoy.hasPreviousYear) {
    // Launch year (no previous year yet): show clean monthly Dev vs CS breakdown
    const dev = yoy.currentMonthlyDev || [];
    const cs = yoy.currentMonthlyCs || [];
    const maxVal = Math.max(1, ...dev, ...cs);
    return \`
      <div style="display:flex; gap:14px; font-size:11.5px; color:var(--muted); margin-bottom:10px;">
        <span><span style="display:inline-block;width:10px;height:10px;border-radius:3px;background:var(--mint);margin-right:5px;"></span>\${yoy.currentYear}년 개발/버그</span>
        <span><span style="display:inline-block;width:10px;height:10px;border-radius:3px;background:var(--blue);margin-right:5px;"></span>\${yoy.currentYear}년 CS/문의</span>
      </div>
      <div style="display:grid; grid-template-columns:repeat(12, 1fr); gap:6px; align-items:end; height:128px; padding-top:8px;">
        \${Array.from({ length: 12 }, (_, idx) => {
          const dH = Math.max(dev[idx] > 0 ? 8 : 2, Math.round((dev[idx] / maxVal) * 92));
          const cH = Math.max(cs[idx] > 0 ? 8 : 2, Math.round((cs[idx] / maxVal) * 92));
          return \`<div style="display:flex; flex-direction:column; align-items:center; gap:4px; height:100%; justify-content:flex-end;" title="\${idx + 1}월 · 개발/버그 \${dev[idx]}건 / CS \${cs[idx]}건">
            <div style="display:flex; align-items:flex-end; gap:2px; height:96px;">
              <div style="width:9px; height:\${dH}px; border-radius:3px 3px 0 0; background:var(--mint);"></div>
              <div style="width:9px; height:\${cH}px; border-radius:3px 3px 0 0; background:var(--blue);"></div>
            </div>
            <div style="font-size:10.5px; color:var(--muted);">\${idx + 1}월</div>
          </div>\`;
        }).join("")}
      </div>
    \`;
  }
  const cur = yoy.currentMonthly || [];
  const prev = yoy.previousMonthly || [];
  const maxVal = Math.max(1, ...cur, ...prev);
  return \`
    <div style="display:flex; gap:14px; font-size:11.5px; color:var(--muted); margin-bottom:10px;">
      <span><span style="display:inline-block;width:10px;height:10px;border-radius:3px;background:var(--mint);margin-right:5px;"></span>\${yoy.currentYear}년</span>
      <span><span style="display:inline-block;width:10px;height:10px;border-radius:3px;background:rgba(148,163,184,0.45);margin-right:5px;"></span>\${yoy.previousYear}년 (전년)</span>
    </div>
    <div style="display:grid; grid-template-columns:repeat(12, 1fr); gap:6px; align-items:end; height:128px; padding-top:8px;">
      \${Array.from({ length: 12 }, (_, idx) => {
        const cH = Math.max(cur[idx] > 0 ? 8 : 2, Math.round((cur[idx] / maxVal) * 92));
        const pH = Math.max(prev[idx] > 0 ? 8 : 2, Math.round((prev[idx] / maxVal) * 92));
        return \`<div style="display:flex; flex-direction:column; align-items:center; gap:4px; height:100%; justify-content:flex-end;" title="\${idx + 1}월 · \${yoy.currentYear}년: \${cur[idx]}건 / \${yoy.previousYear}년: \${prev[idx]}건">
          <div style="display:flex; align-items:flex-end; gap:2px; height:96px;">
            <div style="width:9px; height:\${pH}px; border-radius:3px 3px 0 0; background:rgba(148,163,184,0.45);"></div>
            <div style="width:9px; height:\${cH}px; border-radius:3px 3px 0 0; background:var(--mint);"></div>
          </div>
          <div style="font-size:10.5px; color:var(--muted);">\${idx + 1}월</div>
        </div>\`;
      }).join("")}
    </div>
  \`;
}

function renderOverview() {
  const ov = state.overview;
  if (!ov) return;
  const c = ov.counts;
  const yoy = ov.yoy || {};
  const years = ov.availableYears || [];
  const rows = ov.yearlyComparison || [];
  const resolvedPct = c.total > 0 ? Math.round(((c.completed + c.deployed) / c.total) * 100) : 100;
  const yearLabel = state.selectedYear === "ALL" ? "전체 누적" : \`\${state.selectedYear}년\`;
  const chartTitle = yoy.hasPreviousYear
    ? \`🗓️ 월별 VOC 추이 비교 (\${yoy.currentYear}년 vs \${yoy.previousYear}년)\`
    : \`🗓️ \${yoy.currentYear}년 월별 VOC 추이 (개발/버그 vs CS)\`;

  document.getElementById("tab-overview").innerHTML = \`
    <div class="panel" style="margin-bottom:16px; padding:12px 16px; display:flex; flex-wrap:wrap; justify-content:space-between; align-items:center; gap:10px;">
      <div style="font-size:13px; font-weight:700;">📅 조회 연도 선택 <span style="color:var(--muted); font-weight:500;">(현재: \${esc(yearLabel)})</span></div>
      <div class="actions">
        <button class="btn sm \${state.selectedYear==='ALL'?'primary':''}" onclick="selectOverviewYear('ALL')">전체 누적</button>
        \${years.map(yr => \`<button class="btn sm \${state.selectedYear===String(yr)?'primary':''}" onclick="selectOverviewYear('\${yr}')">\${yr}년</button>\`).join("")}
      </div>
    </div>

    <div class="kpi-grid">
      <div class="kpi">
        <div class="k-label">\${esc(yearLabel)} 티켓</div>
        <div class="k-val">\${c.total}</div>
        <div class="k-sub">\${yoy.hasPreviousYear ? \`\${yoy.currentYear} vs \${yoy.previousYear}: \${formatDelta(yoy.totalDelta || 0, "건")}\` : "유사 이슈 묶음 기준"}</div>
      </div>
      <div class="kpi"><div class="k-label">승인 / 조치 대기</div><div class="k-val" style="color:var(--amber)">\${c.triaged + c.onHold}</div><div class="k-sub">대기 \${c.triaged} · 보류 \${c.onHold}</div></div>
      <div class="kpi"><div class="k-label">AI 개발 · 테스트 중</div><div class="k-val" style="color:var(--purple)">\${c.inProgress}</div><div class="k-sub">PR 및 내부 검증</div></div>
      <div class="kpi">
        <div class="k-label">해결 · 배포 완료</div>
        <div class="k-val" style="color:var(--mint-bright)">\${c.completed + c.deployed}</div>
        <div class="k-sub">해결률 \${resolvedPct}%\${yoy.hasPreviousYear ? \` (전년 대비 \${formatDelta(yoy.resolvedRateDelta || 0, "%p")})\` : ""}</div>
      </div>
      <div class="kpi"><div class="k-label">생성된 종합 리포트</div><div class="k-val" style="color:var(--blue)">\${state.reports.length}</div><div class="k-sub">주간/월간 개선안</div></div>
    </div>

    <div class="grid-2">
      <div class="panel">
        <h2>📈 연도별 종합 비교 (YoY)</h2>
        <div style="overflow-x:auto;">
          <table class="tbl">
            <thead><tr><th>연도</th><th>총 접수</th><th>개발/버그</th><th>CS/문의</th><th>해결률</th><th>해외 비중</th><th>전년 대비</th></tr></thead>
            <tbody>
              \${rows.map((r, i) => {
                const prev = rows[i + 1];
                const delta = prev ? r.total - prev.total : null;
                return \`<tr style="\${state.selectedYear===String(r.year)?'background:rgba(52,211,153,0.10);':''}">
                  <td><strong>\${r.year}년</strong></td>
                  <td><strong>\${r.total}건</strong></td>
                  <td>\${r.devCount}건</td>
                  <td>\${r.nonDevCount}건</td>
                  <td><span class="badge b-mint">\${r.resolvedRatePct}%</span></td>
                  <td>\${r.globalNonKoPct}%</td>
                  <td>\${delta === null ? '<span style="color:var(--muted);">기준 연도</span>' : formatDelta(delta, "건")}</td>
                </tr>\`;
              }).join("")}
            </tbody>
          </table>
        </div>
      </div>
      <div class="panel">
        <h2>\${chartTitle}</h2>
        \${renderMonthlyYoYChart(yoy)}
      </div>
    </div>

    <div class="grid-2">
      <div class="panel">
        <h2>🌍 글로벌 언어별 VOC 분포 (\${esc(yearLabel)})</h2>
        \${renderBars(ov.byLanguage, (k) => LANG_NAMES[k] || k.toUpperCase())}
      </div>
      <div class="panel">
        <h2>📡 유입 채널별 현황 (\${esc(yearLabel)})</h2>
        \${renderBars(ov.bySource)}
      </div>
    </div>
    <div class="grid-2">
      <div class="panel">
        <h2>⚡ 최근 처리 필요 티켓</h2>
        \${(state.tickets.filter(t => ["TRIAGED","ON_HOLD","FIX_FAILED"].includes(t.status)).slice(0,5).map(t => \`
          <div style="padding:10px 0; border-bottom:1px solid var(--border); display:flex; justify-content:space-between; gap:10px; align-items:center;">
            <div style="min-width:0;">
              <div style="font-weight:700; font-size:13px;">\${esc(t.id)} · <span class="badge \${statusBadgeClass(t.status)}">\${esc(STATUS_LABELS[t.status] || t.status)}</span></div>
              <div style="font-size:12px; color:var(--muted); overflow:hidden; text-overflow:ellipsis; white-space:nowrap;">\${esc(t.koTranslation || t.rawFeedback)}</div>
            </div>
            <button class="btn sm" onclick="switchTab('voc')">보기</button>
          </div>
        \`).join("")) || '<div class="empty" style="padding:18px;">현재 대기 중인 티켓이 없습니다.</div>'}
      </div>
      <div class="panel">
        <h2>🧾 최근 관리자 작업 로그</h2>
        \${(state.auditLogs.slice(0,5).map(l => \`
          <div style="padding:9px 0; border-bottom:1px solid var(--border); font-size:12px;">
            <div><strong>\${esc(l.action)}</strong> · <code>\${esc(l.targetId)}</code></div>
            <div style="color:var(--muted);">\${esc(l.summary)} (\${esc(l.adminEmail)} · \${esc((l.timestamp||"").replace("T"," ").slice(0,16))})</div>
          </div>
        \`).join("")) || '<div class="empty" style="padding:18px;">기록된 작업 로그가 없습니다.</div>'}
      </div>
    </div>
  \`;
}

function renderVoc() {
  const f = state.filters;
  const filtered = state.tickets.filter((t) => {
    if (f.status !== "ALL" && t.status !== f.status) return false;
    if (f.source !== "ALL" && t.source !== f.source) return false;
    if (f.lang !== "ALL" && (t.lang || "ko") !== f.lang) return false;
    if (f.category !== "ALL" && (t.category || "DEV") !== f.category) return false;
    if (f.q) {
      const hay = \`\${t.id} \${t.rawFeedback} \${t.koTranslation||""} \${t.userContact||""} \${t.affectedComponent||""}\`.toLowerCase();
      if (!hay.includes(f.q.toLowerCase())) return false;
    }
    return true;
  });

  document.getElementById("tab-voc").innerHTML = \`
    <div class="filter-bar">
      <input class="ctrl" id="f-q" style="flex:1; min-width:200px;" placeholder="티켓 ID, 내용, 이메일, 컴포넌트 검색..." value="\${esc(f.q)}" />
      <select class="ctrl" id="f-status">
        <option value="ALL">모든 상태</option>
        \${Object.entries(STATUS_LABELS).map(([k,v]) => \`<option value="\${k}" \${f.status===k?"selected":""}>\${v}</option>\`).join("")}
      </select>
      <select class="ctrl" id="f-source">
        <option value="ALL">모든 채널</option>
        <option value="GMAIL" \${f.source==="GMAIL"?"selected":""}>Gmail</option>
        <option value="PLAY_STORE" \${f.source==="PLAY_STORE"?"selected":""}>Play Store</option>
        <option value="CRASHLYTICS" \${f.source==="CRASHLYTICS"?"selected":""}>Crashlytics</option>
      </select>
      <select class="ctrl" id="f-lang">
        <option value="ALL">모든 언어</option>
        \${Object.entries(LANG_NAMES).map(([k,v]) => \`<option value="\${k}" \${f.lang===k?"selected":""}>\${v}</option>\`).join("")}
      </select>
      <select class="ctrl" id="f-cat">
        <option value="ALL">모든 분류</option>
        <option value="DEV" \${f.category==="DEV"?"selected":""}>개발(DEV)</option>
        <option value="NON_DEV" \${f.category==="NON_DEV"?"selected":""}>CS/비개발</option>
      </select>
    </div>
    <div>
      \${filtered.length ? filtered.map(t => {
        const lang = t.lang || "ko";
        const needsTrans = lang !== "ko";
        return \`
        <div class="ticket-card">
          <div class="t-head">
            <div class="badges">
              <strong style="font-size:14.5px;">\${esc(t.id)}</strong>
              <span class="badge \${statusBadgeClass(t.status)}">\${esc(STATUS_LABELS[t.status] || t.status)}</span>
              <span class="badge b-blue">\${esc(t.source)}</span>
              <span class="badge">\${esc(LANG_NAMES[lang] || lang)}</span>
              <span class="badge">\${esc(t.category || "DEV")} · \${esc(t.severity || "P2")}</span>
              \${t.groupedCount > 1 ? \`<span class="badge b-purple">유사 묶음 \${t.groupedCount}건</span>\` : ""}
            </div>
            <div style="font-size:11.5px; color:var(--muted);">\${esc((t.updatedAt||"").replace("T"," ").slice(0,16))}</div>
          </div>
          <div class="meta-line">대상: <strong>\${esc(t.affectedComponent || "미지정")}</strong> · 제보자: \${esc(t.userContact || "익명")} \${t.prUrl ? \`· <a href="\${esc(t.prUrl)}" target="_blank" style="color:var(--mint-bright);">PR 보기 ↗</a>\` : ""}</div>
          <div class="feedback-grid">
            <div class="quote-box"><div class="quote-label">원문 (\${esc(LANG_NAMES[lang] || lang)})</div>\${esc(t.rawFeedback)}</div>
            \${needsTrans ? \`<div class="quote-box"><div class="quote-label">한국어 번역</div>\${t.koTranslation ? esc(t.koTranslation) : '<span style="color:var(--muted);">아직 번역되지 않았습니다. 아래 [한국어 번역]을 눌러주세요.</span>'}</div>\` : ""}
          </div>
          <div class="meta-line">🤖 AI 분석: \${esc(t.requirementAnalysis || "-")} / 제안 조치: \${esc(t.proposedFix || "-")}</div>
          <div class="actions" style="margin-top:10px;">
            \${needsTrans ? \`<button class="btn sm" onclick="translateTicket('\${esc(t.id)}')">🌐 한국어 번역</button>\` : ""}
            <button class="btn sm" onclick="openReplyModal('\${esc(t.id)}')">💬 다국어 답변 작성</button>
            \${t.status === "TRIAGED" || t.status === "FIX_FAILED" ? \`<button class="btn sm primary" onclick="ticketAction('\${esc(t.id)}','approve_fix')">🛠️ DevAgent 수정 승인</button>\` : ""}
            \${t.status === "PR_CREATED" || t.status === "TESTED_INTERNAL" ? \`<button class="btn sm primary" onclick="ticketAction('\${esc(t.id)}','approve_release')">🚀 프로덕션 배포 승인</button>\` : ""}
            \${t.status === "ON_HOLD" ? \`<button class="btn sm" onclick="ticketAction('\${esc(t.id)}','release_hold')">▶️ 보류 해제</button>\` : (t.status === "TRIAGED" ? \`<button class="btn sm" onclick="ticketAction('\${esc(t.id)}','hold')">⏸️ 보류</button>\` : "")}
            \${!["COMPLETED","REJECTED"].includes(t.status) ? \`<button class="btn sm danger" onclick="ticketAction('\${esc(t.id)}','reject')">✕ 반려</button>\` : ""}
          </div>
        </div>\`;
      }).join("") : '<div class="panel empty">조건에 맞는 VOC/버그 티켓이 없습니다.</div>'}
    </div>
  \`;

  document.getElementById("f-q").oninput = (e) => { state.filters.q = e.target.value; renderVoc(); };
  document.getElementById("f-status").onchange = (e) => { state.filters.status = e.target.value; renderVoc(); };
  document.getElementById("f-source").onchange = (e) => { state.filters.source = e.target.value; renderVoc(); };
  document.getElementById("f-lang").onchange = (e) => { state.filters.lang = e.target.value; renderVoc(); };
  document.getElementById("f-cat").onchange = (e) => { state.filters.category = e.target.value; renderVoc(); };
}

function renderReports() {
  const reports = state.reports;
  if (!state.selectedReportId && reports.length) state.selectedReportId = reports[0].id;
  const active = reports.find((r) => r.id === state.selectedReportId) || reports[0];

  document.getElementById("tab-reports").innerHTML = \`
    <div class="panel" style="margin-bottom:16px; display:flex; flex-wrap:wrap; justify-content:space-between; align-items:center; gap:10px;">
      <div>
        <div style="font-weight:800; font-size:15px;">AI 종합 리포트 & 개선 방안 자동 수립</div>
        <div style="font-size:12px; color:var(--muted);">기간 내 모든 글로벌 리뷰·메일·버그를 분석해 우선순위 개선 로드맵을 도출합니다.</div>
      </div>
      <div class="actions">
        <button class="btn primary" onclick="generateReport('WEEKLY', 7)">✨ 주간 리포트 (7일)</button>
        <button class="btn" onclick="generateReport('MONTHLY', 30)">📆 월간 리포트 (30일)</button>
        <button class="btn" onclick="generateReport('CUSTOM', 0)">📚 전체 누적 리포트</button>
      </div>
    </div>
    <div class="report-layout">
      <div class="panel" style="padding:14px;">
        <h2 style="font-size:14px;">저장된 리포트 (\${reports.length})</h2>
        \${reports.length ? reports.map(r => \`
          <div class="report-item \${active && active.id === r.id ? "active" : ""}" onclick="selectReport('\${esc(r.id)}')">
            <div style="font-weight:700; font-size:13px;">\${esc(r.periodLabel)}</div>
            <div style="font-size:11px; color:var(--muted); margin-top:4px;">총 \${r.stats.total}건 · 해결률 \${r.stats.resolvedRatePct}% · \${esc(r.createdAt.slice(0,10))}</div>
          </div>
        \`).join("") : '<div class="empty" style="padding:20px;">상단 버튼으로 첫 종합 리포트를 생성해 보세요.</div>'}
      </div>
      <div class="panel">
        \${active ? \`
          <div style="display:flex; flex-wrap:wrap; justify-content:space-between; gap:10px; align-items:center; margin-bottom:14px;">
            <div>
              <h2 style="margin:0; font-size:18px;">\${esc(active.periodLabel)}</h2>
              <div style="font-size:12px; color:var(--muted); margin-top:2px;">\${esc(active.id)} · 생성: \${esc(active.createdAt.replace("T"," ").slice(0,16))} (\${esc(active.createdBy)})</div>
            </div>
            <button class="btn sm" onclick="downloadReportMd('\${esc(active.id)}')">⬇️ Markdown 다운로드</button>
          </div>
          <div class="quote-box" style="margin-bottom:16px; border-color:var(--border-strong);">
            <div class="quote-label">핵심 요약 (Executive Summary)</div>
            \${esc(active.executiveSummary)}
          </div>
          <div class="grid-2" style="margin-bottom:16px;">
            <div>
              <div class="quote-label" style="margin-bottom:8px;">🐞 주요 버그 TOP 5</div>
              \${active.topBugs.length ? active.topBugs.map(b => \`
                <div style="padding:8px 10px; border:1px solid var(--border); border-radius:10px; margin-bottom:6px; font-size:12.5px;">
                  <span class="badge \${b.severity==='P0'?'b-red':(b.severity==='P1'?'b-amber':'b-blue')}">\${esc(b.severity)}</span>
                  <strong>\${esc(b.title)}</strong>
                  <div style="font-size:11.5px; color:var(--muted); margin-top:2px;">\${esc(b.component)} · \${b.count}건 · \${esc(b.statusSummary)}</div>
                </div>
              \`).join("") : '<div class="meta-line">기간 내 주요 버그 없음</div>'}
            </div>
            <div>
              <div class="quote-label" style="margin-bottom:8px;">💡 글로벌 개선 의견 클러스터</div>
              \${active.featureClusters.length ? active.featureClusters.map(c => \`
                <div style="padding:8px 10px; border:1px solid var(--border); border-radius:10px; margin-bottom:6px; font-size:12.5px;">
                  <strong>\${esc(c.topic)}</strong> <span class="badge">\${c.count}건 · \${esc(c.sentiment)}</span>
                  <div style="font-size:11.5px; color:var(--muted); margin-top:2px;">"\${esc(c.sampleQuote)}"</div>
                </div>
              \`).join("") : '<div class="meta-line">클러스터링된 기능 요청 없음</div>'}
            </div>
          </div>
          <div class="quote-label" style="margin-bottom:8px;">🚀 우선순위 개선 방안 로드맵</div>
          <div style="overflow-x:auto;">
            <table class="tbl">
              <thead><tr><th>우선순위</th><th>개선 과제</th><th>영향/난이도</th><th>구체적 실행 방안</th><th>연동</th></tr></thead>
              <tbody>
                \${active.improvementRoadmap.length ? active.improvementRoadmap.map(a => \`
                  <tr>
                    <td><span class="badge \${a.priority==='P0'?'b-red':(a.priority==='P1'?'b-amber':'b-blue')}">\${esc(a.priority)}</span></td>
                    <td><strong>\${esc(a.title)}</strong><div style="font-size:11px; color:var(--muted);">\${esc(a.component)}</div></td>
                    <td>\${esc(a.impact)} / \${esc(a.effort)}</td>
                    <td>\${esc(a.actionPlan)}<div style="font-size:11px; color:var(--muted); margin-top:3px;">근거: \${esc(a.rationale)}</div></td>
                    <td>
                      \${a.convertedTicketId
                        ? \`<span class="badge b-mint">\${esc(a.convertedTicketId)}</span>\`
                        : \`<button class="btn sm primary" onclick="convertActionToTicket('\${esc(active.id)}','\${esc(a.id)}')">+ 티켓 등록</button>\`}
                    </td>
                  </tr>
                \`).join("") : '<tr><td colspan="5" class="empty">도출된 신규 개선 과제가 없습니다.</td></tr>'}
              </tbody>
            </table>
          </div>
        \` : '<div class="empty">선택된 리포트가 없습니다.</div>'}
      </div>
    </div>
  \`;
}

function renderAiOps() {
  const ov = state.overview;
  document.getElementById("tab-aiops").innerHTML = \`
    <div class="grid-2">
      <div class="panel">
        <h2>🛡️ 시스템 및 보안 가드레일 상태</h2>
        <div class="meta-line">• AI 모델: <strong>\${esc(ov?.server?.geminiModel || "-")}</strong></div>
        <div class="meta-line">• 기준 브랜치: <strong>\${esc(ov?.server?.baseBranch || "-")}</strong></div>
        <div class="meta-line">• 서버 업타임: <strong>\${ov?.server?.uptimeSec || 0}초</strong></div>
        <div class="meta-line">• 영속 저장소: <strong>\${ov?.server?.firestoreEnabled ? "Firestore 연결됨 (영속)" : "로컬 JSON 폴백 모드"}</strong></div>
        <div class="meta-line">• 유료화 코드 보호 가드레일: <span class="badge b-mint">3중 차단 활성화됨 (Billing/Paywall/Entitlement 수정 금지)</span></div>
      </div>
      <div class="panel">
        <h2>📌 Phase 2~3 확장 예정 기능</h2>
        <div class="meta-line">• <strong>Phase 2 (글로벌 사용자):</strong> 6개국 사용자 360° 검색 · 구독 상태 · AI 호환 기기 분석</div>
        <div class="meta-line">• <strong>Phase 2 (재무 · 수익 관제):</strong> MRR/ARR · Play 수수료(15%) 차감 순정산 · 광고 ROAS/순이익 계산기</div>
        <div class="meta-line">• <strong>Phase 3 (원격 운영):</strong> 6개국어 원격 인앱 공지 배너 · Play RTDN 자동 원장 · 세무 CSV 다운로드</div>
      </div>
    </div>
    <div class="panel">
      <h2>🧾 관리자 감사 로그 (최근 60건)</h2>
      <div style="overflow-x:auto;">
        <table class="tbl">
          <thead><tr><th>시각</th><th>관리자</th><th>작업</th><th>대상 ID</th><th>상세 요약</th></tr></thead>
          <tbody>
            \${state.auditLogs.length ? state.auditLogs.map(l => \`
              <tr>
                <td style="white-space:nowrap;">\${esc((l.timestamp||"").replace("T"," ").slice(0,19))}</td>
                <td>\${esc(l.adminEmail)}</td>
                <td><span class="badge b-blue">\${esc(l.action)}</span></td>
                <td><code>\${esc(l.targetId)}</code></td>
                <td>\${esc(l.summary)}</td>
              </tr>
            \`).join("") : '<tr><td colspan="5" class="empty">아직 감사 로그가 없습니다.</td></tr>'}
          </tbody>
        </table>
      </div>
    </div>
  \`;
}

function renderActiveTab() {
  const titles = {
    overview: ["종합 운영 현황", "글로벌 VOC · 버그 · AI 개선 리포트 통합 관제"],
    voc: ["통합 VOC · 버그함", "Play 리뷰 · Gmail · 인앱 피드백 · Crashlytics 원스톱 처리"],
    reports: ["종합 리포트 & 개선 방안", "기간별 글로벌 사용자 의견을 종합해 실행 가능한 개선 로드맵 수립"],
    aiops: ["AI Ops · 보안 · 감사 로그", "DevAgent 안전 경계 및 관리자 작업 이력 관제"]
  };
  document.getElementById("page-title").textContent = titles[state.tab][0];
  document.getElementById("page-sub").textContent = titles[state.tab][1];
  ["overview", "voc", "reports", "aiops"].forEach((t) => {
    document.getElementById("tab-" + t).style.display = t === state.tab ? "block" : "none";
  });
  document.querySelectorAll(".nav-btn[data-tab]").forEach((b) => {
    b.classList.toggle("active", b.dataset.tab === state.tab);
  });
  if (state.tab === "overview") renderOverview();
  if (state.tab === "voc") renderVoc();
  if (state.tab === "reports") renderReports();
  if (state.tab === "aiops") renderAiOps();
}

window.switchTab = (tab) => { state.tab = tab; renderActiveTab(); };
window.selectReport = (id) => { state.selectedReportId = id; renderReports(); };

window.translateTicket = async (id) => {
  try {
    showToast("🌐 한국어 번역 중...");
    await apiFetch(\`/api/admin/tickets/\${encodeURIComponent(id)}/translate\`, { method: "POST", body: JSON.stringify({ mode: "to_ko" }) });
    await refreshAll();
    showToast("✅ 한국어 번역 완료");
  } catch (err) { showToast("❌ " + err.message); }
};

window.ticketAction = async (id, action) => {
  try {
    const res = await apiFetch(\`/api/admin/tickets/\${encodeURIComponent(id)}/action\`, {
      method: "POST",
      body: JSON.stringify({ action })
    });
    showToast(res.message || "✅ 처리 완료");
    await refreshAll();
  } catch (err) { showToast("❌ " + err.message); }
};

window.openReplyModal = (id) => {
  const t = state.tickets.find((x) => x.id === id);
  if (!t) return;
  state.replyTicket = t;
  const lang = t.lang || "ko";
  document.getElementById("reply-meta").textContent = \`대상: \${t.id} (\${t.source} · \${t.userContact || "익명"} · 감지 언어: \${LANG_NAMES[lang] || lang})\`;
  document.getElementById("reply-target-lang").value = LANG_NAMES[lang] ? lang : "en";
  document.getElementById("reply-ko-input").value = "";
  document.getElementById("reply-final-input").value = t.suggestedUserReply || "";
  document.getElementById("reply-modal").classList.add("open");
};

window.generateReport = async (periodType, periodDays) => {
  try {
    showToast("✨ AI 종합 리포트를 생성하고 있습니다...");
    const res = await apiFetch("/api/admin/reports/generate", {
      method: "POST",
      body: JSON.stringify({ periodType, periodDays })
    });
    state.selectedReportId = res.report?.id || null;
    state.tab = "reports";
    await refreshAll();
    showToast("✅ 종합 리포트 생성 완료: " + (res.report?.id || ""));
  } catch (err) { showToast("❌ " + err.message); }
};

window.convertActionToTicket = async (reportId, actionId) => {
  try {
    const res = await apiFetch("/api/admin/reports/action-to-ticket", {
      method: "POST",
      body: JSON.stringify({ reportId, actionId })
    });
    showToast("✅ 개선 티켓 등록 완료: " + res.ticket?.id);
    await refreshAll();
  } catch (err) { showToast("❌ " + err.message); }
};

window.downloadReportMd = (reportId) => {
  const r = state.reports.find((x) => x.id === reportId);
  if (!r) return;
  const blob = new Blob([r.markdownReport || ""], { type: "text/markdown;charset=utf-8" });
  const a = document.createElement("a");
  a.href = URL.createObjectURL(blob);
  a.download = \`\${r.id}.md\`;
  a.click();
};

window.selectOverviewYear = async (yr) => {
  state.selectedYear = String(yr);
  try {
    state.overview = await apiFetch("/api/admin/overview?year=" + encodeURIComponent(state.selectedYear));
    renderOverview();
  } catch (err) { showToast("❌ " + err.message); }
};

async function refreshAll() {
  const [ov, tk, rp, al] = await Promise.all([
    apiFetch("/api/admin/overview?year=" + encodeURIComponent(state.selectedYear)),
    apiFetch("/api/admin/tickets"),
    apiFetch("/api/admin/reports"),
    apiFetch("/api/admin/audit-logs")
  ]);
  state.overview = ov;
  state.tickets = tk.tickets || [];
  state.reports = rp.reports || [];
  state.auditLogs = al.logs || [];

  const openCnt = state.tickets.filter((t) => ["TRIAGED", "ON_HOLD", "FIX_FAILED"].includes(t.status)).length;
  document.getElementById("nav-open-count").textContent = String(openCnt);
  document.getElementById("nav-report-count").textContent = String(state.reports.length);
  document.getElementById("admin-identity").textContent = \`👤 \${ov.admin?.email || "관리자"} (\${ov.admin?.method || ""})\`;
  document.getElementById("storage-badge").textContent = ov.server?.firestoreEnabled ? "🔥 Firestore 영속 저장" : "💾 로컬 JSON 모드";
  if (ov.admin?.method && ov.admin.method !== "LOCAL_DEV") {
    document.getElementById("btn-logout").style.display = "inline-block";
  }
  renderActiveTab();
}

document.querySelectorAll(".nav-btn[data-tab]").forEach((btn) => {
  btn.addEventListener("click", () => switchTab(btn.dataset.tab));
});

document.getElementById("btn-refresh").addEventListener("click", () => refreshAll().then(() => showToast("🔄 최신 데이터 동기화 완료")).catch((e) => showToast("❌ " + e.message)));
document.getElementById("btn-quick-report").addEventListener("click", () => generateReport("WEEKLY", 7));
document.getElementById("btn-poll").addEventListener("click", async () => {
  try {
    showToast("📥 Gmail · Play 리뷰 수집 중...");
    const r = await apiFetch("/api/admin/poll", { method: "POST" });
    await refreshAll();
    showToast(\`✅ 수집 완료 (Gmail \${r.gmail||0}건 · Play \${r.playReviews||0}건)\`);
  } catch (err) { showToast("❌ " + err.message); }
});

document.getElementById("btn-theme").addEventListener("click", () => {
  document.body.classList.toggle("light");
  localStorage.setItem("irisfit_admin_theme", document.body.classList.contains("light") ? "light" : "dark");
});
if (localStorage.getItem("irisfit_admin_theme") === "light") document.body.classList.add("light");

document.getElementById("btn-logout").addEventListener("click", () => {
  localStorage.removeItem("irisfit_admin_token");
  document.getElementById("auth-modal").classList.add("open");
});

document.getElementById("btn-login-submit").addEventListener("click", async () => {
  const email = document.getElementById("login-email").value.trim();
  const token = document.getElementById("login-token").value.trim();
  const errEl = document.getElementById("login-error");
  errEl.style.display = "none";
  if (!token) { errEl.textContent = "접속 토큰을 입력해 주세요."; errEl.style.display = "block"; return; }
  localStorage.setItem("irisfit_admin_email", email);
  localStorage.setItem("irisfit_admin_token", token);
  try {
    await refreshAll();
    document.getElementById("auth-modal").classList.remove("open");
    showToast("✅ 관리자 로그인 완료");
  } catch (err) {
    localStorage.removeItem("irisfit_admin_token");
    errEl.textContent = "인증 실패: 토큰을 다시 확인해 주세요.";
    errEl.style.display = "block";
  }
});

document.getElementById("btn-reply-cancel").addEventListener("click", () => document.getElementById("reply-modal").classList.remove("open"));
document.getElementById("btn-translate-reply").addEventListener("click", async () => {
  const t = state.replyTicket;
  const koText = document.getElementById("reply-ko-input").value.trim();
  const targetLang = document.getElementById("reply-target-lang").value;
  if (!t || !koText) { showToast("한국어 답변을 먼저 입력해 주세요."); return; }
  try {
    showToast("✨ 답변 번역 중...");
    const res = await apiFetch(\`/api/admin/tickets/\${encodeURIComponent(t.id)}/translate\`, {
      method: "POST",
      body: JSON.stringify({ mode: "reply", text: koText, targetLang })
    });
    document.getElementById("reply-final-input").value = res.translated || koText;
    showToast("✅ 번역 완료! 내용을 확인 후 발송하세요.");
  } catch (err) { showToast("❌ " + err.message); }
});

document.getElementById("btn-reply-send").addEventListener("click", async () => {
  const t = state.replyTicket;
  const text = document.getElementById("reply-final-input").value.trim();
  if (!t || !text) { showToast("발송할 답변 내용을 입력해 주세요."); return; }
  try {
    const res = await apiFetch(\`/api/admin/tickets/\${encodeURIComponent(t.id)}/reply\`, {
      method: "POST",
      body: JSON.stringify({ replyText: text })
    });
    document.getElementById("reply-modal").classList.remove("open");
    showToast("✅ " + (res.detail || "답변 발송 완료"));
    await refreshAll();
  } catch (err) { showToast("❌ " + err.message); }
});

refreshAll().catch(() => {});
</script>
</body>
</html>`;
}
