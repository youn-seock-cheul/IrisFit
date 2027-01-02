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
import {
  OpsStore,
  OpsUserSummary,
  OpsChurnReason,
  OpsExpenseItem,
  classifyTestBotUser,
  requireAdminAuth,
  getAdminAuthStatus,
  AdminPrincipal
} from "./services/OpsStore.js";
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
telegramBot?.attachOpsStore(opsStore);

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

const MONTHLY_PRICE_USD = 3.99;
const YEARLY_PRICE_USD = 24.99;
const PLAY_FEE_RATE = 0.15; // Google Play 15% reduced service fee tier

function splitRealAndBotUsers(users: OpsUserSummary[]): {
  realUsers: OpsUserSummary[];
  botUsers: OpsUserSummary[];
} {
  const realUsers: OpsUserSummary[] = [];
  const botUsers: OpsUserSummary[] = [];
  for (const u of users) {
    const isBot = u.isTestBot !== undefined ? u.isTestBot : classifyTestBotUser(u).isTestBot;
    if (isBot) botUsers.push(u);
    else realUsers.push(u);
  }
  return { realUsers, botUsers };
}

function computeUserAnalytics(users: OpsUserSummary[]) {
  const nowMs = Date.now();
  const min10Ms = 10 * 60 * 1000;
  const day7Ms = 7 * 24 * 60 * 60 * 1000;
  const day30Ms = 30 * 24 * 60 * 60 * 1000;

  let onlineNow = 0;
  let active7d = 0;
  let active30d = 0;
  let trialUsers = 0;
  let paidUsers = 0;
  let paidMonthly = 0;
  let paidYearly = 0;
  let expiredUsers = 0;
  let freeUsers = 0;

  let sumBattery = 0;
  let sumRests = 0;
  let sumGym = 0;
  let sumCheckups = 0;
  let sumStreak = 0;
  let sumLumiFriends = 0;
  let outingUsers = 0;

  const byLang: Record<string, number> = {};
  const byCountry: Record<string, number> = {};
  const byPlanStatus: Record<string, number> = {};
  const byBasePlan: Record<string, number> = {};
  const byAppVersion: Record<string, number> = {};
  const byFontScale: Record<string, number> = {};
  const byColorTone: Record<string, number> = {};
  const byGeminiNano: Record<string, number> = {};

  for (const u of users) {
    const ts = Date.parse(u.lastActiveAt || "");
    if (!Number.isNaN(ts)) {
      if (nowMs - ts <= min10Ms) onlineNow++;
      if (nowMs - ts <= day7Ms) active7d++;
      if (nowMs - ts <= day30Ms) active30d++;
    }
    const st = (u.subscriptionStatus || "NONE").toUpperCase();
    byPlanStatus[st] = (byPlanStatus[st] || 0) + 1;
    if (st === "PAID_ACTIVE" || st === "ACTIVE" || st === "GRACE_PERIOD") {
      paidUsers++;
      const plan = (u.activeBasePlanId || "monthly").toLowerCase();
      if (plan.includes("year") || plan.includes("annual")) {
        paidYearly++;
        byBasePlan.yearly = (byBasePlan.yearly || 0) + 1;
      } else {
        paidMonthly++;
        byBasePlan.monthly = (byBasePlan.monthly || 0) + 1;
      }
    } else if (st === "TRIAL_ACTIVE" || st === "TRIAL") {
      trialUsers++;
      byBasePlan.trial = (byBasePlan.trial || 0) + 1;
    } else if (st === "EXPIRED" || st === "REVOKED" || st === "CANCELED") {
      expiredUsers++;
      byBasePlan.expired = (byBasePlan.expired || 0) + 1;
    } else {
      freeUsers++;
      byBasePlan.free = (byBasePlan.free || 0) + 1;
    }

    const lang = u.appLang || "ko";
    const country = u.countryCode || "ZZ";
    const ver = u.appVersionName || "-";
    const font = u.fontScaleStep || "NORMAL";
    const tone = u.colorTone || "WHITE";
    const nano = u.geminiNanoState || "UNKNOWN";

    byLang[lang] = (byLang[lang] || 0) + 1;
    byCountry[country] = (byCountry[country] || 0) + 1;
    byAppVersion[ver] = (byAppVersion[ver] || 0) + 1;
    byFontScale[font] = (byFontScale[font] || 0) + 1;
    byColorTone[tone] = (byColorTone[tone] || 0) + 1;
    byGeminiNano[nano] = (byGeminiNano[nano] || 0) + 1;

    sumBattery += u.eyeBatteryScore || 0;
    sumRests += u.totalRests || 0;
    sumGym += u.totalGymSessions || 0;
    sumCheckups += u.totalCheckups || 0;
    sumStreak += u.streakDays || 0;
    sumLumiFriends += u.lumiFriendsCount || 0;
    if (u.outingModeEnabled) outingUsers++;
  }

  const n = users.length;
  return {
    totalUsers: n,
    onlineNow,
    active7d,
    active30d,
    trialUsers,
    paidUsers,
    paidMonthly,
    paidYearly,
    expiredUsers,
    freeUsers,
    avgEyeBattery: n > 0 ? Math.round(sumBattery / n) : 0,
    avgRests: n > 0 ? Number((sumRests / n).toFixed(1)) : 0,
    avgGymSessions: n > 0 ? Number((sumGym / n).toFixed(1)) : 0,
    avgCheckups: n > 0 ? Number((sumCheckups / n).toFixed(1)) : 0,
    avgStreakDays: n > 0 ? Number((sumStreak / n).toFixed(1)) : 0,
    avgLumiFriends: n > 0 ? Number((sumLumiFriends / n).toFixed(1)) : 0,
    outingAdoptionPct: n > 0 ? Math.round((outingUsers / n) * 100) : 0,
    featureUsageTotals: {
      rests: sumRests,
      gym: sumGym,
      checkups: sumCheckups,
      outingUsers
    },
    byLang,
    byCountry,
    byPlanStatus,
    byBasePlan,
    byAppVersion,
    byFontScale,
    byColorTone,
    byGeminiNano
  };
}

function computeConversionAndChurn(users: OpsUserSummary[], churnReasons: OpsChurnReason[]) {
  const analytics = computeUserAnalytics(users);
  const trialOrPaidPool = analytics.trialUsers + analytics.paidUsers + analytics.expiredUsers;
  const conversionRatePct = trialOrPaidPool > 0
    ? Number(((analytics.paidUsers / trialOrPaidPool) * 100).toFixed(1))
    : 0;
  const yearlySharePct = analytics.paidUsers > 0
    ? Number(((analytics.paidYearly / analytics.paidUsers) * 100).toFixed(1))
    : 0;
  const churnEvents = churnReasons.length;
  const churnRatePct = trialOrPaidPool > 0
    ? Number(((churnEvents / trialOrPaidPool) * 100).toFixed(1))
    : 0;

  const byReason: Record<string, number> = {
    PRICE: 0,
    LOW_USAGE: 0,
    MISSING_FEATURE: 0,
    BUG_OR_UX: 0,
    OTHER: 0
  };
  const byEventType: Record<string, number> = {};
  const byLang: Record<string, number> = {};
  let sumDays = 0;
  let sumBattery = 0;

  for (const c of churnReasons) {
    byReason[c.reasonCode] = (byReason[c.reasonCode] || 0) + 1;
    byEventType[c.eventType] = (byEventType[c.eventType] || 0) + 1;
    byLang[c.appLang || "ko"] = (byLang[c.appLang || "ko"] || 0) + 1;
    sumDays += c.daysUsed || 0;
    sumBattery += c.eyeBatteryScore || 0;
  }

  return {
    funnel: {
      totalUsers: analytics.totalUsers,
      trialUsers: analytics.trialUsers,
      paidUsers: analytics.paidUsers,
      paidMonthly: analytics.paidMonthly,
      paidYearly: analytics.paidYearly,
      expiredUsers: analytics.expiredUsers,
      churnEvents,
      conversionRatePct,
      yearlySharePct,
      churnRatePct
    },
    byReason,
    byEventType,
    byLang,
    avgDaysUsedBeforeChurn: churnEvents > 0 ? Number((sumDays / churnEvents).toFixed(1)) : 0,
    avgBatteryBeforeChurn: churnEvents > 0 ? Math.round(sumBattery / churnEvents) : 0,
    usageSummary: {
      avgEyeBattery: analytics.avgEyeBattery,
      avgRests: analytics.avgRests,
      avgGymSessions: analytics.avgGymSessions,
      outingAdoptionPct: analytics.outingAdoptionPct,
      avgLumiFriends: analytics.avgLumiFriends
    }
  };
}

function computeFinanceSummary(
  users: OpsUserSummary[],
  expenses: OpsExpenseItem[],
  focusYear: number,
  usdToKrw: number
) {
  const analytics = computeUserAnalytics(users);
  const mrrGrossUsd = Number(
    (analytics.paidMonthly * MONTHLY_PRICE_USD + analytics.paidYearly * (YEARLY_PRICE_USD / 12)).toFixed(2)
  );
  const arrGrossUsd = Number((mrrGrossUsd * 12).toFixed(2));
  const playFeeMrrUsd = Number((mrrGrossUsd * PLAY_FEE_RATE).toFixed(2));
  const netMrrUsd = Number((mrrGrossUsd - playFeeMrrUsd).toFixed(2));
  const netArrUsd = Number((netMrrUsd * 12).toFixed(2));

  const mrrGrossKrw = Math.round(mrrGrossUsd * usdToKrw);
  const netMrrKrw = Math.round(netMrrUsd * usdToKrw);
  const netArrKrw = Math.round(netArrUsd * usdToKrw);
  const playFeeMrrKrw = Math.round(playFeeMrrUsd * usdToKrw);

  const byCategoryKrw: Record<string, number> = {
    CLOUD: 0,
    AI_API: 0,
    ADS_GOOGLE: 0,
    ADS_SNS: 0,
    ETC: 0
  };
  let totalExpenseKrw = 0;
  let marketingSpendKrw = 0;
  let infraSpendKrw = 0;

  const monthlyExpensesKrw = Array(12).fill(0);
  for (const e of expenses) {
    const krw = e.amountKrw || Math.round((e.amountUsd || 0) * usdToKrw);
    totalExpenseKrw += krw;
    byCategoryKrw[e.category] = (byCategoryKrw[e.category] || 0) + krw;
    if (e.category === "ADS_GOOGLE" || e.category === "ADS_SNS") {
      marketingSpendKrw += krw;
    } else {
      infraSpendKrw += krw;
    }
    if (e.month.startsWith(`${focusYear}-`)) {
      const m = Number(e.month.slice(5, 7));
      if (m >= 1 && m <= 12) monthlyExpensesKrw[m - 1] += krw;
    }
  }

  const totalExpenseUsd = Number((totalExpenseKrw / usdToKrw).toFixed(2));
  const currentMonthIdx = new Date().getFullYear() === focusYear ? new Date().getMonth() : 11;
  const currentMonthExpenseKrw = monthlyExpensesKrw[currentMonthIdx] || 0;
  const currentMonthNetProfitKrw = netMrrKrw - currentMonthExpenseKrw;
  const ytdEstimatedNetRevKrw = netMrrKrw * (currentMonthIdx + 1);
  const ytdNetProfitKrw = ytdEstimatedNetRevKrw - totalExpenseKrw;

  const estimatedCacKrw = analytics.paidUsers > 0 ? Math.round(marketingSpendKrw / analytics.paidUsers) : 0;
  const estimatedRoasPct = marketingSpendKrw > 0
    ? Number(((ytdEstimatedNetRevKrw / marketingSpendKrw) * 100).toFixed(1))
    : 0;
  const arpuUsd = analytics.paidUsers > 0 ? Number((mrrGrossUsd / analytics.paidUsers).toFixed(2)) : 0;

  const monthlySeries = Array.from({ length: 12 }, (_, idx) => {
    const monthStr = `${focusYear}-${String(idx + 1).padStart(2, "0")}`;
    const revKrw = idx <= currentMonthIdx ? netMrrKrw : 0;
    const expKrw = monthlyExpensesKrw[idx] || 0;
    return {
      month: monthStr,
      netRevenueKrw: revKrw,
      expenseKrw: expKrw,
      netProfitKrw: revKrw - expKrw
    };
  });

  return {
    usdToKrw,
    playFeeRatePct: Math.round(PLAY_FEE_RATE * 100),
    pricing: {
      monthlyUsd: MONTHLY_PRICE_USD,
      yearlyUsd: YEARLY_PRICE_USD
    },
    subscribers: {
      paidTotal: analytics.paidUsers,
      paidMonthly: analytics.paidMonthly,
      paidYearly: analytics.paidYearly,
      trialActive: analytics.trialUsers
    },
    revenue: {
      mrrGrossUsd,
      mrrGrossKrw,
      playFeeMrrUsd,
      playFeeMrrKrw,
      netMrrUsd,
      netMrrKrw,
      arrGrossUsd,
      netArrUsd,
      netArrKrw,
      arpuUsd
    },
    expensesSummary: {
      totalExpenseKrw,
      totalExpenseUsd,
      marketingSpendKrw,
      infraSpendKrw,
      currentMonthExpenseKrw,
      byCategoryKrw
    },
    profitability: {
      currentMonthNetProfitKrw,
      ytdEstimatedNetRevKrw,
      ytdNetProfitKrw,
      estimatedCacKrw,
      estimatedRoasPct
    },
    monthlySeries
  };
}

app.post("/webhook/churn-reason", (req: Request, res: Response) => {
  const b = req.body || {};
  const evRaw = String(b.eventType || "CANCEL_SUBSCRIPTION").toUpperCase();
  const rcRaw = String(b.reasonCode || "OTHER").toUpperCase();
  const comment = String(b.comment || "").trim().slice(0, 400);
  const detectedLang = String(b.appLang || (comment ? detectFeedbackLanguage(comment) : "ko")).toLowerCase().slice(0, 8);

  const entry = opsStore.addChurnReason({
    uid: b.uid ? String(b.uid).slice(0, 80) : undefined,
    eventType: (["CANCEL_SUBSCRIPTION", "DELETE_DATA", "OTHER"].includes(evRaw) ? evRaw : "OTHER") as OpsChurnReason["eventType"],
    reasonCode: (["PRICE", "LOW_USAGE", "MISSING_FEATURE", "BUG_OR_UX", "OTHER"].includes(rcRaw) ? rcRaw : "OTHER") as OpsChurnReason["reasonCode"],
    comment,
    appLang: detectedLang,
    countryCode: String(b.countryCode || "ZZ").toUpperCase().slice(0, 8),
    subscriptionStatus: String(b.subscriptionStatus || "NONE").slice(0, 32),
    activeBasePlanId: String(b.activeBasePlanId || "none").slice(0, 32),
    daysUsed: Number(b.daysUsed || 0),
    eyeBatteryScore: Number(b.eyeBatteryScore || 0),
    totalRests: Number(b.totalRests || 0),
    totalGymSessions: Number(b.totalGymSessions || 0)
  });

  res.json({ ok: true, id: entry.id });
});

app.post("/webhook/user-telemetry", (req: Request, res: Response) => {
  const b = req.body || {};
  const uid = String(b.uid || "").trim().slice(0, 80);
  if (!uid) {
    res.status(400).json({ error: "uid is required" });
    return;
  }
  const saved = opsStore.upsertAppUser({
    uid,
    rawEmail: b.email ? String(b.email) : undefined,
    appLang: b.appLang ? String(b.appLang) : undefined,
    countryCode: b.countryCode ? String(b.countryCode) : undefined,
    appVersionCode: b.appVersionCode !== undefined ? Number(b.appVersionCode) : undefined,
    appVersionName: b.appVersionName ? String(b.appVersionName) : undefined,
    subscriptionStatus: b.subscriptionStatus ? String(b.subscriptionStatus) : undefined,
    activeBasePlanId: b.activeBasePlanId ? String(b.activeBasePlanId) : undefined,
    eyeBatteryScore: b.eyeBatteryScore !== undefined ? Number(b.eyeBatteryScore) : undefined,
    totalRests: b.totalRests !== undefined ? Number(b.totalRests) : undefined,
    totalGymSessions: b.totalGymSessions !== undefined ? Number(b.totalGymSessions) : undefined,
    totalCheckups: b.totalCheckups !== undefined ? Number(b.totalCheckups) : undefined,
    streakDays: b.streakDays !== undefined ? Number(b.streakDays) : undefined,
    fontScaleStep: b.fontScaleStep ? String(b.fontScaleStep) : undefined,
    colorTone: b.colorTone ? String(b.colorTone) : undefined,
    lumiFriendsCount: b.lumiFriendsCount !== undefined ? Number(b.lumiFriendsCount) : undefined,
    outingModeEnabled: b.outingModeEnabled !== undefined ? Boolean(b.outingModeEnabled) : undefined,
    geminiNanoState: b.geminiNanoState ? String(b.geminiNanoState) : undefined,
    deviceManufacturer: b.deviceManufacturer ? String(b.deviceManufacturer) : undefined,
    deviceModel: b.deviceModel ? String(b.deviceModel) : undefined,
    sdkInt: b.sdkInt !== undefined ? Number(b.sdkInt) : undefined,
    lastActiveAt: new Date().toISOString()
  });
  res.json({ ok: true, uid: saved.uid });
});

app.get("/api/admin/overview", requireAdminAuth, async (req: Request, res: Response) => {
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

  const { users: allUsers, source: userSource } = await opsStore.listAppUsersFromFirestore();
  const { realUsers, botUsers } = splitRealAndBotUsers(allUsers);
  const userAnalytics = { ...computeUserAnalytics(realUsers), excludedBotCount: botUsers.length };
  const churnData = computeConversionAndChurn(realUsers, opsStore.listChurnReasons());
  const usdKrw = Number(process.env.USD_TO_KRW || 1400);
  const yearExpenses = opsStore.listExpenses(selectedYear);
  const financeSummary = computeFinanceSummary(realUsers, yearExpenses, focusYear, usdKrw);
  const latestReport = opsStore.listReports()[0] || null;
  const latestConvInsight = opsStore.listConversionInsights()[0] || null;
  const remoteCfg = opsStore.getRemoteConfig();
  const activeAnnCount = opsStore.listAnnouncements().filter((a) => a.active).length;
  const activeCompCount = opsStore.listCompPasses().filter((p) => p.active && Date.parse(p.expiresAt) > Date.now()).length;
  const disabledSwitches = Object.entries(remoteCfg.killSwitches).filter(([, v]) => !v).map(([k]) => k);

  res.json({
    admin,
    server: {
      uptimeSec: Math.floor(process.uptime()),
      geminiModel: process.env.GEMINI_MODEL || "gemini-2.5-flash",
      baseBranch: githubBaseBranch,
      firestoreEnabled: opsStore.isFirestoreEnabled(),
      firestoreDiag: opsStore.getFirestoreDiagnostics()
    },
    selectedYear,
    availableYears,
    yearlyComparison,
    yoy,
    counts,
    bySource,
    byLanguage,
    byCategory,
    userSource,
    userAnalytics,
    conversionSnapshot: {
      funnel: churnData.funnel,
      byReason: churnData.byReason,
      latestInsightHeadline: latestConvInsight?.headline || null
    },
    financeSnapshot: {
      usdToKrw: financeSummary.usdToKrw,
      netMrrKrw: financeSummary.revenue.netMrrKrw,
      netMrrUsd: financeSummary.revenue.netMrrUsd,
      netArrKrw: financeSummary.revenue.netArrKrw,
      netArrUsd: financeSummary.revenue.netArrUsd,
      totalExpenseKrw: financeSummary.expensesSummary.totalExpenseKrw,
      currentMonthNetProfitKrw: financeSummary.profitability.currentMonthNetProfitKrw,
      estimatedRoasPct: financeSummary.profitability.estimatedRoasPct,
      monthlySeries: financeSummary.monthlySeries
    },
    reportSnapshot: {
      reportCount: opsStore.listReports().length,
      latestTitle: latestReport?.periodLabel || null,
      latestSummary: latestReport?.executiveSummary || null,
      openActions: latestReport?.improvementRoadmap?.filter((a) => !a.convertedTicketId).length || 0
    },
    controlSnapshot: {
      version: remoteCfg.version,
      maintenanceMode: remoteCfg.maintenanceMode,
      minVersionCode: remoteCfg.minVersionCode,
      recommendedVersionCode: remoteCfg.recommendedVersionCode,
      dailyCloudAiLimit: remoteCfg.dailyCloudAiLimit,
      disabledSwitches,
      activeAnnouncements: activeAnnCount,
      activeCompPasses: activeCompCount
    }
  });
});

// --- Phase 3: Public Lightweight App Remote Config Fetch (Fail-Open on client) ---
app.get("/api/app/config", (req: Request, res: Response) => {
  const cfg = opsStore.getRemoteConfig();
  const lang = String(req.query.lang || "ko").toLowerCase().slice(0, 8);
  const versionCode = Number(req.query.versionCode || 0);
  const planStatus = String(req.query.planStatus || "NONE").toUpperCase();
  const uid = String(req.query.uid || "").trim();
  const email = String(req.query.email || "").trim().toLowerCase();

  // Passively record active app session so even existing builds show up in /admin realtime users
  if (uid || email) {
    const resolvedUid = uid || `email_${Buffer.from(email).toString("base64url").slice(0, 24)}`;
    opsStore.upsertAppUser({
      uid: resolvedUid,
      rawEmail: email || undefined,
      appLang: lang,
      appVersionCode: versionCode > 0 ? versionCode : undefined,
      subscriptionStatus: planStatus || undefined,
      lastActiveAt: new Date().toISOString()
    });
  }

  const pickLang = (map?: Record<string, string>) => {
    if (!map) return "";
    return map[lang] || map.en || map.ko || Object.values(map)[0] || "";
  };

  const nowMs = Date.now();
  const segmentFor = (status: string): "TRIAL" | "PAID" | "FREE" => {
    if (status === "TRIAL" || status === "TRIAL_ACTIVE") return "TRIAL";
    if (status === "ACTIVE" || status === "PAID_ACTIVE" || status === "GRACE_PERIOD" || status === "CANCELED") return "PAID";
    return "FREE";
  };
  const userSeg = segmentFor(planStatus);

  const matchingAnnouncements = opsStore
    .listAnnouncements()
    .filter((a) => {
      if (!a.active) return false;
      if (a.startsAt && !Number.isNaN(Date.parse(a.startsAt)) && nowMs < Date.parse(a.startsAt)) return false;
      if (a.endsAt && !Number.isNaN(Date.parse(a.endsAt)) && nowMs > Date.parse(a.endsAt)) return false;
      if (a.targetSegment !== "ALL" && a.targetSegment !== userSeg) return false;
      if (!a.targetLangs.includes("ALL") && !a.targetLangs.includes(lang)) return false;
      if (versionCode > 0 && a.minVersionCode > 0 && versionCode < a.minVersionCode) return false;
      if (versionCode > 0 && a.maxVersionCode > 0 && versionCode > a.maxVersionCode) return false;
      return true;
    })
    .slice(0, 3)
    .map((a) => ({
      id: a.id,
      style: a.style,
      title: pickLang(a.titles),
      body: pickLang(a.bodies),
      ctaUrl: a.ctaUrl || "",
      ctaLabel: pickLang(a.ctaLabels)
    }));

  const comp = opsStore.findActiveCompPass(uid, email);

  res.json({
    version: cfg.version,
    minVersionCode: cfg.minVersionCode,
    recommendedVersionCode: cfg.recommendedVersionCode,
    playStoreUrl: cfg.playStoreUrl,
    maintenanceMode: cfg.maintenanceMode,
    maintenanceMessage: pickLang(cfg.maintenanceMessages),
    killSwitches: cfg.killSwitches,
    dailyCloudAiLimit: cfg.dailyCloudAiLimit,
    announcements: matchingAnnouncements,
    compPass: comp
      ? {
          active: true,
          expiresAtMillis: Date.parse(comp.expiresAt),
          reason: comp.reason
        }
      : { active: false, expiresAtMillis: 0, reason: "" }
  });
});

// --- Phase 3: Admin Remote Control Center APIs ---
app.get("/api/admin/control", requireAdminAuth, (_req: Request, res: Response) => {
  res.json({
    config: opsStore.getRemoteConfig(),
    history: opsStore.listConfigHistory(),
    announcements: opsStore.listAnnouncements(),
    compPasses: opsStore.listCompPasses()
  });
});

app.post("/api/admin/control/config", requireAdminAuth, (req: Request, res: Response) => {
  const admin = (req as any).adminPrincipal as AdminPrincipal;
  const b = req.body || {};
  const patch: any = {};
  if (b.minVersionCode !== undefined) patch.minVersionCode = Number(b.minVersionCode);
  if (b.recommendedVersionCode !== undefined) patch.recommendedVersionCode = Number(b.recommendedVersionCode);
  if (b.playStoreUrl !== undefined) patch.playStoreUrl = String(b.playStoreUrl).trim().slice(0, 300);
  if (b.maintenanceMode !== undefined) patch.maintenanceMode = Boolean(b.maintenanceMode);
  if (b.maintenanceMessages && typeof b.maintenanceMessages === "object") patch.maintenanceMessages = b.maintenanceMessages;
  if (b.killSwitches && typeof b.killSwitches === "object") patch.killSwitches = b.killSwitches;
  if (b.dailyCloudAiLimit !== undefined) patch.dailyCloudAiLimit = Number(b.dailyCloudAiLimit);

  const changeNote = String(b.changeNote || "원격 통제 설정 변경").trim();
  const { config } = opsStore.updateRemoteConfig(patch, admin.email, changeNote);
  opsStore.recordAudit(
    admin.email,
    "UPDATE_REMOTE_CONFIG",
    `v${config.version}`,
    `${changeNote} (점검:${config.maintenanceMode ? "ON" : "OFF"}, 최소버전:${config.minVersionCode}, AI한도:${config.dailyCloudAiLimit})`
  );
  res.json({ ok: true, config, history: opsStore.listConfigHistory() });
});

app.post("/api/admin/control/rollback", requireAdminAuth, (req: Request, res: Response) => {
  const admin = (req as any).adminPrincipal as AdminPrincipal;
  const snapshotId = String(req.body?.snapshotId || "").trim();
  const restored = opsStore.rollbackRemoteConfig(snapshotId, admin.email);
  if (!restored) {
    res.status(404).json({ error: "해당 스냅샷을 찾을 수 없습니다." });
    return;
  }
  opsStore.recordAudit(admin.email, "ROLLBACK_REMOTE_CONFIG", `v${restored.version}`, `스냅샷 ${snapshotId}으로 1-Click 롤백 완료`);
  res.json({ ok: true, config: restored, history: opsStore.listConfigHistory() });
});

app.post("/api/admin/control/translate-6lang", requireAdminAuth, async (req: Request, res: Response) => {
  const titleKo = String(req.body?.titleKo || "").trim();
  const bodyKo = String(req.body?.bodyKo || "").trim();
  const ctaKo = String(req.body?.ctaKo || "").trim();
  const [titles, bodies, ctaLabels] = await Promise.all([
    titleKo ? insightsAgent.translateToAllSixLanguages(titleKo) : Promise.resolve({}),
    bodyKo ? insightsAgent.translateToAllSixLanguages(bodyKo) : Promise.resolve({}),
    ctaKo ? insightsAgent.translateToAllSixLanguages(ctaKo) : Promise.resolve({})
  ]);
  res.json({ ok: true, titles, bodies, ctaLabels });
});

app.post("/api/admin/control/announcements", requireAdminAuth, (req: Request, res: Response) => {
  const admin = (req as any).adminPrincipal as AdminPrincipal;
  const b = req.body || {};
  if (!b.titles?.ko && !b.bodies?.ko) {
    res.status(400).json({ error: "공지 제목 또는 내용을 입력해 주세요." });
    return;
  }
  const item = opsStore.saveAnnouncement({
    id: b.id,
    active: b.active !== false,
    style: b.style === "MODAL" ? "MODAL" : "BANNER",
    targetSegment: b.targetSegment || "ALL",
    targetLangs: Array.isArray(b.targetLangs) && b.targetLangs.length ? b.targetLangs : ["ALL"],
    minVersionCode: Number(b.minVersionCode || 0),
    maxVersionCode: Number(b.maxVersionCode || 0),
    titles: b.titles || {},
    bodies: b.bodies || {},
    ctaUrl: b.ctaUrl,
    ctaLabels: b.ctaLabels,
    startsAt: b.startsAt,
    endsAt: b.endsAt,
    createdBy: admin.email
  });
  opsStore.recordAudit(admin.email, "SAVE_ANNOUNCEMENT", item.id, `[${item.style}/${item.targetSegment}] ${item.titles.ko || item.bodies.ko}`);
  res.json({ ok: true, announcement: item });
});

app.patch("/api/admin/control/announcements/:id", requireAdminAuth, (req: Request, res: Response) => {
  const admin = (req as any).adminPrincipal as AdminPrincipal;
  const id = String(req.params.id || "");
  const active = Boolean(req.body?.active);
  const updated = opsStore.toggleAnnouncement(id, active);
  if (!updated) {
    res.status(404).json({ error: "공지를 찾을 수 없습니다." });
    return;
  }
  opsStore.recordAudit(admin.email, "TOGGLE_ANNOUNCEMENT", id, `공지 상태 → ${active ? "활성화" : "중지"}`);
  res.json({ ok: true, announcement: updated });
});

app.delete("/api/admin/control/announcements/:id", requireAdminAuth, (req: Request, res: Response) => {
  const admin = (req as any).adminPrincipal as AdminPrincipal;
  const id = String(req.params.id || "");
  if (!opsStore.deleteAnnouncement(id)) {
    res.status(404).json({ error: "공지를 찾을 수 없습니다." });
    return;
  }
  opsStore.recordAudit(admin.email, "DELETE_ANNOUNCEMENT", id, "원격 공지 삭제");
  res.json({ ok: true });
});

app.post("/api/admin/control/comp-passes", requireAdminAuth, (req: Request, res: Response) => {
  const admin = (req as any).adminPrincipal as AdminPrincipal;
  const b = req.body || {};
  const targetEmail = String(b.targetEmail || "").trim().toLowerCase();
  const targetUid = String(b.targetUid || "").trim();
  if (!targetEmail && !targetUid) {
    res.status(400).json({ error: "대상 이메일 또는 UID를 입력해 주세요." });
    return;
  }
  const pass = opsStore.grantCompPass({
    targetEmail,
    targetUid: targetUid || undefined,
    days: Number(b.days || 30),
    reason: String(b.reason || "VIP / CS 지원 이용권"),
    grantedBy: admin.email
  });
  opsStore.recordAudit(admin.email, "GRANT_COMP_PASS", pass.id, `${pass.targetEmail || pass.targetUid} · ${pass.days}일 (${pass.reason})`);
  res.json({ ok: true, compPass: pass });
});

app.delete("/api/admin/control/comp-passes/:id", requireAdminAuth, (req: Request, res: Response) => {
  const admin = (req as any).adminPrincipal as AdminPrincipal;
  const id = String(req.params.id || "");
  if (!opsStore.revokeCompPass(id)) {
    res.status(404).json({ error: "이용권을 찾을 수 없습니다." });
    return;
  }
  opsStore.recordAudit(admin.email, "REVOKE_COMP_PASS", id, "VIP/CS 이용권 회수");
  res.json({ ok: true });
});

app.get("/api/admin/users", requireAdminAuth, async (req: Request, res: Response) => {
  const forceRefresh = String(req.query.refresh || "") === "1";
  const includeBots = String(req.query.includeBots || "") === "1";
  const { users: allUsers, source } = await opsStore.listAppUsersFromFirestore(forceRefresh);
  const { realUsers, botUsers } = splitRealAndBotUsers(allUsers);
  const pool = includeBots ? allUsers : realUsers;
  const analytics = { ...computeUserAnalytics(pool), excludedBotCount: botUsers.length };

  const search = String(req.query.search || "").trim().toLowerCase();
  const langFilter = String(req.query.lang || "ALL").trim().toLowerCase();
  const statusFilter = String(req.query.status || "ALL").trim().toUpperCase();
  const countryFilter = String(req.query.country || "ALL").trim().toUpperCase();

  const filtered = pool.filter((u) => {
    if (langFilter !== "all" && u.appLang.toLowerCase() !== langFilter) return false;
    if (statusFilter !== "ALL" && u.subscriptionStatus.toUpperCase() !== statusFilter) return false;
    if (countryFilter !== "ALL" && u.countryCode.toUpperCase() !== countryFilter) return false;
    if (search) {
      const hay = `${u.uid} ${u.emailMasked} ${u.countryCode} ${u.appLang} ${u.deviceModel} ${u.appVersionName}`.toLowerCase();
      if (!hay.includes(search)) return false;
    }
    return true;
  });

  res.json({
    source,
    firestoreDiag: opsStore.getFirestoreDiagnostics(),
    includeBots,
    realUserCount: realUsers.length,
    excludedBotCount: botUsers.length,
    analytics,
    totalFiltered: filtered.length,
    users: filtered.slice(0, 200)
  });
});

app.get("/api/admin/churn", requireAdminAuth, async (_req: Request, res: Response) => {
  const { users: allUsers, source } = await opsStore.listAppUsersFromFirestore();
  const { realUsers } = splitRealAndBotUsers(allUsers);
  const reasons = opsStore.listChurnReasons();
  const summary = computeConversionAndChurn(realUsers, reasons);
  res.json({
    source,
    ...summary,
    reasons: reasons.slice(0, 150),
    insights: opsStore.listConversionInsights()
  });
});

app.post("/api/admin/churn/:id/translate", requireAdminAuth, async (req: Request, res: Response) => {
  const admin = (req as any).adminPrincipal as AdminPrincipal;
  const id = String(req.params.id || "");
  const target = opsStore.listChurnReasons().find((c) => c.id === id);
  if (!target) {
    res.status(404).json({ error: "이탈 피드백을 찾을 수 없습니다." });
    return;
  }
  const result = await insightsAgent.translateFeedbackToKorean(target.comment || "");
  opsStore.updateChurnTranslation(id, result.koTranslation);
  opsStore.recordAudit(admin.email, "TRANSLATE_CHURN", id, `이탈 사유(${result.lang}) 한국어 번역`);
  res.json({ ok: true, ...result });
});

app.post("/api/admin/churn/insights", requireAdminAuth, async (req: Request, res: Response) => {
  const admin = (req as any).adminPrincipal as AdminPrincipal;
  const { users: allUsers } = await opsStore.listAppUsersFromFirestore();
  const { realUsers } = splitRealAndBotUsers(allUsers);
  const reasons = opsStore.listChurnReasons();
  const summary = computeConversionAndChurn(realUsers, reasons);

  const insight = await insightsAgent.generateConversionChurnInsights({
    funnel: summary.funnel,
    byReason: summary.byReason,
    usageSummary: summary.usageSummary,
    recentComments: reasons.slice(0, 30),
    createdBy: admin.email
  });
  opsStore.saveConversionInsight(insight);
  opsStore.recordAudit(admin.email, "GENERATE_CHURN_INSIGHT", insight.id, insight.headline.slice(0, 100));
  res.json({ ok: true, insight });
});

app.post("/api/admin/churn/action-to-ticket", requireAdminAuth, (req: Request, res: Response) => {
  const admin = (req as any).adminPrincipal as AdminPrincipal;
  const insightId = String(req.body?.insightId || "");
  const actionId = String(req.body?.actionId || "");
  const insight = opsStore.getConversionInsight(insightId);
  if (!insight) {
    res.status(404).json({ error: "인사이트를 찾을 수 없습니다." });
    return;
  }
  const action = insight.actionPlans.find((a) => a.id === actionId);
  if (!action) {
    res.status(404).json({ error: "개선 항목을 찾을 수 없습니다." });
    return;
  }
  if (action.convertedTicketId) {
    res.json({ ok: true, ticket: orchestrator.getTicket(action.convertedTicketId), alreadyConverted: true });
    return;
  }
  const ticket = orchestrator.createManualImprovementTicket({
    title: action.title,
    component: action.component,
    actionPlan: `${action.detail} (기대 효과: ${action.expectedImpact})`,
    priority: action.priority,
    adminEmail: admin.email
  });
  action.convertedTicketId = ticket.id;
  opsStore.saveConversionInsight(insight);
  opsStore.recordAudit(admin.email, "CHURN_ACTION_TO_TICKET", ticket.id, `전환/이탈 인사이트 ${insight.id} → 티켓 등록`);
  res.json({ ok: true, ticket });
});

app.get("/api/admin/finance", requireAdminAuth, async (req: Request, res: Response) => {
  const LAUNCH_YEAR = Number(process.env.APP_LAUNCH_YEAR || 2026);
  const nowYear = Math.max(LAUNCH_YEAR, new Date().getFullYear());
  const requestedYear = String(req.query.year || String(nowYear)).trim().toUpperCase();
  const focusYear = requestedYear === "ALL" ? nowYear : (Number(requestedYear) || nowYear);
  const usdToKrw = Math.max(500, Math.min(3000, Number(req.query.usdKrw || process.env.USD_TO_KRW || 1400)));

  const { users: allUsers, source } = await opsStore.listAppUsersFromFirestore();
  const { realUsers } = splitRealAndBotUsers(allUsers);
  const expenses = opsStore.listExpenses(requestedYear === "ALL" ? "ALL" : String(focusYear));
  const summary = computeFinanceSummary(realUsers, expenses, focusYear, usdToKrw);

  res.json({
    source,
    year: requestedYear,
    focusYear,
    summary,
    expenses
  });
});

app.post("/api/admin/finance/expenses", requireAdminAuth, (req: Request, res: Response) => {
  const admin = (req as any).adminPrincipal as AdminPrincipal;
  const b = req.body || {};
  const month = String(b.month || new Date().toISOString().slice(0, 7)).trim();
  if (!/^\d{4}-\d{2}$/.test(month)) {
    res.status(400).json({ error: "월 형식은 YYYY-MM 이어야 합니다." });
    return;
  }
  const catRaw = String(b.category || "ETC").toUpperCase();
  const category = (["CLOUD", "AI_API", "ADS_GOOGLE", "ADS_SNS", "ETC"].includes(catRaw) ? catRaw : "ETC") as OpsExpenseItem["category"];
  const title = String(b.title || "").trim();
  if (!title) {
    res.status(400).json({ error: "지출 항목명을 입력해 주세요." });
    return;
  }
  const usdRate = Math.max(500, Number(b.usdKrw || process.env.USD_TO_KRW || 1400));
  const rawKrw = Number(b.amountKrw || 0);
  const rawUsd = Number(b.amountUsd || 0);
  const amountKrw = rawKrw > 0 ? Math.round(rawKrw) : Math.round(rawUsd * usdRate);
  const amountUsd = rawUsd > 0 ? Number(rawUsd.toFixed(2)) : Number((amountKrw / usdRate).toFixed(2));

  const item = opsStore.addExpense({
    month,
    category,
    title,
    amountKrw,
    amountUsd,
    note: b.note ? String(b.note) : undefined,
    createdBy: admin.email
  });
  opsStore.recordAudit(admin.email, "ADD_EXPENSE", item.id, `${item.month} [${item.category}] ${item.title} (₩${item.amountKrw.toLocaleString()})`);
  res.json({ ok: true, expense: item });
});

app.delete("/api/admin/finance/expenses/:id", requireAdminAuth, (req: Request, res: Response) => {
  const admin = (req as any).adminPrincipal as AdminPrincipal;
  const id = String(req.params.id || "");
  const ok = opsStore.deleteExpense(id);
  if (!ok) {
    res.status(404).json({ error: "지출 항목을 찾을 수 없습니다." });
    return;
  }
  opsStore.recordAudit(admin.email, "DELETE_EXPENSE", id, "지출 항목 삭제");
  res.json({ ok: true });
});

app.get("/api/admin/finance/export.csv", requireAdminAuth, async (req: Request, res: Response) => {
  const year = String(req.query.year || "ALL").trim().toUpperCase();
  const expenses = opsStore.listExpenses(year);
  const csvEsc = (v: unknown) => `"${String(v ?? "").replace(/"/g, '""')}"`;
  const header = ["ID", "Month", "Category", "Title", "Amount_KRW", "Amount_USD", "Note", "CreatedBy", "CreatedAt"].join(",");
  const rows = expenses.map((e) =>
    [e.id, e.month, e.category, e.title, e.amountKrw, e.amountUsd, e.note || "", e.createdBy, e.createdAt]
      .map(csvEsc)
      .join(",")
  );
  const bom = "\uFEFF";
  res.setHeader("Content-Type", "text/csv; charset=utf-8");
  res.setHeader("Content-Disposition", `attachment; filename="irisfit_finance_${year.toLowerCase()}.csv"`);
  res.send(bom + [header, ...rows].join("\r\n"));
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
  const remoteCfg = opsStore.getRemoteConfig();
  if (!remoteCfg.killSwitches.enableLumiCloudChat) {
    res.status(503).json({ error: "Lumi Cloud AI is temporarily paused by remote ops control." });
    return;
  }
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

poller.attachOpsStore(opsStore);

app.post("/api/admin/poll", requireAdminAuth, async (req: Request, res: Response) => {
  const admin = (req as any).adminPrincipal as AdminPrincipal;
  const b = req.body || {};
  const fromDate = typeof b.fromDate === "string" && /^\d{4}-\d{2}-\d{2}$/.test(b.fromDate) ? b.fromDate : undefined;
  const toDate = typeof b.toDate === "string" && /^\d{4}-\d{2}-\d{2}$/.test(b.toDate) ? b.toDate : undefined;
  const includeReadGmail = b.includeReadGmail !== undefined ? Boolean(b.includeReadGmail) : Boolean(fromDate || toDate);
  const maxResults = Number.isFinite(Number(b.maxResults)) ? Number(b.maxResults) : 20;
  const days = Number.isFinite(Number(b.days)) ? Number(b.days) : 3;

  const counts = await poller.pollOnce({ includeReadGmail, days, fromDate, toDate, maxResults });
  const rangeDesc = fromDate || toDate ? `${fromDate || "..."} ~ ${toDate || "오늘"}` : `최근 ${days}일`;
  opsStore.recordAudit(
    admin.email,
    "MANUAL_POLL",
    "INTAKE",
    `수동 수집 (${rangeDesc}, 읽은메일:${includeReadGmail ? "포함" : "제외"} · Gmail ${counts.gmailCount}건 · Play ${counts.playReviewCount}건)`
  );
  res.json({ ok: true, gmail: counts.gmailCount, playReviews: counts.playReviewCount, ...counts });
});

app.get("/api/admin/telegram-logs", requireAdminAuth, (req: Request, res: Response) => {
  const ticketId = typeof req.query.ticketId === "string" && req.query.ticketId.trim() ? req.query.ticketId.trim() : undefined;
  const limit = Math.max(10, Math.min(200, Number(req.query.limit || 80)));
  res.json({ logs: opsStore.listTelegramLogs(limit, ticketId) });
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
    await poller.hydrateState();
  } catch (err) {
    console.warn("[OpsStore] Startup hydration skipped:", err);
  }
  poller.start();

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
