import fs from "node:fs";
import path from "node:path";
import { SlackBlockKit, TriageCardParams } from "../slack/SlackBlockKit.js";
import { GitHubClient } from "../github/GitHubClient.js";
import { GeminiTriageAgent, TriageCategory, TriageResult } from "../ai/GeminiTriageAgent.js";
import { ReplyService, UserReplyResult } from "../services/ReplyService.js";

export type TicketStatus =
  | 'RECEIVED'
  | 'TRIAGED'
  | 'ON_HOLD'
  | 'REJECTED'
  | 'FIX_APPROVED'
  | 'PR_CREATED'
  | 'TESTED_INTERNAL'
  | 'RELEASE_APPROVED'
  | 'DEPLOYED'
  | 'COMPLETED';

export interface OpsTicket {
  id: string;
  source: 'GMAIL' | 'PLAY_STORE' | 'CRASHLYTICS';
  category?: TriageCategory;
  rawFeedback: string;
  userContact?: string;
  reviewId?: string;
  matchedCrashLog?: string;
  severity?: 'P0' | 'P1' | 'P2';
  requirementAnalysis?: string;
  rootCauseAnalysis?: string;
  proposedFix?: string;
  affectedComponent?: string;
  suggestedUserReply?: string;
  status: TicketStatus;
  createdAt: string;
  updatedAt: string;
  issueNumber?: number | null;
  prNumber?: number;
  prUrl?: string;
  deployedVersionCode?: number;
  monitoringStartedAt?: string;
  monitoringEndsAt?: string;
  recurrenceCount?: number;
  lastRecurrenceNote?: string;
  replyResult?: UserReplyResult;
}

export interface PrReadyParams {
  ticketId: string;
  prNumber: number;
  prUrl: string;
  testSummary: string;
  verificationGuide: string;
}

export interface CrashRecurrenceInput {
  appVersion?: string;
  versionCode?: number;
  issueTitle: string;
  stackTrace?: string;
}

export interface SweepNotification {
  ticketId: string;
  outcome: 'COMPLETED' | 'RECURRENCE_BLOCKED';
  slackPayload: any;
  replyResult?: UserReplyResult;
}

export class AgentOrchestrator {
  private tickets: Map<string, OpsTicket> = new Map();
  private githubClient: GitHubClient | null = null;
  private triageAgent: GeminiTriageAgent;
  private replyService: ReplyService;
  private storeFilePath: string;
  private monitoringWindowMs: number;

  constructor(
    githubClient?: GitHubClient,
    apiKey?: string,
    storeDir?: string,
    replyService?: ReplyService,
    monitoringHours: number = Number(process.env.MONITORING_WINDOW_HOURS || 48)
  ) {
    this.githubClient = githubClient || null;
    const geminiKey = apiKey || process.env.GEMINI_API_KEY;
    this.triageAgent = new GeminiTriageAgent(geminiKey);
    this.replyService = replyService || new ReplyService();
    const dir = storeDir || path.resolve(process.cwd(), "data");
    this.storeFilePath = path.join(dir, "tickets.json");
    this.monitoringWindowMs = Math.max(0, monitoringHours) * 60 * 60 * 1000;
    this.loadTickets();
  }

  private loadTickets(): void {
    try {
      if (!fs.existsSync(this.storeFilePath)) return;
      const raw = fs.readFileSync(this.storeFilePath, "utf8");
      const items = JSON.parse(raw) as OpsTicket[];
      for (const t of items) {
        this.tickets.set(t.id, t);
      }
    } catch (err) {
      console.warn("[AgentOrchestrator] Failed to load persisted tickets:", err);
    }
  }

  private saveTickets(): void {
    try {
      fs.mkdirSync(path.dirname(this.storeFilePath), { recursive: true });
      const items = Array.from(this.tickets.values());
      fs.writeFileSync(this.storeFilePath, JSON.stringify(items, null, 2), "utf8");
    } catch (err) {
      console.warn("[AgentOrchestrator] Failed to persist tickets:", err);
    }
  }

  private buildTriageCard(ticket: OpsTicket, isReopenedFromHold: boolean = false) {
    const cardParams: TriageCardParams = {
      ticketId: ticket.id,
      category: ticket.category || 'DEV',
      source: ticket.source,
      userContact: ticket.userContact,
      rawFeedback: ticket.rawFeedback,
      matchedCrashLog: ticket.matchedCrashLog,
      requirementAnalysis: ticket.requirementAnalysis || ticket.proposedFix || '요구사항 분석 진행 중',
      rootCauseAnalysis: ticket.rootCauseAnalysis || '분석 진행 중',
      proposedFix: ticket.proposedFix || '조치 방안 수립 중',
      affectedComponent: ticket.affectedComponent || '기타',
      suggestedUserReply: ticket.suggestedUserReply,
      isReopenedFromHold
    };
    return SlackBlockKit.buildTriageApprovalCard(cardParams);
  }

  async processIncomingFeedback(
    source: 'GMAIL' | 'PLAY_STORE' | 'CRASHLYTICS',
    rawFeedback: string,
    userContact?: string,
    crashLog?: string,
    reviewId?: string
  ): Promise<{ ticket: OpsTicket; slackPayload: any }> {
    const ticketId = `TK-${Date.now().toString().slice(-6)}`;

    const triageResult: TriageResult = await this.triageAgent.analyzeFeedback(source, rawFeedback, crashLog);
    const now = new Date().toISOString();

    const ticket: OpsTicket = {
      id: ticketId,
      source,
      category: triageResult.category,
      rawFeedback,
      userContact,
      reviewId,
      matchedCrashLog: crashLog,
      severity: triageResult.severity,
      requirementAnalysis: triageResult.requirementAnalysis,
      rootCauseAnalysis: triageResult.rootCauseAnalysis,
      proposedFix: triageResult.proposedFix,
      affectedComponent: triageResult.affectedComponent,
      suggestedUserReply: triageResult.suggestedUserReply,
      status: 'TRIAGED',
      createdAt: now,
      updatedAt: now
    };

    this.tickets.set(ticketId, ticket);
    this.saveTickets();

    return { ticket, slackPayload: this.buildTriageCard(ticket, false) };
  }

  async handleApproveFix(ticketId: string, callbackUrl?: string): Promise<string> {
    const ticket = this.tickets.get(ticketId);
    if (!ticket) return `티켓 #${ticketId}를 찾을 수 없습니다.`;
    if (ticket.status === 'REJECTED') {
      return `❌ 티켓 #${ticketId}는 이미 반려되어 개발을 진행할 수 없습니다.`;
    }

    ticket.status = 'FIX_APPROVED';
    ticket.updatedAt = new Date().toISOString();

    if (this.githubClient) {
      ticket.issueNumber = await this.githubClient.createIssue(
        `[AI Ops][${ticket.severity || 'P1'}] ${ticket.id}: ${ticket.affectedComponent || 'Android Issue'}`,
        `### Category\n${ticket.category || 'DEV'}\n\n### Source\n${ticket.source}\n\n### Feedback\n${ticket.rawFeedback}\n\n### Requirement Analysis\n${ticket.requirementAnalysis}\n\n### Root Cause\n${ticket.rootCauseAnalysis}\n\n### Proposed Fix\n${ticket.proposedFix}`
      );
      await this.githubClient.triggerFixWorkflow({
        ticketId,
        summary: ticket.rawFeedback,
        affectedComponent: ticket.affectedComponent || '',
        rootCause: ticket.rootCauseAnalysis || '',
        proposedFix: ticket.proposedFix || '',
        callbackUrl: callbackUrl || process.env.OPS_PUBLIC_URL || ''
      });
    }

    this.saveTickets();
    return `✅ 티켓 #${ticketId} (${ticket.severity || 'P1'}) 수정 착수가 승인되었습니다. Dev Agent가 수정·검수 후 내부 테스트(Internal) 트랙으로 올립니다.`;
  }

  handleHoldTicket(ticketId: string): { ticket?: OpsTicket; slackPayload?: any; message: string } {
    const ticket = this.tickets.get(ticketId);
    if (!ticket) return { message: `티켓 #${ticketId}를 찾을 수 없습니다.` };

    ticket.status = 'ON_HOLD';
    ticket.updatedAt = new Date().toISOString();
    this.saveTickets();

    const slackPayload = SlackBlockKit.buildHoldNoticeCard(
      ticket.id,
      ticket.requirementAnalysis || ticket.rawFeedback
    );
    return {
      ticket,
      slackPayload,
      message: `⏸️ 티켓 #${ticketId}가 보류(ON_HOLD) 처리되었습니다.`
    };
  }

  async handleReleaseHold(ticketId: string): Promise<{ ticket?: OpsTicket; slackPayload?: any; message: string }> {
    const ticket = this.tickets.get(ticketId);
    if (!ticket) return { message: `티켓 #${ticketId}를 찾을 수 없습니다.` };

    const refreshed: TriageResult = await this.triageAgent.analyzeFeedback(
      ticket.source,
      ticket.rawFeedback,
      ticket.matchedCrashLog
    );

    ticket.category = refreshed.category;
    ticket.severity = refreshed.severity;
    ticket.requirementAnalysis = refreshed.requirementAnalysis;
    ticket.rootCauseAnalysis = refreshed.rootCauseAnalysis;
    ticket.proposedFix = refreshed.proposedFix;
    ticket.affectedComponent = refreshed.affectedComponent;
    ticket.suggestedUserReply = refreshed.suggestedUserReply;
    ticket.status = 'TRIAGED';
    ticket.updatedAt = new Date().toISOString();
    this.saveTickets();

    return {
      ticket,
      slackPayload: this.buildTriageCard(ticket, true),
      message: `🔓 티켓 #${ticketId} 보류가 해제되어 요구사항을 재분석하고 승인을 다시 요청했습니다.`
    };
  }

  handleRejectTicket(ticketId: string): string {
    const ticket = this.tickets.get(ticketId);
    if (!ticket) return `티켓 #${ticketId}를 찾을 수 없습니다.`;

    ticket.status = 'REJECTED';
    ticket.updatedAt = new Date().toISOString();
    this.saveTickets();
    return `❌ 티켓 #${ticketId}가 반려(REJECTED) 처리되었습니다. 개발을 진행하지 않고 종료합니다.`;
  }

  async handleReplyOnly(ticketId: string): Promise<string> {
    const ticket = this.tickets.get(ticketId);
    if (!ticket) return `티켓 #${ticketId}를 찾을 수 없습니다.`;

    const replyResult = await this.replyService.sendCompletionReply({
      ticketId: ticket.id,
      source: ticket.source,
      userContact: ticket.userContact,
      reviewId: ticket.reviewId,
      replyText: ticket.suggestedUserReply || "안녕하세요, IrisFit 팀입니다. 문의해 주셔서 감사합니다."
    });

    ticket.status = 'COMPLETED';
    ticket.replyResult = replyResult;
    ticket.updatedAt = new Date().toISOString();
    this.saveTickets();
    return `✉️ 티켓 #${ticketId} 비개발 문의 답변 처리 완료 ([${replyResult.channel}] ${replyResult.detail}).`;
  }

  handlePrReady(params: PrReadyParams): { ticket?: OpsTicket; slackPayload?: any } {
    const ticket = this.tickets.get(params.ticketId);
    if (!ticket) return {};

    ticket.status = 'PR_CREATED';
    ticket.prNumber = params.prNumber;
    ticket.prUrl = params.prUrl;
    ticket.updatedAt = new Date().toISOString();
    this.saveTickets();

    const slackPayload = SlackBlockKit.buildReleaseApprovalCard({
      ticketId: ticket.id,
      prNumber: params.prNumber,
      prUrl: params.prUrl,
      versionName: process.env.APP_VERSION_NAME || "1.0.0",
      versionCode: Number(process.env.APP_VERSION_CODE || 26112923),
      testSummary: params.testSummary,
      internalTestUrl: process.env.PLAY_INTERNAL_TEST_URL || "https://play.google.com/console",
      verificationGuide: params.verificationGuide
    });

    return { ticket, slackPayload };
  }

  async handleApproveRelease(ticketId: string, versionCode?: number): Promise<string> {
    const ticket = this.tickets.get(ticketId);
    if (!ticket) return `티켓 #${ticketId}를 찾을 수 없습니다.`;

    const nowMs = Date.now();
    const deployedCode = versionCode ?? Number(process.env.APP_VERSION_CODE || 26112923);
    ticket.status = 'DEPLOYED';
    ticket.deployedVersionCode = deployedCode;
    ticket.monitoringStartedAt = new Date(nowMs).toISOString();
    ticket.monitoringEndsAt = new Date(nowMs + this.monitoringWindowMs).toISOString();
    ticket.recurrenceCount = 0;
    ticket.updatedAt = new Date(nowMs).toISOString();

    let mergeNote = "";
    if (this.githubClient) {
      if (ticket.prNumber) {
        const merged = await this.githubClient.mergePullRequest(ticket.prNumber, ticketId);
        mergeNote = merged ? `PR #${ticket.prNumber} 머지 완료. ` : `PR #${ticket.prNumber} 자동 머지 실패(수동 확인 필요). `;
      }
      await this.githubClient.triggerReleaseWorkflow("production");
    }

    this.saveTickets();
    return `🚀 티켓 #${ticketId} 프로덕션 배포가 승인되었습니다. ${mergeNote}Play Console Production 트랙 배포를 시작하며 48시간 동안(versionCode=${deployedCode}) 재발을 감시합니다.`;
  }

  recordCrashRecurrence(input: CrashRecurrenceInput): OpsTicket[] {
    const matched: OpsTicket[] = [];
    const haystack = `${input.issueTitle} ${input.stackTrace || ""}`.toLowerCase();

    for (const ticket of this.tickets.values()) {
      if (ticket.status !== 'DEPLOYED') continue;

      const versionMatches =
        input.versionCode !== undefined &&
        ticket.deployedVersionCode !== undefined &&
        input.versionCode >= ticket.deployedVersionCode;

      const tokens = (ticket.affectedComponent || "")
        .split(/[^a-zA-Z0-9]+/)
        .map((t) => t.trim().toLowerCase())
        .filter((t) => t.length >= 4);

      const componentMatches = tokens.some((tok) => haystack.includes(tok));

      if (versionMatches || componentMatches) {
        ticket.recurrenceCount = (ticket.recurrenceCount || 0) + 1;
        ticket.lastRecurrenceNote = `[v${input.appVersion || input.versionCode || '?'}] ${input.issueTitle}`;
        ticket.updatedAt = new Date().toISOString();
        matched.push(ticket);
      }
    }

    if (matched.length > 0) {
      this.saveTickets();
    }
    return matched;
  }

  async runMonitoringSweep(nowMs: number = Date.now()): Promise<SweepNotification[]> {
    const notifications: SweepNotification[] = [];

    for (const ticket of this.tickets.values()) {
      if (ticket.status !== 'DEPLOYED' || !ticket.monitoringEndsAt) continue;
      if (Date.parse(ticket.monitoringEndsAt) > nowMs) continue;

      const recurrences = ticket.recurrenceCount || 0;
      if (recurrences === 0) {
        const replyText =
          ticket.suggestedUserReply ||
          "안녕하세요, IrisFit 팀입니다. 제보해 주신 문제가 최신 업데이트에서 해결되어 정상화되었습니다. 이용해 주셔서 감사합니다.";

        const replyResult = await this.replyService.sendCompletionReply({
          ticketId: ticket.id,
          source: ticket.source,
          userContact: ticket.userContact,
          reviewId: ticket.reviewId,
          replyText
        });

        ticket.status = 'COMPLETED';
        ticket.replyResult = replyResult;
        ticket.updatedAt = new Date(nowMs).toISOString();

        const summary =
          `• *감시 기간*: 48시간 경과 (재발 0건)\n` +
          `• *배포 버전*: versionCode ${ticket.deployedVersionCode}\n` +
          `• *사용자 회신*: [${replyResult.channel}] ${replyResult.detail}`;

        notifications.push({
          ticketId: ticket.id,
          outcome: 'COMPLETED',
          slackPayload: SlackBlockKit.buildCompletionReportCard(ticket.id, summary),
          replyResult
        });
      } else {
        const summary =
          `⚠️ *재발 감지* (${recurrences}건)\n` +
          `• *최근 오류*: ${ticket.lastRecurrenceNote || '상세 로그 확인 필요'}\n` +
          `• *조치*: 자동 완료를 보류했습니다. 재분석 후 재수정을 진행해 주세요.`;

        notifications.push({
          ticketId: ticket.id,
          outcome: 'RECURRENCE_BLOCKED',
          slackPayload: SlackBlockKit.buildCompletionReportCard(ticket.id, summary)
        });
      }
    }

    if (notifications.length > 0) {
      this.saveTickets();
    }
    return notifications;
  }

  getTicket(ticketId: string): OpsTicket | undefined {
    return this.tickets.get(ticketId);
  }

  listTickets(): OpsTicket[] {
    return Array.from(this.tickets.values());
  }

  listHeldTickets(): OpsTicket[] {
    return Array.from(this.tickets.values()).filter((t) => t.status === 'ON_HOLD');
  }
}
