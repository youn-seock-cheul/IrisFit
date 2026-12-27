import express, { Request, Response } from "express";
import dotenv from "dotenv";
import * as bolt from "@slack/bolt";
const { App, ExpressReceiver } = bolt;
import { AgentOrchestrator } from "./orchestrator/AgentOrchestrator.js";
import { GitHubClient } from "./github/GitHubClient.js";
import { IntakePoller } from "./services/IntakePoller.js";

dotenv.config();

const port = process.env.PORT || 3000;
const slackBotToken = process.env.SLACK_BOT_TOKEN || "xoxb-dummy-token";
const slackSigningSecret = process.env.SLACK_SIGNING_SECRET || "dummy-secret";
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
const orchestrator = new AgentOrchestrator(githubClient);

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
  const { ticket, slackPayload } = await orchestrator.processIncomingFeedback('GMAIL', feedback, userContact);

  if (slackApp) {
    const channelId = process.env.SLACK_CHANNEL_INTAKE || "C0123456789";
    try {
      await slackApp.client.chat.postMessage({ channel: channelId, ...slackPayload });
    } catch (err: any) {
      console.warn("[Slack Warning] Could not post to Slack channel:", err?.message || err);
    }
  } else {
    console.log(`[Standalone Mode] Ticket #${ticket.id} generated. Root cause: ${ticket.rootCauseAnalysis}`);
  }

  res.json({ success: true, ticketId: ticket.id, status: ticket.status, triage: ticket.rootCauseAnalysis });
});

app.post("/webhook/play-reviews", async (req: Request, res: Response) => {
  const { reviewText, rating, user, reviewId } = req.body;
  if (!reviewText) {
    res.status(400).json({ error: "Missing required parameter 'reviewText'" });
    return;
  }

  console.log(`[Ingest] Received Play Store Review (${rating} stars)`);
  const { ticket, slackPayload } = await orchestrator.processIncomingFeedback(
    'PLAY_STORE',
    `[별점: ${rating}점] ${reviewText}`,
    user,
    undefined,
    reviewId
  );

  if (slackApp) {
    const channelId = process.env.SLACK_CHANNEL_INTAKE || "C0123456789";
    try {
      await slackApp.client.chat.postMessage({ channel: channelId, ...slackPayload });
    } catch (err: any) {
      console.warn("[Slack Warning] Could not post to Slack channel:", err?.message || err);
    }
  } else {
    console.log(`[Standalone Mode] Ticket #${ticket.id} generated. Root cause: ${ticket.rootCauseAnalysis}`);
  }

  res.json({ success: true, ticketId: ticket.id, status: ticket.status, triage: ticket.rootCauseAnalysis });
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

  if (recurredTickets.length > 0 && slackApp) {
    const releaseChannel = process.env.SLACK_CHANNEL_RELEASES || process.env.SLACK_CHANNEL_INTAKE || "C0123456789";
    for (const t of recurredTickets) {
      try {
        await slackApp.client.chat.postMessage({
          channel: releaseChannel,
          text: `🚨 *[재발 감지]* 배포된 티켓 #${t.id} (versionCode=${t.deployedVersionCode})에서 동일 영역 오류 감지: ${issueTitle}`
        });
      } catch (err: any) {
        console.warn("[Slack Warning] Could not post recurrence alert:", err?.message || err);
      }
    }
  }

  const { ticket, slackPayload } = await orchestrator.processIncomingFeedback(
    'CRASHLYTICS',
    `[Crashlytics Alert v${appVersion}] ${issueTitle}`,
    'System Alert',
    stackTrace
  );

  if (slackApp) {
    const channelId = process.env.SLACK_CHANNEL_INTAKE || "C0123456789";
    try {
      await slackApp.client.chat.postMessage({ channel: channelId, ...slackPayload });
    } catch (err: any) {
      console.warn("[Slack Warning] Could not post to Slack channel:", err?.message || err);
    }
  } else {
    console.log(`[Standalone Mode] Ticket #${ticket.id} generated. Root cause: ${ticket.rootCauseAnalysis}`);
  }

  res.json({
    success: true,
    ticketId: ticket.id,
    status: ticket.status,
    triage: ticket.rootCauseAnalysis,
    recurredTickets: recurredTickets.map((t) => t.id)
  });
});

app.get("/ops/tickets", (req: Request, res: Response) => {
  res.json({ tickets: orchestrator.listTickets() });
});

app.post("/ops/monitoring/sweep", async (req: Request, res: Response) => {
  if (opsCallbackSecret && req.header("x-ops-secret") !== opsCallbackSecret) {
    res.status(401).json({ error: "Unauthorized sweep request" });
    return;
  }

  const results = await orchestrator.runMonitoringSweep();
  if (slackApp && results.length > 0) {
    const releaseChannel = process.env.SLACK_CHANNEL_RELEASES || process.env.SLACK_CHANNEL_INTAKE || "C0123456789";
    for (const item of results) {
      try {
        await slackApp.client.chat.postMessage({ channel: releaseChannel, ...item.slackPayload });
      } catch (err: any) {
        console.warn("[Slack Warning] Could not post monitoring sweep result:", err?.message || err);
      }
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

  const { ticketId, prNumber, prUrl, testSummary, verificationGuide } = req.body;
  if (!ticketId || !prUrl) {
    res.status(400).json({ error: "Missing 'ticketId' or 'prUrl'" });
    return;
  }

  const { ticket, slackPayload } = orchestrator.handlePrReady({
    ticketId,
    prNumber: Number(prNumber || 0),
    prUrl,
    testSummary: testSummary || "단위 테스트 및 릴리스 경계 검증 통과",
    verificationGuide: verificationGuide || "내부 테스트 앱에서 수정 사항을 확인해 주세요."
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

  res.json({ success: true, ticketId: ticket.id, status: ticket.status, prUrl: ticket.prUrl });
});

const poller = new IntakePoller(async (item) => {
  const { ticket, slackPayload } = await orchestrator.processIncomingFeedback(
    item.source,
    item.rawFeedback,
    item.userContact,
    undefined,
    item.reviewId
  );
  if (slackApp) {
    const channelId = process.env.SLACK_CHANNEL_INTAKE || "C0123456789";
    await slackApp.client.chat.postMessage({ channel: channelId, ...slackPayload });
  } else {
    console.log(`[Poller] Ticket #${ticket.id} (${item.source}) created.`);
  }
});

app.post("/ops/poll", async (req: Request, res: Response) => {
  if (opsCallbackSecret && req.header("x-ops-secret") !== opsCallbackSecret) {
    res.status(401).json({ error: "Unauthorized poll request" });
    return;
  }
  const counts = await poller.pollOnce();
  res.json({ success: true, ...counts });
});

const SWEEP_INTERVAL_MS = 15 * 60 * 1000;
setInterval(async () => {
  try {
    const results = await orchestrator.runMonitoringSweep();
    if (slackApp && results.length > 0) {
      const releaseChannel = process.env.SLACK_CHANNEL_RELEASES || process.env.SLACK_CHANNEL_INTAKE || "C0123456789";
      for (const item of results) {
        await slackApp.client.chat.postMessage({ channel: releaseChannel, ...item.slackPayload });
      }
    }
  } catch (err) {
    console.warn("[Monitoring Sweep] Periodic sweep failed:", err);
  }
}, SWEEP_INTERVAL_MS);

poller.start();

(async () => {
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
