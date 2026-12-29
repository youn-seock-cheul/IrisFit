export function renderDashboardHtml(): string {
  return `<!DOCTYPE html>
<html lang="ko">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>IrisFit AI Ops · Orchestrator & Sub-Agent Monitor</title>
  <style>
    :root {
      --bg: #0b1020;
      --panel: #131a2e;
      --panel-2: #19223c;
      --border: #263253;
      --text: #e6ecff;
      --muted: #93a3c8;
      --accent: #5b8cff;
      --green: #32d583;
      --amber: #fdb022;
      --red: #f97066;
      --purple: #b692f6;
    }
    * { box-sizing: border-box; }
    body {
      margin: 0;
      font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, "Noto Sans KR", sans-serif;
      background: var(--bg);
      color: var(--text);
      line-height: 1.5;
    }
    header {
      display: flex;
      flex-wrap: wrap;
      justify-content: space-between;
      align-items: center;
      gap: 12px;
      padding: 18px 24px;
      border-bottom: 1px solid var(--border);
      background: var(--panel);
      position: sticky;
      top: 0;
      z-index: 10;
    }
    .brand { display: flex; align-items: center; gap: 10px; }
    .brand h1 { margin: 0; font-size: 18px; }
    .pill {
      display: inline-block;
      padding: 3px 10px;
      border-radius: 999px;
      font-size: 12px;
      font-weight: 600;
      background: rgba(50, 213, 131, 0.14);
      color: var(--green);
      border: 1px solid rgba(50, 213, 131, 0.35);
    }
    .controls { display: flex; align-items: center; gap: 10px; flex-wrap: wrap; }
    button {
      background: var(--panel-2);
      color: var(--text);
      border: 1px solid var(--border);
      border-radius: 8px;
      padding: 7px 12px;
      font-size: 13px;
      cursor: pointer;
    }
    button:hover { border-color: var(--accent); }
    button.primary { background: var(--accent); border-color: var(--accent); color: #fff; font-weight: 600; }
    main { max-width: 1180px; margin: 0 auto; padding: 20px; }
    .meta-bar {
      display: flex;
      flex-wrap: wrap;
      gap: 14px;
      font-size: 12px;
      color: var(--muted);
      margin-bottom: 16px;
    }
    .kpi-grid {
      display: grid;
      grid-template-columns: repeat(auto-fit, minmax(150px, 1fr));
      gap: 12px;
      margin-bottom: 22px;
    }
    .kpi {
      background: var(--panel);
      border: 1px solid var(--border);
      border-radius: 12px;
      padding: 14px;
    }
    .kpi .label { font-size: 12px; color: var(--muted); }
    .kpi .val { font-size: 26px; font-weight: 700; margin-top: 4px; }
    .ticket-list { display: flex; flex-direction: column; gap: 14px; }
    .card {
      background: var(--panel);
      border: 1px solid var(--border);
      border-radius: 14px;
      padding: 16px;
    }
    .card-head {
      display: flex;
      flex-wrap: wrap;
      justify-content: space-between;
      align-items: center;
      gap: 8px;
      margin-bottom: 10px;
    }
    .ticket-id { font-weight: 700; font-size: 15px; }
    .badge {
      padding: 3px 9px;
      border-radius: 999px;
      font-size: 11px;
      font-weight: 700;
      border: 1px solid var(--border);
      background: var(--panel-2);
    }
    .st-TRIAGED { color: var(--amber); border-color: rgba(253,176,34,0.4); }
    .st-FIX_APPROVED, .st-PR_CREATED, .st-TESTED_INTERNAL { color: var(--accent); border-color: rgba(91,140,255,0.45); }
    .st-RELEASE_APPROVED, .st-DEPLOYED, .st-COMPLETED { color: var(--green); border-color: rgba(50,213,131,0.45); }
    .st-REJECTED, .st-FIX_FAILED { color: var(--red); border-color: rgba(249,112,102,0.45); }
    .st-ON_HOLD { color: var(--purple); border-color: rgba(182,146,246,0.45); }
    .quote {
      background: var(--panel-2);
      border-left: 3px solid var(--accent);
      padding: 8px 12px;
      border-radius: 6px;
      font-size: 13px;
      margin: 8px 0 12px;
      white-space: pre-wrap;
    }
    .steps {
      display: grid;
      grid-template-columns: repeat(auto-fit, minmax(115px, 1fr));
      gap: 6px;
      margin: 10px 0 12px;
    }
    .step {
      padding: 6px 8px;
      border-radius: 8px;
      font-size: 11px;
      text-align: center;
      background: var(--panel-2);
      color: var(--muted);
      border: 1px solid var(--border);
    }
    .step.done { color: var(--green); border-color: rgba(50,213,131,0.4); background: rgba(50,213,131,0.08); }
    .step.active { color: var(--accent); border-color: var(--accent); background: rgba(91,140,255,0.12); font-weight: 700; }
    .agents-grid {
      display: grid;
      grid-template-columns: repeat(auto-fit, minmax(210px, 1fr));
      gap: 10px;
      margin-top: 10px;
      padding-top: 10px;
      border-top: 1px dashed var(--border);
    }
    .agent-box {
      background: var(--panel-2);
      border: 1px solid var(--border);
      border-radius: 10px;
      padding: 10px;
      font-size: 12px;
    }
    .agent-box h4 { margin: 0 0 4px; font-size: 12px; color: var(--accent); }
    a { color: #8cb4ff; text-decoration: none; }
    a:hover { text-decoration: underline; }
    .empty { text-align: center; padding: 48px 16px; color: var(--muted); background: var(--panel); border-radius: 14px; border: 1px dashed var(--border); }
  </style>
</head>
<body>
  <header>
    <div class="brand">
      <h1>🤖 IrisFit AI Ops · Agent Monitor</h1>
      <span class="pill" id="health-pill">LIVE</span>
    </div>
    <div class="controls">
      <label style="font-size:12px;color:var(--muted);display:flex;align-items:center;gap:5px;">
        <input type="checkbox" id="auto-refresh" checked /> 10초 자동 새로고침
      </label>
      <button onclick="loadDashboard()">새로고침</button>
    </div>
  </header>

  <main>
    <div class="meta-bar" id="meta-bar">불러오는 중...</div>
    <div class="kpi-grid" id="kpi-grid"></div>
    <div class="ticket-list" id="ticket-list"></div>
  </main>

  <script>
    function esc(s) {
      return String(s ?? "").replace(/&/g,"&amp;").replace(/</g,"&lt;").replace(/>/g,"&gt;");
    }

    const PIPELINE = [
      { key: "TRIAGED", label: "1. 접수·분류" },
      { key: "FIX_APPROVED", label: "2. 1차 승인" },
      { key: "PR_CREATED", label: "3. 5-Agent·PR" },
      { key: "TESTED_INTERNAL", label: "4. Internal" },
      { key: "RELEASE_APPROVED", label: "5. 2차 승인" },
      { key: "DEPLOYED", label: "6. 48h 감시" },
      { key: "COMPLETED", label: "7. 완료" }
    ];

    function stepIndex(status) {
      const idx = PIPELINE.findIndex(p => p.key === status);
      return idx >= 0 ? idx : 0;
    }

    async function loadDashboard() {
      try {
        const res = await fetch("/api/dashboard");
        const data = await res.json();
        const s = data.server || {};
        document.getElementById("meta-bar").innerHTML =
          \`<span>모델: <b>\${esc(s.geminiModel)}</b></span>\` +
          \`<span>기준 브랜치: <b>\${esc(s.baseBranch)}</b></span>\` +
          \`<span>가동 시간: <b>\${Math.floor((s.uptimeSec || 0) / 60)}분</b></span>\` +
          \`<span>마지막 갱신: <b>\${new Date().toLocaleTimeString("ko-KR")}</b></span>\`;

        const c = data.counts || {};
        const kpis = [
          ["전체 티켓", c.total || 0],
          ["승인 대기", c.triaged || 0],
          ["보류", c.onHold || 0],
          ["수정·검수 중", c.inProgress || 0],
          ["배포·감시", c.deployed || 0],
          ["완료", c.completed || 0]
        ];
        document.getElementById("kpi-grid").innerHTML = kpis.map(([l, v]) =>
          \`<div class="kpi"><div class="label">\${l}</div><div class="val">\${v}</div></div>\`
        ).join("");

        const tickets = data.tickets || [];
        if (tickets.length === 0) {
          document.getElementById("ticket-list").innerHTML =
            \`<div class="empty">아직 접수된 티켓이 없습니다. Gmail 또는 Play 스토어 리뷰가 들어오면 실시간으로 표시됩니다.</div>\`;
          return;
        }

        document.getElementById("ticket-list").innerHTML = tickets.map(t => {
          const curIdx = stepIndex(t.status);
          const stepsHtml = t.status === "REJECTED"
            ? \`<div class="step" style="color:var(--red);border-color:var(--red)">반려 종료 (REJECTED)</div>\`
            : t.status === "FIX_FAILED"
            ? \`<div class="step" style="color:var(--red);border-color:var(--red)">자동 수정 실패 · 원본 유지 (\${esc(t.lastRecurrenceNote || "테스트/빌드 실패")})</div>\`
            : PIPELINE.map((p, i) => {
                const cls = i < curIdx ? "done" : (i === curIdx ? "active" : "");
                return \`<div class="step \${cls}">\${p.label}</div>\`;
              }).join("");

          const rep = t.agentReport || {};
          const agentsHtml = \`
            <div class="agents-grid">
              <div class="agent-box">
                <h4>1. Planner (기획)</h4>
                <div>\${esc(rep.planSummary || t.requirementAnalysis || "대기 중")}</div>
              </div>
              <div class="agent-box">
                <h4>2. Architect (설계)</h4>
                <div>\${esc(rep.designNotes || t.affectedComponent || "대기 중")}</div>
              </div>
              <div class="agent-box">
                <h4>3. Dev (개발·수정)</h4>
                <div>\${rep.modifiedFiles && rep.modifiedFiles.length ? esc(rep.modifiedFiles.join(", ")) : esc(t.proposedFix || "대기 중")}</div>
              </div>
              <div class="agent-box">
                <h4>4. Security (보안검증)</h4>
                <div>\${esc(rep.securitySummary || "PR 단계에서 검증")}</div>
              </div>
              <div class="agent-box">
                <h4>5. Docs (문서동기화)</h4>
                <div>\${rep.docsUpdated && rep.docsUpdated.length ? esc(rep.docsUpdated.join(", ")) : "변경 없음 / 대기"}</div>
              </div>
            </div>\`;

          const prLink = t.prUrl ? \` · <a href="\${esc(t.prUrl)}" target="_blank">PR #\${t.prNumber}</a>\` : "";
          return \`
            <div class="card">
              <div class="card-head">
                <div>
                  <span class="ticket-id">#\${esc(t.id)}</span>
                  <span class="badge">\${esc(t.category || "DEV")}</span>
                  <span class="badge">\${esc(t.source)}</span>
                  \${t.groupedCount > 1 ? \`<span class="badge">묶음 \${t.groupedCount}건</span>\` : ""}
                  \${prLink}
                </div>
                <span class="badge st-\${esc(t.status)}">\${esc(t.status)}</span>
              </div>
              <div style="font-size:12px;color:var(--muted)">
                대상: \${esc(t.affectedComponent || "-")} · 제보자: \${esc(t.userContact || "-")} · 갱신: \${esc((t.updatedAt || "").replace("T"," ").slice(0,19))}
              </div>
              <div class="quote">\${esc(t.rawFeedback)}</div>
              <div class="steps">\${stepsHtml}</div>
              \${agentsHtml}
            </div>\`;
        }).join("");
      } catch (e) {
        document.getElementById("health-pill").textContent = "OFFLINE";
      }
    }

    loadDashboard();
    setInterval(() => {
      if (document.getElementById("auto-refresh").checked) loadDashboard();
    }, 10000);
  </script>
</body>
</html>`;
}
