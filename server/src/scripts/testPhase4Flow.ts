import assert from "node:assert/strict";
import fs from "node:fs";
import os from "node:os";
import path from "node:path";
import { AgentOrchestrator } from "../orchestrator/AgentOrchestrator.js";
import { TelegramBotAdapter } from "../telegram/TelegramBotAdapter.js";

async function runTests() {
  const tempDir = fs.mkdtempSync(path.join(os.tmpdir(), "irisfit-ops-test-"));

  try {
    // 1. Clean path: Intake -> Fix Approved -> PR Ready -> Release Approved -> 48h Sweep (0 recurrences) -> COMPLETED
    const orch = new AgentOrchestrator(undefined, undefined, tempDir, undefined, 48);
    const { ticket } = await orch.processIncomingFeedback(
      "GMAIL",
      "결제 화면에서 구독 버튼이 동작하지 않습니다.",
      "tester@example.com"
    );
    assert.equal(ticket.status, "TRIAGED");

    await orch.handleApproveFix(ticket.id);
    assert.equal(orch.getTicket(ticket.id)?.status, "FIX_APPROVED");

    const prRes = orch.handlePrReady({
      ticketId: ticket.id,
      prNumber: 42,
      prUrl: "https://github.com/youn-seock-cheul/IrisFit/pull/42",
      testSummary: "157 unit tests passed",
      verificationGuide: "구독 버튼 탭 동작 확인"
    });
    assert.equal(prRes.ticket?.status, "PR_CREATED");

    await orch.handleApproveRelease(ticket.id, 26112921);
    const deployed = orch.getTicket(ticket.id)!;
    assert.equal(deployed.status, "DEPLOYED");
    assert.equal(deployed.deployedVersionCode, 26112921);

    // Before 48h elapsed -> nothing swept
    const earlySweep = await orch.runMonitoringSweep(Date.now() + 10 * 60 * 60 * 1000);
    assert.equal(earlySweep.length, 0);

    // After 48h elapsed with 0 recurrences -> COMPLETED
    const finalSweep = await orch.runMonitoringSweep(Date.now() + 49 * 60 * 60 * 1000);
    assert.equal(finalSweep.length, 1);
    assert.equal(finalSweep[0].outcome, "COMPLETED");
    assert.equal(orch.getTicket(ticket.id)?.status, "COMPLETED");

    // 2. Recurrence path: Crashlytics recurrence blocks auto-completion
    const { ticket: t2 } = await orch.processIncomingFeedback(
      "PLAY_STORE",
      "결제 후 크래시가 발생합니다.",
      "play-user",
      undefined,
      "rev-999"
    );
    await orch.handleApproveFix(t2.id);
    orch.handlePrReady({
      ticketId: t2.id,
      prNumber: 43,
      prUrl: "https://github.com/youn-seock-cheul/IrisFit/pull/43",
      testSummary: "OK",
      verificationGuide: "Check billing"
    });
    await orch.handleApproveRelease(t2.id, 26112922);

    const matched = orch.recordCrashRecurrence({
      appVersion: "1.0.1",
      versionCode: 26112922,
      issueTitle: "BillingManager IllegalStateException",
      stackTrace: "at com.example.myapplication.billing.BillingManager"
    });
    assert.equal(matched.length, 1);
    assert.equal(orch.getTicket(t2.id)?.recurrenceCount, 1);

    const blockedSweep = await orch.runMonitoringSweep(Date.now() + 49 * 60 * 60 * 1000);
    assert.equal(blockedSweep.length, 1);
    assert.equal(blockedSweep[0].outcome, "RECURRENCE_BLOCKED");
    assert.equal(orch.getTicket(t2.id)?.status, "DEPLOYED");

    // 3. Classification + Hold -> Release Hold -> Reject flow
    const { ticket: t3 } = await orch.processIncomingFeedback(
      "PLAY_STORE",
      "사용법이 너무 좋아요 감사합니다",
      "happy-user"
    );
    assert.equal(t3.category, "NON_DEV");
    await orch.handleReplyOnly(t3.id);
    assert.equal(orch.getTicket(t3.id)?.status, "COMPLETED");

    const { ticket: t4 } = await orch.processIncomingFeedback(
      "GMAIL",
      "눈 운동 화면에 새로운 모드 개선 요청합니다.",
      "feature-user@example.com"
    );
    assert.equal(t4.category, "DEV");
    orch.handleHoldTicket(t4.id);
    assert.equal(orch.getTicket(t4.id)?.status, "ON_HOLD");
    assert.equal(orch.listHeldTickets().length, 1);

    await orch.handleReleaseHold(t4.id);
    assert.equal(orch.getTicket(t4.id)?.status, "TRIAGED");

    orch.handleRejectTicket(t4.id);
    assert.equal(orch.getTicket(t4.id)?.status, "REJECTED");

    // 4. Grouping + batch reply (Gmail + Play Store) for both NON_DEV and DEV
    const g1 = await orch.processIncomingFeedback("GMAIL", "앱 사용법 문의드립니다.", "q1@example.com");
    const g2 = await orch.processIncomingFeedback("PLAY_STORE", "어떻게 쓰는지 궁금해요", "play-q2", undefined, "rev-q2");
    assert.equal(g1.ticket.category, "NON_DEV");
    assert.equal(g2.groupedIntoLeaderId, g1.ticket.id);
    assert.equal(orch.getGroupMembers(g1.ticket.id).length, 2);

    await orch.handleReplyOnly(g1.ticket.id);
    assert.equal(orch.getTicket(g1.ticket.id)?.status, "COMPLETED");
    assert.equal(orch.getTicket(g2.ticket.id)?.status, "COMPLETED");

    const d1 = await orch.processIncomingFeedback("GMAIL", "Google 로그인 연결이 안 됩니다.", "dev1@example.com");
    const d2 = await orch.processIncomingFeedback("PLAY_STORE", "구글 로그인 오류가 나요", "play-dev2", undefined, "rev-dev2");
    assert.equal(d1.ticket.category, "DEV");
    assert.equal(d2.groupedIntoLeaderId, d1.ticket.id);
    await orch.handleApproveFix(d1.ticket.id);
    orch.handlePrReady({
      ticketId: d1.ticket.id,
      prNumber: 99,
      prUrl: "https://github.com/youn-seock-cheul/IrisFit/pull/99",
      testSummary: "OK",
      verificationGuide: "Check login"
    });
    await orch.handleApproveRelease(d1.ticket.id, 26112924);
    const groupSweep = await orch.runMonitoringSweep(Date.now() + 49 * 60 * 60 * 1000);
    assert.equal(groupSweep.some((s) => s.ticketId === d1.ticket.id && s.outcome === "COMPLETED"), true);
    assert.equal(orch.getTicket(d1.ticket.id)?.status, "COMPLETED");
    assert.equal(orch.getTicket(d2.ticket.id)?.status, "COMPLETED");

    // 5. TelegramBotAdapter card formatting + inline callback handling
    const tgCard = TelegramBotAdapter.formatTriageMessage({
      ticketId: "TK-TG-1",
      category: "NON_DEV",
      source: "GMAIL",
      userContact: "tg@example.com",
      rawFeedback: "사용법 문의",
      requirementAnalysis: "일반 문의",
      rootCauseAnalysis: "일반 문의",
      proposedFix: "답변 발송",
      affectedComponent: "CS",
      suggestedUserReply: "안녕하세요!",
      groupedCount: 2,
      groupedBreakdown: "Gmail 1건 · Play 리뷰 1건"
    });
    assert.equal(tgCard.reply_markup?.inline_keyboard.flat().some((b) => b.callback_data === "reply_only:TK-TG-1"), true);
    assert.equal(tgCard.text.includes("동일 요청 묶음"), true);

    console.log("ALL PHASE 4 FLOW TESTS PASSED (5/5 scenarios)");
  } finally {
    fs.rmSync(tempDir, { recursive: true, force: true });
  }
}

runTests().catch((err) => {
  console.error("Phase 4 flow test failed:", err);
  process.exit(1);
});
