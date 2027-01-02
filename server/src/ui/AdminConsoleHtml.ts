export function renderAdminConsoleHtml(): string {
  return `<!DOCTYPE html>
<html lang="ko">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>IrisFit Global Ops & Finance Control Tower</title>
  <style>
    :root {
      --bg: #071312;
      --bg-2: #0c1d1b;
      --panel: #102421;
      --panel-2: #152e2a;
      --border: rgba(110, 231, 183, 0.16);
      --border-strong: rgba(110, 231, 183, 0.38);
      --text: #eefaf6;
      --muted: #93b8ad;
      --mint: #34d399;
      --mint-bright: #6ee7b7;
      --blue: #38bdf8;
      --amber: #fbbf24;
      --red: #f87171;
      --purple: #a78bfa;
      --pink: #f472b6;
      --shadow: 0 12px 32px rgba(0, 0, 0, 0.36);
    }
    body.light {
      --bg: #eefaf5;
      --bg-2: #e3f5ee;
      --panel: #ffffff;
      --panel-2: #f4fbf8;
      --border: rgba(15, 118, 86, 0.16);
      --border-strong: rgba(15, 118, 86, 0.42);
      --text: #0b261f;
      --muted: #4b7066;
      --mint: #059669;
      --mint-bright: #047857;
      --blue: #0284c7;
      --amber: #d97706;
      --red: #dc2626;
      --purple: #7c3aed;
      --pink: #db2777;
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
      width: 264px;
      flex-shrink: 0;
      background: var(--bg-2);
      border-right: 1px solid var(--border);
      padding: 20px 14px;
      display: flex;
      flex-direction: column;
      gap: 16px;
      position: sticky;
      top: 0;
      height: 100vh;
      overflow-y: auto;
    }
    .brand { display: flex; align-items: center; gap: 10px; padding: 4px 10px; cursor: pointer; }
    .eye-logo {
      width: 32px; height: 20px; border-radius: 999px; background: var(--mint);
      position: relative; flex-shrink: 0;
    }
    .eye-logo::after {
      content: ""; width: 11px; height: 11px; border-radius: 50%; background: #061814;
      position: absolute; top: 4.5px; left: 10.5px;
    }
    .brand-title { font-weight: 800; font-size: 16px; letter-spacing: -0.2px; }
    .brand-sub { font-size: 11px; color: var(--muted); }
    .nav-group-label {
      font-size: 10.5px; font-weight: 700; text-transform: uppercase;
      letter-spacing: 0.6px; color: var(--muted); padding: 0 12px; margin-bottom: 4px;
    }
    .nav-list { display: flex; flex-direction: column; gap: 4px; }
    .nav-btn {
      display: flex; align-items: center; justify-content: space-between;
      width: 100%; text-align: left; padding: 9px 12px; border-radius: 12px;
      border: 1px solid transparent; background: transparent; color: var(--text);
      font-size: 13px; font-weight: 600; cursor: pointer; transition: all 0.15s ease;
    }
    .nav-btn:hover { background: var(--panel-2); border-color: var(--border); }
    .nav-btn.active {
      background: rgba(52, 211, 153, 0.16);
      border-color: var(--border-strong);
      color: var(--mint-bright);
    }
    .nav-btn.locked { opacity: 0.52; cursor: default; }
    .nav-pill {
      font-size: 10px; padding: 2px 7px; border-radius: 999px;
      background: var(--panel-2); border: 1px solid var(--border); color: var(--muted);
    }
    .sidebar-footer {
      margin-top: auto; padding-top: 12px; border-top: 1px solid var(--border);
      display: flex; flex-direction: column; gap: 8px; font-size: 12px; color: var(--muted);
    }
    main {
      flex: 1; min-width: 0; padding: 22px 26px 56px; max-width: 1400px;
    }
    .topbar {
      display: flex; flex-wrap: wrap; justify-content: space-between;
      align-items: center; gap: 12px; margin-bottom: 18px;
    }
    .topbar h1 { margin: 0; font-size: 22px; font-weight: 800; letter-spacing: -0.3px; }
    .topbar-sub { font-size: 12.5px; color: var(--muted); margin-top: 2px; }
    .breadcrumb-row {
      display: none; align-items: center; gap: 8px; margin-bottom: 8px; font-size: 12px; color: var(--muted);
    }
    .breadcrumb-row.show { display: flex; }
    .subtab-bar {
      display: flex; flex-wrap: wrap; align-items: center; justify-content: space-between;
      gap: 10px; margin-bottom: 16px; padding-bottom: 12px; border-bottom: 1px solid var(--border);
    }
    .subtab-pills { display: flex; flex-wrap: wrap; gap: 6px; }
    .subtab-btn {
      background: var(--panel); color: var(--muted); border: 1px solid var(--border);
      border-radius: 999px; padding: 7px 14px; font-size: 12.5px; font-weight: 700;
      cursor: pointer; transition: all 0.15s ease;
    }
    .subtab-btn:hover { color: var(--text); border-color: var(--mint); }
    .subtab-btn.active {
      background: rgba(52, 211, 153, 0.18); color: var(--mint-bright);
      border-color: var(--border-strong);
    }
    .actions { display: flex; flex-wrap: wrap; gap: 8px; align-items: center; }
    button.btn {
      background: var(--panel); color: var(--text); border: 1px solid var(--border);
      border-radius: 10px; padding: 8px 13px; font-size: 12.5px; font-weight: 600;
      cursor: pointer; transition: all 0.15s ease;
    }
    button.btn:hover { border-color: var(--mint); }
    button.btn.primary {
      background: var(--mint); border-color: var(--mint); color: #05221a; font-weight: 800;
    }
    body.light button.btn.primary { color: #ffffff; }
    button.btn.danger { color: var(--red); border-color: rgba(248, 113, 113, 0.4); }
    button.btn.amber { color: var(--amber); border-color: rgba(251, 191, 36, 0.45); }
    button.btn.sm { padding: 5px 10px; font-size: 11.5px; border-radius: 8px; }
    .kpi-grid {
      display: grid; grid-template-columns: repeat(auto-fit, minmax(185px, 1fr));
      gap: 12px; margin-bottom: 16px;
    }
    .kpi {
      background: var(--panel); border: 1px solid var(--border); border-radius: 16px;
      padding: 15px 16px; box-shadow: var(--shadow); transition: all 0.16s ease;
    }
    .kpi.clickable { cursor: pointer; }
    .kpi.clickable:hover { border-color: var(--mint); transform: translateY(-2px); }
    .kpi .k-label { font-size: 12px; color: var(--muted); font-weight: 600; display:flex; justify-content:space-between; align-items:center; }
    .kpi .k-val { font-size: 26px; font-weight: 800; margin-top: 5px; letter-spacing: -0.5px; }
    .kpi .k-sub { font-size: 11.5px; color: var(--muted); margin-top: 4px; }
    .grid-2 { display: grid; grid-template-columns: repeat(auto-fit, minmax(360px, 1fr)); gap: 16px; margin-bottom: 16px; }
    .grid-3 { display: grid; grid-template-columns: repeat(auto-fit, minmax(270px, 1fr)); gap: 14px; margin-bottom: 16px; }
    .panel {
      background: var(--panel); border: 1px solid var(--border); border-radius: 18px;
      padding: 18px; box-shadow: var(--shadow); margin-bottom: 16px;
    }
    .grid-2 .panel, .grid-3 .panel { margin-bottom: 0; }
    .dash-card {
      background: var(--panel); border: 1px solid var(--border); border-radius: 18px;
      padding: 18px; box-shadow: var(--shadow); transition: all 0.16s ease;
      display: flex; flex-direction: column; gap: 12px; cursor: pointer;
    }
    .dash-card:hover { border-color: var(--mint); transform: translateY(-2px); }
    .dash-card-head {
      display: flex; justify-content: space-between; align-items: center; gap: 8px;
    }
    .dash-card-title { font-size: 15px; font-weight: 800; margin: 0; }
    .dash-card-sub { font-size: 11.5px; color: var(--muted); }
    .drill-link {
      font-size: 11.5px; font-weight: 700; color: var(--mint-bright);
      background: rgba(52, 211, 153, 0.12); border: 1px solid var(--border-strong);
      padding: 4px 10px; border-radius: 999px; white-space: nowrap;
    }
    .panel h2 { margin: 0 0 12px; font-size: 15px; font-weight: 800; display: flex; align-items: center; gap: 8px; }
    .bar-row { display: flex; align-items: center; gap: 10px; margin-bottom: 8px; font-size: 12.5px; }
    .bar-label { width: 104px; color: var(--muted); white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
    .bar-track { flex: 1; height: 9px; border-radius: 999px; background: var(--panel-2); overflow: hidden; }
    .bar-fill { height: 100%; border-radius: 999px; background: linear-gradient(90deg, var(--mint), var(--blue)); }
    .bar-fill.amber { background: linear-gradient(90deg, var(--amber), var(--red)); }
    .bar-fill.purple { background: linear-gradient(90deg, var(--purple), var(--blue)); }
    .bar-val { width: 44px; text-align: right; font-weight: 700; font-size: 12px; }
    .funnel-step {
      display: flex; align-items: center; gap: 10px; margin-bottom: 8px;
    }
    .funnel-label { width: 118px; font-size: 12px; color: var(--muted); font-weight: 600; }
    .funnel-bar-wrap { flex: 1; background: var(--panel-2); border-radius: 8px; height: 24px; overflow: hidden; position: relative; }
    .funnel-bar { height: 100%; border-radius: 8px; display: flex; align-items: center; padding-left: 10px; font-size: 11.5px; font-weight: 800; color: #05221a; min-width: 32px; }
    .filter-bar { display: flex; flex-wrap: wrap; gap: 8px; margin-bottom: 14px; align-items: center; }
    input.ctrl, select.ctrl, textarea.ctrl {
      background: var(--panel-2); color: var(--text); border: 1px solid var(--border);
      border-radius: 10px; padding: 8px 11px; font-size: 13px; font-family: inherit;
    }
    input.ctrl:focus, select.ctrl:focus, textarea.ctrl:focus { outline: none; border-color: var(--mint); }
    .ticket-card {
      background: var(--panel-2); border: 1px solid var(--border); border-radius: 14px;
      padding: 15px; margin-bottom: 12px;
    }
    .ticket-top { display: flex; flex-wrap: wrap; justify-content: space-between; align-items: center; gap: 8px; margin-bottom: 8px; }
    .badge {
      display: inline-block; padding: 3px 9px; border-radius: 999px; font-size: 11px; font-weight: 700;
    }
    .b-mint { background: rgba(52, 211, 153, 0.18); color: var(--mint-bright); }
    .b-blue { background: rgba(56, 189, 248, 0.18); color: var(--blue); }
    .b-amber { background: rgba(251, 191, 36, 0.18); color: var(--amber); }
    .b-red { background: rgba(248, 113, 113, 0.18); color: var(--red); }
    .b-purple { background: rgba(167, 139, 250, 0.2); color: var(--purple); }
    .b-muted { background: var(--panel); color: var(--muted); border: 1px solid var(--border); }
    .quote-box {
      background: var(--panel); border-left: 3px solid var(--mint); border-radius: 8px;
      padding: 10px 12px; font-size: 13px; white-space: pre-wrap; margin: 8px 0;
    }
    .quote-box.orig { border-left-color: var(--blue); }
    .quote-label { font-size: 11px; font-weight: 700; color: var(--muted); margin-bottom: 4px; }
    .meta-line { font-size: 12px; color: var(--muted); margin: 4px 0; }
    .btn-row { display: flex; flex-wrap: wrap; gap: 6px; margin-top: 10px; }
    .report-layout { display: grid; grid-template-columns: 280px 1fr; gap: 16px; }
    .report-item {
      padding: 12px; border-radius: 12px; border: 1px solid var(--border);
      background: var(--panel-2); cursor: pointer; margin-bottom: 8px;
    }
    .report-item.active { border-color: var(--mint); background: rgba(52, 211, 153, 0.12); }
    table.tbl { width: 100%; border-collapse: collapse; font-size: 12.5px; }
    table.tbl th, table.tbl td {
      padding: 9px 10px; text-align: left; border-bottom: 1px solid var(--border); vertical-align: top;
    }
    table.tbl th { color: var(--muted); font-size: 11.5px; font-weight: 700; }
    table.tbl tbody tr.clickable-row { cursor: pointer; transition: background 0.12s ease; }
    table.tbl tbody tr.clickable-row:hover { background: rgba(52, 211, 153, 0.08); }
    .mini-stat-grid {
      display: grid; grid-template-columns: repeat(auto-fit, minmax(110px, 1fr)); gap: 8px;
    }
    .mini-stat {
      background: var(--panel-2); border: 1px solid var(--border); border-radius: 12px; padding: 10px;
    }
    .mini-stat .ms-lbl { font-size: 11px; color: var(--muted); }
    .mini-stat .ms-val { font-size: 17px; font-weight: 800; margin-top: 2px; }
    .modal-backdrop {
      position: fixed; inset: 0; background: rgba(3, 12, 10, 0.78);
      display: none; align-items: center; justify-content: center; z-index: 100; padding: 16px;
    }
    .modal-backdrop.open { display: flex; }
    .modal-box {
      width: 100%; max-width: 600px; max-height: 88vh; overflow-y: auto;
      background: var(--panel); border: 1px solid var(--border-strong);
      border-radius: 20px; padding: 22px; box-shadow: var(--shadow);
    }
    .toast {
      position: fixed; bottom: 22px; right: 22px; background: var(--panel);
      border: 1px solid var(--mint); color: var(--text); padding: 12px 16px;
      border-radius: 12px; font-size: 13px; font-weight: 600; box-shadow: var(--shadow);
      display: none; z-index: 200;
    }
    .empty { padding: 30px; text-align: center; color: var(--muted); font-size: 13px; }
    @media (max-width: 920px) {
      .app-shell { flex-direction: column; }
      aside { width: 100%; height: auto; position: static; border-right: none; border-bottom: 1px solid var(--border); }
      .nav-list { flex-direction: row; flex-wrap: wrap; }
      .nav-btn { width: auto; }
      .report-layout { grid-template-columns: 1fr; }
      .grid-2 { grid-template-columns: 1fr; }
      main { padding: 16px; }
    }
  </style>
</head>
<body>
<div class="app-shell">
  <aside>
    <div class="brand" onclick="switchTab('overview')">
      <div class="eye-logo"></div>
      <div>
        <div class="brand-title">IrisFit Ops</div>
        <div class="brand-sub">Global Control Tower · Phase 3</div>
      </div>
    </div>

    <div>
      <div class="nav-group-label">Executive Hub</div>
      <div class="nav-list">
        <button class="nav-btn active" data-tab="overview"><span>📊 종합 대시보드</span></button>
      </div>
    </div>

    <div>
      <div class="nav-group-label">Detail Screens (드릴다운)</div>
      <div class="nav-list">
        <button class="nav-btn" data-tab="control"><span>🎛️ 앱 원격 통제 · 공지</span><span class="nav-pill" id="nav-control-pill">정상</span></button>
        <button class="nav-btn" data-tab="users"><span>👥 사용자 · 사용 패턴</span><span class="nav-pill" id="nav-user-count">0</span></button>
        <button class="nav-btn" data-tab="churn"><span>🔄 전환율 · 이탈 분석</span><span class="nav-pill" id="nav-churn-count">0</span></button>
        <button class="nav-btn" data-tab="finance"><span>💰 재무 · 수익 · ROAS</span></button>
        <button class="nav-btn" data-tab="voc"><span>📥 통합 VOC · 버그함</span><span class="nav-pill" id="nav-open-count">0</span></button>
        <button class="nav-btn" data-tab="reports"><span>📑 종합 리포트 · 개선안</span><span class="nav-pill" id="nav-report-count">0</span></button>
        <button class="nav-btn" data-tab="aiops"><span>🛡️ AI Ops · 감사 로그</span></button>
      </div>
    </div>

    <div class="sidebar-footer">
      <div id="admin-identity">인증 확인 중...</div>
      <div id="storage-badge">저장소: 확인 중</div>
      <div style="display:flex; gap:6px;">
        <button class="btn sm" id="btn-theme" style="flex:1;">☀️ 테마</button>
        <button class="btn sm" id="btn-currency" style="flex:1;">₩ KRW</button>
        <button class="btn sm danger" id="btn-logout" style="display:none;">로그아웃</button>
      </div>
    </div>
  </aside>

  <main>
    <div class="breadcrumb-row" id="breadcrumb-row">
      <button class="btn sm" onclick="switchTab('overview')">← 종합 대시보드</button>
      <span>/</span>
      <span id="breadcrumb-current" style="color:var(--text); font-weight:700;"></span>
    </div>
    <div class="topbar">
      <div>
        <h1 id="page-title">종합 대시보드</h1>
        <div class="topbar-sub" id="page-sub">글로벌 사용자 · 앱 사용 패턴 · 전환/이탈 · 재무 · VOC를 한눈에 보고 클릭해 상세 분석으로 이동합니다</div>
      </div>
      <div class="actions">
        <button class="btn" id="btn-poll">📥 채널 즉시 수집</button>
        <button class="btn primary" id="btn-quick-report">✨ 주간 리포트 생성</button>
        <button class="btn" id="btn-refresh">🔄 새로고침</button>
      </div>
    </div>

    <section id="tab-overview"></section>
    <section id="tab-control" style="display:none;"></section>
    <section id="tab-users" style="display:none;"></section>
    <section id="tab-churn" style="display:none;"></section>
    <section id="tab-finance" style="display:none;"></section>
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

<!-- User 360 Detail Modal (2nd-level drill-down) -->
<div class="modal-backdrop" id="user-modal">
  <div class="modal-box">
    <div style="display:flex; justify-content:space-between; align-items:center; margin-bottom:12px;">
      <h2 style="margin:0; font-size:17px;">👤 사용자 360° 상세 프로파일</h2>
      <button class="btn sm" onclick="closeUserModal()">닫기</button>
    </div>
    <div id="user-modal-body"></div>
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
const REASON_LABELS = {
  PRICE: "가격 부담",
  LOW_USAGE: "사용 빈도 저조",
  MISSING_FEATURE: "원하는 기능 부족",
  BUG_OR_UX: "오류 · UX 불편",
  OTHER: "기타 의견"
};
const EVENT_LABELS = {
  CANCEL_SUBSCRIPTION: "구독 해지 시도",
  DELETE_DATA: "데이터 초기화",
  OTHER: "기타"
};
const EXPENSE_CAT_LABELS = {
  CLOUD: "클라우드 · Firebase",
  AI_API: "Gemini AI API",
  ADS_GOOGLE: "Google 앱 광고",
  ADS_SNS: "SNS · YouTube 광고",
  ETC: "기타 운영비"
};
const FONT_LABELS = { NORMAL: "보통", LARGE: "크게", EXTRA_LARGE: "매우 크게" };
const TONE_LABELS = { WHITE: "화이트", BEIGE: "베이지", DARK: "다크" };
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
const PLAN_STATUS_LABELS = {
  PAID_ACTIVE: "유료 구독",
  ACTIVE: "유료 구독",
  TRIAL_ACTIVE: "30일 무료체험",
  TRIAL: "30일 무료체험",
  GRACE_PERIOD: "유예 기간",
  BILLING_RETRY: "결제 재시도",
  CANCELED: "해지 예약",
  EXPIRED: "만료됨",
  REFUNDED: "환불됨",
  NONE: "무료/미가입"
};

let state = {
  tab: "overview",
  subTabs: { users: "summary", churn: "summary", finance: "summary", control: "switches", voc: "tickets" },
  selectedYear: "ALL",
  currency: localStorage.getItem("irisfit_admin_currency") || "KRW",
  usdKrw: 1400,
  overview: null,
  usersData: null,
  churnData: null,
  financeData: null,
  controlData: null,
  telegramLogs: [],
  tgFilterTicket: "",
  pollRange: {
    fromDate: new Date(Date.now() - 2 * 24 * 60 * 60 * 1000).toISOString().slice(0, 10),
    toDate: new Date().toISOString().slice(0, 10),
    includeRead: true,
    maxResults: 20
  },
  annDraft6: { titles: {}, bodies: {}, ctaLabels: {} },
  maintDraft6: null,
  tickets: [],
  reports: [],
  selectedReportId: null,
  auditLogs: [],
  userFilters: { search: "", lang: "ALL", status: "ALL", country: "ALL", includeBots: false },
  filters: { q: "", status: "ALL", source: "ALL", lang: "ALL", category: "ALL" },
  roasSim: { adBudgetKrw: 500000, cpiKrw: 1500, trialToPaidPct: 8, yearlySharePct: 35 },
  replyTicket: null
};

function esc(s) {
  return String(s ?? "").replace(/&/g,"&amp;").replace(/</g,"&lt;").replace(/>/g,"&gt;").replace(/"/g,"&quot;");
}

function fmtMoney(krwVal, usdVal) {
  const rate = state.usdKrw || 1400;
  if (state.currency === "USD") {
    const u = usdVal !== undefined && usdVal !== null ? Number(usdVal) : (Number(krwVal || 0) / rate);
    return "$" + u.toLocaleString(undefined, { minimumFractionDigits: 2, maximumFractionDigits: 2 });
  }
  const k = Math.round(krwVal !== undefined && krwVal !== null ? Number(krwVal) : (Number(usdVal || 0) * rate));
  return "₩" + k.toLocaleString();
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
  if (["COMPLETED", "DEPLOYED", "RELEASE_APPROVED", "PAID_ACTIVE", "ACTIVE"].includes(st)) return "b-mint";
  if (["FIX_APPROVED", "PR_CREATED", "TESTED_INTERNAL", "TRIAL_ACTIVE"].includes(st)) return "b-purple";
  if (["ON_HOLD", "TRIAGED", "GRACE_PERIOD"].includes(st)) return "b-amber";
  if (["FIX_FAILED", "REJECTED", "EXPIRED"].includes(st)) return "b-red";
  return "b-blue";
}

function renderBars(mapObj, labelFn, fillClass = "") {
  const entries = Object.entries(mapObj || {}).filter(([, v]) => Number(v) > 0).sort((a, b) => b[1] - a[1]);
  if (!entries.length) return '<div class="empty" style="padding:14px;">아직 수집된 데이터가 없습니다.</div>';
  const maxVal = Math.max(1, ...entries.map((e) => Number(e[1])));
  return entries.slice(0, 8).map(([k, v]) => {
    const pct = Math.max(6, Math.round((Number(v) / maxVal) * 100));
    return \`<div class="bar-row">
      <div class="bar-label" title="\${esc(labelFn ? labelFn(k) : k)}">\${esc(labelFn ? labelFn(k) : k)}</div>
      <div class="bar-track"><div class="bar-fill \${fillClass}" style="width:\${pct}%"></div></div>
      <div class="bar-val">\${Number(v).toLocaleString()}</div>
    </div>\`;
  }).join("");
}

function renderDonutSvg(mapObj, labelFn, colors = ["#34d399", "#38bdf8", "#a78bfa", "#fbbf24", "#f472b6", "#94a3b8"]) {
  const entries = Object.entries(mapObj || {}).filter(([, v]) => Number(v) > 0).sort((a, b) => b[1] - a[1]).slice(0, 6);
  const total = entries.reduce((s, [, v]) => s + Number(v), 0);
  if (total === 0) {
    return '<div style="display:flex;align-items:center;gap:14px;"><svg width="92" height="92" viewBox="0 0 36 36"><circle cx="18" cy="18" r="14" fill="none" stroke="rgba(148,163,184,0.2)" stroke-width="5"/></svg><div style="font-size:12px;color:var(--muted);">데이터 유입 시 자동 시각화됩니다</div></div>';
  }
  const circ = 2 * Math.PI * 14;
  let offset = 0;
  const arcs = entries.map(([k, v], i) => {
    const frac = Number(v) / total;
    const len = frac * circ;
    const seg = \`<circle cx="18" cy="18" r="14" fill="none" stroke="\${colors[i % colors.length]}" stroke-width="5" stroke-dasharray="\${len.toFixed(2)} \${circ.toFixed(2)}" stroke-dashoffset="\${(-offset).toFixed(2)}" transform="rotate(-90 18 18)" />\`;
    offset += len;
    return seg;
  }).join("");
  const legend = entries.map(([k, v], i) => {
    const pct = Math.round((Number(v) / total) * 100);
    return \`<div style="display:flex;align-items:center;gap:6px;font-size:11.5px;margin-bottom:3px;">
      <span style="width:9px;height:9px;border-radius:3px;background:\${colors[i % colors.length]};display:inline-block;"></span>
      <span style="color:var(--muted);flex:1;">\${esc(labelFn ? labelFn(k) : k)}</span>
      <strong>\${v} (\${pct}%)</strong>
    </div>\`;
  }).join("");
  return \`<div style="display:flex;align-items:center;gap:16px;">
    <svg width="96" height="96" viewBox="0 0 36 36" style="flex-shrink:0;">
      <circle cx="18" cy="18" r="14" fill="none" stroke="rgba(148,163,184,0.16)" stroke-width="5"/>
      \${arcs}
      <text x="18" y="19.5" text-anchor="middle" fill="currentColor" font-size="6.5" font-weight="800">\${total}</text>
    </svg>
    <div style="flex:1;min-width:0;">\${legend}</div>
  </div>\`;
}

function formatDelta(val, suffix = "") {
  if (val > 0) return \`<span style="color:var(--mint-bright); font-weight:700;">+\${val}\${suffix}</span>\`;
  if (val < 0) return \`<span style="color:var(--red); font-weight:700;">\${val}\${suffix}</span>\`;
  return \`<span style="color:var(--muted);">변동 없음</span>\`;
}

function renderMonthlyYoYChart(yoy) {
  if (!yoy) return "";
  if (!yoy.hasPreviousYear) {
    const dev = yoy.currentMonthlyDev || [];
    const cs = yoy.currentMonthlyCs || [];
    const maxVal = Math.max(1, ...dev, ...cs);
    return \`
      <div style="display:flex; gap:14px; font-size:11.5px; color:var(--muted); margin-bottom:8px;">
        <span><span style="display:inline-block;width:9px;height:9px;border-radius:3px;background:var(--mint);margin-right:4px;"></span>\${yoy.currentYear}년 개발/버그</span>
        <span><span style="display:inline-block;width:9px;height:9px;border-radius:3px;background:var(--blue);margin-right:4px;"></span>\${yoy.currentYear}년 CS/문의</span>
      </div>
      <div style="display:grid; grid-template-columns:repeat(12, 1fr); gap:5px; align-items:end; height:112px; padding-top:4px;">
        \${Array.from({ length: 12 }, (_, idx) => {
          const dH = Math.max(dev[idx] > 0 ? 8 : 2, Math.round((dev[idx] / maxVal) * 80));
          const cH = Math.max(cs[idx] > 0 ? 8 : 2, Math.round((cs[idx] / maxVal) * 80));
          return \`<div style="display:flex; flex-direction:column; align-items:center; gap:3px; height:100%; justify-content:flex-end;" title="\${idx + 1}월 · 개발 \${dev[idx]}건 / CS \${cs[idx]}건">
            <div style="display:flex; align-items:flex-end; gap:2px; height:84px;">
              <div style="width:8px; height:\${dH}px; border-radius:3px 3px 0 0; background:var(--mint);"></div>
              <div style="width:8px; height:\${cH}px; border-radius:3px 3px 0 0; background:var(--blue);"></div>
            </div>
            <div style="font-size:10px; color:var(--muted);">\${idx + 1}월</div>
          </div>\`;
        }).join("")}
      </div>
    \`;
  }
  const cur = yoy.currentMonthly || [];
  const prev = yoy.previousMonthly || [];
  const maxVal = Math.max(1, ...cur, ...prev);
  return \`
    <div style="display:flex; gap:14px; font-size:11.5px; color:var(--muted); margin-bottom:8px;">
      <span><span style="display:inline-block;width:9px;height:9px;border-radius:3px;background:var(--mint);margin-right:4px;"></span>\${yoy.currentYear}년</span>
      <span><span style="display:inline-block;width:9px;height:9px;border-radius:3px;background:rgba(148,163,184,0.45);margin-right:4px;"></span>\${yoy.previousYear}년 (전년)</span>
    </div>
    <div style="display:grid; grid-template-columns:repeat(12, 1fr); gap:5px; align-items:end; height:112px; padding-top:4px;">
      \${Array.from({ length: 12 }, (_, idx) => {
        const cH = Math.max(cur[idx] > 0 ? 8 : 2, Math.round((cur[idx] / maxVal) * 80));
        const pH = Math.max(prev[idx] > 0 ? 8 : 2, Math.round((prev[idx] / maxVal) * 80));
        return \`<div style="display:flex; flex-direction:column; align-items:center; gap:3px; height:100%; justify-content:flex-end;" title="\${idx + 1}월 · \${yoy.currentYear}년: \${cur[idx]}건 / \${yoy.previousYear}년: \${prev[idx]}건">
          <div style="display:flex; align-items:flex-end; gap:2px; height:84px;">
            <div style="width:8px; height:\${pH}px; border-radius:3px 3px 0 0; background:rgba(148,163,184,0.45);"></div>
            <div style="width:8px; height:\${cH}px; border-radius:3px 3px 0 0; background:var(--mint);"></div>
          </div>
          <div style="font-size:10px; color:var(--muted);">\${idx + 1}월</div>
        </div>\`;
      }).join("")}
    </div>
  \`;
}

function renderFinanceMonthlyChart(series) {
  if (!series || !series.length) return '<div class="empty" style="padding:14px;">데이터 없음</div>';
  const maxVal = Math.max(1, ...series.map((s) => Math.max(s.netRevenueKrw || 0, s.expenseKrw || 0)));
  return \`
    <div style="display:flex; gap:14px; font-size:11.5px; color:var(--muted); margin-bottom:8px;">
      <span><span style="display:inline-block;width:9px;height:9px;border-radius:3px;background:var(--mint);margin-right:4px;"></span>추정 순수익 (Play 15% 차감)</span>
      <span><span style="display:inline-block;width:9px;height:9px;border-radius:3px;background:var(--amber);margin-right:4px;"></span>월별 지출</span>
    </div>
    <div style="display:grid; grid-template-columns:repeat(12, 1fr); gap:5px; align-items:end; height:112px; padding-top:4px;">
      \${series.map((s, idx) => {
        const rH = Math.max(s.netRevenueKrw > 0 ? 8 : 2, Math.round((s.netRevenueKrw / maxVal) * 80));
        const eH = Math.max(s.expenseKrw > 0 ? 8 : 2, Math.round((s.expenseKrw / maxVal) * 80));
        return \`<div style="display:flex; flex-direction:column; align-items:center; gap:3px; height:100%; justify-content:flex-end;" title="\${s.month} · 순수익 \${fmtMoney(s.netRevenueKrw)} / 지출 \${fmtMoney(s.expenseKrw)}">
          <div style="display:flex; align-items:flex-end; gap:2px; height:84px;">
            <div style="width:8px; height:\${rH}px; border-radius:3px 3px 0 0; background:var(--mint);"></div>
            <div style="width:8px; height:\${eH}px; border-radius:3px 3px 0 0; background:var(--amber);"></div>
          </div>
          <div style="font-size:10px; color:var(--muted);">\${idx + 1}월</div>
        </div>\`;
      }).join("")}
    </div>
  \`;
}

function renderFunnelBars(funnel) {
  if (!funnel) return "";
  const base = Math.max(1, funnel.totalUsers || 1);
  const steps = [
    { label: "전체 사용자", val: funnel.totalUsers || 0, color: "#38bdf8" },
    { label: "체험 · 구독 풀", val: (funnel.trialUsers || 0) + (funnel.paidUsers || 0) + (funnel.expiredUsers || 0), color: "#a78bfa" },
    { label: "유료 구독자", val: funnel.paidUsers || 0, color: "#34d399" },
    { label: "이탈 피드백", val: funnel.churnEvents || 0, color: "#f87171" }
  ];
  return steps.map((st) => {
    const pct = Math.max(st.val > 0 ? 12 : 4, Math.round((st.val / base) * 100));
    return \`<div class="funnel-step">
      <div class="funnel-label">\${st.label}</div>
      <div class="funnel-bar-wrap">
        <div class="funnel-bar" style="width:\${pct}%; background:\${st.color};">\${st.val}</div>
      </div>
    </div>\`;
  }).join("");
}

/* ===========================
   1. EXECUTIVE DASHBOARD HUB
   =========================== */
function renderOverview() {
  const ov = state.overview;
  if (!ov) return;
  const c = ov.counts;
  const u = ov.userAnalytics || {};
  const conv = ov.conversionSnapshot || {};
  const fin = ov.financeSnapshot || {};
  const rep = ov.reportSnapshot || {};
  const resolvedPct = c.total > 0 ? Math.round(((c.completed + c.deployed) / c.total) * 100) : 100;
  const years = ov.availableYears || [];
  const yoy = ov.yoy || {};
  const yearLabel = state.selectedYear === "ALL" ? "전체 누적" : (state.selectedYear + "년");
  const vocChartTitle = yoy.hasPreviousYear
    ? \`📊 월별 VOC 추이 비교 (\${yoy.currentYear} vs \${yoy.previousYear})\`
    : \`📊 \${yoy.currentYear || new Date().getFullYear()}년 월별 VOC · 버그 추이\`;

  document.getElementById("tab-overview").innerHTML = \`
    <div style="display:flex; flex-wrap:wrap; justify-content:space-between; align-items:center; gap:10px; margin-bottom:14px;">
      <div style="font-size:12.5px; color:var(--muted);">
        💡 각 KPI와 그래프 카드를 클릭하면 <strong>상세 분석 화면</strong>으로 즉시 이동합니다.
      </div>
      <div style="display:flex; flex-wrap:wrap; gap:6px; align-items:center;">
        <button class="btn sm \${state.selectedYear==='ALL'?'primary':''}" onclick="selectOverviewYear('ALL')">전체 누적</button>
        \${years.map(yr => \`<button class="btn sm \${state.selectedYear===String(yr)?'primary':''}" onclick="selectOverviewYear('\${yr}')">\${yr}년</button>\`).join("")}
      </div>
    </div>

    <div class="kpi-grid">
      <div class="kpi clickable" onclick="switchTab('users')">
        <div class="k-label"><span>👥 글로벌 사용자</span><span>→</span></div>
        <div class="k-val" style="color:var(--mint-bright)">\${u.totalUsers || 0}명</div>
        <div class="k-sub">🟢 접속 중 \${u.onlineNow || 0} · 7일 \${u.active7d || 0} · 유료 \${u.paidUsers || 0}</div>
      </div>
      <div class="kpi clickable" onclick="switchTab('churn')">
        <div class="k-label"><span>🔄 체험→유료 전환율</span><span>→</span></div>
        <div class="k-val" style="color:var(--purple)">\${conv.funnel?.conversionRatePct ?? 0}%</div>
        <div class="k-sub">연간 비중 \${conv.funnel?.yearlySharePct ?? 0}% · 이탈 피드백 \${conv.funnel?.churnEvents ?? 0}건</div>
      </div>
      <div class="kpi clickable" onclick="switchTab('finance')">
        <div class="k-label"><span>💰 순정산 MRR (15% 차감)</span><span>→</span></div>
        <div class="k-val" style="color:var(--mint)">\${fmtMoney(fin.netMrrKrw || 0, fin.netMrrUsd || 0)}</div>
        <div class="k-sub">당월 순이익 \${fmtMoney(fin.currentMonthNetProfitKrw || 0)} · 지출 \${fmtMoney(fin.totalExpenseKrw || 0)}</div>
      </div>
      <div class="kpi clickable" onclick="switchTab('voc')">
        <div class="k-label"><span>📥 VOC · 버그 (\${esc(yearLabel)})</span><span>→</span></div>
        <div class="k-val" style="color:var(--amber)">\${c.triaged + c.onHold}건 대기</div>
        <div class="k-sub">총 \${c.total}건 · 해결률 \${resolvedPct}%</div>
      </div>
      <div class="kpi clickable" onclick="switchTab('reports')">
        <div class="k-label"><span>📑 AI 종합 리포트</span><span>→</span></div>
        <div class="k-val" style="color:var(--blue)">\${rep.reportCount || 0}건</div>
        <div class="k-sub">미등록 개선안 \${rep.openActions || 0}건</div>
      </div>
    </div>

    <div class="grid-2">
      <!-- Card 1: Global Users Summary -->
      <div class="dash-card" onclick="openSection('users','summary')">
        <div class="dash-card-head">
          <div>
            <div class="dash-card-title">👥 글로벌 사용자 · 앱 사용 패턴 요약</div>
            <div class="dash-card-sub">6개국어 · 핵심 케어 지표 · 실시간 접속</div>
          </div>
          <div style="display:flex; gap:6px;">
            <span class="drill-link">📊 요약</span>
            <span class="drill-link" onclick="event.stopPropagation(); openSection('users','list');">📋 리스트 →</span>
          </div>
        </div>
        \${renderDonutSvg(u.byLang, (k) => LANG_NAMES[k] || k.toUpperCase())}
        <div class="mini-stat-grid">
          <div class="mini-stat"><div class="ms-lbl">🟢 접속 중</div><div class="ms-val" style="color:var(--mint-bright)">\${u.onlineNow || 0}명</div></div>
          <div class="mini-stat"><div class="ms-lbl">평균 배터리</div><div class="ms-val">\${u.avgEyeBattery || 0}%</div></div>
          <div class="mini-stat"><div class="ms-lbl">외출모드</div><div class="ms-val" style="color:var(--blue)">\${u.outingAdoptionPct || 0}%</div></div>
        </div>
      </div>

      <!-- Card 2: Conversion Funnel & Churn Summary -->
      <div class="dash-card" onclick="openSection('churn','summary')">
        <div class="dash-card-head">
          <div>
            <div class="dash-card-title">🔄 무료→유료 전환 & 이탈 요약</div>
            <div class="dash-card-sub">전환 퍼널 · 1-Tap 이탈 사유 · AI 인사이트</div>
          </div>
          <div style="display:flex; gap:6px;">
            <span class="drill-link">📊 요약</span>
            <span class="drill-link" onclick="event.stopPropagation(); openSection('churn','list');">📋 리스트 →</span>
          </div>
        </div>
        \${renderFunnelBars(conv.funnel)}
        \${conv.latestInsightHeadline ? \`<div style="font-size:12px; background:rgba(167,139,250,0.12); border:1px solid rgba(167,139,250,0.3); border-radius:10px; padding:8px 10px;">✨ <strong>AI 인사이트:</strong> \${esc(conv.latestInsightHeadline)}</div>\` : ""}
      </div>
    </div>

    <div class="grid-2">
      <!-- Card 3: Finance Summary -->
      <div class="dash-card" onclick="openSection('finance','summary')">
        <div class="dash-card-head">
          <div>
            <div class="dash-card-title">💰 재무 · 순정산 · 월별 매출/비용 요약</div>
            <div class="dash-card-sub">Play 15% 수수료 차감 순수익 · ROAS</div>
          </div>
          <div style="display:flex; gap:6px;">
            <span class="drill-link">📊 요약</span>
            <span class="drill-link" onclick="event.stopPropagation(); openSection('finance','list');">📋 원장 →</span>
          </div>
        </div>
        \${renderFinanceMonthlyChart(fin.monthlySeries)}
        <div class="mini-stat-grid">
          <div class="mini-stat"><div class="ms-lbl">연간 ARR</div><div class="ms-val" style="color:var(--mint-bright)">\${fmtMoney(fin.netArrKrw || 0, fin.netArrUsd || 0)}</div></div>
          <div class="mini-stat"><div class="ms-lbl">누적 지출</div><div class="ms-val" style="color:var(--amber)">\${fmtMoney(fin.totalExpenseKrw || 0)}</div></div>
          <div class="mini-stat"><div class="ms-lbl">추정 ROAS</div><div class="ms-val" style="color:var(--blue)">\${fin.estimatedRoasPct || 0}%</div></div>
        </div>
      </div>

      <!-- Card 4: Global VOC Summary -->
      <div class="dash-card" onclick="switchTab('voc')">
        <div class="dash-card-head">
          <div>
            <div class="dash-card-title">\${vocChartTitle}</div>
            <div class="dash-card-sub">Play 리뷰 · Gmail · 인앱 피드백 · Crashlytics</div>
          </div>
          <span class="drill-link">📋 VOC 리스트 →</span>
        </div>
        \${renderMonthlyYoYChart(yoy)}
        <div style="display:flex; flex-wrap:wrap; gap:6px; padding-top:4px;">
          \${(ov.yearlyComparison || []).map(r => \`<span class="badge b-muted">\${r.year}년: 총 \${r.total}건 (해결 \${r.resolvedRatePct}%)</span>\`).join("")}
        </div>
      </div>
    </div>

    <!-- Slim Quick Action Bar for Control / Reports / AI Ops -->
    <div class="panel" style="padding:14px 16px; display:flex; flex-wrap:wrap; align-items:center; justify-content:space-between; gap:10px;">
      <div style="display:flex; flex-wrap:wrap; gap:12px; align-items:center; font-size:12.5px;">
        <span>🎛️ 원격 통제: \${ov.controlSnapshot?.maintenanceMode ? '<span class="badge b-red">점검 ON</span>' : '<span class="badge b-mint">정상</span>'} (공지 \${ov.controlSnapshot?.activeAnnouncements || 0} · VIP \${ov.controlSnapshot?.activeCompPasses || 0})</span>
        <span>📑 최신 리포트: <strong>\${esc(rep.latestTitle || "없음")}</strong></span>
        <span title="\${esc(ov.server?.firestoreDiag?.lastError || '')}">🛡️ 저장소: <strong>\${ov.server?.firestoreEnabled ? (ov.server?.firestoreDiag?.lastError ? "⚠️ Firestore 오류" : "🔥 Firestore") : "💾 로컬"}</strong></span>
      </div>
      <div style="display:flex; flex-wrap:wrap; gap:6px;">
        <button class="btn sm" onclick="openSection('control','switches')">🎛️ 원격 통제</button>
        <button class="btn sm" onclick="switchTab('reports')">📑 리포트함</button>
        <button class="btn sm" onclick="switchTab('aiops')">🛡️ 감사 로그</button>
      </div>
    </div>
  \`;
}

/* ===========================
   2. DETAIL SCREEN: GLOBAL USERS (SEPARATED: SUMMARY vs LIST)
   =========================== */
async function loadUsersDetail(force = false) {
  const f = state.userFilters;
  const qs = new URLSearchParams({
    search: f.search,
    lang: f.lang,
    status: f.status,
    country: f.country,
    includeBots: f.includeBots ? "1" : "0",
    ...(force ? { refresh: "1" } : {})
  });
  state.usersData = await apiFetch("/api/admin/users?" + qs.toString());
  document.getElementById("nav-user-count").textContent = String(state.usersData?.realUserCount ?? state.usersData?.analytics?.totalUsers ?? 0);
  renderUsersDetail();
}

function renderUsersDetail() {
  const d = state.usersData;
  if (!d) {
    document.getElementById("tab-users").innerHTML = '<div class="empty">글로벌 사용자 데이터를 불러오는 중...</div>';
    return;
  }
  const a = d.analytics || {};
  const users = d.users || [];
  const view = state.subTabs.users || "summary";
  const countries = Object.keys(a.byCountry || {}).sort();
  const featMap = {
    "눈 휴식(회)": a.featureUsageTotals?.rests || 0,
    "16종 눈 운동(회)": a.featureUsageTotals?.gym || 0,
    "6단계 자가점검(회)": a.featureUsageTotals?.checkups || 0,
    "외출모드 활성(명)": a.featureUsageTotals?.outingUsers || 0
  };
  const diagErr = d.firestoreDiag?.lastError;
  const diagSa = d.firestoreDiag?.serviceAccountEmail;
  const botCount = d.excludedBotCount || 0;
  const incBots = Boolean(state.userFilters.includeBots);

  const diagBanner = diagErr ? \`
    <div class="panel" style="padding:12px 14px; border-color:rgba(248,113,113,.5); background:rgba(248,113,113,.08); margin-bottom:12px;">
      <div style="font-size:12.5px; font-weight:700; color:#fca5a5; margin-bottom:4px;">⚠️ Firestore 연결 상세 오류 (현재 메모리 임시 모드 — 재배포 시 초기화됨)</div>
      <div style="font-size:12px; color:var(--text); word-break:break-all;">\${esc(diagErr)}</div>
      <div style="font-size:11.5px; color:var(--muted); margin-top:4px;">대상 프로젝트: <code>\${esc(d.firestoreDiag?.projectId || "-")}</code> · 실행 서비스 계정: <code>\${esc(diagSa || "Cloud Run 기본 ADC")}</code></div>
    </div>
  \` : "";

  const headerBar = \`
    <div class="subtab-bar">
      <div class="subtab-pills">
        <button class="subtab-btn \${view==='summary'?'active':''}" onclick="setSubTab('users','summary')">📊 사용 패턴 요약 (그래프)</button>
        <button class="subtab-btn \${view==='list'?'active':''}" onclick="setSubTab('users','list')">📋 사용자 상세 리스트 (\${d.totalFiltered ?? users.length}명)</button>
      </div>
      <div style="display:flex; gap:8px; align-items:center; flex-wrap:wrap;">
        <label style="display:inline-flex; align-items:center; gap:5px; font-size:12px; color:var(--muted); background:rgba(255,255,255,.04); padding:5px 10px; border-radius:999px; border:1px solid var(--border); cursor:pointer;">
          <input type="checkbox" \${incBots ? "checked" : ""} onchange="state.userFilters.includeBots=this.checked; loadUsersDetail();" />
          🤖 테스트 봇 포함 (\${botCount}대)
        </label>
        \${diagErr ? \`<span class="badge b-red">⚠️ Firestore 오류</span>\` : \`<span class="badge b-mint">\${d.source === "firestore" ? "🔥 Firestore 연동" : "💾 텔레메트리 모드"}</span>\`}
        <button class="btn sm" onclick="loadUsersDetail(true).then(() => showToast('🔄 사용자 동기화 완료'))">🔄 새로고침</button>
      </div>
    </div>
  \` + diagBanner;

  if (view === "list") {
    document.getElementById("tab-users").innerHTML = headerBar + \`
      <div class="panel">
        <div style="display:flex; justify-content:space-between; align-items:center; flex-wrap:wrap; gap:8px; margin-bottom:12px;">
          <h2 style="margin:0;">📋 글로벌 사용자 상세 리스트 (\${d.totalFiltered || 0}명\${!incBots && botCount > 0 ? \` · 🤖 테스트 봇 \${botCount}대 자동 제외\` : ""} · 행 클릭 시 360° 상세)</h2>
          <button class="btn sm" onclick="setSubTab('users','summary')">← 요약 그래프로</button>
        </div>
        <div class="filter-bar">
          <input class="ctrl" style="flex:1; min-width:200px;" placeholder="UID, 이메일, 국가, 기기 모델, 버전 검색..." value="\${esc(state.userFilters.search)}" onchange="state.userFilters.search=this.value; loadUsersDetail();" />
          <select class="ctrl" onchange="state.userFilters.lang=this.value; loadUsersDetail();">
            <option value="ALL">전체 언어</option>
            \${Object.entries(LANG_NAMES).map(([k,v]) => \`<option value="\${k}" \${state.userFilters.lang===k?"selected":""}>\${v}</option>\`).join("")}
          </select>
          <select class="ctrl" onchange="state.userFilters.status=this.value; loadUsersDetail();">
            <option value="ALL">전체 구독상태</option>
            \${Object.entries(PLAN_STATUS_LABELS).map(([k,v]) => \`<option value="\${k}" \${state.userFilters.status===k?"selected":""}>\${v}</option>\`).join("")}
          </select>
          <select class="ctrl" onchange="state.userFilters.country=this.value; loadUsersDetail();">
            <option value="ALL">전체 국가</option>
            \${countries.map(c => \`<option value="\${esc(c)}" \${state.userFilters.country===c?"selected":""}>\${esc(c)}</option>\`).join("")}
          </select>
        </div>
        <div style="overflow-x:auto;">
          <table class="tbl">
            <thead>
              <tr><th>사용자 (UID/이메일)</th><th>언어/국가</th><th>구독/플랜</th><th>배터리</th><th>휴식·운동·점검</th><th>연속/프렌즈</th><th>UI·AI</th><th>최근 접속</th></tr>
            </thead>
            <tbody>
              \${users.length ? users.map((u, idx) => {
                const ts = Date.parse(u.lastActiveAt || "");
                const isOnline = !Number.isNaN(ts) && (Date.now() - ts) <= 10 * 60 * 1000;
                return \`
                <tr class="clickable-row" onclick="openUserModal(\${idx})">
                  <td>\${u.isTestBot ? '<span class="badge b-amber" style="margin-right:4px;">🤖 테스트 봇</span>' : (isOnline ? '<span class="badge b-mint" style="margin-right:4px;">🟢 접속 중</span>' : '')}<code>\${esc(u.uid.slice(0,12))}</code><div style="font-size:11.5px;color:var(--muted);">\${esc(u.emailMasked)}</div></td>
                  <td><span class="badge b-blue">\${esc(LANG_NAMES[u.appLang] || u.appLang)}</span> \${esc(u.countryCode)}</td>
                  <td><span class="badge \${statusBadgeClass(u.subscriptionStatus)}">\${esc(PLAN_STATUS_LABELS[u.subscriptionStatus] || u.subscriptionStatus)}</span><div style="font-size:11px;color:var(--muted);">\${esc(u.activeBasePlanId)}</div></td>
                  <td><strong>\${u.eyeBatteryScore}%</strong></td>
                  <td>\${u.totalRests} / \${u.totalGymSessions} / \${u.totalCheckups}</td>
                  <td>\${u.streakDays}일 · \${u.lumiFriendsCount}종</td>
                  <td style="font-size:11.5px;">\${esc(FONT_LABELS[u.fontScaleStep] || u.fontScaleStep)} · \${esc(TONE_LABELS[u.colorTone] || u.colorTone)}<div style="color:var(--muted);">\${u.outingModeEnabled ? "외출ON" : "외출OFF"} · \${esc(u.geminiNanoState)}</div></td>
                  <td style="white-space:nowrap; font-size:11.5px; color:var(--muted);">\${esc((u.lastActiveAt || "-").replace("T"," ").slice(0,16))}</td>
                </tr>
              \`;
              }).join("") : '<tr><td colspan="8" class="empty">아직 동기화된 사용자가 없습니다.</td></tr>'}
            </tbody>
          </table>
        </div>
      </div>
    \`;
    return;
  }

  // Summary View (Charts & KPIs only — clean and scannable!)
  document.getElementById("tab-users").innerHTML = headerBar + \`
    <div class="kpi-grid">
      <div class="kpi clickable" onclick="setSubTab('users','list')"><div class="k-label"><span>🟢 현재 접속 중 (10분)</span><span>→</span></div><div class="k-val" style="color:var(--mint-bright)">\${a.onlineNow || 0}명</div><div class="k-sub">전체 \${a.totalUsers || 0}명 · 7일 활성 \${a.active7d || 0}명</div></div>
      <div class="kpi"><div class="k-label">유료 구독자</div><div class="k-val" style="color:var(--mint)">\${a.paidUsers || 0}명</div><div class="k-sub">월간 \${a.paidMonthly || 0} · 연간 \${a.paidYearly || 0}</div></div>
      <div class="kpi"><div class="k-label">30일 무료체험</div><div class="k-val" style="color:var(--purple)">\${a.trialUsers || 0}명</div><div class="k-sub">만료 \${a.expiredUsers || 0} · 미가입 \${a.freeUsers || 0}</div></div>
      <div class="kpi"><div class="k-label">평균 눈 배터리</div><div class="k-val" style="color:var(--blue)">\${a.avgEyeBattery || 0}%</div><div class="k-sub">평균 연속일 \${a.avgStreakDays || 0}일</div></div>
      <div class="kpi"><div class="k-label">눈먼지 외출모드</div><div class="k-val" style="color:var(--amber)">\${a.outingAdoptionPct || 0}%</div><div class="k-sub">루미프렌즈 평균 \${a.avgLumiFriends || 0}종</div></div>
    </div>

    <div class="grid-3">
      <div class="panel"><h2>🌍 언어별 분포</h2>\${renderDonutSvg(a.byLang, (k) => LANG_NAMES[k] || k.toUpperCase())}</div>
      <div class="panel"><h2>🏳️ 국가별 분포</h2>\${renderBars(a.byCountry)}</div>
      <div class="panel"><h2>💳 구독 상태 · 플랜</h2>\${renderBars(a.byPlanStatus, (k) => PLAN_STATUS_LABELS[k] || k, "purple")}</div>
    </div>

    <div class="grid-3">
      <div class="panel"><h2>🎯 핵심 기능 누적 활용량</h2>\${renderBars(featMap)}</div>
      <div class="panel">
        <h2>🎨 UI · 접근성 선호 패턴</h2>
        <div style="font-size:11.5px;color:var(--muted);margin-bottom:6px;font-weight:700;">글씨 크기 설정</div>
        \${renderBars(a.byFontScale, (k) => FONT_LABELS[k] || k)}
        <div style="font-size:11.5px;color:var(--muted);margin:10px 0 6px;font-weight:700;">화면 색상 톤</div>
        \${renderBars(a.byColorTone, (k) => TONE_LABELS[k] || k, "purple")}
      </div>
      <div class="panel">
        <h2>🤖 온디바이스 AI & 앱 버전</h2>
        <div style="font-size:11.5px;color:var(--muted);margin-bottom:6px;font-weight:700;">Gemini Nano 호환성</div>
        \${renderBars(a.byGeminiNano)}
        <div style="font-size:11.5px;color:var(--muted);margin:10px 0 6px;font-weight:700;">앱 버전 분포</div>
        \${renderBars(a.byAppVersion, (k) => "v" + k, "amber")}
      </div>
    </div>

    <div style="text-align:right; margin-top:4px;">
      <button class="btn primary" onclick="setSubTab('users','list')">📋 사용자 상세 리스트 보기 (\${a.totalUsers || 0}명) →</button>
    </div>
  \`;
}

window.openUserModal = (idx) => {
  const u = (state.usersData?.users || [])[idx];
  if (!u) return;
  document.getElementById("user-modal-body").innerHTML = \`
    <div class="mini-stat-grid" style="margin-bottom:14px;">
      <div class="mini-stat"><div class="ms-lbl">눈 배터리</div><div class="ms-val" style="color:var(--mint-bright)">\${u.eyeBatteryScore}%</div></div>
      <div class="mini-stat"><div class="ms-lbl">연속 케어</div><div class="ms-val">\${u.streakDays}일</div></div>
      <div class="mini-stat"><div class="ms-lbl">눈 휴식 / 운동</div><div class="ms-val">\${u.totalRests} / \${u.totalGymSessions}</div></div>
      <div class="mini-stat"><div class="ms-lbl">자가점검</div><div class="ms-val">\${u.totalCheckups}회</div></div>
    </div>
    <table class="tbl">
      <tbody>
        \${u.isTestBot ? \`<tr><th>계정 분류</th><td><span class="badge b-amber">🤖 테스트 봇</span> \${esc(u.botReason || "에뮬레이터 자동 테스트")}</td></tr>\` : ""}
        <tr><th>UID</th><td><code>\${esc(u.uid)}</code></td></tr>
        <tr><th>이메일 (마스킹)</th><td>\${esc(u.emailMasked)}</td></tr>
        <tr><th>언어 / 국가</th><td>\${esc(LANG_NAMES[u.appLang] || u.appLang)} (\${esc(u.countryCode)})</td></tr>
        <tr><th>구독 상태 / 플랜</th><td><span class="badge \${statusBadgeClass(u.subscriptionStatus)}">\${esc(PLAN_STATUS_LABELS[u.subscriptionStatus] || u.subscriptionStatus)}</span> · \${esc(u.activeBasePlanId)}</td></tr>
        <tr><th>루미프렌즈 수집</th><td>\${u.lumiFriendsCount}종</td></tr>
        <tr><th>눈먼지 외출모드</th><td>\${u.outingModeEnabled ? "✅ 활성화" : "비활성화"}</td></tr>
        <tr><th>글씨 크기 / 색상 톤</th><td>\${esc(FONT_LABELS[u.fontScaleStep] || u.fontScaleStep)} / \${esc(TONE_LABELS[u.colorTone] || u.colorTone)}</td></tr>
        <tr><th>기기 / Android SDK</th><td>\${esc(u.deviceManufacturer)} \${esc(u.deviceModel)} (API \${u.sdkInt || "-"})</td></tr>
        <tr><th>Gemini Nano 호환</th><td><span class="badge b-blue">\${esc(u.geminiNanoState)}</span></td></tr>
        <tr><th>앱 버전</th><td>v\${esc(u.appVersionName)} (\${u.appVersionCode || "-"})</td></tr>
        <tr><th>최근 활동</th><td>\${esc((u.lastActiveAt || "-").replace("T"," ").slice(0,19))}</td></tr>
      </tbody>
    </table>
  \`;
  document.getElementById("user-modal").classList.add("open");
};
window.closeUserModal = () => document.getElementById("user-modal").classList.remove("open");

/* ===========================
   3. DETAIL SCREEN: CONVERSION FUNNEL & CHURN INSIGHTS
   =========================== */
async function loadChurnDetail() {
  state.churnData = await apiFetch("/api/admin/churn");
  document.getElementById("nav-churn-count").textContent = String(state.churnData?.funnel?.churnEvents || 0);
  renderChurnDetail();
}

function renderChurnDetail() {
  const d = state.churnData;
  if (!d) {
    document.getElementById("tab-churn").innerHTML = '<div class="empty">전환·이탈 데이터를 불러오는 중...</div>';
    return;
  }
  const f = d.funnel || {};
  const reasons = d.reasons || [];
  const latestInsight = (d.insights || [])[0] || null;
  const view = state.subTabs.churn || "summary";

  const headerBar = \`
    <div class="subtab-bar">
      <div class="subtab-pills">
        <button class="subtab-btn \${view==='summary'?'active':''}" onclick="setSubTab('churn','summary')">📊 전환 요약 · AI 인사이트</button>
        <button class="subtab-btn \${view==='list'?'active':''}" onclick="setSubTab('churn','list')">📋 이탈 사유 상세 리스트 (\${reasons.length}건)</button>
      </div>
      <button class="btn primary sm" onclick="generateChurnInsight()">✨ AI 전환·이탈 개선 인사이트 생성</button>
    </div>
  \`;

  if (view === "list") {
    document.getElementById("tab-churn").innerHTML = headerBar + \`
      <div class="panel">
        <div style="display:flex; justify-content:space-between; align-items:center; flex-wrap:wrap; gap:8px; margin-bottom:12px;">
          <h2 style="margin:0;">📋 수집된 이탈 피드백 상세 리스트 (\${reasons.length}건)</h2>
          <button class="btn sm" onclick="setSubTab('churn','summary')">← 전환 요약으로</button>
        </div>
        \${reasons.length ? reasons.map(r => \`
          <div class="ticket-card">
            <div class="ticket-top">
              <div>
                <span class="badge b-red">\${esc(REASON_LABELS[r.reasonCode] || r.reasonCode)}</span>
                <span class="badge b-purple">\${esc(EVENT_LABELS[r.eventType] || r.eventType)}</span>
                <span class="badge b-blue">\${esc(LANG_NAMES[r.appLang] || r.appLang)} · \${esc(r.countryCode)}</span>
                <span class="badge b-muted">플랜: \${esc(r.activeBasePlanId)} (\${esc(r.subscriptionStatus)})</span>
              </div>
              <div style="font-size:11.5px; color:var(--muted);">\${esc((r.createdAt || "").replace("T"," ").slice(0,16))}</div>
            </div>
            <div class="meta-line">• 이탈 당시 사용 지표: 사용일 <strong>\${r.daysUsed}일</strong> · 눈 배터리 <strong>\${r.eyeBatteryScore}%</strong> · 휴식 \${r.totalRests}회 · 운동 \${r.totalGymSessions}회</div>
            \${r.comment ? \`
              <div class="quote-box orig"><div class="quote-label">사용자 코멘트 (\${esc(LANG_NAMES[r.appLang] || r.appLang)})</div>\${esc(r.comment)}</div>
              \${r.koTranslation && r.appLang !== "ko" ? \`<div class="quote-box"><div class="quote-label">🇰🇷 한국어 번역</div>\${esc(r.koTranslation)}</div>\` : ""}
              \${r.appLang !== "ko" && !r.koTranslation ? \`<button class="btn sm" onclick="translateChurnItem('\${esc(r.id)}')">🌐 한국어 번역</button>\` : ""}
            \` : '<div style="font-size:12px;color:var(--muted);margin-top:4px;">(1-Tap 사유만 선택, 별도 코멘트 없음)</div>'}
          </div>
        \`).join("") : '<div class="empty">아직 수집된 이탈 피드백이 없습니다. 사용자가 구독 해지 또는 데이터 초기화를 선택할 때 선택형 사유가 이곳에 집계됩니다.</div>'}
      </div>
    \`;
    return;
  }

  // Summary View
  document.getElementById("tab-churn").innerHTML = headerBar + \`
    <div class="kpi-grid">
      <div class="kpi"><div class="k-label">체험→유료 전환율</div><div class="k-val" style="color:var(--mint-bright)">\${f.conversionRatePct ?? 0}%</div><div class="k-sub">유료 \${f.paidUsers || 0} / 풀 \${(f.trialUsers||0)+(f.paidUsers||0)+(f.expiredUsers||0)}</div></div>
      <div class="kpi"><div class="k-label">연간 플랜 비중</div><div class="k-val" style="color:var(--purple)">\${f.yearlySharePct ?? 0}%</div><div class="k-sub">월간 \${f.paidMonthly || 0} · 연간 \${f.paidYearly || 0}</div></div>
      <div class="kpi clickable" onclick="setSubTab('churn','list')"><div class="k-label"><span>누적 이탈 피드백</span><span>→</span></div><div class="k-val" style="color:var(--red)">\${f.churnEvents || 0}건</div><div class="k-sub">이탈 이벤트 비율 \${f.churnRatePct ?? 0}%</div></div>
      <div class="kpi"><div class="k-label">이탈 전 평균 사용일</div><div class="k-val" style="color:var(--amber)">\${d.avgDaysUsedBeforeChurn || 0}일</div><div class="k-sub">이탈 시점 평균 배터리 \${d.avgBatteryBeforeChurn || 0}%</div></div>
    </div>

    <div class="grid-3">
      <div class="panel"><h2>📊 무료→유료 전환 퍼널</h2>\${renderFunnelBars(f)}</div>
      <div class="panel"><h2>📉 이탈 사유 TOP 5</h2>\${renderBars(d.byReason, (k) => REASON_LABELS[k] || k, "amber")}</div>
      <div class="panel">
        <h2>🌐 이탈 채널 · 언어 분포</h2>
        \${renderBars(d.byEventType, (k) => EVENT_LABELS[k] || k, "purple")}
        <div style="margin-top:10px; padding-top:10px; border-top:1px solid var(--border);">
          \${renderBars(d.byLang, (k) => LANG_NAMES[k] || k.toUpperCase())}
        </div>
      </div>
    </div>

    <div class="panel">
      <div style="display:flex; justify-content:space-between; align-items:center; flex-wrap:wrap; gap:8px; margin-bottom:10px;">
        <h2 style="margin:0;">✨ AI 전환율 상승 · 이탈 방어 전략 인사이트</h2>
        \${latestInsight ? \`<span class="badge b-purple">\${esc(latestInsight.id)} · \${esc((latestInsight.createdAt||"").replace("T"," ").slice(0,16))}</span>\` : ""}
      </div>
      \${latestInsight ? \`
        <div class="quote-box">
          <div style="font-weight:800; font-size:15px; margin-bottom:6px;">\${esc(latestInsight.headline)}</div>
          <div>\${esc(latestInsight.summary)}</div>
        </div>
        <div class="grid-2" style="margin-top:12px;">
          <div style="background:var(--panel-2); border:1px solid var(--border); border-radius:12px; padding:12px;">
            <div style="font-weight:800; font-size:13px; color:var(--mint-bright); margin-bottom:6px;">🚀 유료 전환율 개선 포인트</div>
            \${(latestInsight.conversionFindings || []).map(x => \`<div style="font-size:12.5px; margin-bottom:4px;">• \${esc(x)}</div>\`).join("")}
          </div>
          <div style="background:var(--panel-2); border:1px solid var(--border); border-radius:12px; padding:12px;">
            <div style="font-weight:800; font-size:13px; color:var(--amber); margin-bottom:6px;">🛡️ 이탈 핵심 원인 분석</div>
            \${(latestInsight.churnFindings || []).map(x => \`<div style="font-size:12.5px; margin-bottom:4px;">• \${esc(x)}</div>\`).join("")}
          </div>
        </div>
        <h3 style="font-size:13.5px; margin:14px 0 8px;">📌 실행 과제 (원클릭 티켓 등록)</h3>
        <div style="overflow-x:auto;">
          <table class="tbl">
            <thead><tr><th>우선</th><th>개선 과제</th><th>영역</th><th>기대 효과</th><th>실행 방안</th><th>연동</th></tr></thead>
            <tbody>
              \${(latestInsight.actionPlans || []).map(a => \`
                <tr>
                  <td><span class="badge \${a.priority==='P0'?'b-red':a.priority==='P1'?'b-amber':'b-blue'}">\${esc(a.priority)}</span></td>
                  <td><strong>\${esc(a.title)}</strong></td>
                  <td><code>\${esc(a.component)}</code></td>
                  <td style="font-size:12px;color:var(--mint-bright);">\${esc(a.expectedImpact)}</td>
                  <td style="font-size:12px;color:var(--muted);">\${esc(a.detail)}</td>
                  <td>
                    \${a.convertedTicketId
                      ? \`<span class="badge b-mint">등록됨 (\${esc(a.convertedTicketId)})</span>\`
                      : \`<button class="btn sm primary" onclick="convertChurnAction('\${esc(latestInsight.id)}','\${esc(a.id)}')">+ 티켓 등록</button>\`}
                  </td>
                </tr>
              \`).join("")}
            </tbody>
          </table>
        </div>
      \` : '<div class="empty">아직 생성된 전환·이탈 인사이트가 없습니다. 상단 [✨ AI 전환·이탈 개선 인사이트 생성]을 눌러 분석을 시작해 보세요.</div>'}
    </div>

    <div style="text-align:right;">
      <button class="btn primary" onclick="setSubTab('churn','list')">📋 이탈 피드백 상세 리스트 보기 (\${reasons.length}건) →</button>
    </div>
  \`;
}

window.generateChurnInsight = async () => {
  try {
    showToast("✨ AI 전환·이탈 인사이트 분석 중...");
    await apiFetch("/api/admin/churn/insights", { method: "POST", body: "{}" });
    await loadChurnDetail();
    showToast("✅ AI 전환·이탈 인사이트 생성 완료");
  } catch (err) { showToast("❌ " + err.message); }
};

window.translateChurnItem = async (id) => {
  try {
    showToast("🌐 코멘트 한국어 번역 중...");
    await apiFetch(\`/api/admin/churn/\${encodeURIComponent(id)}/translate\`, { method: "POST" });
    await loadChurnDetail();
    showToast("✅ 번역 완료");
  } catch (err) { showToast("❌ " + err.message); }
};

window.convertChurnAction = async (insightId, actionId) => {
  try {
    const res = await apiFetch("/api/admin/churn/action-to-ticket", {
      method: "POST",
      body: JSON.stringify({ insightId, actionId })
    });
    showToast("✅ 개선 티켓 등록 완료: " + res.ticket?.id);
    await Promise.all([loadChurnDetail(), refreshAll()]);
  } catch (err) { showToast("❌ " + err.message); }
};

/* ===========================
   4. DETAIL SCREEN: FINANCE, EXPENSES & ROAS SIMULATOR
   =========================== */
async function loadFinanceDetail() {
  const qs = new URLSearchParams({ year: state.selectedYear, usdKrw: String(state.usdKrw) });
  state.financeData = await apiFetch("/api/admin/finance?" + qs.toString());
  renderFinanceDetail();
}

function renderRoasSimulationResult() {
  const s = state.roasSim;
  const rate = state.usdKrw || 1400;
  const installs = s.cpiKrw > 0 ? Math.floor(s.adBudgetKrw / s.cpiKrw) : 0;
  const paidConverted = Math.round(installs * (s.trialToPaidPct / 100));
  const yearlyUsers = Math.round(paidConverted * (s.yearlySharePct / 100));
  const monthlyUsers = Math.max(0, paidConverted - yearlyUsers);
  // Assume average monthly subscriber retains 4 months, yearly pays 12 months upfront, Play 15% fee deducted
  const grossLtvUsd = monthlyUsers * (3.99 * 4) + yearlyUsers * 24.99;
  const netLtvUsd = grossLtvUsd * 0.85;
  const netLtvKrw = Math.round(netLtvUsd * rate);
  const cacKrw = paidConverted > 0 ? Math.round(s.adBudgetKrw / paidConverted) : 0;
  const roasPct = s.adBudgetKrw > 0 ? Number(((netLtvKrw / s.adBudgetKrw) * 100).toFixed(1)) : 0;
  const monthlyNetPerUserKrw = paidConverted > 0
    ? Math.round((((monthlyUsers * 3.99 + yearlyUsers * (24.99 / 12)) * 0.85) * rate) / paidConverted)
    : 0;
  const paybackMonths = monthlyNetPerUserKrw > 0 ? (cacKrw / monthlyNetPerUserKrw).toFixed(1) : "-";
  return { installs, paidConverted, netLtvKrw, netLtvUsd, cacKrw, roasPct, paybackMonths };
}

function renderFinanceDetail() {
  const d = state.financeData;
  if (!d) {
    document.getElementById("tab-finance").innerHTML = '<div class="empty">재무 데이터를 불러오는 중...</div>';
    return;
  }
  const s = d.summary;
  const rev = s.revenue;
  const exp = s.expensesSummary;
  const prof = s.profitability;
  const expenses = d.expenses || [];
  const defaultMonth = new Date().toISOString().slice(0, 7);
  const sim = renderRoasSimulationResult();
  const view = state.subTabs.finance || "summary";

  const headerBar = \`
    <div class="subtab-bar">
      <div class="subtab-pills">
        <button class="subtab-btn \${view==='summary'?'active':''}" onclick="setSubTab('finance','summary')">📊 수익 요약 · ROAS</button>
        <button class="subtab-btn \${view==='list'?'active':''}" onclick="setSubTab('finance','list')">📋 지출 등록 · 원장 리스트 (\${expenses.length}건)</button>
      </div>
      <div style="display:flex; gap:8px; align-items:center; flex-wrap:wrap;">
        <span style="font-size:12px; color:var(--muted);">환율:</span>
        <input class="ctrl" type="number" style="width:84px; padding:5px 8px;" value="\${state.usdKrw}" onchange="state.usdKrw=Math.max(500,Number(this.value)||1400); loadFinanceDetail();" />
        <button class="btn sm" onclick="toggleCurrency()">\${state.currency}</button>
        <button class="btn primary sm" onclick="downloadFinanceCsv()">📥 CSV 다운로드</button>
      </div>
    </div>
  \`;

  if (view === "list") {
    document.getElementById("tab-finance").innerHTML = headerBar + \`
      <div class="panel">
        <div style="display:flex; justify-content:space-between; align-items:center; flex-wrap:wrap; gap:8px; margin-bottom:10px;">
          <h2 style="margin:0;">➕ 월별 비용 · 광고비 등록</h2>
          <button class="btn sm" onclick="setSubTab('finance','summary')">← 수익 요약으로</button>
        </div>
        <div style="display:grid; grid-template-columns:repeat(auto-fit, minmax(160px, 1fr)); gap:8px; margin-bottom:8px;">
          <input class="ctrl" id="exp-month" type="month" value="\${defaultMonth}" />
          <select class="ctrl" id="exp-cat">
            <option value="ADS_GOOGLE">Google 앱 광고</option>
            <option value="ADS_SNS">SNS · YouTube 광고</option>
            <option value="CLOUD">클라우드 · Firebase</option>
            <option value="AI_API">Gemini AI API</option>
            <option value="ETC">기타 운영비</option>
          </select>
          <input class="ctrl" id="exp-title" placeholder="항목명 (예: Google UAC)" />
          <input class="ctrl" id="exp-krw" type="number" placeholder="금액 (원 ₩)" />
        </div>
        <div style="display:flex; gap:8px;">
          <input class="ctrl" id="exp-note" style="flex:1;" placeholder="메모 (선택)" />
          <button class="btn primary" onclick="submitExpense()">지출 추가</button>
        </div>
      </div>

      <div class="panel">
        <h2>📒 지출 원장 상세 리스트 (\${expenses.length}건 · 합계 \${fmtMoney(exp.totalExpenseKrw, exp.totalExpenseUsd)})</h2>
        <div style="overflow-x:auto;">
          <table class="tbl">
            <thead><tr><th>월</th><th>카테고리</th><th>항목명</th><th>금액 (KRW / USD)</th><th>메모</th><th>등록자</th><th>관리</th></tr></thead>
            <tbody>
              \${expenses.length ? expenses.map(e => \`
                <tr>
                  <td><strong>\${esc(e.month)}</strong></td>
                  <td><span class="badge b-amber">\${esc(EXPENSE_CAT_LABELS[e.category] || e.category)}</span></td>
                  <td>\${esc(e.title)}</td>
                  <td><strong>₩\${Number(e.amountKrw||0).toLocaleString()}</strong> <span style="color:var(--muted);font-size:11.5px;">($\${Number(e.amountUsd||0).toFixed(2)})</span></td>
                  <td style="color:var(--muted);">\${esc(e.note || "-")}</td>
                  <td style="font-size:11.5px;color:var(--muted);">\${esc(e.createdBy)}</td>
                  <td><button class="btn sm danger" onclick="deleteExpense('\${esc(e.id)}')">삭제</button></td>
                </tr>
              \`).join("") : '<tr><td colspan="7" class="empty">등록된 지출 내역이 없습니다.</td></tr>'}
            </tbody>
          </table>
        </div>
      </div>
    \`;
    return;
  }

  // Summary View
  document.getElementById("tab-finance").innerHTML = headerBar + \`
    <div class="kpi-grid">
      <div class="kpi"><div class="k-label">총매출 MRR (Gross)</div><div class="k-val">\${fmtMoney(rev.mrrGrossKrw, rev.mrrGrossUsd)}</div><div class="k-sub">월간 \${s.subscribers.paidMonthly}명($3.99) · 연간 \${s.subscribers.paidYearly}명($24.99)</div></div>
      <div class="kpi"><div class="k-label">Google Play 수수료 (15%)</div><div class="k-val" style="color:var(--red)">-\${fmtMoney(rev.playFeeMrrKrw, rev.playFeeMrrUsd)}</div><div class="k-sub">중소 개발사 15% 구간 기준</div></div>
      <div class="kpi"><div class="k-label">월간 순정산 (Net MRR)</div><div class="k-val" style="color:var(--mint-bright)">\${fmtMoney(rev.netMrrKrw, rev.netMrrUsd)}</div><div class="k-sub">연간 순정산 ARR \${fmtMoney(rev.netArrKrw, rev.netArrUsd)}</div></div>
      <div class="kpi clickable" onclick="setSubTab('finance','list')"><div class="k-label"><span>누적 운영 · 광고 지출</span><span>→</span></div><div class="k-val" style="color:var(--amber)">\${fmtMoney(exp.totalExpenseKrw, exp.totalExpenseUsd)}</div><div class="k-sub">광고비 \${fmtMoney(exp.marketingSpendKrw)} · 인프라 \${fmtMoney(exp.infraSpendKrw)}</div></div>
      <div class="kpi"><div class="k-label">당월 추정 순이익</div><div class="k-val" style="color:\${prof.currentMonthNetProfitKrw>=0?'var(--mint-bright)':'var(--red)'}">\${fmtMoney(prof.currentMonthNetProfitKrw)}</div><div class="k-sub">추정 CAC \${fmtMoney(prof.estimatedCacKrw)} · ROAS \${prof.estimatedRoasPct}%</div></div>
    </div>

    <div class="grid-2">
      <div class="panel">
        <h2>📊 \${d.focusYear}년 월별 순수익 vs 지출 추이</h2>
        \${renderFinanceMonthlyChart(s.monthlySeries)}
      </div>
      <div class="panel">
        <h2>🧾 카테고리별 지출 비중 (\${state.currency})</h2>
        \${renderBars(exp.byCategoryKrw, (k) => EXPENSE_CAT_LABELS[k] || k, "amber")}
      </div>
    </div>

    <div class="panel">
      <h2>🧮 광고 ROAS · CAC · 손익분기 시뮬레이터</h2>
      <div style="display:grid; grid-template-columns:repeat(auto-fit, minmax(170px, 1fr)); gap:8px; margin-bottom:12px; font-size:12px;">
        <label>월 광고 예산 (₩)<input class="ctrl" style="width:100%;margin-top:3px;" type="number" value="\${state.roasSim.adBudgetKrw}" oninput="state.roasSim.adBudgetKrw=Number(this.value)||0; renderFinanceDetail();" /></label>
        <label>예상 설치단가 CPI (₩)<input class="ctrl" style="width:100%;margin-top:3px;" type="number" value="\${state.roasSim.cpiKrw}" oninput="state.roasSim.cpiKrw=Number(this.value)||1; renderFinanceDetail();" /></label>
        <label>유료 전환율 (%)<input class="ctrl" style="width:100%;margin-top:3px;" type="number" step="0.5" value="\${state.roasSim.trialToPaidPct}" oninput="state.roasSim.trialToPaidPct=Number(this.value)||0; renderFinanceDetail();" /></label>
        <label>연간 플랜 비중 (%)<input class="ctrl" style="width:100%;margin-top:3px;" type="number" value="\${state.roasSim.yearlySharePct}" oninput="state.roasSim.yearlySharePct=Number(this.value)||0; renderFinanceDetail();" /></label>
      </div>
      <div class="mini-stat-grid">
        <div class="mini-stat"><div class="ms-lbl">예상 설치 / 유료전환</div><div class="ms-val">\${sim.installs.toLocaleString()} / \${sim.paidConverted}명</div></div>
        <div class="mini-stat"><div class="ms-lbl">예상 유료 획득단가 CAC</div><div class="ms-val">\${fmtMoney(sim.cacKrw)}</div></div>
        <div class="mini-stat"><div class="ms-lbl">예상 순수익 (Play 15% 차감)</div><div class="ms-val" style="color:var(--mint-bright)">\${fmtMoney(sim.netLtvKrw, sim.netLtvUsd)}</div></div>
        <div class="mini-stat"><div class="ms-lbl">예상 ROAS / 회수기간</div><div class="ms-val" style="color:\${sim.roasPct>=100?'var(--mint-bright)':'var(--amber)'}">\${sim.roasPct}% / \${sim.paybackMonths}개월</div></div>
      </div>
    </div>

    <div style="text-align:right;">
      <button class="btn primary" onclick="setSubTab('finance','list')">📋 지출 등록 · 상세 원장 보기 (\${expenses.length}건) →</button>
    </div>
  \`;
}

window.submitExpense = async () => {
  const month = document.getElementById("exp-month").value;
  const category = document.getElementById("exp-cat").value;
  const title = document.getElementById("exp-title").value.trim();
  const amountKrw = Number(document.getElementById("exp-krw").value || 0);
  const note = document.getElementById("exp-note").value.trim();
  if (!title || amountKrw <= 0) {
    showToast("항목명과 금액(원)을 입력해 주세요.");
    return;
  }
  try {
    await apiFetch("/api/admin/finance/expenses", {
      method: "POST",
      body: JSON.stringify({ month, category, title, amountKrw, note, usdKrw: state.usdKrw })
    });
    showToast("✅ 지출 항목이 저장되었습니다.");
    await Promise.all([loadFinanceDetail(), refreshAll()]);
  } catch (err) { showToast("❌ " + err.message); }
};

window.deleteExpense = async (id) => {
  try {
    await apiFetch("/api/admin/finance/expenses/" + encodeURIComponent(id), { method: "DELETE" });
    showToast("🗑️ 지출 항목 삭제 완료");
    await Promise.all([loadFinanceDetail(), refreshAll()]);
  } catch (err) { showToast("❌ " + err.message); }
};

window.downloadFinanceCsv = async () => {
  try {
    const res = await fetch("/api/admin/finance/export.csv?year=" + encodeURIComponent(state.selectedYear), {
      headers: getAuthHeaders()
    });
    if (!res.ok) throw new Error("CSV 다운로드 실패");
    const blob = await res.blob();
    const a = document.createElement("a");
    a.href = URL.createObjectURL(blob);
    a.download = "irisfit_finance_" + state.selectedYear.toLowerCase() + ".csv";
    a.click();
    showToast("📥 CSV 회계 원장 다운로드 완료");
  } catch (err) { showToast("❌ " + err.message); }
};

/* ===========================
   5. DETAIL SCREEN: VOC & BUGS + TELEGRAM PROGRESS FEED
   =========================== */
async function loadTelegramLogs(ticketId = "") {
  state.tgFilterTicket = ticketId;
  const qs = ticketId ? ("?ticketId=" + encodeURIComponent(ticketId)) : "";
  const res = await apiFetch("/api/admin/telegram-logs" + qs);
  state.telegramLogs = res.logs || [];
  renderVoc();
}

window.openTicketTelegramLogs = (ticketId) => {
  state.subTabs.voc = "telegram";
  loadTelegramLogs(ticketId).catch((e) => showToast("❌ " + e.message));
};

window.runDateRangePoll = async () => {
  const fromDate = document.getElementById("poll-from")?.value || state.pollRange.fromDate;
  const toDate = document.getElementById("poll-to")?.value || state.pollRange.toDate;
  const includeReadGmail = document.getElementById("poll-include-read")?.checked ?? true;
  const maxResults = Number(document.getElementById("poll-max")?.value || 20);
  state.pollRange = { fromDate, toDate, includeRead: includeReadGmail, maxResults };
  try {
    showToast(\`📥 \${fromDate} ~ \${toDate} Gmail·Play 수집 중...\`);
    const r = await apiFetch("/api/admin/poll", {
      method: "POST",
      body: JSON.stringify({ fromDate, toDate, includeReadGmail, maxResults })
    });
    await refreshAll();
    showToast(\`✅ 수집 완료 (\${fromDate}~\${toDate} · Gmail \${r.gmail||0}건 · Play \${r.playReviews||0}건)\`);
  } catch (err) { showToast("❌ " + err.message); }
};

function renderVoc() {
  const view = state.subTabs.voc || "tickets";
  const headerBar = \`
    <div class="subtab-bar">
      <div class="subtab-pills">
        <button class="subtab-btn \${view==='tickets'?'active':''}" onclick="setSubTab('voc','tickets')">📋 VOC · 버그 티켓 리스트 (\${state.tickets.length}건)</button>
        <button class="subtab-btn \${view==='telegram'?'active':''}" onclick="state.subTabs.voc='telegram'; loadTelegramLogs('');">💬 텔레그램 진행 이력 (\${state.telegramLogs.length}건)</button>
      </div>
    </div>
  \`;

  if (view === "telegram") {
    const logs = state.telegramLogs || [];
    document.getElementById("tab-voc").innerHTML = headerBar + \`
      <div class="panel">
        <div style="display:flex; justify-content:space-between; align-items:center; flex-wrap:wrap; gap:8px; margin-bottom:12px;">
          <div>
            <h2 style="margin:0;">💬 텔레그램 처리 진행 이력 (실시간 미러링)</h2>
            <div style="font-size:12px; color:var(--muted);">텔레그램으로 발송된 승인 요청·수정/배포 진행 알림과 버튼 승인 결과를 시간순으로 조회합니다.</div>
          </div>
          <div style="display:flex; gap:6px; align-items:center;">
            <input class="ctrl" style="width:160px; padding:6px 10px;" placeholder="티켓 ID 필터 (예: TK-...)" value="\${esc(state.tgFilterTicket)}" onchange="loadTelegramLogs(this.value.trim())" />
            <button class="btn sm" onclick="loadTelegramLogs(state.tgFilterTicket)">🔄 새로고침</button>
          </div>
        </div>
        \${logs.length ? logs.map(l => \`
          <div class="ticket-card">
            <div class="ticket-top">
              <div style="display:flex; gap:6px; align-items:center; flex-wrap:wrap;">
                <span class="badge \${l.direction==='INCOMING_ACTION'?'b-mint':'b-blue'}">\${l.direction==='INCOMING_ACTION'?'👆 텔레그램 승인/조작':'🤖 봇 진행 알림'}</span>
                \${l.ticketId ? \`<span class="badge b-purple">\${esc(l.ticketId)}</span>\` : ""}
                \${l.actor ? \`<span class="badge b-muted">\${esc(l.actor)}</span>\` : ""}
              </div>
              <div style="font-size:11.5px; color:var(--muted);">\${esc((l.timestamp||"").replace("T"," ").slice(0,19))}</div>
            </div>
            <div class="quote-box" style="margin:4px 0 0; font-size:12.5px;">\${esc(l.text)}</div>
          </div>
        \`).join("") : '<div class="empty">기록된 텔레그램 진행 이력이 아직 없습니다. 앞으로 텔레그램으로 발송되거나 승인 버튼이 눌리는 모든 진행 내역이 이곳에 영구 기록됩니다.</div>'}
      </div>
    \`;
    return;
  }

  const f = state.filters;
  const pr = state.pollRange;
  const filtered = state.tickets.filter((t) => {
    if (f.status !== "ALL" && t.status !== f.status) return false;
    if (f.source !== "ALL" && t.source !== f.source) return false;
    if (f.lang !== "ALL" && (t.lang || "ko") !== f.lang) return false;
    if (f.category !== "ALL" && (t.category || "DEV") !== f.category) return false;
    if (f.q) {
      const hay = (t.id + " " + t.rawFeedback + " " + (t.koTranslation || "") + " " + (t.userContact || "") + " " + (t.affectedComponent || "")).toLowerCase();
      if (!hay.includes(f.q.toLowerCase())) return false;
    }
    return true;
  });

  document.getElementById("tab-voc").innerHTML = headerBar + \`
    <div class="panel" style="padding:14px 16px;">
      <div style="display:flex; flex-wrap:wrap; align-items:center; justify-content:space-between; gap:10px;">
        <div style="font-size:12.5px; font-weight:700;">📅 지정 날짜 Gmail 수집 (<code>sizeryoun@gmail.com</code> · 중복 자동 제외)</div>
        <div style="display:flex; flex-wrap:wrap; gap:8px; align-items:center;">
          <input class="ctrl" id="poll-from" type="date" value="\${esc(pr.fromDate)}" style="padding:6px 9px;" />
          <span style="color:var(--muted);">~</span>
          <input class="ctrl" id="poll-to" type="date" value="\${esc(pr.toDate)}" style="padding:6px 9px;" />
          <select class="ctrl" id="poll-max" style="padding:6px 9px;">
            <option value="10" \${pr.maxResults===10?'selected':''}>최대 10건</option>
            <option value="20" \${pr.maxResults===20?'selected':''}>최대 20건</option>
            <option value="50" \${pr.maxResults===50?'selected':''}>최대 50건</option>
          </select>
          <label style="font-size:12px; display:flex; align-items:center; gap:4px; cursor:pointer;">
            <input type="checkbox" id="poll-include-read" \${pr.includeRead?'checked':''} /> 읽은 메일 포함
          </label>
          <button class="btn primary sm" onclick="runDateRangePoll()">📥 지정 기간 수집</button>
        </div>
      </div>
    </div>

    <div class="panel">
      <div class="filter-bar">
        <input class="ctrl" style="flex:1; min-width:200px;" placeholder="티켓 ID, 원문, 번역, 컴포넌트, 이메일 검색..." value="\${esc(f.q)}" oninput="state.filters.q=this.value; renderVoc();" />
        <select class="ctrl" onchange="state.filters.status=this.value; renderVoc();">
          <option value="ALL">전체 상태</option>
          \${Object.entries(STATUS_LABELS).map(([k,v]) => \`<option value="\${k}" \${f.status===k?"selected":""}>\${v}</option>\`).join("")}
        </select>
        <select class="ctrl" onchange="state.filters.source=this.value; renderVoc();">
          <option value="ALL">전체 채널</option>
          \${["GMAIL","PLAY_REVIEW","IN_APP_FEEDBACK","CRASHLYTICS","TELEGRAM","OPS_CONSOLE"].map(s => \`<option value="\${s}" \${f.source===s?"selected":""}>\${s}</option>\`).join("")}
        </select>
        <select class="ctrl" onchange="state.filters.lang=this.value; renderVoc();">
          <option value="ALL">전체 언어</option>
          \${Object.entries(LANG_NAMES).map(([k,v]) => \`<option value="\${k}" \${f.lang===k?"selected":""}>\${v}</option>\`).join("")}
        </select>
        <select class="ctrl" onchange="state.filters.category=this.value; renderVoc();">
          <option value="ALL">개발+CS 전체</option>
          <option value="DEV" \${f.category==="DEV"?"selected":""}>개발/버그 (DEV)</option>
          <option value="CS" \${f.category==="CS"?"selected":""}>CS/문의</option>
          <option value="INQUIRY" \${f.category==="INQUIRY"?"selected":""}>일반 문의</option>
        </select>
      </div>
      <div style="font-size:12px; color:var(--muted); margin-bottom:12px;">검색 결과: <strong>\${filtered.length}건</strong></div>
      \${filtered.length ? filtered.map((t) => {
        const lang = t.lang || "ko";
        const needsKo = lang !== "ko";
        return \`<div class="ticket-card">
          <div class="ticket-top">
            <div style="display:flex; flex-wrap:wrap; align-items:center; gap:6px;">
              <strong>\${esc(t.id)}</strong>
              <span class="badge \${statusBadgeClass(t.status)}">\${esc(STATUS_LABELS[t.status] || t.status)}</span>
              <span class="badge b-blue">\${esc(t.source)}</span>
              <span class="badge b-purple">\${esc(LANG_NAMES[lang] || lang.toUpperCase())}</span>
              <span class="badge b-muted">\${esc(t.category || "DEV")}</span>
              \${t.affectedComponent ? \`<span class="badge b-muted">\${esc(t.affectedComponent)}</span>\` : ""}
              \${t.groupedCount > 1 ? \`<span class="badge b-amber">유사 \${t.groupedCount}건 묶음</span>\` : ""}
            </div>
            <div style="font-size:11.5px; color:var(--muted);">\${esc(t.userContact || "익명")} · \${esc((t.updatedAt||"").replace("T"," ").slice(0,16))}</div>
          </div>

          <div class="quote-box orig">
            <div class="quote-label">원문 (\${esc(LANG_NAMES[lang] || lang)})</div>
            \${esc(t.rawFeedback)}
          </div>
          \${t.koTranslation && needsKo ? \`<div class="quote-box"><div class="quote-label">🇰🇷 한국어 번역</div>\${esc(t.koTranslation)}</div>\` : ""}
          \${t.requirementAnalysis ? \`<div class="meta-line">• <strong>요구사항 분석:</strong> \${esc(t.requirementAnalysis)}</div>\` : ""}
          \${t.proposedFix ? \`<div class="meta-line">• <strong>개선 방향:</strong> \${esc(t.proposedFix)}</div>\` : ""}
          \${t.adminReplySent ? \`<div class="meta-line" style="color:var(--mint-bright);">• <strong>발송된 답변:</strong> \${esc(t.adminReplySent.slice(0,180))}</div>\` : ""}
          \${t.prUrl ? \`<div class="meta-line">• <strong>PR:</strong> <a href="\${esc(t.prUrl)}" target="_blank" style="color:var(--blue)">\${esc(t.prUrl)}</a></div>\` : ""}

          <div class="btn-row">
            \${needsKo ? \`<button class="btn sm" onclick="translateTicket('\${esc(t.id)}')">🌐 한국어 번역</button>\` : ""}
            <button class="btn sm" onclick="openReplyModal('\${esc(t.id)}')">💬 다국어 답변 발송</button>
            <button class="btn sm" onclick="openTicketTelegramLogs('\${esc(t.id)}')">📨 텔레그램 진행</button>
            \${t.status === "TRIAGED" ? \`
              <button class="btn sm primary" onclick="ticketAction('\${esc(t.id)}','approve_fix')">🛠️ AI 수정 승인</button>
              <button class="btn sm amber" onclick="ticketAction('\${esc(t.id)}','hold')">⏸️ 보류</button>
              <button class="btn sm danger" onclick="ticketAction('\${esc(t.id)}','reject')">❌ 반려</button>
            \` : ""}
            \${t.status === "ON_HOLD" ? \`<button class="btn sm primary" onclick="ticketAction('\${esc(t.id)}','release_hold')">▶️ 보류 해제</button>\` : ""}
            \${t.status === "TESTED_INTERNAL" ? \`<button class="btn sm primary" onclick="ticketAction('\${esc(t.id)}','approve_release')">🚀 배포 승인</button>\` : ""}
          </div>
        </div>\`;
      }).join("") : '<div class="empty">조건에 맞는 VOC/버그 티켓이 없습니다. 상단 날짜 범위에서 [📥 지정 기간 수집]을 눌러 보세요.</div>'}
    </div>
  \`;
}

/* ===========================
   6. DETAIL SCREEN: AI REPORTS
   =========================== */
function renderReports() {
  const reports = state.reports || [];
  const active = reports.find((r) => r.id === state.selectedReportId) || reports[0] || null;
  if (active && !state.selectedReportId) state.selectedReportId = active.id;

  document.getElementById("tab-reports").innerHTML = \`
    <div class="panel" style="display:flex; flex-wrap:wrap; justify-content:space-between; align-items:center; gap:10px;">
      <div>
        <strong>✨ AI 종합 리포트 생성</strong>
        <div style="font-size:12px; color:var(--muted);">선택한 기간의 글로벌 VOC·버그를 AI가 종합 요약하고 우선순위 개선 방안을 도출합니다.</div>
      </div>
      <div style="display:flex; gap:8px; flex-wrap:wrap;">
        <button class="btn primary" onclick="generateReport('WEEKLY', 7)">주간 리포트 (최근 7일)</button>
        <button class="btn" onclick="generateReport('MONTHLY', 30)">월간 리포트 (최근 30일)</button>
        <button class="btn" onclick="generateReport('CUSTOM', 0)">전체 누적 종합</button>
      </div>
    </div>

    <div class="report-layout">
      <div class="panel">
        <h2>📚 리포트 히스토리 (\${reports.length})</h2>
        \${reports.length ? reports.map((r) => \`
          <div class="report-item \${active && active.id === r.id ? 'active' : ''}" onclick="selectReport('\${esc(r.id)}')">
            <div style="font-weight:800; font-size:13px;">\${esc(r.periodLabel)}</div>
            <div style="font-size:11.5px; color:var(--muted); margin-top:3px;">
              \${esc(r.id)} · 총 \${r.stats.total}건 (해결 \${r.stats.resolvedRatePct}%)
            </div>
          </div>
        \`).join("") : '<div class="empty">아직 생성된 리포트가 없습니다.</div>'}
      </div>

      <div class="panel">
        \${active ? \`
          <div style="display:flex; justify-content:space-between; align-items:center; flex-wrap:wrap; gap:8px; margin-bottom:12px;">
            <div>
              <h2 style="margin:0;">\${esc(active.periodLabel)}</h2>
              <div style="font-size:12px; color:var(--muted);">기간: \${esc(active.rangeStart)} ~ \${esc(active.rangeEnd)} · 생성: \${esc(active.createdBy)}</div>
            </div>
            <button class="btn sm" onclick="downloadReportMd('\${esc(active.id)}')">⬇️ Markdown 다운로드</button>
          </div>
          <div class="quote-box"><div class="quote-label">핵심 요약 (Executive Summary)</div>\${esc(active.executiveSummary)}</div>
          <div class="grid-2" style="margin-top:14px;">
            <div>
              <h3 style="font-size:13.5px; margin:0 0 8px;">🐞 주요 버그 TOP 5</h3>
              \${active.topBugs.length ? active.topBugs.map(b => \`
                <div style="padding:8px 10px; border-radius:10px; background:var(--panel-2); border:1px solid var(--border); margin-bottom:6px; font-size:12.5px;">
                  <span class="badge \${b.severity==='P0'?'b-red':b.severity==='P1'?'b-amber':'b-blue'}">\${esc(b.severity)}</span>
                  <strong>\${esc(b.title)}</strong>
                  <div style="font-size:11.5px; color:var(--muted);">\${esc(b.component)} · \${b.count}건 · \${esc(b.statusSummary)}</div>
                </div>
              \`).join("") : '<div class="empty" style="padding:14px;">주요 버그 없음</div>'}
            </div>
            <div>
              <h3 style="font-size:13.5px; margin:0 0 8px;">💡 글로벌 개선 요청 클러스터</h3>
              \${active.featureClusters.length ? active.featureClusters.map(fc => \`
                <div style="padding:8px 10px; border-radius:10px; background:var(--panel-2); border:1px solid var(--border); margin-bottom:6px; font-size:12.5px;">
                  <strong>\${esc(fc.topic)}</strong> <span class="badge b-mint">\${fc.count}건</span>
                  <div style="font-size:11.5px; color:var(--muted);">"\${esc(fc.sampleQuote)}"</div>
                </div>
              \`).join("") : '<div class="empty" style="padding:14px;">클러스터 없음</div>'}
            </div>
          </div>

          <h3 style="font-size:14px; margin:16px 0 8px;">🚀 우선순위 개선 방안 로드맵</h3>
          <div style="overflow-x:auto;">
            <table class="tbl">
              <thead><tr><th>우선</th><th>개선 과제</th><th>영역</th><th>실행 방안</th><th>티켓 연동</th></tr></thead>
              <tbody>
                \${active.improvementRoadmap.length ? active.improvementRoadmap.map(a => \`
                  <tr>
                    <td><span class="badge \${a.priority==='P0'?'b-red':a.priority==='P1'?'b-amber':'b-blue'}">\${esc(a.priority)}</span></td>
                    <td><strong>\${esc(a.title)}</strong><div style="font-size:11px;color:var(--muted);">영향:\${esc(a.impact)} · 난이도:\${esc(a.effort)}</div></td>
                    <td>\${esc(a.component)}</td>
                    <td style="font-size:12px;">\${esc(a.actionPlan)}</td>
                    <td>
                      \${a.convertedTicketId
                        ? \`<span class="badge b-mint">등록됨 (\${esc(a.convertedTicketId)})</span>\`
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

/* ===========================
   7. DETAIL SCREEN: AI OPS & AUDIT LOGS
   =========================== */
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
        <h2>✅ Phase 1~2 적용 완료 & Phase 3 로드맵</h2>
        <div class="meta-line">• <strong>Phase 1 (완료):</strong> 글로벌 VOC · 6개국어 번역/답변 · AI 종합 리포트 · 연도별 비교</div>
        <div class="meta-line">• <strong>Phase 2 (완료):</strong> 그래프 중심 대시보드→상세 드릴다운 · 다각적 사용자 360° · 전환/이탈 AI 인사이트 · 재무/Play 15%/ROAS/CSV</div>
        <div class="meta-line">• <strong>Phase 3 (예정):</strong> 6개국어 원격 인앱 공지 배너 · Google Play RTDN 자동 매출 원장 연동</div>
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

/* ===========================
   8. DETAIL SCREEN: REMOTE APP CONTROL CENTER (PHASE 3)
   =========================== */
async function loadControlDetail() {
  state.controlData = await apiFetch("/api/admin/control");
  renderControlDetail();
}

function renderControlDetail() {
  const d = state.controlData;
  if (!d) {
    document.getElementById("tab-control").innerHTML = '<div class="empty">앱 원격 통제 설정을 불러오는 중...</div>';
    return;
  }
  const cfg = d.config;
  const ks = cfg.killSwitches || {};
  const history = d.history || [];
  const anns = d.announcements || [];
  const passes = d.compPasses || [];
  const maint6 = state.maintDraft6 || cfg.maintenanceMessages || {};
  const ann6 = state.annDraft6 || { titles: {}, bodies: {}, ctaLabels: {} };
  const view = state.subTabs.control || "switches";
  const activeAnnCnt = anns.filter(a => a.active).length;
  const activeVipCnt = passes.filter(p => p.active && Date.parse(p.expiresAt) > Date.now()).length;

  const headerBar = \`
    <div class="subtab-bar">
      <div class="subtab-pills">
        <button class="subtab-btn \${view==='switches'?'active':''}" onclick="setSubTab('control','switches')">⚡ 점검 · 버전 · 킬스위치</button>
        <button class="subtab-btn \${view==='announcements'?'active':''}" onclick="setSubTab('control','announcements')">📢 6개국어 공지 (\${activeAnnCnt}/\${anns.length})</button>
        <button class="subtab-btn \${view==='vip'?'active':''}" onclick="setSubTab('control','vip')">🎁 VIP 이용권 · ⏪ 롤백 (\${activeVipCnt})</button>
      </div>
      <span class="badge \${cfg.maintenanceMode?'b-red':'b-mint'}">v\${cfg.version} · \${cfg.maintenanceMode ? "점검 ON" : "정상 운영"}</span>
    </div>
  \`;

  if (view === "announcements") {
    document.getElementById("tab-control").innerHTML = headerBar + \`
      <div class="panel">
        <h2>📢 글로벌 6개국어 원격 공지 · 이벤트 배너 작성</h2>
        <div style="display:grid; grid-template-columns:repeat(auto-fit, minmax(150px, 1fr)); gap:8px; margin-bottom:8px;">
          <select class="ctrl" id="ann-style"><option value="BANNER">홈 상단 띠 배너</option><option value="MODAL">실행 시 팝업 모달</option></select>
          <select class="ctrl" id="ann-seg"><option value="ALL">전체 사용자</option><option value="TRIAL">무료체험자만</option><option value="PAID">유료구독자만</option><option value="FREE">미가입/만료만</option></select>
          <select class="ctrl" id="ann-lang"><option value="ALL">전체 6개국어</option><option value="ko">한국어만</option><option value="en">영어만</option><option value="ja">일본어만</option><option value="es">스페인어만</option><option value="zh">중국어만</option><option value="fr">프랑스어만</option></select>
          <input class="ctrl" id="ann-cta-url" placeholder="이동 링크 URL (선택)" />
        </div>
        <div style="display:grid; grid-template-columns:1fr 1fr; gap:8px; margin-bottom:8px;">
          <input class="ctrl" id="ann-title-ko" placeholder="한국어 공지 제목 (예: 신규 루미프렌즈 출시!)" value="\${esc(ann6.titles?.ko || '')}" />
          <input class="ctrl" id="ann-cta-ko" placeholder="버튼 문구 (선택, 예: 자세히 보기)" value="\${esc(ann6.ctaLabels?.ko || '')}" />
        </div>
        <textarea class="ctrl" id="ann-body-ko" rows="2" style="width:100%; margin-bottom:8px;" placeholder="한국어 공지 본문 입력 후 [✨ AI 6개국어 자동 번역]을 누르세요.">\${esc(ann6.bodies?.ko || '')}</textarea>
        <div style="display:flex; flex-wrap:wrap; gap:8px; margin-bottom:10px;">
          <button class="btn" onclick="autoTranslateAnnouncement()">✨ AI 6개국어 자동 번역 미리보기</button>
          <button class="btn primary" onclick="publishAnnouncement()">📢 원격 공지 즉시 게시</button>
        </div>
        \${ann6.titles?.en || ann6.bodies?.en ? \`
          <div style="background:var(--panel-2); border:1px solid var(--border); border-radius:12px; padding:10px; font-size:11.5px;">
            <div style="font-weight:700; color:var(--mint-bright); margin-bottom:4px;">🌐 AI 6개국어 번역 미리보기</div>
            \${["en","ja","es","zh","fr"].map(l => \`<div><strong>[\${l.toUpperCase()}]</strong> \${esc(ann6.titles?.[l] || "")} — \${esc(ann6.bodies?.[l] || "")}</div>\`).join("")}
          </div>
        \` : ""}
      </div>

      <div class="panel">
        <h2>📋 등록된 원격 공지 상세 리스트 (\${anns.length}건)</h2>
        <div style="overflow-x:auto;">
          <table class="tbl">
            <thead><tr><th>상태</th><th>유형/대상</th><th>제목 · 내용 (KO)</th><th>등록일</th><th>관리</th></tr></thead>
            <tbody>
              \${anns.length ? anns.map(a => \`
                <tr>
                  <td><span class="badge \${a.active?'b-mint':'b-muted'}">\${a.active ? "게시 중" : "중지됨"}</span></td>
                  <td><span class="badge b-blue">\${esc(a.style)}</span> <span class="badge b-purple">\${esc(a.targetSegment)}</span> <span class="badge b-muted">\${esc((a.targetLangs||["ALL"]).join(","))}</span></td>
                  <td><strong>\${esc(a.titles?.ko || "-")}</strong><div style="font-size:11.5px;color:var(--muted);">\${esc((a.bodies?.ko || "").slice(0,120))}</div></td>
                  <td style="font-size:11.5px;color:var(--muted);white-space:nowrap;">\${esc((a.createdAt||"").replace("T"," ").slice(0,16))}</td>
                  <td style="white-space:nowrap;">
                    <button class="btn sm" onclick="toggleAnnouncement('\${esc(a.id)}', \${!a.active})">\${a.active ? "중지" : "게시"}</button>
                    <button class="btn sm danger" onclick="deleteAnnouncement('\${esc(a.id)}')">삭제</button>
                  </td>
                </tr>
              \`).join("") : '<tr><td colspan="5" class="empty">등록된 원격 공지가 없습니다.</td></tr>'}
            </tbody>
          </table>
        </div>
      </div>
    \`;
    return;
  }

  if (view === "vip") {
    document.getElementById("tab-control").innerHTML = headerBar + \`
      <div class="grid-2">
        <div class="panel">
          <h2>🎁 VIP · 테스터 · CS 보상 이용권 부여</h2>
          <div style="display:grid; grid-template-columns:2fr 1fr; gap:8px; margin-bottom:8px;">
            <input class="ctrl" id="vip-email" type="email" placeholder="대상 Google 이메일" />
            <input class="ctrl" id="vip-days" type="number" value="30" placeholder="기간(일)" />
          </div>
          <div style="display:flex; gap:8px; margin-bottom:12px;">
            <input class="ctrl" id="vip-reason" style="flex:1;" placeholder="사유 (예: 리뷰어 체험단 / CS 장애 보상)" />
            <button class="btn primary" onclick="grantCompPass()">🎁 이용권 부여</button>
          </div>
          <div style="overflow-x:auto;">
            <table class="tbl">
              <thead><tr><th>대상</th><th>만료일</th><th>사유</th><th>관리</th></tr></thead>
              <tbody>
                \${passes.length ? passes.map(p => {
                  const live = p.active && Date.parse(p.expiresAt) > Date.now();
                  return \`<tr>
                    <td><strong>\${esc(p.targetEmail || p.targetUid)}</strong></td>
                    <td style="font-size:11.5px;white-space:nowrap;">\${esc((p.expiresAt||"").slice(0,10))} (\${p.days}일)</td>
                    <td style="font-size:11.5px;color:var(--muted);">\${esc(p.reason)}</td>
                    <td>
                      \${live
                        ? \`<button class="btn sm danger" onclick="revokeCompPass('\${esc(p.id)}')">회수</button>\`
                        : '<span class="badge b-muted">종료/회수</span>'}
                    </td>
                  </tr>\`;
                }).join("") : '<tr><td colspan="4" class="empty">부여된 VIP/CS 이용권이 없습니다.</td></tr>'}
              </tbody>
            </table>
          </div>
        </div>

        <div class="panel">
          <h2>⏪ 설정 변경 이력 & 1-Click 즉시 롤백</h2>
          <div style="overflow-x:auto;">
            <table class="tbl">
              <thead><tr><th>백업 시점</th><th>이전 버전 요약</th><th>복구</th></tr></thead>
              <tbody>
                \${history.length ? history.slice(0, 12).map(h => \`
                  <tr>
                    <td style="font-size:11.5px;white-space:nowrap;">\${esc((h.savedAt||"").replace("T"," ").slice(0,16))}<div style="color:var(--muted);">\${esc(h.savedBy)}</div></td>
                    <td style="font-size:11.5px;">
                      <strong>v\${h.config?.version}</strong> · \${esc(h.changeNote || "-")}<br/>
                      <span style="color:var(--muted);">점검:\${h.config?.maintenanceMode?"ON":"OFF"} · 최소v:\${h.config?.minVersionCode||0} · AI한도:\${h.config?.dailyCloudAiLimit??30}</span>
                    </td>
                    <td><button class="btn sm amber" onclick="rollbackConfig('\${esc(h.id)}')">⏪ 롤백</button></td>
                  </tr>
                \`).join("") : '<tr><td colspan="3" class="empty">아직 백업된 변경 이력이 없습니다.</td></tr>'}
              </tbody>
            </table>
          </div>
        </div>
      </div>
    \`;
    return;
  }

  // Default Sub-tab: Switches & Version Gate
  document.getElementById("tab-control").innerHTML = headerBar + \`
    <div class="kpi-grid">
      <div class="kpi"><div class="k-label">원격 설정 버전</div><div class="k-val" style="color:var(--mint-bright)">v\${cfg.version}</div><div class="k-sub">\${esc((cfg.updatedAt||"").replace("T"," ").slice(0,16))} · \${esc(cfg.updatedBy)}</div></div>
      <div class="kpi"><div class="k-label">긴급 점검 모드</div><div class="k-val" style="color:\${cfg.maintenanceMode?'var(--red)':'var(--mint)'}">\${cfg.maintenanceMode ? "점검 ON" : "정상 운영"}</div><div class="k-sub">Fail-Open 오프라인 보호</div></div>
      <div class="kpi"><div class="k-label">최소 / 권장 버전코드</div><div class="k-val">\${cfg.minVersionCode} / \${cfg.recommendedVersionCode}</div><div class="k-sub">0 = 게이트 비활성화</div></div>
      <div class="kpi"><div class="k-label">클라우드 AI 일일 한도</div><div class="k-val" style="color:var(--blue)">\${cfg.dailyCloudAiLimit === 0 ? "무제한" : cfg.dailyCloudAiLimit + "회/일"}</div><div class="k-sub">초과 시 로컬 코치 전환</div></div>
    </div>

    <div class="panel">
      <h2>🎛️ 긴급 점검 · 버전 게이트 · 기능 킬스위치 · AI 한도</h2>
      <div style="font-size:12px; color:var(--muted); margin-bottom:12px;">
        ⚠️ 저장 시 전 세계 앱 실행 시(최대 3분 이내) 반영되며, <strong>클라우드 AI 킬스위치</strong>는 서버에서 즉시 차단됩니다.
      </div>
      <div class="grid-2">
        <div style="background:var(--panel-2); border:1px solid var(--border); border-radius:14px; padding:14px;">
          <div style="font-weight:800; font-size:13.5px; margin-bottom:10px;">🚀 버전 업데이트 통제 & 긴급 점검</div>
          <div style="display:grid; grid-template-columns:1fr 1fr; gap:8px; margin-bottom:8px; font-size:12px;">
            <label>최소 필수 버전코드 (강제)<input class="ctrl" id="rc-min-ver" type="number" style="width:100%;margin-top:3px;" value="\${cfg.minVersionCode}" /></label>
            <label>권장 업데이트 버전코드<input class="ctrl" id="rc-rec-ver" type="number" style="width:100%;margin-top:3px;" value="\${cfg.recommendedVersionCode}" /></label>
          </div>
          <label style="display:block; font-size:12px; margin-bottom:8px;">Google Play 스토어 URL
            <input class="ctrl" id="rc-play-url" style="width:100%;margin-top:3px;" value="\${esc(cfg.playStoreUrl || '')}" />
          </label>
          <label style="display:flex; align-items:center; gap:8px; font-size:13px; font-weight:700; margin:10px 0 6px; cursor:pointer;">
            <input type="checkbox" id="rc-maint" \${cfg.maintenanceMode ? "checked" : ""} />
            <span style="color:\${cfg.maintenanceMode?'var(--red)':'var(--text)'}">🚨 긴급 점검 모드 활성화</span>
          </label>
          <div style="display:flex; gap:6px; align-items:center; margin-bottom:6px;">
            <input class="ctrl" id="rc-maint-ko" style="flex:1;" placeholder="점검 안내 문구 (한국어)" value="\${esc(maint6.ko || '')}" />
            <button class="btn sm" onclick="autoTranslateMaint()">✨ 6개국어 번역</button>
          </div>
          <div style="font-size:11px; color:var(--muted);">EN: \${esc((maint6.en||"").slice(0,80))} · JA: \${esc((maint6.ja||"").slice(0,60))}</div>
        </div>

        <div style="background:var(--panel-2); border:1px solid var(--border); border-radius:14px; padding:14px;">
          <div style="font-weight:800; font-size:13.5px; margin-bottom:10px;">⚡ 기능 킬스위치 (체크 해제 시 원격 비활성화)</div>
          <div style="display:flex; flex-direction:column; gap:8px; font-size:13px;">
            <label style="display:flex; align-items:center; justify-content:space-between; padding:7px 10px; background:var(--panel); border-radius:10px; border:1px solid var(--border); cursor:pointer;">
              <span>🤖 Lumi 클라우드 AI 채팅 (서버+앱 즉시 차단)</span>
              <input type="checkbox" id="ks-cloud-ai" \${ks.enableLumiCloudChat !== false ? "checked" : ""} />
            </label>
            <label style="display:flex; align-items:center; justify-content:space-between; padding:7px 10px; background:var(--panel); border-radius:10px; border:1px solid var(--border); cursor:pointer;">
              <span>❄️ 글로벌 눈송이 응원 전송</span>
              <input type="checkbox" id="ks-cheer" \${ks.enableGlobalCheer !== false ? "checked" : ""} />
            </label>
            <label style="display:flex; align-items:center; justify-content:space-between; padding:7px 10px; background:var(--panel); border-radius:10px; border:1px solid var(--border); cursor:pointer;">
              <span>🫧 눈먼지 외출모드 실행</span>
              <input type="checkbox" id="ks-outing" \${ks.enableOutingMode !== false ? "checked" : ""} />
            </label>
            <label style="display:flex; align-items:center; justify-content:space-between; padding:7px 10px; background:var(--panel); border-radius:10px; border:1px solid var(--border); cursor:pointer;">
              <span>💬 이탈 사유 1-Tap 설문</span>
              <input type="checkbox" id="ks-churn" \${ks.enableChurnSurvey !== false ? "checked" : ""} />
            </label>
            <label style="display:flex; align-items:center; justify-content:space-between; gap:10px; font-size:12.5px; margin-top:4px;">
              <span>🛡️ 1인당 일일 클라우드 AI 질문 한도 (0=무제한)</span>
              <input class="ctrl" id="rc-ai-limit" type="number" style="width:90px;" value="\${cfg.dailyCloudAiLimit ?? 30}" />
            </label>
          </div>
        </div>
      </div>

      <div style="display:flex; flex-wrap:wrap; gap:8px; margin-top:12px; align-items:center;">
        <input class="ctrl" id="rc-change-note" style="flex:1; min-width:220px;" placeholder="변경 사유 메모 (예: v0.9.30 긴급 버그 패치 강제 업데이트)" />
        <button class="btn primary" onclick="saveRemoteConfigWithConfirm()">🛡️ 영향 확인 후 원격 설정 반영</button>
      </div>
    </div>
  \`;
}

window.autoTranslateMaint = async () => {
  const ko = document.getElementById("rc-maint-ko").value.trim();
  if (!ko) { showToast("한국어 점검 문구를 먼저 입력하세요."); return; }
  try {
    showToast("🌐 점검 안내 6개국어 번역 중...");
    const res = await apiFetch("/api/admin/control/translate-6lang", { method: "POST", body: JSON.stringify({ bodyKo: ko }) });
    state.maintDraft6 = res.bodies || { ko };
    renderControlDetail();
    showToast("✅ 점검 안내 6개국어 번역 완료");
  } catch (err) { showToast("❌ " + err.message); }
};

window.saveRemoteConfigWithConfirm = async () => {
  const minVersionCode = Number(document.getElementById("rc-min-ver").value || 0);
  const recommendedVersionCode = Number(document.getElementById("rc-rec-ver").value || 0);
  const playStoreUrl = document.getElementById("rc-play-url").value.trim();
  const maintenanceMode = document.getElementById("rc-maint").checked;
  const maintKo = document.getElementById("rc-maint-ko").value.trim();
  const dailyCloudAiLimit = Number(document.getElementById("rc-ai-limit").value || 0);
  const changeNote = document.getElementById("rc-change-note").value.trim() || "원격 통제 설정 업데이트";
  const killSwitches = {
    enableLumiCloudChat: document.getElementById("ks-cloud-ai").checked,
    enableGlobalCheer: document.getElementById("ks-cheer").checked,
    enableOutingMode: document.getElementById("ks-outing").checked,
    enableChurnSurvey: document.getElementById("ks-churn").checked
  };
  const summary = [
    \`• 긴급 점검 모드: \${maintenanceMode ? "ON (주의!)" : "OFF"}\`,
    \`• 최소 필수 버전코드: \${minVersionCode} / 권장: \${recommendedVersionCode}\`,
    \`• 킬스위치: AI=\${killSwitches.enableLumiCloudChat?"ON":"OFF"}, 응원=\${killSwitches.enableGlobalCheer?"ON":"OFF"}, 외출=\${killSwitches.enableOutingMode?"ON":"OFF"}, 이탈설문=\${killSwitches.enableChurnSurvey?"ON":"OFF"}\`,
    \`• 일일 AI 한도: \${dailyCloudAiLimit === 0 ? "무제한" : dailyCloudAiLimit + "회/일"}\`
  ].join("\\n");
  if (!confirm("⚠️ 아래 설정을 전체 글로벌 사용자에게 즉시 반영하시겠습니까?\\n(이전 설정은 1-Click 롤백 스냅샷으로 자동 백업됩니다)\\n\\n" + summary)) {
    return;
  }
  const maintenanceMessages = { ...(state.controlData?.config?.maintenanceMessages || {}), ...(state.maintDraft6 || {}), ...(maintKo ? { ko: maintKo } : {}) };
  try {
    await apiFetch("/api/admin/control/config", {
      method: "POST",
      body: JSON.stringify({ minVersionCode, recommendedVersionCode, playStoreUrl, maintenanceMode, maintenanceMessages, killSwitches, dailyCloudAiLimit, changeNote })
    });
    state.maintDraft6 = null;
    showToast("✅ 원격 통제 설정이 반영되었습니다.");
    await Promise.all([loadControlDetail(), refreshAll()]);
  } catch (err) { showToast("❌ " + err.message); }
};

window.rollbackConfig = async (snapshotId) => {
  if (!confirm("이전 스냅샷(" + snapshotId + ")으로 즉시 롤백하시겠습니까?")) return;
  try {
    await apiFetch("/api/admin/control/rollback", { method: "POST", body: JSON.stringify({ snapshotId }) });
    showToast("⏪ 1-Click 롤백 복구 완료");
    await Promise.all([loadControlDetail(), refreshAll()]);
  } catch (err) { showToast("❌ " + err.message); }
};

window.autoTranslateAnnouncement = async () => {
  const titleKo = document.getElementById("ann-title-ko").value.trim();
  const bodyKo = document.getElementById("ann-body-ko").value.trim();
  const ctaKo = document.getElementById("ann-cta-ko").value.trim();
  if (!titleKo && !bodyKo) { showToast("한국어 제목 또는 본문을 입력해 주세요."); return; }
  try {
    showToast("✨ AI가 6개국어로 번역 중...");
    const res = await apiFetch("/api/admin/control/translate-6lang", {
      method: "POST",
      body: JSON.stringify({ titleKo, bodyKo, ctaKo })
    });
    state.annDraft6 = { titles: res.titles || { ko: titleKo }, bodies: res.bodies || { ko: bodyKo }, ctaLabels: res.ctaLabels || { ko: ctaKo } };
    renderControlDetail();
    showToast("✅ 6개국어 번역 미리보기 완료");
  } catch (err) { showToast("❌ " + err.message); }
};

window.publishAnnouncement = async () => {
  const titleKo = document.getElementById("ann-title-ko").value.trim();
  const bodyKo = document.getElementById("ann-body-ko").value.trim();
  const ctaKo = document.getElementById("ann-cta-ko").value.trim();
  if (!titleKo && !bodyKo) { showToast("공지 제목 또는 본문을 입력해 주세요."); return; }
  const style = document.getElementById("ann-style").value;
  const targetSegment = document.getElementById("ann-seg").value;
  const targetLang = document.getElementById("ann-lang").value;
  const ctaUrl = document.getElementById("ann-cta-url").value.trim();

  const titles = { ...(state.annDraft6?.titles || {}), ko: titleKo };
  const bodies = { ...(state.annDraft6?.bodies || {}), ko: bodyKo };
  const ctaLabels = ctaKo ? { ...(state.annDraft6?.ctaLabels || {}), ko: ctaKo } : undefined;
  try {
    await apiFetch("/api/admin/control/announcements", {
      method: "POST",
      body: JSON.stringify({ active: true, style, targetSegment, targetLangs: [targetLang], titles, bodies, ctaUrl, ctaLabels })
    });
    state.annDraft6 = { titles: {}, bodies: {}, ctaLabels: {} };
    showToast("📢 글로벌 원격 공지가 게시되었습니다.");
    await Promise.all([loadControlDetail(), refreshAll()]);
  } catch (err) { showToast("❌ " + err.message); }
};

window.toggleAnnouncement = async (id, active) => {
  try {
    await apiFetch("/api/admin/control/announcements/" + encodeURIComponent(id), {
      method: "PATCH",
      body: JSON.stringify({ active })
    });
    showToast(active ? "✅ 공지 게시 재개" : "⏸️ 공지 중지됨");
    await Promise.all([loadControlDetail(), refreshAll()]);
  } catch (err) { showToast("❌ " + err.message); }
};

window.deleteAnnouncement = async (id) => {
  try {
    await apiFetch("/api/admin/control/announcements/" + encodeURIComponent(id), { method: "DELETE" });
    showToast("🗑️ 공지 삭제 완료");
    await Promise.all([loadControlDetail(), refreshAll()]);
  } catch (err) { showToast("❌ " + err.message); }
};

window.grantCompPass = async () => {
  const targetEmail = document.getElementById("vip-email").value.trim();
  const days = Number(document.getElementById("vip-days").value || 30);
  const reason = document.getElementById("vip-reason").value.trim() || "VIP / CS 지원 이용권";
  if (!targetEmail) { showToast("대상 이메일을 입력해 주세요."); return; }
  try {
    await apiFetch("/api/admin/control/comp-passes", {
      method: "POST",
      body: JSON.stringify({ targetEmail, days, reason })
    });
    showToast("🎁 VIP Pro 이용권이 부여되었습니다.");
    await Promise.all([loadControlDetail(), refreshAll()]);
  } catch (err) { showToast("❌ " + err.message); }
};

window.revokeCompPass = async (id) => {
  try {
    await apiFetch("/api/admin/control/comp-passes/" + encodeURIComponent(id), { method: "DELETE" });
    showToast("🔒 이용권이 회수되었습니다.");
    await Promise.all([loadControlDetail(), refreshAll()]);
  } catch (err) { showToast("❌ " + err.message); }
};

/* ===========================
   NAVIGATION & BOOTSTRAP
   =========================== */
function renderActiveTab() {
  const titles = {
    overview: ["종합 대시보드", "글로벌 사용자 · 다각적 사용 패턴 · 전환/이탈 · 재무 · 원격 통제 · VOC를 한눈에 보고 클릭해 상세 화면으로 이동합니다"],
    control: ["앱 원격 통제 · 6개국어 공지 센터", "버전 게이트 · 4대 기능 킬스위치 · AI 비용 한도 · 6개국어 원격 공지 · VIP 이용권 · 1-Click 롤백"],
    users: ["글로벌 사용자 · 다각적 사용 패턴 상세", "6개국어·국가·구독·기능 활용도·접근성·AI 호환성 및 사용자 360° 프로파일"],
    churn: ["전환율 · 이탈 사유 & AI 인사이트 상세", "무료→유료 전환 퍼널과 1-Tap 해지/초기화 사유 기반 그로스 개선안"],
    finance: ["재무 · 수익 · 지출 · ROAS 상세", "MRR/ARR · Google Play 15% 수수료 순정산 · 지출 원장 · ROAS 시뮬레이터 · CSV 내보내기"],
    voc: ["통합 VOC · 버그함 상세", "Play 리뷰 · Gmail · 인앱 피드백 · Crashlytics 원스톱 처리"],
    reports: ["AI 종합 리포트 & 개선 로드맵 상세", "기간별 글로벌 사용자 의견을 종합해 실행 가능한 개선 로드맵 수립"],
    aiops: ["AI Ops · 보안 · 감사 로그 상세", "DevAgent 안전 경계 및 관리자 작업 이력 관제"]
  };
  document.getElementById("page-title").textContent = titles[state.tab][0];
  document.getElementById("page-sub").textContent = titles[state.tab][1];

  const bc = document.getElementById("breadcrumb-row");
  if (state.tab === "overview") {
    bc.classList.remove("show");
  } else {
    bc.classList.add("show");
    document.getElementById("breadcrumb-current").textContent = titles[state.tab][0];
  }

  ["overview", "control", "users", "churn", "finance", "voc", "reports", "aiops"].forEach((t) => {
    document.getElementById("tab-" + t).style.display = t === state.tab ? "block" : "none";
  });
  document.querySelectorAll(".nav-btn[data-tab]").forEach((b) => {
    b.classList.toggle("active", b.dataset.tab === state.tab);
  });

  if (state.tab === "overview") renderOverview();
  if (state.tab === "control") { renderControlDetail(); loadControlDetail().catch((e) => showToast("❌ " + e.message)); }
  if (state.tab === "users") { renderUsersDetail(); loadUsersDetail().catch((e) => showToast("❌ " + e.message)); }
  if (state.tab === "churn") { renderChurnDetail(); loadChurnDetail().catch((e) => showToast("❌ " + e.message)); }
  if (state.tab === "finance") { renderFinanceDetail(); loadFinanceDetail().catch((e) => showToast("❌ " + e.message)); }
  if (state.tab === "voc") renderVoc();
  if (state.tab === "reports") renderReports();
  if (state.tab === "aiops") renderAiOps();
}

window.switchTab = (tab) => { state.tab = tab; window.scrollTo({ top: 0, behavior: "smooth" }); renderActiveTab(); };
window.setSubTab = (section, view) => {
  state.subTabs[section] = view;
  window.scrollTo({ top: 0, behavior: "smooth" });
  if (section === "users") renderUsersDetail();
  if (section === "churn") renderChurnDetail();
  if (section === "finance") renderFinanceDetail();
  if (section === "control") renderControlDetail();
  if (section === "voc") renderVoc();
};
window.openSection = (tab, subTab) => {
  if (subTab) state.subTabs[tab] = subTab;
  window.switchTab(tab);
};
window.selectReport = (id) => { state.selectedReportId = id; renderReports(); };
window.toggleCurrency = () => {
  state.currency = state.currency === "KRW" ? "USD" : "KRW";
  localStorage.setItem("irisfit_admin_currency", state.currency);
  document.getElementById("btn-currency").textContent = state.currency === "KRW" ? "₩ KRW" : "$ USD";
  if (state.tab === "overview") renderOverview();
  if (state.tab === "finance") renderFinanceDetail();
};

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
  const [ov, tk, rp, al, tg] = await Promise.all([
    apiFetch("/api/admin/overview?year=" + encodeURIComponent(state.selectedYear)),
    apiFetch("/api/admin/tickets"),
    apiFetch("/api/admin/reports"),
    apiFetch("/api/admin/audit-logs"),
    apiFetch("/api/admin/telegram-logs").catch(() => ({ logs: [] }))
  ]);
  state.overview = ov;
  state.tickets = tk.tickets || [];
  state.reports = rp.reports || [];
  state.auditLogs = al.logs || [];
  state.telegramLogs = tg.logs || [];

  const openCnt = state.tickets.filter((t) => ["TRIAGED", "ON_HOLD", "FIX_FAILED"].includes(t.status)).length;
  document.getElementById("nav-open-count").textContent = String(openCnt);
  document.getElementById("nav-report-count").textContent = String(state.reports.length);
  document.getElementById("nav-user-count").textContent = String(ov.userAnalytics?.totalUsers || 0);
  document.getElementById("nav-churn-count").textContent = String(ov.conversionSnapshot?.funnel?.churnEvents || 0);
  const ctrlSnap = ov.controlSnapshot || {};
  document.getElementById("nav-control-pill").textContent = ctrlSnap.maintenanceMode
    ? "점검ON"
    : ((ctrlSnap.activeAnnouncements || 0) > 0 ? ("공지 " + ctrlSnap.activeAnnouncements) : "정상");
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
document.getElementById("btn-currency").addEventListener("click", () => toggleCurrency());
document.getElementById("btn-currency").textContent = state.currency === "KRW" ? "₩ KRW" : "$ USD";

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
    showToast("✅ 번역 완료 — 내용을 확인한 뒤 발송하세요.");
  } catch (err) { showToast("❌ " + err.message); }
});

document.getElementById("btn-reply-send").addEventListener("click", async () => {
  const t = state.replyTicket;
  const replyText = document.getElementById("reply-final-input").value.trim();
  if (!t || !replyText) { showToast("발송할 답변 내용을 입력해 주세요."); return; }
  try {
    const res = await apiFetch(\`/api/admin/tickets/\${encodeURIComponent(t.id)}/reply\`, {
      method: "POST",
      body: JSON.stringify({ replyText })
    });
    document.getElementById("reply-modal").classList.remove("open");
    showToast("✅ 답변 발송 완료 (" + (res.detail || "OK") + ")");
    await refreshAll();
  } catch (err) { showToast("❌ " + err.message); }
});

refreshAll().catch(() => {});
</script>
</body>
</html>`;
}
