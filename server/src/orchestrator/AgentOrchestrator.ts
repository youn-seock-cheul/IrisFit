import fs from "node:fs";
import path from "node:path";
import { SlackBlockKit, TriageCardParams } from "../slack/SlackBlockKit.js";
import { GitHubClient } from "../github/GitHubClient.js";
import { GeminiTriageAgent, TriageCategory, TriageResult } from "../ai/GeminiTriageAgent.js";
import { ReplyService, UserReplyResult } from "../services/ReplyService.js";
import { detectFeedbackLanguage } from "../ai/InsightsReportAgent.js";
import type { OpsStore } from "../services/OpsStore.js";

export type TicketStatus =
  | 'RECEIVED'
  | 'TRIAGED'
  | 'ON_HOLD'
  | 'REJECTED'
  | 'FIX_APPROVED'
  | 'FIX_FAILED'
  | 'PR_CREATED'
  | 'TESTED_INTERNAL'
  | 'RELEASE_APPROVED'
  | 'DEPLOYED'
  | 'COMPLETED';

export interface OpsTicket {
  id: string;
  source: 'GMAIL' | 'PLAY_STORE' | 'CRASHLYTICS';
  category?: TriageCategory;
  topicKey?: string;
  groupLeaderId?: string;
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
  ackSent?: boolean;
  lang?: string;
  koTranslation?: string;
  customReplies?: Array<{ sentAt: string; text: string; adminEmail: string; delivered: boolean }>;
  agentReport?: {
    planSummary?: string;
    designNotes?: string;
    securitySummary?: string;
    modifiedFiles?: string[];
    docsUpdated?: string[];
  };
}

export interface PrReadyParams {
  ticketId: string;
  prNumber: number;
  prUrl: string;
  testSummary: string;
  verificationGuide: string;
  agentReport?: OpsTicket['agentReport'];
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
  private ticketSeq: number = 0;
  private opsStore: OpsStore | null = null;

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

  public attachOpsStore(store: OpsStore): void {
    this.opsStore = store;
  }

  public mergeRemoteTickets(remoteTickets: OpsTicket[]): number {
    let merged = 0;
    for (const rt of remoteTickets) {
      const existing = this.tickets.get(rt.id);
      if (!existing || (rt.updatedAt || "") > (existing.updatedAt || "")) {
        this.tickets.set(rt.id, rt);
        merged += 1;
      }
    }
    if (merged > 0) {
      this.saveTickets(false);
    }
    return merged;
  }

  private saveTickets(syncRemote: boolean = true): void {
    try {
      fs.mkdirSync(path.dirname(this.storeFilePath), { recursive: true });
      const items = Array.from(this.tickets.values());
      fs.writeFileSync(this.storeFilePath, JSON.stringify(items, null, 2), "utf8");
      if (syncRemote && this.opsStore?.isFirestoreEnabled()) {
        for (const t of items) {
          this.opsStore.syncTicket(t);
        }
      }
    } catch (err) {
      console.warn("[AgentOrchestrator] Failed to persist tickets:", err);
    }
  }

  getGroupMembers(ticketId: string): OpsTicket[] {
    const target = this.tickets.get(ticketId);
    if (!target) return [];
    const leaderId = target.groupLeaderId || target.id;
    return Array.from(this.tickets.values()).filter(
      (t) => t.id === leaderId || t.groupLeaderId === leaderId
    );
  }

  private findExistingGroupLeader(category: TriageCategory, topicKey: string): OpsTicket | undefined {
    const activeStatuses: Set<TicketStatus> = new Set([
      'TRIAGED',
      'ON_HOLD',
      'FIX_APPROVED',
      'PR_CREATED',
      'TESTED_INTERNAL',
      'RELEASE_APPROVED',
      'DEPLOYED'
    ]);
    for (const t of this.tickets.values()) {
      if (!t.groupLeaderId && t.category === category && t.topicKey === topicKey && activeStatuses.has(t.status)) {
        return t;
      }
    }
    return undefined;
  }

  private buildTriageCard(leaderTicket: OpsTicket, isReopenedFromHold: boolean = false) {
    const members = this.getGroupMembers(leaderTicket.id);
    const gmailCount = members.filter((m) => m.source === 'GMAIL').length;
    const playCount = members.filter((m) => m.source === 'PLAY_STORE').length;
    const crashCount = members.filter((m) => m.source === 'CRASHLYTICS').length;
    const parts: string[] = [];
    if (gmailCount > 0) parts.push(`Gmail ${gmailCount}건`);
    if (playCount > 0) parts.push(`Play 리뷰 ${playCount}건`);
    if (crashCount > 0) parts.push(`Crashlytics ${crashCount}건`);

    const cardParams: TriageCardParams = {
      ticketId: leaderTicket.id,
      category: leaderTicket.category || 'DEV',
      source: leaderTicket.source,
      userContact: leaderTicket.userContact,
      rawFeedback: leaderTicket.rawFeedback,
      matchedCrashLog: leaderTicket.matchedCrashLog,
      requirementAnalysis: leaderTicket.requirementAnalysis || leaderTicket.proposedFix || '요구사항 분석 진행 중',
      rootCauseAnalysis: leaderTicket.rootCauseAnalysis || '분석 진행 중',
      proposedFix: leaderTicket.proposedFix || '조치 방안 수립 중',
      affectedComponent: leaderTicket.affectedComponent || '기타',
      suggestedUserReply: leaderTicket.suggestedUserReply,
      isReopenedFromHold,
      groupedCount: members.length,
      groupedBreakdown: parts.join(' · ')
    };
    return SlackBlockKit.buildTriageApprovalCard(cardParams);
  }

  async processIncomingFeedback(
    source: 'GMAIL' | 'PLAY_STORE' | 'CRASHLYTICS',
    rawFeedback: string,
    userContact?: string,
    crashLog?: string,
    reviewId?: string
  ): Promise<{ ticket: OpsTicket; slackPayload: any; groupedIntoLeaderId?: string; ignored?: boolean }> {
    this.ticketSeq += 1;
    const ticketId = `TK-${Date.now().toString().slice(-6)}-${this.ticketSeq}`;

    const triageResult: TriageResult = await this.triageAgent.analyzeFeedback(source, rawFeedback, crashLog);
    const now = new Date().toISOString();

    if (triageResult.isIrrelevant) {
      console.log(`[AgentOrchestrator] Ignored irrelevant/promotional feedback (${source}): ${rawFeedback.slice(0, 80)}`);
      const ignoredTicket: OpsTicket = {
        id: ticketId,
        source,
        category: 'NON_DEV',
        topicKey: triageResult.topicKey,
        rawFeedback,
        userContact,
        reviewId,
        severity: 'P2',
        requirementAnalysis: triageResult.requirementAnalysis,
        rootCauseAnalysis: triageResult.rootCauseAnalysis,
        proposedFix: triageResult.proposedFix,
        affectedComponent: triageResult.affectedComponent,
        suggestedUserReply: '',
        status: 'REJECTED',
        createdAt: now,
        updatedAt: now
      };
      return { ticket: ignoredTicket, slackPayload: null, ignored: true };
    }

    const existingLeader = this.findExistingGroupLeader(triageResult.category, triageResult.topicKey);

    const ticket: OpsTicket = {
      id: ticketId,
      source,
      category: triageResult.category,
      topicKey: triageResult.topicKey,
      groupLeaderId: existingLeader?.id,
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
      status: existingLeader ? existingLeader.status : 'TRIAGED',
      lang: detectFeedbackLanguage(rawFeedback),
      createdAt: now,
      updatedAt: now
    };

    if (!existingLeader && source !== 'CRASHLYTICS' && (userContact || reviewId) && process.env.DISABLE_AUTO_ACK !== 'true') {
      const ackText =
        "안녕하세요, IrisFit 팀입니다. 소중한 의견과 제보를 잘 받았습니다. " +
        "보내주신 내용을 꼼꼼히 확인해 더 나은 서비스로 개선하겠습니다. 감사합니다.";
      try {
        ticket.replyResult = await this.replyService.sendCompletionReply({
          ticketId: ticket.id,
          source,
          userContact,
          reviewId,
          replyText: ackText
        });
        ticket.ackSent = true;
      } catch (err) {
        console.warn(`[AgentOrchestrator] Auto-ack failed for #${ticket.id}:`, err);
      }
    }

    this.tickets.set(ticketId, ticket);
    this.saveTickets();

    const leader = existingLeader || ticket;
    return {
      ticket,
      slackPayload: this.buildTriageCard(leader, false),
      groupedIntoLeaderId: existingLeader?.id
    };
  }

  async handleApproveFix(ticketId: string, callbackUrl?: string): Promise<string> {
    const ticket = this.tickets.get(ticketId);
    if (!ticket) return `티켓 #${ticketId}를 찾을 수 없습니다.`;
    if (ticket.status === 'REJECTED') {
      return `❌ 티켓 #${ticketId}는 이미 반려되어 개발을 진행할 수 없습니다.`;
    }
    if (ticket.status !== 'TRIAGED' && ticket.status !== 'ON_HOLD' && ticket.status !== 'RECEIVED') {
      return `ℹ️ 티켓 #${ticketId}는 이미 승인되어 처리 중이거나 완료된 상태(${ticket.status})입니다. 중복 실행하지 않습니다.`;
    }

    const members = this.getGroupMembers(ticketId);
    const now = new Date().toISOString();
    for (const m of members) {
      m.status = 'FIX_APPROVED';
      m.updatedAt = now;
    }

    if (this.githubClient) {
      ticket.issueNumber = await this.githubClient.createIssue(
        `[AI Ops][${ticket.severity || 'P1'}] ${ticket.id}: ${ticket.affectedComponent || 'Android Issue'}`,
        `### Category\n${ticket.category || 'DEV'} (Grouped: ${members.length})\n\n### Source\n${ticket.source}\n\n### Feedback\n${ticket.rawFeedback}\n\n### Requirement Analysis\n${ticket.requirementAnalysis}\n\n### Root Cause\n${ticket.rootCauseAnalysis}\n\n### Proposed Fix\n${ticket.proposedFix}`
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
    return `✅ 티켓 #${ticketId} (${ticket.severity || 'P1'}, 묶음 ${members.length}건) 수정 착수가 승인되었습니다. Dev Agent가 수정·검수 후 내부 테스트(Internal) 트랙으로 올립니다.`;
  }

  handleHoldTicket(ticketId: string): { ticket?: OpsTicket; slackPayload?: any; message: string } {
    const ticket = this.tickets.get(ticketId);
    if (!ticket) return { message: `티켓 #${ticketId}를 찾을 수 없습니다.` };

    const members = this.getGroupMembers(ticketId);
    const now = new Date().toISOString();
    for (const m of members) {
      m.status = 'ON_HOLD';
      m.updatedAt = now;
    }
    this.saveTickets();

    const slackPayload = SlackBlockKit.buildHoldNoticeCard(
      ticket.id,
      ticket.requirementAnalysis || ticket.rawFeedback
    );
    return {
      ticket,
      slackPayload,
      message: `⏸️ 티켓 #${ticketId} (${members.length}건)가 보류(ON_HOLD) 처리되었습니다.`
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

    const members = this.getGroupMembers(ticketId);
    const now = new Date().toISOString();
    for (const m of members) {
      m.category = refreshed.category;
      m.topicKey = refreshed.topicKey;
      m.severity = refreshed.severity;
      m.requirementAnalysis = refreshed.requirementAnalysis;
      m.rootCauseAnalysis = refreshed.rootCauseAnalysis;
      m.proposedFix = refreshed.proposedFix;
      m.affectedComponent = refreshed.affectedComponent;
      m.suggestedUserReply = refreshed.suggestedUserReply;
      m.status = 'TRIAGED';
      m.updatedAt = now;
    }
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

    const members = this.getGroupMembers(ticketId);
    const now = new Date().toISOString();
    for (const m of members) {
      m.status = 'REJECTED';
      m.updatedAt = now;
    }
    this.saveTickets();
    return `❌ 티켓 #${ticketId} (${members.length}건)가 반려(REJECTED) 처리되었습니다. 개발/발송을 진행하지 않고 종료합니다.`;
  }

  async handleReplyOnly(ticketId: string): Promise<string> {
    const ticket = this.tickets.get(ticketId);
    if (!ticket) return `티켓 #${ticketId}를 찾을 수 없습니다.`;

    const members = this.getGroupMembers(ticketId);
    const replyText = ticket.suggestedUserReply || "안녕하세요, IrisFit 팀입니다. 문의해 주셔서 감사합니다.";
    const now = new Date().toISOString();
    const channelSummary: string[] = [];

    for (const member of members) {
      const replyResult = await this.replyService.sendCompletionReply({
        ticketId: member.id,
        source: member.source,
        userContact: member.userContact,
        reviewId: member.reviewId,
        replyText
      });
      member.status = 'COMPLETED';
      member.replyResult = replyResult;
      member.updatedAt = now;
      channelSummary.push(`${member.source}:${replyResult.channel}`);
    }

    this.saveTickets();
    return `✉️ 티켓 #${ticketId} 묶음 ${members.length}건 일괄 답변 처리 완료 (${channelSummary.join(', ')}).`;
  }

  handlePrReady(params: PrReadyParams): { ticket?: OpsTicket; slackPayload?: any } {
    let ticket = this.tickets.get(params.ticketId);
    const now = new Date().toISOString();
    if (!ticket) {
      ticket = {
        id: params.ticketId,
        source: 'GMAIL',
        category: 'DEV',
        rawFeedback: params.testSummary || `PR #${params.prNumber}`,
        severity: 'P1',
        status: 'PR_CREATED',
        prNumber: params.prNumber,
        prUrl: params.prUrl,
        createdAt: now,
        updatedAt: now
      };
      this.tickets.set(ticket.id, ticket);
    }

    const members = this.getGroupMembers(params.ticketId);
    for (const m of members) {
      m.status = 'PR_CREATED';
      m.prNumber = params.prNumber;
      m.prUrl = params.prUrl;
      if (params.agentReport) {
        m.agentReport = params.agentReport;
      }
      m.updatedAt = now;
    }
    this.saveTickets();

    const slackPayload = SlackBlockKit.buildReleaseApprovalCard({
      ticketId: ticket.id,
      prNumber: params.prNumber,
      prUrl: params.prUrl,
      versionName: process.env.APP_VERSION_NAME || "1.0.0",
      versionCode: Number(process.env.APP_VERSION_CODE || 26112923),
      testSummary: `${params.testSummary} (연관 요청 ${members.length}건 묶음)`,
      internalTestUrl: process.env.PLAY_INTERNAL_TEST_URL || "https://play.google.com/console",
      verificationGuide: params.verificationGuide
    });

    return { ticket, slackPayload };
  }

  handleFixFailed(params: {
    ticketId: string;
    reason: string;
    runUrl?: string;
    agentReport?: OpsTicket['agentReport'];
  }): OpsTicket {
    let ticket = this.tickets.get(params.ticketId);
    const now = new Date().toISOString();
    if (!ticket) {
      ticket = {
        id: params.ticketId,
        source: 'GMAIL',
        category: 'DEV',
        rawFeedback: params.reason,
        severity: 'P1',
        status: 'FIX_FAILED',
        createdAt: now,
        updatedAt: now
      };
      this.tickets.set(ticket.id, ticket);
    }

    const members = this.getGroupMembers(params.ticketId);
    for (const m of members) {
      m.status = 'FIX_FAILED';
      m.lastRecurrenceNote = params.reason;
      if (params.runUrl) m.prUrl = params.runUrl;
      if (params.agentReport) m.agentReport = params.agentReport;
      m.updatedAt = now;
    }
    this.saveTickets();
    return ticket;
  }

  async handleApproveRelease(ticketId: string, versionCode?: number): Promise<string> {
    const ticket = this.tickets.get(ticketId);
    if (!ticket) return `티켓 #${ticketId}를 찾을 수 없습니다.`;

    const nowMs = Date.now();
    const deployedCode = versionCode ?? Number(process.env.APP_VERSION_CODE || 26112923);
    const members = this.getGroupMembers(ticketId);
    for (const m of members) {
      m.status = 'DEPLOYED';
      m.deployedVersionCode = deployedCode;
      m.monitoringStartedAt = new Date(nowMs).toISOString();
      m.monitoringEndsAt = new Date(nowMs + this.monitoringWindowMs).toISOString();
      m.recurrenceCount = 0;
      m.updatedAt = new Date(nowMs).toISOString();
    }

    let mergeNote = "";
    if (this.githubClient) {
      if (ticket.prNumber) {
        const merged = await this.githubClient.mergePullRequest(ticket.prNumber, ticketId);
        mergeNote = merged ? `PR #${ticket.prNumber} 머지 완료. ` : `PR #${ticket.prNumber} 자동 머지 실패(수동 확인 필요). `;
      }
      await this.githubClient.triggerReleaseWorkflow("production");
    }

    this.saveTickets();
    return `🚀 티켓 #${ticketId} (묶음 ${members.length}건) 프로덕션 배포가 승인되었습니다. ${mergeNote}Play Console Production 트랙 배포를 시작하며 48시간 동안(versionCode=${deployedCode}) 재발을 감시합니다.`;
  }

  recordCrashRecurrence(input: CrashRecurrenceInput): OpsTicket[] {
    const matched: OpsTicket[] = [];
    const haystack = `${input.issueTitle} ${input.stackTrace || ""}`.toLowerCase();

    for (const ticket of this.tickets.values()) {
      if (ticket.status !== 'DEPLOYED' || ticket.groupLeaderId) continue;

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
        const members = this.getGroupMembers(ticket.id);
        for (const m of members) {
          m.recurrenceCount = (m.recurrenceCount || 0) + 1;
          m.lastRecurrenceNote = `[v${input.appVersion || input.versionCode || '?'}] ${input.issueTitle}`;
          m.updatedAt = new Date().toISOString();
        }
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
      if (ticket.status !== 'DEPLOYED' || ticket.groupLeaderId || !ticket.monitoringEndsAt) continue;
      if (Date.parse(ticket.monitoringEndsAt) > nowMs) continue;

      const members = this.getGroupMembers(ticket.id);
      const recurrences = ticket.recurrenceCount || 0;

      if (recurrences === 0) {
        for (const member of members) {
          member.status = 'COMPLETED';
          member.updatedAt = new Date(nowMs).toISOString();
        }

        const summary =
          `• *감시 기간*: 48시간 경과 (재발 0건)\n` +
          `• *배포 버전*: versionCode ${ticket.deployedVersionCode}\n` +
          `• *사용자 회신*: 접수 시 1회 자동 회신 완료 (추가 회신 생략)`;

        notifications.push({
          ticketId: ticket.id,
          outcome: 'COMPLETED',
          slackPayload: SlackBlockKit.buildCompletionReportCard(ticket.id, summary),
          replyResult: ticket.replyResult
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

  updateTicketTranslation(ticketId: string, lang: string, koTranslation: string): OpsTicket | undefined {
    const ticket = this.tickets.get(ticketId);
    if (!ticket) return undefined;
    ticket.lang = lang;
    ticket.koTranslation = koTranslation;
    ticket.updatedAt = new Date().toISOString();
    this.saveTickets();
    return ticket;
  }

  async sendCustomAdminReply(
    ticketId: string,
    replyText: string,
    adminEmail: string
  ): Promise<{ ok: boolean; detail: string; ticket?: OpsTicket }> {
    const ticket = this.tickets.get(ticketId);
    if (!ticket) return { ok: false, detail: `티켓 #${ticketId}를 찾을 수 없습니다.` };
    const result = await this.replyService.sendCompletionReply({
      ticketId: ticket.id,
      source: ticket.source,
      userContact: ticket.userContact,
      reviewId: ticket.reviewId,
      replyText
    });
    const now = new Date().toISOString();
    ticket.replyResult = result;
    ticket.suggestedUserReply = replyText;
    ticket.customReplies = [
      ...(ticket.customReplies || []),
      { sentAt: now, text: replyText, adminEmail, delivered: result.sent }
    ];
    if (ticket.category === "NON_DEV" && result.sent) {
      ticket.status = "COMPLETED";
    }
    ticket.updatedAt = now;
    this.saveTickets();
    return { ok: true, detail: result.detail, ticket };
  }

  createManualImprovementTicket(params: {
    title: string;
    component: string;
    actionPlan: string;
    priority: "P0" | "P1" | "P2";
    adminEmail: string;
  }): OpsTicket {
    this.ticketSeq += 1;
    const now = new Date().toISOString();
    const id = `TK-IMP-${Date.now().toString().slice(-6)}-${this.ticketSeq}`;
    const ticket: OpsTicket = {
      id,
      source: "GMAIL",
      category: "DEV",
      topicKey: `improvement_${params.component.toLowerCase().replace(/[^a-z0-9가-힣]+/g, "_")}`,
      rawFeedback: `[종합 리포트 개선 과제] ${params.title}\n${params.actionPlan}`,
      koTranslation: `[종합 리포트 개선 과제] ${params.title}\n${params.actionPlan}`,
      lang: "ko",
      userContact: params.adminEmail,
      severity: params.priority,
      requirementAnalysis: params.title,
      rootCauseAnalysis: "주간/월간 AI 종합 리포트에서 도출된 우선순위 개선 과제",
      proposedFix: params.actionPlan,
      affectedComponent: params.component || "기타",
      status: "TRIAGED",
      createdAt: now,
      updatedAt: now
    };
    this.tickets.set(ticket.id, ticket);
    this.saveTickets();
    return ticket;
  }
}
