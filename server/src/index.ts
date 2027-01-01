import express, { Request, Response } from "express";
import dotenv from "dotenv";
import * as bolt from "@slack/bolt";
const { App, ExpressReceiver } = bolt;
import { AgentOrchestrator, OpsTicket } from "./orchestrator/AgentOrchestrator.js";
import { GitHubClient } from "./github/GitHubClient.js";
import { IntakePoller } from "./services/IntakePoller.js";
import { TelegramBotAdapter } from "./telegram/TelegramBotAdapter.js";
import { renderDashboardHtml } from "./ui/DashboardHtml.js";
import { renderAdminConsoleHtml } from "./ui/AdminConsoleHtml.js";
import { OpsStore, requireAdminAuth, getAdminAuthStatus, AdminPrincipal } from "./services/OpsStore.js";
import { InsightsReportAgent, detectFeedbackLanguage } from "./ai/InsightsReportAgent.js";
import { GoogleGenerativeAI } from "@google/generative-ai";

dotenv.config();

const port = process.env.PORT || 3000;
const slackBotToken = process.env.SLACK_BOT_TOKEN || "xoxb-dummy-token";
const slackSigningSecret = process.env.SLACK_SIGNING_SECRET || "dummy-secret";
const telegramBotToken = process.env.TELEGRAM_BOT_TOKEN || "";
const telegramChatId = process.env.TELEGRAM_CHAT_ID || "";
const githubToken = process.env.GITHUB_TOKEN || "";
const githubOwner = process.env.GITHUB_OWNER || "youn-seock-cheul";
const githubRepo = process.env.GITHUB_REPO || "IrisFit";
const githubBaseBranch = process.env.GITHUB_BASE_BRANCH || "main";
const opsCallbackSecret = process.env.OPS_CALLBACK_SECRET || "";

const isRealSlackToken = slackBotToken.startsWith("xoxb-") && slackBotToken !== "xoxb-dummy-token";

let slackApp: any = undefined;
let app: any;

if (isRealSlackToken) {
  const receiver = new ExpressReceiver({
    signingSecret: slackSigningSecret,
  });
  slackApp = new App({
    token: slackBotToken,
    receiver,
  });
  app = receiver.app;
} else {
  app = express();
}

const githubClient = githubToken
  ? new GitHubClient(githubToken, githubOwner, githubRepo, githubBaseBranch)
  : undefined;
const opsStore = new OpsStore();
const insightsAgent = new InsightsReportAgent(process.env.GEMINI_API_KEY);
const orchestrator = new AgentOrchestrator(githubClient);
orchestrator.attachOpsStore(opsStore);
const telegramBot = telegramBotToken
  ? new TelegramBotAdapter(telegramBotToken, telegramChatId, orchestrator)
  : undefined;

async function dispatchTriageNotification(ticket: OpsTicket, leaderId: string | undefined, slackPayload: any) {
  const leader = (leaderId ? orchestrator.getTicket(leaderId) : undefined) || ticket;
  const members = orchestrator.getGroupMembers(leader.id);

  if (slackApp) {
    const channelId = process.env.SLACK_CHANNEL_INTAKE || "C0123456789";
    try {
      await slackApp.client.chat.postMessage({ channel: channelId, ...slackPayload });
    } catch (err: any) {
      console.warn("[Slack Warning] Could not post triage card:", err?.message || err);
    }
  }
  if (telegramBot && telegramChatId) {
    const tgPayload = TelegramBotAdapter.formatTriageMessage({
      ticketId: leader.id,
      category: leader.category || "DEV",
      source: leader.source,
      userContact: leader.userContact,
      rawFeedback: leader.rawFeedback,
      matchedCrashLog: leader.matchedCrashLog,
      requirementAnalysis: leader.requirementAnalysis || leader.proposedFix || "",
      rootCauseAnalysis: leader.rootCauseAnalysis || "",
      proposedFix: leader.proposedFix || "",
      affectedComponent: leader.affectedComponent || "기타",
      suggestedUserReply: leader.suggestedUserReply,
      groupedCount: members.length
    });
    await telegramBot.sendMessage(tgPayload);
  }
}

if (slackApp) {
  slackApp.action("approve_fix", async ({ body, ack, say }: any) => {
    await ack();
    const ticketId = body.actions?.[0]?.value;
    console.log(`[Slack] Received 'approve_fix' for ticket #${ticketId}`);

    const resultMessage = await orchestrator.handleApproveFix(ticketId);
    if (say) {
      await say({ text: resultMessage, thread_ts: body.message?.ts });
    }
  });

  slackApp.action("approve_release", async ({ body, ack, say }: any) => {
    await ack();
    const ticketId = body.actions?.[0]?.value;
    console.log(`[Slack] Received 'approve_release' for ticket #${ticketId}`);

    const resultMessage = await orchestrator.handleApproveRelease(ticketId);
    if (say) {
      await say({ text: resultMessage, thread_ts: body.message?.ts });
    }
  });

  slackApp.action("request_rework", async ({ body, ack, say }: any) => {
    await ack();
    const ticketId = body.actions?.[0]?.value;
    if (say) {
      await say({
        text: `🔄 티켓 #${ticketId}에 대한 재수정 요청이 접수되었습니다. 수정 지시 사항을 스레드에 남겨주세요.`,
        thread_ts: body.message?.ts
      });
    }
  });

  slackApp.action("hold_ticket", async ({ body, ack, say }: any) => {
    await ack();
    const ticketId = body.actions?.[0]?.value;
    const res = orchestrator.handleHoldTicket(ticketId);
    if (say) {
      if (res.slackPayload) {
        await say({ ...res.slackPayload, thread_ts: body.message?.ts });
      } else {
        await say({ text: res.message, thread_ts: body.message?.ts });
      }
    }
  });

  slackApp.action("release_hold", async ({ body, ack, say }: any) => {
    await ack();
    const ticketId = body.actions?.[0]?.value;
    const res = await orchestrator.handleReleaseHold(ticketId);
    if (say) {
      if (res.slackPayload) {
        await say({ ...res.slackPayload, thread_ts: body.message?.ts });
      } else {
        await say({ text: res.message, thread_ts: body.message?.ts });
      }
    }
  });

  slackApp.action("reject_ticket", async ({ body, ack, say }: any) => {
    await ack();
    const ticketId = body.actions?.[0]?.value;
    const msg = orchestrator.handleRejectTicket(ticketId);
    if (say) {
      await say({ text: msg, thread_ts: body.message?.ts });
    }
  });

  slackApp.action("reply_only", async ({ body, ack, say }: any) => {
    await ack();
    const ticketId = body.actions?.[0]?.value;
    const msg = await orchestrator.handleReplyOnly(ticketId);
    if (say) {
      await say({ text: msg, thread_ts: body.message?.ts });
    }
  });
}

app.use(express.json());

app.get("/health", (req: Request, res: Response) => {
  res.json({
    status: "OK",
    timestamp: new Date().toISOString(),
    slackConnected: isRealSlackToken
  });
});

app.post("/webhook/gmail", async (req: Request, res: Response) => {
  const { feedback, userContact } = req.body;
  if (!feedback) {
    res.status(400).json({ error: "Missing required parameter 'feedback'" });
    return;
  }

  console.log(`[Ingest] Received Gmail feedback from ${userContact || 'anonymous'}`);
  const { ticket, slackPayload, groupedIntoLeaderId, ignored } = await orchestrator.processIncomingFeedback(
    'GMAIL',
    feedback,
    userContact
  );
  if (!ignored) {
    await dispatchTriageNotification(ticket, groupedIntoLeaderId, slackPayload);
  }

  res.json({ success: true, ignored: Boolean(ignored), ticketId: ticket.id, status: ticket.status, triage: ticket.rootCauseAnalysis });
});

app.post("/webhook/play-reviews", async (req: Request, res: Response) => {
  const { reviewText, rating, user, reviewId } = req.body;
  if (!reviewText) {
    res.status(400).json({ error: "Missing required parameter 'reviewText'" });
    return;
  }

  console.log(`[Ingest] Received Play Store Review (${rating} stars)`);
  const { ticket, slackPayload, groupedIntoLeaderId, ignored } = await orchestrator.processIncomingFeedback(
    'PLAY_STORE',
    `[별점: ${rating}점] ${reviewText}`,
    user,
    undefined,
    reviewId
  );
  if (!ignored) {
    await dispatchTriageNotification(ticket, groupedIntoLeaderId, slackPayload);
  }

  res.json({ success: true, ignored: Boolean(ignored), ticketId: ticket.id, status: ticket.status, triage: ticket.rootCauseAnalysis });
});

app.post("/webhook/app-report", async (req: Request, res: Response) => {
  const {
    userFeedback,
    userContact,
    appVersion,
    versionCode,
    deviceModel,
    androidVersion,
    currentScreen,
    errorLogs,
    hasScreenshot
  } = req.body || {};

  if (!userFeedback && !errorLogs) {
    res.status(400).json({ error: "Missing 'userFeedback' or 'errorLogs'" });
    return;
  }

  const metaLine = [
    `v${appVersion || "?"} (${versionCode || "?"})`,
    deviceModel || "unknown device",
    `Android ${androidVersion || "?"}`,
    currentScreen ? `화면: ${currentScreen}` : null,
    hasScreenshot ? "스크린샷 첨부됨" : null
  ]
    .filter(Boolean)
    .join(" · ");

  const combinedText = `[앱 내 오류 리포트 | ${metaLine}] ${String(userFeedback || "오류 자동 리포트").trim()}`;
  const crashText = errorLogs ? String(errorLogs).slice(0, 4000) : undefined;

  console.log(`[Ingest] Received in-app report (${metaLine})`);
  const { ticket, slackPayload, groupedIntoLeaderId, ignored } = await orchestrator.processIncomingFeedback(
    "GMAIL",
    combinedText,
    userContact ? String(userContact).trim() : undefined,
    crashText
  );
  if (!ignored) {
    await dispatchTriageNotification(ticket, groupedIntoLeaderId, slackPayload);
  }

  res.json({
    success: true,
    ticketId: ticket.id,
    ackSent: Boolean(ticket.ackSent),
    status: ticket.status
  });
});

app.post("/webhook/crashlytics", async (req: Request, res: Response) => {
  const { issueTitle, stackTrace, appVersion, versionCode } = req.body;

  console.log(`[Ingest] Received Crashlytics alert for v${appVersion}`);
  const recurredTickets = orchestrator.recordCrashRecurrence({
    appVersion,
    versionCode: versionCode !== undefined ? Number(versionCode) : undefined,
    issueTitle: issueTitle || "Unknown Crash",
    stackTrace
  });

  if (recurredTickets.length > 0) {
    for (const t of recurredTickets) {
      const alertText = `🚨 [재발 감지] 배포된 티켓 #${t.id} (versionCode=${t.deployedVersionCode})에서 동일 영역 오류 감지: ${issueTitle}`;
      if (slackApp) {
        const releaseChannel = process.env.SLACK_CHANNEL_RELEASES || process.env.SLACK_CHANNEL_INTAKE || "C0123456789";
        try {
          await slackApp.client.chat.postMessage({ channel: releaseChannel, text: alertText });
        } catch (err: any) {
          console.warn("[Slack Warning] Could not post recurrence alert:", err?.message || err);
        }
      }
      if (telegramBot && telegramChatId) {
        await telegramBot.sendMessage({ text: alertText });
      }
    }
  }

  const { ticket, slackPayload, groupedIntoLeaderId } = await orchestrator.processIncomingFeedback(
    'CRASHLYTICS',
    `[Crashlytics Alert v${appVersion}] ${issueTitle}`,
    'System Alert',
    stackTrace
  );
  await dispatchTriageNotification(ticket, groupedIntoLeaderId, slackPayload);

  res.json({
    success: true,
    ticketId: ticket.id,
    status: ticket.status,
    triage: ticket.rootCauseAnalysis,
    recurredTickets: recurredTickets.map((t) => t.id)
  });
});

app.post("/webhook/telegram", async (req: Request, res: Response) => {
  if (telegramBot) {
    await telegramBot.handleUpdate(req.body);
  }
  res.json({ ok: true });
});

app.get("/ops/tickets", (req: Request, res: Response) => {
  res.json({ tickets: orchestrator.listTickets() });
});

app.get("/admin", (_req: Request, res: Response) => {
  res.type("html").send(renderAdminConsoleHtml());
});

app.get("/dashboard", (_req: Request, res: Response) => {
  res.redirect(302, "/admin");
});

app.get("/dashboard-legacy", (_req: Request, res: Response) => {
  res.type("html").send(renderDashboardHtml());
});

app.get("/api/admin/auth/status", (_req: Request, res: Response) => {
  res.json(getAdminAuthStatus());
});

app.get("/api/admin/overview", requireAdminAuth, (req: Request, res: Response) => {
  const admin = (req as any).adminPrincipal as AdminPrincipal;
  const all = orchestrator.listTickets();
  const allLeaders = all.filter((t) => !t.groupLeaderId);

  const LAUNCH_YEAR = Number(process.env.APP_LAUNCH_YEAR || 2026);
  const nowYear = Math.max(LAUNCH_YEAR, new Date().getFullYear());
  const yearOf = (t: OpsTicket): number => {
    const raw = t.createdAt || t.updatedAt || "";
    const parsed = Number(raw.slice(0, 4));
    return Number.isFinite(parsed) && parsed >= LAUNCH_YEAR && parsed <= 2100 ? parsed : nowYear;
  };
  const monthIdxOf = (t: OpsTicket): number => {
    const raw = t.createdAt || t.updatedAt || "";
    const m = Number(raw.slice(5, 7));
    return Number.isFinite(m) && m >= 1 && m <= 12 ? m - 1 : 0;
  };

  const yearSet = new Set<number>([nowYear]);
  if (nowYear - 1 >= LAUNCH_YEAR) {
    yearSet.add(nowYear - 1);
  }
  for (const t of allLeaders) {
    const y = yearOf(t);
    if (y >= LAUNCH_YEAR) yearSet.add(y);
  }
  const availableYears = Array.from(yearSet).sort((a, b) => b - a);

  const requestedYearRaw = String(req.query.year || "ALL").trim().toUpperCase();
  const selectedYearNum = requestedYearRaw === "ALL" ? null : Number(requestedYearRaw);
  const selectedYear = selectedYearNum && Number.isFinite(selectedYearNum) ? String(selectedYearNum) : "ALL";

  const leaders = selectedYearNum
    ? allLeaders.filter((t) => yearOf(t) === selectedYearNum)
    : allLeaders;

  const bySource: Record<string, number> = {};
  const byLanguage: Record<string, number> = {};
  const byCategory: Record<string, number> = {};

  for (const t of leaders) {
    bySource[t.source] = (bySource[t.source] || 0) + 1;
    const lang = t.lang || detectFeedbackLanguage(t.rawFeedback);
    byLanguage[lang] = (byLanguage[lang] || 0) + 1;
    const cat = t.category || "DEV";
    byCategory[cat] = (byCategory[cat] || 0) + 1;
  }

  const resolvedSet = new Set(["RELEASE_APPROVED", "DEPLOYED", "COMPLETED"]);
  const counts = {
    total: leaders.length,
    triaged: leaders.filter((t) => t.status === "TRIAGED").length,
    onHold: leaders.filter((t) => t.status === "ON_HOLD").length,
    inProgress: leaders.filter((t) =>
      ["FIX_APPROVED", "PR_CREATED", "TESTED_INTERNAL"].includes(t.status)
    ).length,
    deployed: leaders.filter((t) => ["RELEASE_APPROVED", "DEPLOYED"].includes(t.status)).length,
    completed: leaders.filter((t) => t.status === "COMPLETED").length,
    failed: leaders.filter((t) => t.status === "FIX_FAILED").length
  };

  // Build per-year comparison rows (newest -> oldest, from LAUNCH_YEAR onward) + 12-month trend arrays
  const yearlyComparison = availableYears.map((yr) => {
    const items = allLeaders.filter((t) => yearOf(t) === yr);
    const devCount = items.filter((t) => (t.category || "DEV") === "DEV").length;
    const nonDevCount = items.length - devCount;
    const resolved = items.filter((t) => resolvedSet.has(t.status)).length;
    const resolvedRatePct = items.length > 0 ? Math.round((resolved / items.length) * 100) : 100;
    const nonKoCount = items.filter((t) => (t.lang || detectFeedbackLanguage(t.rawFeedback)) !== "ko").length;
    const globalNonKoPct = items.length > 0 ? Math.round((nonKoCount / items.length) * 100) : 0;
    const monthlyCounts = Array(12).fill(0);
    const monthlyDev = Array(12).fill(0);
    const monthlyCs = Array(12).fill(0);
    for (const t of items) {
      const mi = monthIdxOf(t);
      monthlyCounts[mi] += 1;
      if ((t.category || "DEV") === "DEV") monthlyDev[mi] += 1;
      else monthlyCs[mi] += 1;
    }
    return {
      year: yr,
      total: items.length,
      devCount,
      nonDevCount,
      resolved,
      resolvedRatePct,
      globalNonKoPct,
      monthlyCounts,
      monthlyDev,
      monthlyCs
    };
  });

  const focusYear = selectedYearNum ?? nowYear;
  const curRow = yearlyComparison.find((r) => r.year === focusYear);
  const prevRow = yearlyComparison.find((r) => r.year === focusYear - 1);
  const hasPreviousYear = Boolean(prevRow);
  const yoy = {
    hasPreviousYear,
    currentYear: focusYear,
    previousYear: hasPreviousYear ? focusYear - 1 : null,
    totalDelta: hasPreviousYear ? (curRow?.total || 0) - (prevRow?.total || 0) : null,
    resolvedRateDelta: hasPreviousYear ? (curRow?.resolvedRatePct || 0) - (prevRow?.resolvedRatePct || 0) : null,
    globalPctDelta: hasPreviousYear ? (curRow?.globalNonKoPct || 0) - (prevRow?.globalNonKoPct || 0) : null,
    currentMonthly: curRow?.monthlyCounts || Array(12).fill(0),
    currentMonthlyDev: curRow?.monthlyDev || Array(12).fill(0),
    currentMonthlyCs: curRow?.monthlyCs || Array(12).fill(0),
    previousMonthly: prevRow?.monthlyCounts || Array(12).fill(0)
  };

  res.json({
    admin,
    server: {
      uptimeSec: Math.floor(process.uptime()),
      geminiModel: process.env.GEMINI_MODEL || "gemini-2.5-flash",
      baseBranch: githubBaseBranch,
      firestoreEnabled: opsStore.isFirestoreEnabled()
    },
    selectedYear,
    availableYears,
    yearlyComparison,
    yoy,
    counts,
    bySource,
    byLanguage,
    byCategory
  });
});

app.get("/api/admin/tickets", requireAdminAuth, (_req: Request, res: Response) => {
  const all = orchestrator.listTickets();
  const leaders = all.filter((t) => !t.groupLeaderId);
  const enriched = leaders
    .slice()
    .sort((a, b) => (b.updatedAt || "").localeCompare(a.updatedAt || ""))
    .map((t) => ({
      ...t,
      lang: t.lang || detectFeedbackLanguage(t.rawFeedback),
      groupedCount: orchestrator.getGroupMembers(t.id).length
    }));
  res.json({ tickets: enriched });
});

app.post("/api/admin/tickets/:id/translate", requireAdminAuth, async (req: Request, res: Response) => {
  const admin = (req as any).adminPrincipal as AdminPrincipal;
  const ticketId = String(req.params.id || "");
  const ticket = orchestrator.getTicket(ticketId);
  if (!ticket) {
    res.status(404).json({ error: `티켓 #${ticketId}를 찾을 수 없습니다.` });
    return;
  }
  const mode = String(req.body?.mode || "to_ko");
  if (mode === "reply") {
    const text = String(req.body?.text || "").trim();
    const targetLang = String(req.body?.targetLang || ticket.lang || "en");
    const translated = await insightsAgent.translateAdminReply(text, targetLang);
    res.json({ ok: true, translated, targetLang });
    return;
  }
  const result = await insightsAgent.translateFeedbackToKorean(ticket.rawFeedback);
  orchestrator.updateTicketTranslation(ticket.id, result.lang, result.koTranslation);
  opsStore.recordAudit(admin.email, "TRANSLATE_TICKET", ticket.id, `언어(${result.lang}) → 한국어 번역 저장`);
  res.json({ ok: true, ...result });
});

app.post("/api/admin/tickets/:id/reply", requireAdminAuth, async (req: Request, res: Response) => {
  const admin = (req as any).adminPrincipal as AdminPrincipal;
  const ticketId = String(req.params.id || "");
  const replyText = String(req.body?.replyText || "").trim();
  if (!replyText) {
    res.status(400).json({ error: "replyText is required" });
    return;
  }
  const out = await orchestrator.sendCustomAdminReply(ticketId, replyText, admin.email);
  if (!out.ok) {
    res.status(404).json({ error: out.detail });
    return;
  }
  opsStore.recordAudit(admin.email, "SEND_REPLY", ticketId, `답변 발송 (${out.detail})`);
  res.json(out);
});

app.post("/api/admin/tickets/:id/action", requireAdminAuth, async (req: Request, res: Response) => {
  const admin = (req as any).adminPrincipal as AdminPrincipal;
  const ticketId = String(req.params.id || "");
  const action = String(req.body?.action || "");
  let message = "";
  switch (action) {
    case "approve_fix":
      message = await orchestrator.handleApproveFix(ticketId);
      break;
    case "approve_release":
      message = await orchestrator.handleApproveRelease(ticketId);
      break;
    case "hold":
      message = orchestrator.handleHoldTicket(ticketId).message;
      break;
    case "release_hold":
      message = (await orchestrator.handleReleaseHold(ticketId)).message;
      break;
    case "reject":
      message = orchestrator.handleRejectTicket(ticketId);
      break;
    case "reply_only":
      message = await orchestrator.handleReplyOnly(ticketId);
      break;
    default:
      res.status(400).json({ error: `Unsupported action: ${action}` });
      return;
  }
  opsStore.recordAudit(admin.email, `TICKET_${action.toUpperCase()}`, ticketId, message.slice(0, 140));
  res.json({ ok: true, message });
});

app.get("/api/admin/reports", requireAdminAuth, (_req: Request, res: Response) => {
  res.json({ reports: opsStore.listReports() });
});

app.post("/api/admin/reports/generate", requireAdminAuth, async (req: Request, res: Response) => {
  const admin = (req as any).adminPrincipal as AdminPrincipal;
  const rawType = String(req.body?.periodType || "WEEKLY").toUpperCase();
  const periodType = (["WEEKLY", "MONTHLY", "CUSTOM"].includes(rawType) ? rawType : "WEEKLY") as "WEEKLY" | "MONTHLY" | "CUSTOM";
  const periodDays = Number.isFinite(Number(req.body?.periodDays))
    ? Number(req.body.periodDays)
    : periodType === "WEEKLY" ? 7 : periodType === "MONTHLY" ? 30 : 0;

  const report = await insightsAgent.generateComprehensiveReport({
    tickets: orchestrator.listTickets(),
    periodType,
    periodDays,
    createdBy: admin.email
  });
  opsStore.saveReport(report);
  opsStore.recordAudit(admin.email, "GENERATE_REPORT", report.id, `${report.periodLabel} (${report.stats.total}건 분석)`);
  res.json({ ok: true, report });
});

app.post("/api/admin/reports/action-to-ticket", requireAdminAuth, (req: Request, res: Response) => {
  const admin = (req as any).adminPrincipal as AdminPrincipal;
  const reportId = String(req.body?.reportId || "");
  const actionId = String(req.body?.actionId || "");
  const report = opsStore.getReport(reportId);
  if (!report) {
    res.status(404).json({ error: "리포트를 찾을 수 없습니다." });
    return;
  }
  const item = report.improvementRoadmap.find((a) => a.id === actionId);
  if (!item) {
    res.status(404).json({ error: "개선 항목을 찾을 수 없습니다." });
    return;
  }
  if (item.convertedTicketId) {
    res.json({ ok: true, ticket: orchestrator.getTicket(item.convertedTicketId), alreadyConverted: true });
    return;
  }
  const ticket = orchestrator.createManualImprovementTicket({
    title: item.title,
    component: item.component,
    actionPlan: item.actionPlan,
    priority: item.priority,
    adminEmail: admin.email
  });
  item.convertedTicketId = ticket.id;
  opsStore.saveReport(report);
  opsStore.recordAudit(admin.email, "REPORT_TO_TICKET", ticket.id, `리포트 ${report.id} 개선안 → 티켓 전환 (${item.title})`);
  res.json({ ok: true, ticket });
});

app.get("/api/admin/audit-logs", requireAdminAuth, (_req: Request, res: Response) => {
  res.json({ logs: opsStore.listAuditLogs(60) });
});

app.get("/api/dashboard", (_req: Request, res: Response) => {
  const all = orchestrator.listTickets();
  const leaders = all.filter((t) => !t.groupLeaderId);
  const enriched = leaders
    .slice()
    .sort((a, b) => (b.updatedAt || "").localeCompare(a.updatedAt || ""))
    .map((t) => ({
      ...t,
      groupedCount: orchestrator.getGroupMembers(t.id).length
    }));
  const counts = {
    total: leaders.length,
    triaged: leaders.filter((t) => t.status === "TRIAGED").length,
    onHold: leaders.filter((t) => t.status === "ON_HOLD").length,
    inProgress: leaders.filter((t) =>
      ["FIX_APPROVED", "PR_CREATED", "TESTED_INTERNAL"].includes(t.status)
    ).length,
    deployed: leaders.filter((t) => ["RELEASE_APPROVED", "DEPLOYED"].includes(t.status)).length,
    completed: leaders.filter((t) => t.status === "COMPLETED").length,
    failed: leaders.filter((t) => t.status === "FIX_FAILED").length
  };
  res.json({
    server: {
      uptimeSec: Math.floor(process.uptime()),
      geminiModel: process.env.GEMINI_MODEL || "gemini-3.6-flash",
      baseBranch: githubBaseBranch
    },
    counts,
    tickets: enriched
  });
});

app.post("/api/lumi/chat", async (req: Request, res: Response) => {
  const rawPrompt = String(req.body?.prompt || "").trim();
  if (!rawPrompt) {
    res.status(400).json({ error: "Missing 'prompt'" });
    return;
  }
  const apiKey = process.env.GEMINI_API_KEY || "";
  if (!apiKey) {
    res.status(503).json({ error: "GEMINI_API_KEY not configured" });
    return;
  }

  const clippedPrompt = rawPrompt.slice(0, 6000);
  const genAI = new GoogleGenerativeAI(apiKey);
  const tryModels = [process.env.LUMI_CHAT_MODEL || "gemini-3.5-flash-lite", "gemini-3.6-flash"];
  for (const modelId of tryModels) {
    try {
      const model = genAI.getGenerativeModel({
        model: modelId,
        generationConfig: { temperature: 0.65, maxOutputTokens: 220 }
      });
      const result = await model.generateContent(clippedPrompt);
      const reply = result.response.text().trim();
      if (reply) {
        res.json({ reply, model: modelId });
        return;
      }
    } catch (err: any) {
      console.warn(`[LumiRelay] ${modelId} failed:`, err?.message || err);
    }
  }
  res.status(502).json({ error: "All Lumi relay models unavailable" });
});

app.post("/ops/monitoring/sweep", async (req: Request, res: Response) => {
  if (opsCallbackSecret && req.header("x-ops-secret") !== opsCallbackSecret) {
    res.status(401).json({ error: "Unauthorized sweep request" });
    return;
  }

  const results = await orchestrator.runMonitoringSweep();
  for (const item of results) {
    if (slackApp) {
      const releaseChannel = process.env.SLACK_CHANNEL_RELEASES || process.env.SLACK_CHANNEL_INTAKE || "C0123456789";
      try {
        await slackApp.client.chat.postMessage({ channel: releaseChannel, ...item.slackPayload });
      } catch (err: any) {
        console.warn("[Slack Warning] Could not post monitoring sweep result:", err?.message || err);
      }
    }
    if (telegramBot && telegramChatId) {
      const prefix = item.outcome === "COMPLETED" ? "🎉 [운영 완료]" : "⚠️ [재발 감지]";
      await telegramBot.sendMessage({ text: `${prefix} 티켓 #${item.ticketId} 감시 결과 처리 완료` });
    }
  }

  res.json({ swept: results.length, results: results.map((r) => ({ ticketId: r.ticketId, outcome: r.outcome })) });
});

// Phase 3: Callback from GitHub Actions ai_dev_fix.yml when PR & self-checks are ready
app.post("/webhook/pr-ready", async (req: Request, res: Response) => {
  if (opsCallbackSecret && req.header("x-ops-secret") !== opsCallbackSecret) {
    res.status(401).json({ error: "Unauthorized callback" });
    return;
  }

  const { ticketId, prNumber, prUrl, testSummary, verificationGuide, agentReport } = req.body;
  if (!ticketId || !prUrl) {
    res.status(400).json({ error: "Missing 'ticketId' or 'prUrl'" });
    return;
  }

  const { ticket, slackPayload } = orchestrator.handlePrReady({
    ticketId,
    prNumber: Number(prNumber || 0),
    prUrl,
    testSummary: testSummary || "단위 테스트 및 릴리스 경계 검증 통과",
    verificationGuide: verificationGuide || "내부 테스트 앱에서 수정 사항을 확인해 주세요.",
    agentReport
  });

  if (!ticket) {
    res.status(404).json({ error: `Ticket ${ticketId} not found` });
    return;
  }

  if (slackApp && slackPayload) {
    const channelId = process.env.SLACK_CHANNEL_RELEASES || process.env.SLACK_CHANNEL_INTAKE || "C0123456789";
    try {
      await slackApp.client.chat.postMessage({ channel: channelId, ...slackPayload });
    } catch (err: any) {
      console.warn("[Slack Warning] Could not post release card:", err?.message || err);
    }
  }
  if (telegramBot && telegramChatId) {
    await telegramBot.sendMessage(
      TelegramBotAdapter.formatReleaseMessage({
        ticketId: ticket.id,
        prNumber: Number(prNumber || 0),
        prUrl,
        versionName: process.env.APP_VERSION_NAME || "1.0.0",
        versionCode: Number(process.env.APP_VERSION_CODE || 26112923),
        testSummary: testSummary || "단위 테스트 및 릴리스 경계 검증 통과",
        internalTestUrl: process.env.PLAY_INTERNAL_TEST_URL || "https://play.google.com/console",
        verificationGuide: verificationGuide || "내부 테스트 앱에서 수정 사항을 확인해 주세요."
      })
    );
  }

  res.json({ success: true, ticketId: ticket.id, status: ticket.status, prUrl: ticket.prUrl });
});

app.post("/webhook/fix-failed", async (req: Request, res: Response) => {
  if (opsCallbackSecret && req.header("x-ops-secret") !== opsCallbackSecret) {
    res.status(401).json({ error: "Unauthorized callback" });
    return;
  }

  const { ticketId, reason, runUrl, agentReport } = req.body;
  if (!ticketId) {
    res.status(400).json({ error: "Missing 'ticketId'" });
    return;
  }

  const ticket = orchestrator.handleFixFailed({
    ticketId,
    reason: reason || "단위 테스트 또는 컴파일 검증 실패 (master 원본 보호됨)",
    runUrl,
    agentReport
  });

  if (telegramBot && telegramChatId) {
    const safeLink = runUrl ? `\n• <a href="${runUrl}">GitHub Actions 로그 보기</a>` : "";
    await telegramBot.sendMessage({
      text:
        `⚠️ <b>[자동 수정 실패 · 원본 보호됨]</b>\n` +
        `티켓: #${ticket.id}\n` +
        `사유: ${reason || "단위 테스트/빌드 미통과로 패치 자동 롤백됨"}${safeLink}`
    });
  }

  res.json({ success: true, ticketId: ticket.id, status: ticket.status });
});

const poller = new IntakePoller(async (item) => {
  const { ticket, slackPayload, groupedIntoLeaderId, ignored } = await orchestrator.processIncomingFeedback(
    item.source,
    item.rawFeedback,
    item.userContact,
    item.crashLog,
    item.reviewId
  );
  if (ignored) return;
  await dispatchTriageNotification(ticket, groupedIntoLeaderId, slackPayload);
  console.log(`[Poller] Ticket #${ticket.id} (${item.source}) processed.`);
});

app.post("/ops/poll", async (req: Request, res: Response) => {
  if (opsCallbackSecret && req.header("x-ops-secret") !== opsCallbackSecret) {
    res.status(401).json({ error: "Unauthorized poll request" });
    return;
  }
  const counts = await poller.pollOnce();
  res.json({ success: true, ...counts });
});

app.post("/api/admin/poll", requireAdminAuth, async (req: Request, res: Response) => {
  const admin = (req as any).adminPrincipal as AdminPrincipal;
  const counts = await poller.pollOnce();
  opsStore.recordAudit(admin.email, "MANUAL_POLL", "INTAKE", `수동 수집 (Gmail ${counts.gmailCount}건 · Play ${counts.playReviewCount}건)`);
  res.json({ ok: true, gmail: counts.gmailCount, playReviews: counts.playReviewCount, ...counts });
});

const SWEEP_INTERVAL_MS = 15 * 60 * 1000;
setInterval(async () => {
  try {
    const results = await orchestrator.runMonitoringSweep();
    for (const item of results) {
      if (slackApp) {
        const releaseChannel = process.env.SLACK_CHANNEL_RELEASES || process.env.SLACK_CHANNEL_INTAKE || "C0123456789";
        await slackApp.client.chat.postMessage({ channel: releaseChannel, ...item.slackPayload });
      }
      if (telegramBot && telegramChatId) {
        const prefix = item.outcome === "COMPLETED" ? "🎉 [운영 완료]" : "⚠️ [재발 감지]";
        await telegramBot.sendMessage({ text: `${prefix} 티켓 #${item.ticketId} 감시 결과 처리 완료` });
      }
    }
  } catch (err) {
    console.warn("[Monitoring Sweep] Periodic sweep failed:", err);
  }
}, SWEEP_INTERVAL_MS);

poller.start();
if (telegramBot && process.env.TELEGRAM_WEBHOOK_ENABLED !== "true") {
  telegramBot.startPolling();
}

(async () => {
  try {
    const hydrated = await opsStore.hydrateFromFirestore();
    if (hydrated.tickets.length > 0) {
      const mergedCount = orchestrator.mergeRemoteTickets(hydrated.tickets);
      console.log(`[OpsStore] Hydrated ${mergedCount} persisted tickets from Firestore.`);
    }
  } catch (err) {
    console.warn("[OpsStore] Startup hydration skipped:", err);
  }

  if (isRealSlackToken && slackApp) {
    try {
      await slackApp.start(port);
      console.log(`⚡️ IrisFit Ops AI Server & Slack Bot is running on port ${port}!`);
    } catch (err: any) {
      console.warn(`[Slack Notice] Slack API auth failed (${err?.message || err}). Starting Express server in test mode.`);
      app.listen(port, () => {
        console.log(`⚡️ IrisFit Ops AI Express Server is running in test mode on http://localhost:${port}`);
      });
    }
  } else {
    console.log(`[Slack Notice] Running in standalone test mode (Dummy Slack Token).`);
    app.listen(port, () => {
      console.log(`⚡️ IrisFit Ops AI Express Server is running in test mode on http://localhost:${port}`);
    });
  }
})();
