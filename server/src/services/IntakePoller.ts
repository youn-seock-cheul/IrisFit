import fs from "node:fs";
import path from "node:path";
import zlib from "node:zlib";
import { google } from "googleapis";
import type { OpsStore } from "./OpsStore.js";

export interface PolledFeedback {
  source: "GMAIL" | "PLAY_STORE";
  rawFeedback: string;
  userContact?: string;
  crashLog?: string;
  reviewId?: string;
}

interface PollerState {
  seenGmailIds: string[];
  seenReviewIds: string[];
}

export class IntakePoller {
  private stateFilePath: string;
  private state: PollerState = { seenGmailIds: [], seenReviewIds: [] };
  private timer: NodeJS.Timeout | null = null;
  private opsStore: OpsStore | null = null;
  private onFeedback: (item: PolledFeedback) => Promise<void>;

  constructor(onFeedback: (item: PolledFeedback) => Promise<void>, storeDir?: string) {
    this.onFeedback = onFeedback;
    const dir = storeDir || path.resolve(process.cwd(), "data");
    this.stateFilePath = path.join(dir, "poller_state.json");
    this.loadState();
  }

  attachOpsStore(store: OpsStore): void {
    this.opsStore = store;
  }

  async hydrateState(): Promise<void> {
    if (!this.opsStore) return;
    const remote = await this.opsStore.loadPollerState();
    if (!remote) return;
    const gSet = new Set([...this.state.seenGmailIds, ...remote.seenGmailIds]);
    const rSet = new Set([...this.state.seenReviewIds, ...remote.seenReviewIds]);
    this.state = {
      seenGmailIds: Array.from(gSet).slice(-500),
      seenReviewIds: Array.from(rSet).slice(-500)
    };
  }

  private loadState(): void {
    try {
      if (!fs.existsSync(this.stateFilePath)) return;
      const parsed = JSON.parse(fs.readFileSync(this.stateFilePath, "utf8")) as Partial<PollerState>;
      this.state = {
        seenGmailIds: parsed.seenGmailIds || [],
        seenReviewIds: parsed.seenReviewIds || []
      };
    } catch (err) {
      console.warn("[IntakePoller] Failed to load state:", err);
    }
  }

  private saveState(): void {
    try {
      fs.mkdirSync(path.dirname(this.stateFilePath), { recursive: true });
      // Keep bounded history (last 500 IDs each)
      const trimmed: PollerState = {
        seenGmailIds: this.state.seenGmailIds.slice(-500),
        seenReviewIds: this.state.seenReviewIds.slice(-500)
      };
      this.state = trimmed;
      fs.writeFileSync(this.stateFilePath, JSON.stringify(trimmed, null, 2), "utf8");
      this.opsStore?.savePollerState(trimmed);
    } catch (err) {
      console.warn("[IntakePoller] Failed to save state:", err);
    }
  }

  start(intervalMinutes: number = Number(process.env.POLL_INTERVAL_MINUTES || 5)): void {
    if (this.timer) return;
    const intervalMs = Math.max(1, intervalMinutes) * 60 * 1000;
    console.log(`[IntakePoller] Started 5-min polling loop (every ${intervalMinutes}m).`);
    this.timer = setInterval(() => {
      this.pollOnce().catch((err) => console.warn("[IntakePoller] Poll cycle failed:", err));
    }, intervalMs);
  }

  stop(): void {
    if (this.timer) {
      clearInterval(this.timer);
      this.timer = null;
    }
  }

  async pollOnce(options?: {
    includeReadGmail?: boolean;
    days?: number;
    fromDate?: string; // YYYY-MM-DD
    toDate?: string;   // YYYY-MM-DD (inclusive)
    maxResults?: number;
  }): Promise<{ gmailCount: number; playReviewCount: number; gmailQueryUsed?: string }> {
    const gmailRes = await this.pollGmail(options);
    const playReviewCount = await this.pollPlayReviews();
    if (gmailRes.count > 0 || playReviewCount > 0) {
      this.saveState();
    }
    return { gmailCount: gmailRes.count, playReviewCount, gmailQueryUsed: gmailRes.queryUsed };
  }

  private async pollGmail(options?: {
    includeReadGmail?: boolean;
    days?: number;
    fromDate?: string;
    toDate?: string;
    maxResults?: number;
  }): Promise<{ count: number; queryUsed: string }> {
    const clientId = process.env.GMAIL_CLIENT_ID;
    const clientSecret = process.env.GMAIL_CLIENT_SECRET;
    const refreshToken = process.env.GMAIL_REFRESH_TOKEN;
    if (!clientId || !clientSecret || !refreshToken) {
      return { count: 0, queryUsed: "(disabled)" };
    }

    const isManualRange = Boolean(options?.fromDate || options?.toDate);
    const includeRead = options?.includeReadGmail ?? isManualRange;
    const maxResults = Math.max(1, Math.min(50, Number(options?.maxResults || (isManualRange ? 20 : 10))));

    const buildDateClause = (): string => {
      const clauses: string[] = [];
      if (options?.fromDate && /^\d{4}-\d{2}-\d{2}$/.test(options.fromDate)) {
        clauses.push(`after:${options.fromDate.replace(/-/g, "/")}`);
      }
      if (options?.toDate && /^\d{4}-\d{2}-\d{2}$/.test(options.toDate)) {
        // Gmail `before:` is exclusive, so add 1 day to make `toDate` inclusive
        const dt = new Date(`${options.toDate}T00:00:00Z`);
        if (!Number.isNaN(dt.getTime())) {
          dt.setUTCDate(dt.getUTCDate() + 1);
          const nextDay = dt.toISOString().slice(0, 10).replace(/-/g, "/");
          clauses.push(`before:${nextDay}`);
        }
      }
      if (clauses.length > 0) return clauses.join(" ");
      const safeDays = Math.max(1, Math.min(30, Math.round(options?.days || 3)));
      return `newer_than:${safeDays}d`;
    };

    const unreadPrefix = includeRead ? "" : "is:unread ";
    const dateClause = buildDateClause();
    const gmailQuery = isManualRange
      ? `${unreadPrefix}in:inbox ${dateClause} (category:primary OR subject:IrisFit) -from:noreply -from:no-reply`
      : (process.env.GMAIL_POLL_QUERY ||
          `${unreadPrefix}in:inbox ${dateClause} (category:primary OR subject:IrisFit) -from:noreply -from:no-reply`);

    let ingested = 0;
    try {
      const oauth2Client = new google.auth.OAuth2(clientId, clientSecret);
      oauth2Client.setCredentials({ refresh_token: refreshToken });
      const gmail = google.gmail({ version: "v1", auth: oauth2Client });

      const listRes = await gmail.users.messages.list({
        userId: "me",
        q: gmailQuery,
        maxResults
      });

      const messages = listRes.data.messages || [];
      for (const m of messages) {
        const msgId = m.id;
        if (!msgId || this.state.seenGmailIds.includes(msgId)) continue;

        const detail = await gmail.users.messages.get({ userId: "me", id: msgId, format: "full" });
        const headers = detail.data.payload?.headers || [];
        const getHeader = (name: string) =>
          headers.find((h) => h.name?.toLowerCase() === name.toLowerCase())?.value || "";

        const subject = getHeader("subject") || "(제목 없음)";
        const from = getHeader("from");
        const listUnsubscribe = getHeader("list-unsubscribe");
        const precedence = getHeader("precedence").toLowerCase();
        const autoSubmitted = getHeader("auto-submitted").toLowerCase();

        const isAutomatedOrPromo =
          Boolean(listUnsubscribe) ||
          precedence === "bulk" ||
          precedence === "list" ||
          (Boolean(autoSubmitted) && autoSubmitted !== "no") ||
          /noreply|no-reply|newsletter|marketing|mailer-daemon|discover@/i.test(from) ||
          /^\s*(\[광고\]|\(광고\)|광고:|AD:)/i.test(subject) ||
          /^\s*Re:\s*\[IrisFit/i.test(subject);

        if (isAutomatedOrPromo) {
          console.log(`[IntakePoller] Skipped promotional/automated email: ${subject} (${from})`);
          this.state.seenGmailIds.push(msgId);
          this.saveState();
          continue;
        }

        const emailMatch = from.match(/<([^>]+)>/);
        const userContact = emailMatch ? emailMatch[1] : from;
        const snippet = detail.data.snippet || "";
        const fullBody = this.extractPlainTextBody(detail.data.payload);
        const effectiveText = (fullBody || snippet).trim().slice(0, 2500);
        const crashLog = await this.extractSafeDiagLogFromParts(gmail, msgId, detail.data.payload);

        await this.onFeedback({
          source: "GMAIL",
          rawFeedback: `[제목: ${subject}] ${effectiveText}`,
          userContact,
          crashLog
        });

        await this.markGmailAsRead(gmail, msgId);
        this.state.seenGmailIds.push(msgId);
        ingested += 1;
      }
    } catch (err) {
      console.warn("[IntakePoller] Gmail poll failed:", err);
    }
    return { count: ingested, queryUsed: gmailQuery };
  }

  private extractPlainTextBody(payload: any): string {
    if (!payload) return "";
    const decodeBase64Url = (raw?: string | null): string => {
      if (!raw) return "";
      try {
        const b64 = raw.replace(/-/g, "+").replace(/_/g, "/");
        return Buffer.from(b64, "base64").toString("utf8");
      } catch {
        return "";
      }
    };

    const collect = (node: any, preferMime: string): string => {
      if (!node) return "";
      const mime = String(node.mimeType || "").toLowerCase();
      if (mime === preferMime && node.body?.data) {
        return decodeBase64Url(node.body.data);
      }
      if (Array.isArray(node.parts)) {
        for (const p of node.parts) {
          const found = collect(p, preferMime);
          if (found.trim()) return found;
        }
      }
      return "";
    };

    const plain = collect(payload, "text/plain");
    if (plain.trim()) {
      return plain.replace(/\r\n/g, "\n").replace(/\n{3,}/g, "\n\n").trim();
    }
    const html = collect(payload, "text/html");
    if (html.trim()) {
      return html
        .replace(/<style[\s\S]*?<\/style>/gi, " ")
        .replace(/<script[\s\S]*?<\/script>/gi, " ")
        .replace(/<br\s*\/?>/gi, "\n")
        .replace(/<\/p>/gi, "\n")
        .replace(/<[^>]+>/g, " ")
        .replace(/&nbsp;/gi, " ")
        .replace(/&amp;/gi, "&")
        .replace(/&lt;/gi, "<")
        .replace(/&gt;/gi, ">")
        .replace(/[ \t]{2,}/g, " ")
        .replace(/\n{3,}/g, "\n\n")
        .trim();
    }
    return "";
  }

  private async markGmailAsRead(
    gmail: ReturnType<typeof google.gmail>,
    msgId: string
  ): Promise<void> {
    try {
      await gmail.users.messages.modify({
        userId: "me",
        id: msgId,
        requestBody: {
          removeLabelIds: ["UNREAD"]
        }
      });
    } catch (err: any) {
      console.warn(
        `[IntakePoller] Failed to mark Gmail ${msgId} as read (ensure https://www.googleapis.com/auth/gmail.modify scope is granted):`,
        err?.message || err
      );
    }
  }

  /**
   * Security-hardened attachment reader:
   * - Strictly whitelists ONLY `irisfit_diag_log.zip` (<= 64 KB compressed)
   * - Extracts ONLY `irisfit_diagnostic_log.txt` (<= 128 KB uncompressed, Zip-bomb guarded) in memory
   * - Never touches disk and ignores all other attachment types (images, binaries, executables, etc.)
   */
  private async extractSafeDiagLogFromParts(
    gmail: ReturnType<typeof google.gmail>,
    msgId: string,
    payload: any
  ): Promise<string | undefined> {
    try {
      const findZipPart = (node: any): any => {
        if (!node) return null;
        if (
          typeof node.filename === "string" &&
          node.filename.toLowerCase() === "irisfit_diag_log.zip" &&
          node.body?.attachmentId &&
          (node.body?.size ?? 0) <= 65_536
        ) {
          return node;
        }
        if (Array.isArray(node.parts)) {
          for (const child of node.parts) {
            const found = findZipPart(child);
            if (found) return found;
          }
        }
        return null;
      };

      const zipPart = findZipPart(payload);
      if (!zipPart) return undefined;

      const attRes = await gmail.users.messages.attachments.get({
        userId: "me",
        messageId: msgId,
        id: zipPart.body.attachmentId
      });
      const b64 = attRes.data.data;
      if (!b64) return undefined;

      const buf = Buffer.from(b64.replace(/-/g, "+").replace(/_/g, "/"), "base64");
      if (buf.length < 30 || buf.length > 65_536) return undefined;

      // Verify ZIP local file header signature (PK\x03\x04)
      if (buf.readUInt32LE(0) !== 0x04034b50) return undefined;
      const method = buf.readUInt16LE(8);
      const compressedSize = buf.readUInt32LE(18);
      const uncompressedSize = buf.readUInt32LE(22);
      const nameLen = buf.readUInt16LE(26);
      const extraLen = buf.readUInt16LE(28);

      if (uncompressedSize > 131_072) return undefined;
      const nameStart = 30;
      const dataStart = nameStart + nameLen + extraLen;
      if (dataStart >= buf.length) return undefined;

      const entryName = buf.subarray(nameStart, nameStart + nameLen).toString("utf8");
      if (entryName !== "irisfit_diagnostic_log.txt") return undefined;

      const dataEnd = compressedSize > 0 ? Math.min(buf.length, dataStart + compressedSize) : buf.length;
      const rawData = buf.subarray(dataStart, dataEnd);
      const textBuf =
        method === 8
          ? zlib.inflateRawSync(rawData, { maxOutputLength: 131_072 })
          : method === 0
            ? rawData
            : null;
      if (!textBuf) return undefined;

      const sanitized = textBuf
        .toString("utf8")
        .replace(/[\u0000-\u0008\u000B\u000C\u000E-\u001F\u007F]/g, "")
        .trim();
      return sanitized ? sanitized.slice(0, 4000) : undefined;
    } catch (err) {
      console.warn(`[IntakePoller] Ignored unsafe/unreadable attachment on ${msgId}:`, err);
      return undefined;
    }
  }

  private async pollPlayReviews(): Promise<number> {
    const serviceAccountJson = process.env.SERVICE_ACCOUNT_JSON;
    const packageName = process.env.ANDROID_PACKAGE_NAME || "com.irisfit.app";
    if (!serviceAccountJson) {
      return 0;
    }

    let ingested = 0;
    try {
      const credentials = JSON.parse(serviceAccountJson);
      const auth = new google.auth.GoogleAuth({
        credentials,
        scopes: ["https://www.googleapis.com/auth/androidpublisher"]
      });
      const androidpublisher = google.androidpublisher({ version: "v3", auth });

      const res = await androidpublisher.reviews.list({
        packageName,
        maxResults: 20
      });

      const reviews = res.data.reviews || [];
      for (const rev of reviews) {
        const reviewId = rev.reviewId;
        if (!reviewId || this.state.seenReviewIds.includes(reviewId)) continue;

        const userComment = rev.comments?.[0]?.userComment;
        const hasDeveloperReply = rev.comments?.some((c) => Boolean(c.developerComment));
        if (!userComment?.text || hasDeveloperReply) {
          this.state.seenReviewIds.push(reviewId);
          continue;
        }

        const rating = userComment.starRating ?? 0;
        await this.onFeedback({
          source: "PLAY_STORE",
          rawFeedback: `[별점: ${rating}점] ${userComment.text}`,
          userContact: rev.authorName || "Play User",
          reviewId
        });

        this.state.seenReviewIds.push(reviewId);
        ingested += 1;
      }
    } catch (err) {
      console.warn("[IntakePoller] Play Store review poll failed:", err);
    }
    return ingested;
  }
}
