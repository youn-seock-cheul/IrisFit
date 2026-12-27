import { ReleaseCardParams, TriageCardParams } from "../slack/SlackBlockKit.js";
import { AgentOrchestrator } from "../orchestrator/AgentOrchestrator.js";

export interface TelegramInlineButton {
  text: string;
  callback_data: string;
}

export interface TelegramMessagePayload {
  text: string;
  reply_markup?: {
    inline_keyboard: TelegramInlineButton[][];
  };
}

function escapeHtml(text: string): string {
  return text
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;");
}

export class TelegramBotAdapter {
  private botToken: string;
  private defaultChatId: string;
  private orchestrator: AgentOrchestrator;
  private pollingActive: boolean = false;
  private lastUpdateOffset: number = 0;

  constructor(botToken: string, defaultChatId: string, orchestrator: AgentOrchestrator) {
    this.botToken = botToken;
    this.defaultChatId = defaultChatId;
    this.orchestrator = orchestrator;
  }

  static formatTriageMessage(params: TriageCardParams): TelegramMessagePayload {
    const isDev = params.category === "DEV";
    const header = params.isReopenedFromHold
      ? `🔓 <b>[보류 해제 · 재분석 요청] 티켓 #${escapeHtml(params.ticketId)}</b>`
      : isDev
        ? `🛠️ <b>[개발 요청 · 1차 승인] 티켓 #${escapeHtml(params.ticketId)}</b>`
        : `💬 <b>[비개발 문의 · 답변 승인 요청] 티켓 #${escapeHtml(params.ticketId)}</b>`;

    const lines = [
      header,
      "",
      `• <b>분류</b>: ${isDev ? "🛠️ 개발 (DEV)" : "💬 비개발 (NON_DEV)"}`,
      `• <b>채널 / 신고자</b>: ${escapeHtml(params.source)} · ${escapeHtml(params.userContact || "익명")}`,
      `• <b>컴포넌트</b>: <code>${escapeHtml(params.affectedComponent)}</code>`,
      `• <b>Crashlytics</b>: ${params.matchedCrashLog ? "✅ 매칭 로그 있음" : "ℹ️ 로그 없음"}`
    ];

    if (params.groupedCount && params.groupedCount > 1) {
      lines.push(
        `• <b>📦 동일 요청 묶음</b>: 총 <b>${params.groupedCount}건</b> (${escapeHtml(params.groupedBreakdown || "다중 채널")})`
      );
    }

    lines.push(
      "",
      `<b>📩 접수 내용:</b>`,
      `<blockquote>${escapeHtml(params.rawFeedback)}</blockquote>`,
      `<b>📋 요구사항 분석 및 개선 방향:</b>`,
      escapeHtml(params.requirementAnalysis)
    );

    if (isDev) {
      lines.push(
        "",
        `<b>🔍 원인 분석 / 🛠️ 조치 방안:</b>`,
        escapeHtml(params.rootCauseAnalysis),
        `• 조치: ${escapeHtml(params.proposedFix)}`
      );
    } else {
      lines.push(
        "",
        `<b>✉️ AI 작성 답변 초안:</b>`,
        `<blockquote>${escapeHtml(params.suggestedUserReply || "안녕하세요, IrisFit 팀입니다. 문의해 주셔서 감사합니다.")}</blockquote>`
      );
    }

    const buttons: TelegramInlineButton[][] = isDev
      ? [
          [{ text: "✅ 승인 (개발 착수)", callback_data: `approve_fix:${params.ticketId}` }],
          [
            { text: "⏸️ 보류", callback_data: `hold_ticket:${params.ticketId}` },
            { text: "❌ 반려 (개발 안 함)", callback_data: `reject_ticket:${params.ticketId}` }
          ]
        ]
      : [
          [{ text: "✅ 승인 (답변 자동 발송)", callback_data: `reply_only:${params.ticketId}` }],
          [
            { text: "⏸️ 보류", callback_data: `hold_ticket:${params.ticketId}` },
            { text: "❌ 반려 (발송 안 함)", callback_data: `reject_ticket:${params.ticketId}` }
          ]
        ];

    return {
      text: lines.join("\n"),
      reply_markup: { inline_keyboard: buttons }
    };
  }

  static formatHoldMessage(ticketId: string, summary: string): TelegramMessagePayload {
    return {
      text:
        `⏸️ <b>티켓 #${escapeHtml(ticketId)}가 보류(ON_HOLD) 상태로 저장되었습니다.</b>\n` +
        `개발/발송을 진행하지 않고 대기하며, 보류 해제 시 재분석 후 승인을 다시 요청합니다.\n\n` +
        `<blockquote>${escapeHtml(summary)}</blockquote>`,
      reply_markup: {
        inline_keyboard: [
          [{ text: "🔓 보류 해제 (재분석·승인 요청)", callback_data: `release_hold:${ticketId}` }],
          [{ text: "❌ 반려 처리", callback_data: `reject_ticket:${ticketId}` }]
        ]
      }
    };
  }

  static formatReleaseMessage(params: ReleaseCardParams): TelegramMessagePayload {
    return {
      text:
        `🚀 <b>[내부 테스트 완료 & 2차 배포 승인] v${escapeHtml(params.versionName)} (${params.versionCode})</b>\n\n` +
        `• <b>관련 티켓</b>: #${escapeHtml(params.ticketId)}\n` +
        `• <b>Pull Request</b>: <a href="${escapeHtml(params.prUrl)}">#${params.prNumber}</a>\n` +
        `• <b>자체 검수</b>: ${escapeHtml(params.testSummary)}\n` +
        `• <b>내부 테스트</b>: <a href="${escapeHtml(params.internalTestUrl)}">Play Console 열기</a>\n\n` +
        `<b>📱 검수 가이드:</b>\n${escapeHtml(params.verificationGuide)}`,
      reply_markup: {
        inline_keyboard: [
          [{ text: "🚀 프로덕션 배포 승인", callback_data: `approve_release:${params.ticketId}` }],
          [{ text: "🔄 재수정 요청", callback_data: `request_rework:${params.ticketId}` }]
        ]
      }
    };
  }

  async sendMessage(payload: TelegramMessagePayload, chatId: string = this.defaultChatId): Promise<void> {
    if (!this.botToken || !chatId) return;
    try {
      const resp = await fetch(`https://api.telegram.org/bot${this.botToken}/sendMessage`, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          chat_id: chatId,
          text: payload.text,
          parse_mode: "HTML",
          disable_web_page_preview: true,
          ...(payload.reply_markup ? { reply_markup: payload.reply_markup } : {})
        })
      });
      if (!resp.ok) {
        const errText = await resp.text();
        console.warn("[Telegram] sendMessage failed:", errText);
      }
    } catch (err) {
      console.warn("[Telegram] sendMessage error:", err);
    }
  }

  async answerCallbackQuery(callbackQueryId: string, text?: string): Promise<void> {
    if (!this.botToken) return;
    try {
      await fetch(`https://api.telegram.org/bot${this.botToken}/answerCallbackQuery`, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ callback_query_id: callbackQueryId, text: text || "처리 중..." })
      });
    } catch {
      // ignore non-fatal callback ack error
    }
  }

  async handleUpdate(update: any): Promise<void> {
    if (update?.callback_query) {
      const cq = update.callback_query;
      const chatId = String(cq.message?.chat?.id || this.defaultChatId);
      const data = String(cq.data || "");
      const [action, ticketId] = data.split(":");
      await this.answerCallbackQuery(cq.id, `티켓 #${ticketId} 처리 중`);

      if (!ticketId) return;

      switch (action) {
        case "approve_fix": {
          const msg = await this.orchestrator.handleApproveFix(ticketId);
          await this.sendMessage({ text: escapeHtml(msg) }, chatId);
          break;
        }
        case "hold_ticket": {
          const res = this.orchestrator.handleHoldTicket(ticketId);
          const ticket = this.orchestrator.getTicket(ticketId);
          const payload = TelegramBotAdapter.formatHoldMessage(
            ticketId,
            ticket?.requirementAnalysis || ticket?.rawFeedback || res.message
          );
          await this.sendMessage(payload, chatId);
          break;
        }
        case "release_hold": {
          const res = await this.orchestrator.handleReleaseHold(ticketId);
          if (res.ticket) {
            const members = this.orchestrator.getGroupMembers(res.ticket.id);
            const payload = TelegramBotAdapter.formatTriageMessage({
              ticketId: res.ticket.id,
              category: res.ticket.category || "DEV",
              source: res.ticket.source,
              userContact: res.ticket.userContact,
              rawFeedback: res.ticket.rawFeedback,
              matchedCrashLog: res.ticket.matchedCrashLog,
              requirementAnalysis: res.ticket.requirementAnalysis || "",
              rootCauseAnalysis: res.ticket.rootCauseAnalysis || "",
              proposedFix: res.ticket.proposedFix || "",
              affectedComponent: res.ticket.affectedComponent || "기타",
              suggestedUserReply: res.ticket.suggestedUserReply,
              isReopenedFromHold: true,
              groupedCount: members.length
            });
            await this.sendMessage(payload, chatId);
          } else {
            await this.sendMessage({ text: escapeHtml(res.message) }, chatId);
          }
          break;
        }
        case "reject_ticket": {
          const msg = this.orchestrator.handleRejectTicket(ticketId);
          await this.sendMessage({ text: escapeHtml(msg) }, chatId);
          break;
        }
        case "reply_only": {
          const msg = await this.orchestrator.handleReplyOnly(ticketId);
          await this.sendMessage({ text: escapeHtml(msg) }, chatId);
          break;
        }
        case "approve_release": {
          const msg = await this.orchestrator.handleApproveRelease(ticketId);
          await this.sendMessage({ text: escapeHtml(msg) }, chatId);
          break;
        }
        case "request_rework": {
          await this.sendMessage(
            { text: `🔄 티켓 #${escapeHtml(ticketId)} 재수정 요청이 접수되었습니다.` },
            chatId
          );
          break;
        }
      }
      return;
    }

    const messageText = String(update?.message?.text || "").trim();
    const chatId = String(update?.message?.chat?.id || "");
    if (!messageText || !chatId) return;

    if (messageText === "/start" || messageText === "/help") {
      await this.sendMessage(
        {
          text:
            `🤖 <b>IrisFit Ops AI 봇</b>\n` +
            `• <code>/status</code> — 전체 티켓 현황 보기\n` +
            `• <code>/held</code> — 보류(ON_HOLD) 티켓 목록 및 보류 해제 버튼 보기`
        },
        chatId
      );
    } else if (messageText === "/status") {
      const tickets = this.orchestrator.listTickets();
      const summary = tickets.length
        ? tickets.slice(-10).map((t) => `• #${t.id} [${t.category || "DEV"}] <b>${t.status}</b>`).join("\n")
        : "현재 접수된 티켓이 없습니다.";
      await this.sendMessage({ text: `📊 <b>최근 티켓 현황</b>\n${summary}` }, chatId);
    } else if (messageText === "/held") {
      const held = this.orchestrator.listHeldTickets();
      if (held.length === 0) {
        await this.sendMessage({ text: "⏸️ 현재 보류 중인 티켓이 없습니다." }, chatId);
      } else {
        for (const t of held.filter((item) => !item.groupLeaderId)) {
          await this.sendMessage(
            TelegramBotAdapter.formatHoldMessage(t.id, t.requirementAnalysis || t.rawFeedback),
            chatId
          );
        }
      }
    }
  }

  startPolling(): void {
    if (this.pollingActive || !this.botToken) return;
    this.pollingActive = true;
    console.log("[Telegram] Started getUpdates polling loop.");

    const loop = async () => {
      while (this.pollingActive) {
        try {
          const url = `https://api.telegram.org/bot${this.botToken}/getUpdates?timeout=25&offset=${this.lastUpdateOffset}`;
          const resp = await fetch(url);
          if (resp.ok) {
            const json = (await resp.json()) as { ok: boolean; result?: any[] };
            for (const upd of json.result || []) {
              this.lastUpdateOffset = Math.max(this.lastUpdateOffset, Number(upd.update_id || 0) + 1);
              await this.handleUpdate(upd);
            }
          }
        } catch (err) {
          console.warn("[Telegram] Polling error:", err);
          await new Promise((r) => setTimeout(r, 3000));
        }
      }
    };
    void loop();
  }

  stopPolling(): void {
    this.pollingActive = false;
  }
}
